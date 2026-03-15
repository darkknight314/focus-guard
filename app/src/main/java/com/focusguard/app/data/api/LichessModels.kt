package com.focusguard.app.data.api

import com.google.gson.annotations.SerializedName

data class LichessPuzzleResponse(
    @SerializedName("puzzle") val puzzle: LichessPuzzle,
    @SerializedName("game") val game: LichessGame
)

data class LichessPuzzle(
    @SerializedName("id") val id: String,
    @SerializedName("rating") val rating: Int,
    @SerializedName("solution") val solution: List<String>,
    @SerializedName("themes") val themes: List<String>
)

data class LichessGame(
    @SerializedName("id") val id: String,
    @SerializedName("pgn") val pgn: String,
    @SerializedName("fen") val fen: String? = null
)
