package com.example.tubedownloader

import android.app.DownloadManager
import android.content.Context
import android.net.Uri
import android.os.Bundle
import android.os.Environment
import android.content.Intent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

private val Bg = Color(0xFF0B0F14)
private val SurfaceDark = Color(0xFF171E28)
private val Accent = Color(0xFFFF4545)
private val Muted = Color(0xFF9AA7B7)

data class VideoItem(val id: String, val title: String, val channel: String, val description: String)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { TubeDownloaderApp() }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TubeDownloaderApp() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var query by remember { mutableStateOf("") }
    var directUrl by remember { mutableStateOf("") }
    var results by remember { mutableStateOf<List<VideoItem>>(emptyList()) }
    var selectedQuality by remember { mutableStateOf("Source quality") }
    var loading by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("Search YouTube or paste an authorized direct media URL.") }
    var tab by remember { mutableIntStateOf(0) }
    val qualities = listOf("Source quality", "144p", "360p", "480p", "720p", "1080p", "2160p (4K)")

    MaterialTheme(
        colorScheme = darkColorScheme(
            background = Bg, surface = SurfaceDark, primary = Accent,
            onBackground = Color.White, onSurface = Color.White
        )
    ) {
        Scaffold(
            containerColor = Bg,
            topBar = {
                TopAppBar(
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.PlayCircle, null, tint = Accent, modifier = Modifier.size(30.dp))
                            Spacer(Modifier.width(10.dp))
                            Text("Tube Downloader", fontWeight = FontWeight.Bold)
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = Bg)
                )
            },
            bottomBar = {
                NavigationBar(containerColor = SurfaceDark) {
                    NavigationBarItem(selected = tab == 0, onClick = { tab = 0 }, icon = { Icon(Icons.Default.Search, null) }, label = { Text("Search") })
                    NavigationBarItem(selected = tab == 1, onClick = { tab = 1 }, icon = { Icon(Icons.Default.Download, null) }, label = { Text("Downloads") })
                }
            }
        ) { padding ->
            if (tab == 0) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(padding),
                    contentPadding = PaddingValues(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    item {
                        Text("Find your next video", fontSize = 23.sp, fontWeight = FontWeight.Bold)
                        Text("Search YouTube by title or paste a link.", color = Muted, fontSize = 14.sp)
                    }
                    item {
                        OutlinedTextField(
                            value = query, onValueChange = { query = it },
                            modifier = Modifier.fillMaxWidth(),
                            placeholder = { Text("Search YouTube videos") },
                            leadingIcon = { Icon(Icons.Default.Search, null) },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp)
                        )
                        Button(
                            onClick = {
                                if (query.isBlank()) { message = "Enter a search phrase first." }
                                else {
                                    loading = true
                                    scope.launch {
                                        val outcome = searchYouTube(query)
                                        results = outcome.first
                                        message = outcome.second
                                        loading = false
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            if (loading) CircularProgressIndicator(Modifier.size(18.dp), color = Color.White, strokeWidth = 2.dp)
                            else Icon(Icons.Default.Search, null)
                            Spacer(Modifier.width(8.dp))
                            Text("Search YouTube")
                        }
                    }
                    item {
                        HorizontalDivider(color = SurfaceDark)
                        Text("Authorized direct download", fontWeight = FontWeight.SemiBold, fontSize = 18.sp)
                        Text("Paste a direct media-file URL that you own or are allowed to download.", color = Muted, fontSize = 13.sp)
                        OutlinedTextField(
                            value = directUrl, onValueChange = { directUrl = it },
                            modifier = Modifier.fillMaxWidth(),
                            placeholder = { Text("https://example.com/video.mp4") },
                            leadingIcon = { Icon(Icons.Default.Link, null) },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp)
                        )
                        var expanded by remember { mutableStateOf(false) }
                        ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = !expanded }) {
                            OutlinedTextField(
                                value = selectedQuality, onValueChange = {}, readOnly = true,
                                modifier = Modifier.menuAnchor().fillMaxWidth(),
                                label = { Text("Quality label") },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) }
                            )
                            ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                                qualities.forEach { quality ->
                                    DropdownMenuItem(text = { Text(quality) }, onClick = {
                                        selectedQuality = quality
                                        expanded = false
                                    })
                                }
                            }
                        }
                        Text("Choose a URL that already corresponds to the quality selected. This selector does not convert or extract YouTube streams.", color = Muted, fontSize = 12.sp)
                        Button(
                            onClick = {
                                val uri = Uri.parse(directUrl.trim())
                                if ((uri.scheme == "https" || uri.scheme == "http") && uri.host != null) {
                                    startAuthorizedDownload(context, directUrl.trim(), selectedQuality)
                                    message = "Download added to Android Downloads."
                                    tab = 1
                                } else message = "Enter a valid http or https direct media URL."
                            },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.Download, null)
                            Spacer(Modifier.width(8.dp))
                            Text("Download file")
                        }
                    }
                    item {
                        Text(message, color = Muted, fontSize = 13.sp)
                    }
                    if (results.isNotEmpty()) {
                        item { Text("YouTube results", fontSize = 19.sp, fontWeight = FontWeight.Bold) }
                        items(results) { video ->
                            VideoCard(video = video, onOpen = {
                                val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.youtube.com/watch?v=${video.id}"))
                                context.startActivity(intent)
                            })
                        }
                    }
                }
            } else {
                Column(
                    Modifier.fillMaxSize().padding(padding).padding(22.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("Your downloads", fontSize = 24.sp, fontWeight = FontWeight.Bold)
                    Text("Files are managed by Android Download Manager and saved in your Downloads folder.", color = Muted)
                    Card(colors = CardDefaults.cardColors(containerColor = SurfaceDark)) {
                        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Folder, null, tint = Accent, modifier = Modifier.size(30.dp))
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text("Downloads folder", fontWeight = FontWeight.SemiBold)
                                Text("Check system notifications for progress.", color = Muted, fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VideoCard(video: VideoItem, onOpen: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable { onOpen() },
        colors = CardDefaults.cardColors(containerColor = SurfaceDark),
        shape = RoundedCornerShape(14.dp)
    ) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.PlayCircle, null, tint = Accent, modifier = Modifier.size(42.dp))
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(video.title, fontWeight = FontWeight.SemiBold, maxLines = 2)
                Text(video.channel, color = Muted, fontSize = 12.sp)
                Text("Open on YouTube", color = Accent, fontSize = 12.sp)
            }
            Icon(Icons.Default.OpenInNew, null, tint = Muted)
        }
    }
}

