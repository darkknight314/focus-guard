package com.focusguard.app.data.api

import retrofit2.http.GET
import retrofit2.http.Path

interface LichessApiService {

    @GET("puzzle/daily")
    suspend fun getDailyPuzzle(): LichessPuzzleResponse

    @GET("puzzle/{id}")
    suspend fun getPuzzleById(@Path("id") id: String): LichessPuzzleResponse
}
