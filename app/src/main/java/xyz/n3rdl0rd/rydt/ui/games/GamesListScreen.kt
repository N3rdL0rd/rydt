package xyz.n3rdl0rd.rydt.ui.games

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import kotlinx.coroutines.launch
import xyz.n3rdl0rd.rydt.data.Game
import xyz.n3rdl0rd.rydt.data.GamesRepository
import xyz.n3rdl0rd.rydt.data.GamesSnapshot
import xyz.n3rdl0rd.rydt.data.ReadState
import xyz.n3rdl0rd.rydt.data.TokenStore

@Composable
fun GamesListScreen(tokenStore: TokenStore) {
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    val repository = remember { GamesRepository(tokenStore) }
    val readState = remember { ReadState(context) }

    var snapshot by remember { mutableStateOf<GamesSnapshot?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var loading by remember { mutableStateOf(true) }

    val scope = androidx.compose.runtime.rememberCoroutineScope()

    LaunchedEffect(Unit) {
        try {
            snapshot = repository.fetchGames()
        } catch (e: Exception) {
            error = e.message ?: "Failed to load games"
        } finally {
            loading = false
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        when {
            loading -> CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
            error != null -> Text(
                "Error: $error",
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.align(Alignment.Center).padding(16.dp),
            )
            snapshot != null -> GamesList(
                snapshot = snapshot!!,
                onGameClick = { game ->
                    game.latestDiscoursePostNumber?.let { postNumber ->
                        scope.launch { readState.markRead(game.gameId, postNumber) }
                    }
                    uriHandler.openUri("https://www.playyourdamnturn.com/game/${game.gameId}")
                },
            )
        }
    }
}

@Composable
private fun GamesList(snapshot: GamesSnapshot, onGameClick: (Game) -> Unit) {
    LazyColumn(contentPadding = PaddingValues(vertical = 8.dp)) {
        items(snapshot.games, key = { it.gameId }) { game ->
            GameRow(
                game = game,
                snapshot = snapshot,
                isYourTurn = game.currentPlayerSteamId == snapshot.selfSteamId,
                onClick = { onGameClick(game) },
            )
            HorizontalDivider()
        }
    }
}

@Composable
private fun GameRow(game: Game, snapshot: GamesSnapshot, isYourTurn: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        val humanPlayers = game.players.filter { it.steamId != null }

        Column(modifier = Modifier.padding(end = 8.dp)) {
            Text(game.displayName, style = MaterialTheme.typography.titleMedium)
            Text(
                "Round ${game.round ?: 0} · ${humanPlayers.size} players",
                style = MaterialTheme.typography.bodySmall,
            )
            Row(modifier = Modifier.padding(top = 4.dp)) {
                humanPlayers.take(6).forEach { player ->
                    val avatarUrl = snapshot.profiles[player.steamId]?.avatarmedium
                    AsyncImage(
                        model = avatarUrl,
                        contentDescription = null,
                        modifier = Modifier
                            .size(24.dp)
                            .clip(CircleShape)
                            .padding(end = 4.dp),
                    )
                }
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            if (isYourTurn) {
                Text(
                    "YOUR TURN",
                    color = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.padding(end = 8.dp),
                )
            }
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(if (isYourTurn) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant),
            )
        }
    }
}
