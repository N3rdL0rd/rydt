package xyz.n3rdl0rd.rydt.data

data class GamesSnapshot(
    val games: List<Game>,
    val profiles: Map<String, SteamProfile>,
    val selfSteamId: String,
)

/**
 * Mirrors the desktop client's loadGames(): first call hits /user/games and caches pollUrl,
 * subsequent calls hit pollUrl directly (bare Game[]) until reset.
 */
class GamesRepository(private val tokenStore: TokenStore) {
    private val api = ApiClient.create { tokenStore.getToken() }
    private var pollUrl: String? = null
    private var cachedProfiles: MutableMap<String, SteamProfile> = mutableMapOf()

    fun resetPollUrl() {
        pollUrl = null
    }

    suspend fun validateToken(): SteamProfile = api.steamProfile()

    suspend fun fetchGames(): GamesSnapshot {
        val self = api.steamProfile()

        val games = pollUrl?.let { api.poll(it) } ?: run {
            val resp = api.games()
            pollUrl = resp.pollUrl
            resp.data
        }

        val steamIds = games.flatMap { it.players.mapNotNull { p -> p.steamId } }.toSet()
        val missing = steamIds.filterNot { cachedProfiles.containsKey(it) }

        if (missing.isNotEmpty()) {
            val fetched = api.steamProfiles(missing.joinToString(","))
            fetched.forEach { cachedProfiles[it.steamid] = it }
        }

        return GamesSnapshot(games = games, profiles = cachedProfiles.toMap(), selfSteamId = self.steamid)
    }
}
