package com.novastream.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL

private val Night = Color(0xFF07131D)
private val SurfaceColor = Color(0xFF102431)
private val Surface2 = Color(0xFF173440)
private val Aqua = Color(0xFF42E0C5)
private val SoftText = Color(0xFF9DB3BE)
private val Danger = Color(0xFFFF8585)

private const val OWNER_NAME = "YOUCEF"
private const val OWNER_TELEGRAM = "@Y_fvv"
private const val OWNER_EMAIL = ""

private data class Source(val name: String, val url: String)
private data class Channel(val name: String, val url: String, val group: String = "عام")

// No third-party subscription credentials are bundled with NovaStream.
private val sources = emptyList<Source>()

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { NovaStreamApp() }
    }
}

@Composable
private fun NovaStreamApp() {
    val context = androidx.compose.ui.platform.LocalContext.current
    var selectedSource by remember { mutableStateOf<Source?>(null) }
    var channels by remember { mutableStateOf(emptyList<Channel>()) }
    var favorites by remember { mutableStateOf(setOf<String>()) }
    var currentChannel by remember { mutableStateOf<Channel?>(null) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var query by remember { mutableStateOf("") }
    var selectedGroup by remember { mutableStateOf("الكل") }
    var sourceList by remember {
        mutableStateOf(
            context.getSharedPreferences("novastream", android.content.Context.MODE_PRIVATE)
                .getString("sources", "").orEmpty().lines().filter { it.contains("|") }
                .mapNotNull { line ->
                    val parts = line.split("|", limit = 2)
                    if (parts.size == 2 && parts[1].startsWith("http")) Source(parts[0], parts[1]) else null
                }
        )
    }
    var showAddSource by remember { mutableStateOf(false) }
    var tab by remember { mutableStateOf(0) }
    var reloadKey by remember { mutableIntStateOf(0) }
    val player = remember { ExoPlayer.Builder(context).build() }
    DisposableEffect(Unit) { onDispose { player.release() } }

    LaunchedEffect(selectedSource, reloadKey) {
        val source = selectedSource ?: return@LaunchedEffect
        loading = true
        error = null
        channels = emptyList()
        try {
            channels = withContext(Dispatchers.IO) { loadM3u(source.url) }
            if (channels.isEmpty()) error = "لم يتم العثور على قنوات في هذه القائمة."
        } catch (e: Exception) {
            error = e.message ?: "تعذّر تحميل القائمة. تحقق من الرابط والاتصال."
        } finally {
            loading = false
        }
    }

    if (showAddSource) {
        var sourceName by remember { mutableStateOf("") }
        var sourceUrl by remember { mutableStateOf("") }
        var invalid by remember { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { showAddSource = false },
            title = { Text("إضافة قائمة بث") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = sourceName, onValueChange = { sourceName = it }, label = { Text("اسم المصدر") }, singleLine = true)
                    OutlinedTextField(value = sourceUrl, onValueChange = { sourceUrl = it.trim() }, label = { Text("رابط M3U / M3U8") }, singleLine = true)
                    if (invalid) Text("أدخل اسماً ورابط HTTP أو HTTPS صالحاً.", color = Danger)
                    Text("أضف فقط روابط اشتراك تملك حق استخدامها.", color = SoftText, style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (sourceName.isNotBlank() && (sourceUrl.startsWith("https://") || sourceUrl.startsWith("http://"))) {
                        val item = Source(sourceName.trim(), sourceUrl.trim())
                        sourceList = sourceList.filterNot { it.url == item.url } + item
                        context.getSharedPreferences("novastream", android.content.Context.MODE_PRIVATE).edit()
                            .putString("sources", sourceList.joinToString("\n") { it.name + "|" + it.url }).apply()
                        selectedSource = item
                        showAddSource = false
                    } else invalid = true
                }) { Text("حفظ") }
            },
            dismissButton = { TextButton(onClick = { showAddSource = false }) { Text("إلغاء") } }
        )
    }

    MaterialTheme(colorScheme = darkColorScheme(
        primary = Aqua, secondary = Aqua, background = Night, surface = SurfaceColor,
        onPrimary = Night, onBackground = Color.White, onSurface = Color.White
    )) {
        Scaffold(
            containerColor = Night,
            bottomBar = {
                NavigationBar(containerColor = SurfaceColor, contentColor = SoftText) {
                    NavigationBarItem(selected = tab == 0, onClick = { tab = 0 }, icon = { Icon(Icons.Filled.Home, null) }, label = { Text("الرئيسية") })
                    NavigationBarItem(selected = tab == 1, onClick = { tab = 1 }, icon = { Icon(Icons.Filled.Favorite, null) }, label = { Text("المفضلة") })
                    NavigationBarItem(selected = tab == 2, onClick = { tab = 2 }, icon = { Icon(Icons.Filled.Info, null) }, label = { Text("حول") })
                }
            }
        ) { padding ->
            when (tab) {
                2 -> AboutScreen(Modifier.padding(padding))
                else -> MainScreen(
                    modifier = Modifier.padding(padding),
                    tab = tab,
                    selectedSource = selectedSource,
                    sources = sourceList,
                    onSelectSource = { selectedSource = it; selectedGroup = "الكل"; tab = 0 },
                    onAddSource = { showAddSource = true },
                    onRemoveSource = { source ->
                        sourceList = sourceList.filterNot { it.url == source.url }
                        context.getSharedPreferences("novastream", android.content.Context.MODE_PRIVATE).edit()
                            .putString("sources", sourceList.joinToString("\n") { it.name + "|" + it.url }).apply()
                        if (selectedSource?.url == source.url) {
                            selectedSource = null
                            channels = emptyList()
                            currentChannel = null
                            player.stop()
                        }
                    },
                    channels = channels,
                    favorites = favorites,
                    onToggleFavorite = { url -> favorites = if (url in favorites) favorites - url else favorites + url },
                    currentChannel = currentChannel,
                    onPlay = { channel ->
                        currentChannel = channel
                        player.setMediaItem(MediaItem.fromUri(channel.url))
                        player.prepare()
                        player.play()
                    },
                    player = player,
                    query = query,
                    onQueryChange = { query = it },
                    selectedGroup = selectedGroup,
                    onGroupChange = { selectedGroup = it },
                    loading = loading,
                    error = error,
                    onRetry = { reloadKey++ }
                )
            }
        }
    }
}

