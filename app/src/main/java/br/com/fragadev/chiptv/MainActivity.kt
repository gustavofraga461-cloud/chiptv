package br.com.fragadev.chiptv

import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.google.android.exoplayer2.ExoPlayer
import com.google.android.exoplayer2.MediaItem
import com.google.android.exoplayer2.ui.PlayerView
import androidx.compose.ui.viewinterop.AndroidView
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder

private val Bg = Color(0xFF090A0D)
private val Panel = Color(0xFF17191F)
private val Red = Color(0xFFE50914)

data class StreamItem(val id: String, val name: String, val url: String, val icon: String? = null)

class XtreamClient(
    private val server: String,
    private val username: String,
    private val password: String
) {
    private val http = OkHttpClient()
    private fun enc(s: String) = URLEncoder.encode(s, "UTF-8")
    private fun apiUrl(extra: String = ""): String {
        val root = server.trim().trimEnd('/')
        return "$root/player_api.php?username=${enc(username)}&password=${enc(password)}$extra"
    }
    private suspend fun get(url: String): String = withContext(Dispatchers.IO) {
        val request = Request.Builder().url(url).get().build()
        http.newCall(request).execute().use { response ->
            if (!response.isSuccessful) error("Servidor respondeu HTTP ${response.code}")
            response.body?.string() ?: error("Resposta vazia do servidor")
        }
    }
    suspend fun authenticate() : Boolean {
        val json = JSONObject(get(apiUrl()))
        val info = json.optJSONObject("user_info") ?: return false
        return info.optString("auth") == "1" && info.optString("status").equals("Active", true)
    }
    suspend fun live(): List<StreamItem> = parse(get(apiUrl("&action=get_live_streams")))
    suspend fun movies(): List<StreamItem> = parse(get(apiUrl("&action=get_vod_streams")))
    suspend fun series(): List<StreamItem> = parse(get(apiUrl("&action=get_series")))
    private fun parse(raw: String): List<StreamItem> {
        val arr = JSONArray(raw)
        return buildList {
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val id = o.optString("stream_id", o.optString("series_id"))
                val name = o.optString("name", "Sem título")
                val ext = o.optString("container_extension", "mp4").ifBlank { "mp4" }
                val url = when {
                    o.has("series_id") -> "$server/series/$username/$password/$id.$ext"
                    o.has("stream_type") && o.optString("stream_type") == "live" ->
                        "$server/live/$username/$password/$id.ts"
                    else -> "$server/movie/$username/$password/$id.$ext"
                }
                add(StreamItem(id, name, url, o.optString("stream_icon").takeIf { it.isNotBlank() }))
            }
        }
    }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { ChipTvApp() }
    }
}

