package com.focusguard.app.service

import android.content.Intent
import android.net.VpnService
import android.os.IBinder
import android.os.ParcelFileDescriptor
import com.focusguard.app.FocusGuardApp
import com.focusguard.app.ui.screens.puzzle.PuzzleActivity
import kotlinx.coroutines.*
import java.io.FileInputStream
import java.io.FileOutputStream
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.nio.ByteBuffer

/**
 * Local VPN service that intercepts DNS queries (UDP port 53) and blocks domains
 * that are in the user's blocked domains list.
 *
 * Two modes:
 *   - Puzzle mode (default): blocked domain → launch puzzle → allow after solving
 *   - Hard block mode: blocked domain → NXDOMAIN, no way through
 */
class FocusVpnService : VpnService() {

    companion object {
        const val ACTION_START = "com.focusguard.app.vpn.START"
        const val ACTION_STOP = "com.focusguard.app.vpn.STOP"
        const val ACTION_GRANT_DOMAIN_ACCESS = "com.focusguard.app.vpn.GRANT_DOMAIN"
        const val EXTRA_DOMAIN = "domain"

        private const val UPSTREAM_DNS = "8.8.8.8"
        private const val TUN_ADDRESS = "10.111.222.1"
        private const val MTU = 1500

        /**
         * Domains that the user has "unlocked" by solving puzzles.
         * Maps base domain → expiry timestamp (or Long.MAX_VALUE for session-based).
         * Cleared when the service restarts.
         */
        val unlockedDomains = mutableMapOf<String, Long>()
    }