private suspend fun searchYouTube(query: String): Pair<List<VideoItem>, String> = withContext(Dispatchers.IO) {
    val key = BuildConfig.YOUTUBE_API_KEY
    if (key.isBlank()) return@withContext Pair(emptyList(), "Add a YouTube Data API key as the YOUTUBE_API_KEY GitHub secret to enable search.")
    try {
        val encoded = java.net.URLEncoder.encode(query, "UTF-8")
        val endpoint = URL("https://www.googleapis.com/youtube/v3/search?part=snippet&type=video&maxResults=15&q=$encoded&key=$key")
        val connection = endpoint.openConnection() as HttpURLConnection
        connection.connectTimeout = 12000
        connection.readTimeout = 12000
        val body = connection.inputStream.bufferedReader().use { it.readText() }
        connection.disconnect()
        val json = JSONObject(body)
        val items = json.optJSONArray("items")
        val videos = mutableListOf<VideoItem>()
        if (items != null) {
            for (i in 0 until items.length()) {
                val item = items.getJSONObject(i)
                val id = item.getJSONObject("id").optString("videoId")
                val snippet = item.getJSONObject("snippet")
                if (id.isNotBlank()) videos.add(VideoItem(id, snippet.optString("title"), snippet.optString("channelTitle"), snippet.optString("description")))
            }
        }
        Pair(videos, if (videos.isEmpty()) "No results found." else "Found ${videos.size} videos. Tap a result to watch on YouTube.")
    } catch (e: Exception) {
        Pair(emptyList(), "Search failed. Check your API key and internet connection.")
    }
}

private fun startAuthorizedDownload(context: Context, url: String, quality: String) {
    val request = DownloadManager.Request(Uri.parse(url))
        .setTitle("Tube Downloader • $quality")
        .setDescription("Downloading authorized media")
        .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
        .setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, "TubeDownloader_${System.currentTimeMillis()}.media")
        .setAllowedOverMetered(true)
        .setAllowedOverRoaming(false)
    val manager = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
    manager.enqueue(request)
}