@Composable
fun ChipTvApp() {
    var server by remember { mutableStateOf("") }
    var user by remember { mutableStateOf("") }
    var pass by remember { mutableStateOf("") }
    var connected by remember { mutableStateOf(false) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }
    var activeTab by remember { mutableStateOf("Ao vivo") }
    var entries by remember { mutableStateOf<List<StreamItem>>(emptyList()) }
    var selected by remember { mutableStateOf<StreamItem?>(null) }
    var client by remember { mutableStateOf<XtreamClient?>(null) }
    val scope = rememberCoroutineScope()

    MaterialTheme(colorScheme = darkColorScheme(
        primary = Red, background = Bg, surface = Panel, onBackground = Color.White,
        onSurface = Color.White
    )) {
        Surface(Modifier.fillMaxSize(), color = Bg) {
            if (!connected) {
                Column(
                    Modifier.fillMaxSize().padding(24.dp),
                    verticalArrangement = Arrangement.Center
                ) {
                    Text("ChipTV", style = MaterialTheme.typography.displayMedium, color = Color.White)
                    Text("ENTRETENIMENTO DO SEU JEITO", color = Red)
                    Spacer(Modifier.height(28.dp))
                    OutlinedTextField(server, { server = it }, label = { Text("Servidor (ex.: https://servidor.com)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(user, { user = it }, label = { Text("Usuário") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(pass, { pass = it }, label = { Text("Senha") }, singleLine = true, visualTransformation = PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth())
                    if (error.isNotBlank()) Text(error, color = Color(0xFFFF7777))
                    Spacer(Modifier.height(18.dp))
                    Button(
                        onClick = {
                            error = ""
                            val normalized = server.trim().trimEnd('/')
                            if (normalized.isBlank() || user.isBlank() || pass.isBlank()) {
                                error = "Preencha servidor, usuário e senha."
                            } else if (!normalized.startsWith("https://")) {
                                error = "Use um endereço HTTPS válido do seu fornecedor."
                            } else {
                                loading = true
                                scope.launch {
                                    try {
                                        val c = XtreamClient(normalized, user.trim(), pass)
                                        if (c.authenticate()) {
                                            client = c
                                            connected = true
                                            loadContent(c, activeTab, { entries = it }, { error = it })
                                        } else error = "Credenciais não autorizadas pelo servidor."
                                    } catch (e: Exception) {
                                        error = e.message ?: "Não foi possível conectar."
                                    } finally { loading = false }
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth(), enabled = !loading
                    ) {
                        if (loading) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                        else Text("CONECTAR")
                    }
                    Spacer(Modifier.height(12.dp))
                    Text("Use somente dados de acesso fornecidos pelo seu serviço autorizado.", color = Color.LightGray, style = MaterialTheme.typography.bodySmall)
                }
            } else {
                Column(Modifier.fillMaxSize()) {
                    Row(
                        Modifier.fillMaxWidth().background(Panel).padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("ChipTV", style = MaterialTheme.typography.headlineMedium)
                            Text("IPTV PREMIUM", color = Red, style = MaterialTheme.typography.labelSmall)
                        }
                        TextButton(onClick = { connected = false; entries = emptyList(); selected = null }) { Text("Sair") }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        listOf("Ao vivo", "Filmes", "Séries").forEach { tab ->
                            TextButton(onClick = {
                                activeTab = tab
                                loading = true
                                scope.launch {
                                    client?.let { loadContent(it, tab, { entries = it }, { error = it }) }
                                    loading = false
                                }
                            }) { Text(tab, color = if (activeTab == tab) Red else Color.White) }
                        }
                    }
                    if (selected != null) {
                        PlayerScreen(item = selected!!, onClose = { selected = null })
                    } else {
                        if (loading) LinearProgressIndicator(Modifier.fillMaxWidth())
                        if (error.isNotBlank()) Text(error, color = Color(0xFFFF7777), modifier = Modifier.padding(12.dp))
                        LazyColumn(contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(entries) { item ->
                                Row(
                                    Modifier.fillMaxWidth().background(Panel, RoundedCornerShape(12.dp))
                                        .clickable { selected = item }.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Default.PlayArrow, contentDescription = null, tint = Red)
                                    Spacer(Modifier.width(12.dp))
                                    Text(item.name, modifier = Modifier.weight(1f))
                                    Text("▶", color = Red)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private suspend fun loadContent(
    client: XtreamClient, tab: String,
    onData: (List<StreamItem>) -> Unit, onError: (String) -> Unit
) {
    try {
        val result = when (tab) {
            "Filmes" -> client.movies()
            "Séries" -> client.series()
            else -> client.live()
        }
        onData(result)
        onError("")
    } catch (e: Exception) {
        onError(e.message ?: "Falha ao carregar conteúdo.")
    }
}

@Composable
fun PlayerScreen(item: StreamItem, onClose: () -> Unit) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val player = remember(item.url) { ExoPlayer.Builder(context).build().apply {
        setMediaItem(MediaItem.fromUri(Uri.parse(item.url)))
        prepare()
        playWhenReady = true
    } }
    DisposableEffect(player) { onDispose { player.release() } }
    Column(Modifier.fillMaxWidth().padding(12.dp)) {
        TextButton(onClick = onClose) { Text("← Voltar") }
        Text(item.name, style = MaterialTheme.typography.titleMedium)
        AndroidView(
            factory = { ctx -> PlayerView(ctx).apply { this.player = player; useController = true } },
            modifier = Modifier.fillMaxWidth().height(230.dp)
        )
    }
}