    private var vpnInterface: ParcelFileDescriptor? = null
    private val serviceScope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopVpn()
                stopSelf()
            }
            ACTION_GRANT_DOMAIN_ACCESS -> {
                val domain = intent.getStringExtra(EXTRA_DOMAIN)
                if (domain != null) {
                    // Allow access for 10 minutes after solving puzzle
                    val baseDomain = getBaseDomain(domain)
                    unlockedDomains[baseDomain] = System.currentTimeMillis() + 10 * 60_000L
                }
            }
            else -> startVpn()
        }
        return START_STICKY
    }

    override fun onBind(intent: Intent): IBinder? = super.onBind(intent)

    override fun onDestroy() {
        super.onDestroy()
        stopVpn()
        serviceScope.cancel()
    }

    // ───────────────────────── VPN lifecycle ──────────────────────────

    private fun startVpn() {
        if (vpnInterface != null) return
        vpnInterface = Builder()
            .addAddress(TUN_ADDRESS, 32)
            .addDnsServer(UPSTREAM_DNS)
            // Route DNS traffic through VPN for interception
            .addRoute(UPSTREAM_DNS, 32)
            .addRoute("8.8.4.4", 32)
            .addRoute("1.1.1.1", 32)
            .addRoute("1.0.0.1", 32)
            .addRoute("9.9.9.9", 32)
            .setMtu(MTU)
            .setSession("FocusGuard VPN")
            .establish() ?: return

        serviceScope.launch { runVpnLoop(this, vpnInterface!!) }
    }

    private fun stopVpn() {
        serviceScope.coroutineContext.cancelChildren()
        vpnInterface?.close()
        vpnInterface = null
    }

    // ───────────────────────── Packet loop ────────────────────────────

    private suspend fun runVpnLoop(scope: CoroutineScope, pfd: ParcelFileDescriptor) {
        val inputStream = FileInputStream(pfd.fileDescriptor)
        val outputStream = FileOutputStream(pfd.fileDescriptor)
        val buf = ByteArray(MTU)
        val app = applicationContext as FocusGuardApp

        while (scope.isActive) {
            val len = withContext(Dispatchers.IO) {
                runCatching { inputStream.read(buf) }.getOrDefault(-1)
            }
            if (len <= 0) continue

            try {
                handlePacket(buf, len, outputStream, app)
            } catch (_: Exception) {
                // Skip malformed packets silently
            }
        }
    }

    private suspend fun handlePacket(
        raw: ByteArray,
        len: Int,
        output: FileOutputStream,
        app: FocusGuardApp
    ) {
        val buf = ByteBuffer.wrap(raw, 0, len)

        // ── IPv4 only ──
        val versionIhl = buf.get(0).toInt() and 0xFF
        if ((versionIhl shr 4) != 4) return
        val ihl = (versionIhl and 0x0F) * 4

        // ── UDP only (protocol = 17) ──
        val protocol = buf.get(9).toInt() and 0xFF
        if (protocol != 17) return

        // ── Destination port 53 (DNS) ──
        val destPort = buf.getUShort(ihl + 2)
        if (destPort != 53) return

        val srcPort = buf.getUShort(ihl)
        val dnsOffset = ihl + 8
        val dnsLen = len - dnsOffset
        if (dnsLen < 12) return

        val dnsPayload = raw.copyOfRange(dnsOffset, dnsOffset + dnsLen)

        // ── Check flags: must be a query (QR bit = 0) ──
        val flags = ((dnsPayload[2].toInt() and 0xFF) shl 8) or (dnsPayload[3].toInt() and 0xFF)
        if (flags and 0x8000 != 0) return  // Already a response

        val domain = extractQueryDomain(dnsPayload) ?: return
        val normalised = domain.trimEnd('.')

        // Check if domain is blocked
        val isBlocked = withContext(Dispatchers.IO) {
            isDomainOrParentBlocked(normalised, app)
        }

        if (!isBlocked) {
            // Not blocked — forward normally
            val response = forwardToUpstream(dnsPayload) ?: return
            writeResponse(raw, response, srcPort, output)
            return
        }

        // Check if it's a hard block (no puzzle, just block)
        val isHard = withContext(Dispatchers.IO) {
            isDomainOrParentHardBlocked(normalised, app)
        }

        if (isHard) {
            // Hard block — NXDOMAIN, no puzzle, no way through
            val nxResponse = buildNxDomainResponse(dnsPayload)
            writeResponse(raw, nxResponse, srcPort, output)
            return
        }

        // Puzzle mode — check if it's been unlocked by solving a puzzle
        val baseDomain = getBaseDomain(normalised)
        val unlockExpiry = unlockedDomains[baseDomain]
        val isUnlocked = unlockExpiry != null && System.currentTimeMillis() < unlockExpiry

        if (isUnlocked) {
            val response = forwardToUpstream(dnsPayload) ?: return
            writeResponse(raw, response, srcPort, output)
            return
        }

        // Blocked and not unlocked — launch puzzle and return NXDOMAIN
        launchDomainPuzzle(normalised)
        val nxResponse = buildNxDomainResponse(dnsPayload)
        writeResponse(raw, nxResponse, srcPort, output)
    }

    private suspend fun writeResponse(
        originalPacket: ByteArray,
        dnsResponse: ByteArray,
        srcPort: Int,
        output: FileOutputStream
    ) {
        val origSrcIp = originalPacket.copyOfRange(12, 16)
        val origDstIp = originalPacket.copyOfRange(16, 20)

        val responsePacket = buildIpUdpPacket(
            srcIp = origDstIp,
            dstIp = origSrcIp,
            srcPort = 53,
            dstPort = srcPort,
            payload = dnsResponse
        )

        withContext(Dispatchers.IO) { output.write(responsePacket) }
    }

    private fun launchDomainPuzzle(domain: String) {
        val intent = Intent(this, PuzzleActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(PuzzleActivity.EXTRA_BLOCKED_DOMAIN, domain)
        }
        startActivity(intent)
    }

    // ───────────────────────── Domain matching ─────────────────────────

    /**
     * Checks if [domain] or any parent domain is in the blocked list.
     */
    private suspend fun isDomainOrParentBlocked(domain: String, app: FocusGuardApp): Boolean {
        var d = domain
        while (d.contains('.')) {
            if (app.blockedDomainsRepository.isDomainBlocked(d)) return true
            d = d.substringAfter('.')
        }
        return false
    }

    /**
     * Checks if [domain] or any parent domain is hard-blocked.
     */
    private suspend fun isDomainOrParentHardBlocked(domain: String, app: FocusGuardApp): Boolean {
        var d = domain
        while (d.contains('.')) {
            if (app.blockedDomainsRepository.isHardBlocked(d)) return true
            d = d.substringAfter('.')
        }
        return false
    }

    /**
     * Gets the base (registrable) domain. Simple heuristic: last two labels.
     * "m.youtube.com" → "youtube.com"
     * "www.facebook.com" → "facebook.com"
     */
    private fun getBaseDomain(domain: String): String {
        val parts = domain.split('.')
        return if (parts.size >= 2) parts.takeLast(2).joinToString(".") else domain
    }

    // ───────────────────────── DNS helpers ────────────────────────────

    private fun extractQueryDomain(dns: ByteArray): String? {
        if (dns.size < 12) return null
        var offset = 12
        val sb = StringBuilder()
        while (offset < dns.size) {
            val labelLen = dns[offset].toInt() and 0xFF
            offset++
            if (labelLen == 0) break
            if (sb.isNotEmpty()) sb.append('.')
            if (offset + labelLen > dns.size) return null
            sb.append(String(dns, offset, labelLen, Charsets.ISO_8859_1))
            offset += labelLen
        }
        return sb.toString().lowercase().ifEmpty { null }
    }

    private fun buildNxDomainResponse(query: ByteArray): ByteArray {
        val resp = query.copyOf()
        resp[2] = 0x81.toByte()
        resp[3] = 0x83.toByte()
        resp[6] = 0; resp[7] = 0
        resp[8] = 0; resp[9] = 0
        resp[10] = 0; resp[11] = 0
        return resp
    }

    private fun forwardToUpstream(query: ByteArray): ByteArray? {
        return runCatching {
            DatagramSocket().use { socket ->
                protect(socket)
                socket.soTimeout = 3_000
                val upstream = InetAddress.getByName(UPSTREAM_DNS)
                socket.send(DatagramPacket(query, query.size, upstream, 53))
                val recvBuf = ByteArray(4096)
                val recvPacket = DatagramPacket(recvBuf, recvBuf.size)
                socket.receive(recvPacket)
                recvBuf.copyOf(recvPacket.length)
            }
        }.getOrNull()
    }

    // ─────────────────────── Packet construction ──────────────────────

    private fun buildIpUdpPacket(
        srcIp: ByteArray,
        dstIp: ByteArray,
        srcPort: Int,
        dstPort: Int,
        payload: ByteArray
    ): ByteArray {
        val udpLen = 8 + payload.size
        val totalLen = 20 + udpLen
        val pkt = ByteArray(totalLen)
        val buf = ByteBuffer.wrap(pkt)

        buf.put(0x45.toByte())
        buf.put(0x00.toByte())
        buf.putShort(totalLen.toShort())
        buf.putShort(0x0000)
        buf.putShort(0x4000)
        buf.put(0x40.toByte())
        buf.put(0x11.toByte())
        buf.putShort(0x0000)
        buf.put(srcIp)
        buf.put(dstIp)

        var cs = 0
        for (i in 0 until 20 step 2) {
            cs += ((pkt[i].toInt() and 0xFF) shl 8) or (pkt[i + 1].toInt() and 0xFF)
        }
        while (cs shr 16 != 0) cs = (cs and 0xFFFF) + (cs shr 16)
        cs = cs.inv() and 0xFFFF
        pkt[10] = (cs shr 8).toByte()
        pkt[11] = (cs and 0xFF).toByte()

        buf.putShort(srcPort.toShort())
        buf.putShort(dstPort.toShort())
        buf.putShort(udpLen.toShort())
        buf.putShort(0x0000)

        buf.put(payload)

        return pkt
    }

    // ─────────────────────── Extension helpers ────────────────────────

    private fun ByteBuffer.getUShort(index: Int): Int =
        ((get(index).toInt() and 0xFF) shl 8) or (get(index + 1).toInt() and 0xFF)
}
