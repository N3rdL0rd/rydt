package xyz.n3rdl0rd.rydt.data

import retrofit2.http.GET
import retrofit2.http.Query
import retrofit2.http.Url

interface PydtApi {
    @GET("user/steamProfile")
    suspend fun steamProfile(): SteamProfile

    @GET("user/games")
    suspend fun games(): GamesByUserResponse

    @GET
    suspend fun poll(@Url pollUrl: String): List<Game>

    @GET("user/steamProfiles")
    suspend fun steamProfiles(@Query("steamIds") steamIdsCsv: String): List<SteamProfile>
}