@Composable
private fun MainScreen(
    modifier: Modifier,
    tab: Int,
    selectedSource: Source?,
    sources: List<Source>,
    onSelectSource: (Source) -> Unit,
    onAddSource: () -> Unit,
    onRemoveSource: (Source) -> Unit,
    channels: List<Channel>,
    favorites: Set<String>,
    onToggleFavorite: (String) -> Unit,
    currentChannel: Channel?,
    onPlay: (Channel) -> Unit,
    player: ExoPlayer,
    query: String,
    onQueryChange: (String) -> Unit,
    selectedGroup: String,
    onGroupChange: (String) -> Unit,
    loading: Boolean,
    error: String?,
    onRetry: () -> Unit
) {
    val baseList = if (tab == 1) channels.filter { it.url in favorites } else channels
    val groups = listOf("الكل") + baseList.map { it.group }.distinct().sorted()
    val visible = baseList.filter {
        it.name.contains(query, ignoreCase = true) && (selectedGroup == "الكل" || it.group == selectedGroup)
    }
    Column(modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        Spacer(Modifier.height(18.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("NOVASTREAM", color = Aqua, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                Text(if (tab == 1) "قنواتك المفضلة" else "اكتشف عالم المشاهدة", color = Color.White, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold)
            }
            Box(Modifier.size(46.dp).background(Aqua, RoundedCornerShape(15.dp)), contentAlignment = Alignment.Center) {
                Text("N", color = Night, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Black)
            }
        }
        Spacer(Modifier.height(16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            MetricCard("المصادر", sources.size.toString(), Modifier.weight(1f))
            MetricCard("القنوات", channels.size.toString(), Modifier.weight(1f))
            MetricCard("المفضلة", favorites.size.toString(), Modifier.weight(1f))
        }
        if (tab == 0) {
            Spacer(Modifier.height(18.dp))
            Text("مصادر البث", color = Color.White, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(9.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("مصادرك", color = SoftText, modifier = Modifier.weight(1f), style = MaterialTheme.typography.labelSmall)
                TextButton(onClick = onAddSource) { Icon(Icons.Filled.Add, null); Text("إضافة مصدر") }
            }
            if (sources.isEmpty()) {
                EmptyState("لم تضف قائمة بعد. أضف رابط M3U تملكه.")
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    sources.forEach { source ->
                        Row(
                            Modifier.fillMaxWidth().background(if (selectedSource == source) Surface2 else SurfaceColor, RoundedCornerShape(12.dp)).padding(start = 12.dp, end = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(source.name, color = Color.White, modifier = Modifier.weight(1f).clickable { onSelectSource(source) }.padding(vertical = 12.dp), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            TextButton(onClick = { onSelectSource(source) }) { Text("فتح") }
                            IconButton(onClick = { onRemoveSource(source) }) { Icon(Icons.Filled.Delete, null, tint = SoftText) }
                        }
                    }
                }
            }
        }
        if (channels.isNotEmpty()) {
            Spacer(Modifier.height(10.dp))
            androidx.compose.foundation.lazy.LazyRow(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                items(groups) { group ->
                    FilterChip(
                        selected = selectedGroup == group,
                        onClick = { onGroupChange(group) },
                        label = { Text(group, maxLines = 1) }
                    )
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        Row(
            Modifier.fillMaxWidth().background(SurfaceColor, RoundedCornerShape(14.dp)).padding(horizontal = 12.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Filled.Search, null, tint = SoftText)
            Spacer(Modifier.width(8.dp))
            BasicTextField(
                value = query, onValueChange = onQueryChange,
                modifier = Modifier.weight(1f), singleLine = true,
                textStyle = MaterialTheme.typography.bodyMedium.copy(color = Color.White),
                decorationBox = { inner -> if (query.isEmpty()) Text("ابحث عن قناة...", color = SoftText); inner() }
            )
            if (query.isNotEmpty()) Text("مسح", color = Aqua, modifier = Modifier.clickable { onQueryChange("") })
        }
        Spacer(Modifier.height(12.dp))
        if (currentChannel != null) {
            Column(Modifier.fillMaxWidth().background(SurfaceColor, RoundedCornerShape(16.dp)).padding(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.LiveTv, null, tint = Aqua)
                    Spacer(Modifier.width(8.dp))
                    Text("يُعرض الآن: ${currentChannel.name}", color = Color.White, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Spacer(Modifier.height(8.dp))
                AndroidView(factory = { PlayerView(it).apply { this.player = player; useController = true } }, modifier = Modifier.fillMaxWidth().height(190.dp))
            }
            Spacer(Modifier.height(12.dp))
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(if (tab == 1) "المفضلة" else "القنوات المباشرة", color = Color.White, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            Text("${visible.size} قناة", color = SoftText, style = MaterialTheme.typography.labelSmall)
        }
        if (loading) {
            Spacer(Modifier.height(8.dp)); LinearProgressIndicator(Modifier.fillMaxWidth(), color = Aqua)
        }
        if (error != null) {
            Column(Modifier.fillMaxWidth().padding(vertical = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(error, color = Danger)
                TextButton(onClick = onRetry) { Icon(Icons.Filled.Refresh, null); Text("إعادة المحاولة") }
            }
        }
        if (selectedSource == null && tab == 0 && !loading) {
            EmptyState("اختر أحد مصادر البث لعرض القنوات")
        } else if (!loading && error == null && visible.isEmpty()) {
            EmptyState(if (tab == 1) "لم تضف قنوات إلى المفضلة بعد" else "لا توجد نتائج مطابقة")
        }
        LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(top = 8.dp, bottom = 14.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            items(visible, key = { it.url }) { channel ->
                Row(
                    Modifier.fillMaxWidth().background(SurfaceColor, RoundedCornerShape(13.dp)).clickable { onPlay(channel) }.padding(horizontal = 10.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(Modifier.size(38.dp).background(Surface2, RoundedCornerShape(11.dp)), contentAlignment = Alignment.Center) {
                        Icon(Icons.Filled.PlayArrow, null, tint = Aqua)
                    }
                    Spacer(Modifier.width(10.dp))
                    Text(channel.name, color = Color.White, modifier = Modifier.weight(1f), maxLines = 2, overflow = TextOverflow.Ellipsis)
                    IconButton(onClick = { onToggleFavorite(channel.url) }) {
                        Icon(if (channel.url in favorites) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder, null, tint = if (channel.url in favorites) Color(0xFFFF6E91) else SoftText)
                    }
                }
            }
        }
    }
}

@Composable
private fun MetricCard(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier.background(SurfaceColor, RoundedCornerShape(14.dp)).padding(11.dp)) {
        Text(value, color = Aqua, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
        Text(label, color = SoftText, style = MaterialTheme.typography.labelSmall)
    }
}

@Composable
private fun EmptyState(message: String) {
    Box(Modifier.fillMaxWidth().padding(vertical = 18.dp), contentAlignment = Alignment.Center) {
        Text(message, color = SoftText, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun AboutScreen(modifier: Modifier = Modifier) {
    Column(modifier.fillMaxSize().padding(18.dp)) {
        Text("حول NovaStream", color = Color.White, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold)
        Spacer(Modifier.height(18.dp))
        Column(Modifier.fillMaxWidth().background(SurfaceColor, RoundedCornerShape(20.dp)).padding(18.dp)) {
            Box(Modifier.size(58.dp).background(Aqua, RoundedCornerShape(18.dp)), contentAlignment = Alignment.Center) {
                Text("N", color = Night, style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Black)
            }
            Spacer(Modifier.height(14.dp))
            Text("NovaStream", color = Color.White, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text("مشاهدة منظّمة بهوية مستقلة", color = SoftText)
            Spacer(Modifier.height(18.dp))
            HorizontalDivider(color = Surface2)
            Spacer(Modifier.height(14.dp))
            Text("معلومات المالك", color = Aqua, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            Text("الاسم: $OWNER_NAME", color = Color.White)
            Text("Telegram: $OWNER_TELEGRAM", color = Color.White)
            if (OWNER_EMAIL.isNotBlank()) Text("Email: $OWNER_EMAIL", color = Color.White)
        }
        Spacer(Modifier.height(14.dp))
        Text("تعمل القنوات حسب صلاحية روابط البث التي تضيفها وتوافقها مع المشغّل. لا يتضمن التطبيق خدمة بث أو اشتراكات خاصة به.", color = SoftText, style = MaterialTheme.typography.bodySmall)
    }
}

private fun loadM3u(url: String): List<Channel> {
    val connection = (URL(url).openConnection() as HttpURLConnection).apply {
        connectTimeout = 15000
        readTimeout = 25000
        requestMethod = "GET"
        setRequestProperty("User-Agent", "NovaStream/0.6")
    }
    try {
        val status = connection.responseCode
        if (status !in 200..299) throw IllegalStateException("تعذّر جلب القائمة (HTTP $status)")
        val body = connection.inputStream.bufferedReader().use { it.readText() }
        val result = mutableListOf<Channel>()
        var name = "Channel"
        var group = "عام"
        body.lineSequence().forEach { raw ->
            val line = raw.trim()
            if (line.startsWith("#EXTINF", true)) {
                name = line.substringAfter(',', "Channel").trim().ifBlank { "Channel" }
                group = Regex("group-title=\"([^\"]*)\"", RegexOption.IGNORE_CASE)
                    .find(line)?.groupValues?.getOrNull(1)?.ifBlank { "عام" } ?: "عام"
            } else if (line.isNotEmpty() && !line.startsWith('#') &&
                (line.startsWith("http://", true) || line.startsWith("https://", true))) {
                result += Channel(name, line, group)
                name = "Channel"
                group = "عام"
            }
        }
        return result
    } finally {
        connection.disconnect()
    }
}
