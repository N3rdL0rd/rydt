package xyz.n3rdl0rd.rydt.data

import kotlinx.serialization.Serializable

@Serializable
data class GamePlayer(
    val steamId: String? = null,
    val civType: String? = null,
    val hasSurrendered: Boolean? = null,
    val isDead: Boolean? = null,
)

@Serializable
data class Game(
    val gameId: String,
    val displayName: String,
    val currentPlayerSteamId: String? = null,
    val players: List<GamePlayer> = emptyList(),
    val slots: Int = 0,
    val humans: Int = 0,
    val gameTurnRangeKey: Long? = null,
    val round: Int? = null,
    val inProgress: Boolean? = null,
    val completed: Boolean? = null,
    val discourseTopicId: Long? = null,
    val latestDiscoursePostNumber: Long? = null,
    val latestDiscoursePostUser: String? = null,
)

@Serializable
data class GamesByUserResponse(
    val data: List<Game>,
    val pollUrl: String,
)

@Serializable
data class SteamProfile(
    val steamid: String,
    val personaname: String? = null,
    val profileurl: String? = null,
    val avatar: String? = null,
    val avatarmedium: String? = null,
    val avatarfull: String? = null,
)
