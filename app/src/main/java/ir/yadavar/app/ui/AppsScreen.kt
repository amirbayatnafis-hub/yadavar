package ir.yadavar.app.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.URL

/** یک اپ از فید سایت */
data class FeedApp(
    val title: String,
    val tagline: String,
    val desc: String,
    val url: String,
    val badge: String
)

object AppsFeed {
    const val FEED_URL = "https://stepyar.com/apps-feed.txt"

    /** پارس فرمت فید: بلوک‌های جدا شده با --- و خطوط کلید: مقدار */
    fun parse(text: String): List<FeedApp> {
        val apps = mutableListOf<FeedApp>()
        val blocks = text.split(Regex("(?m)^---\\s*$"))
        for (b in blocks) {
            if (b.isBlank()) continue
            val map = mutableMapOf<String, String>()
            b.lines().forEach { line ->
                val idx = line.indexOf(':')
                if (idx > 0) {
                    map[line.substring(0, idx).trim()] = line.substring(idx + 1).trim()
                }
            }
            val title = map["title"] ?: continue
            if (title.isBlank()) continue
            apps.add(
                FeedApp(
                    title = title,
                    tagline = map["tagline"] ?: "",
                    desc = map["desc"] ?: "",
                    url = map["url"] ?: "",
                    badge = map["badge"] ?: ""
                )
            )
        }
        return apps
    }
}

@Composable
fun AppsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var apps by remember { mutableStateOf<List<FeedApp>?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var reloadKey by remember { mutableIntStateOf(0) }

    LaunchedEffect(reloadKey) {
        error = null
        try {
            val parsed = withContext(Dispatchers.IO) {
                AppsFeed.parse(URL(AppsFeed.FEED_URL).readText(Charsets.UTF_8))
            }
            apps = parsed
            if (parsed.isEmpty()) error = "فعلاً اپی در لیست نیست."
        } catch (e: Exception) {
            error = "اتصال به اینترنت برقرار نشد. دوباره تلاش کن."
            apps = emptyList()
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, "بازگشت") }
                Text(
                    "اپ‌های استپ‌یار",
                    fontFamily = Vazirmatn, fontWeight = FontWeight.Bold, fontSize = 19.sp,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = { reloadKey++ }) {
                    Icon(Icons.Default.Refresh, "بروزرسانی")
                }
            }
        }
    ) { padding ->
        when {
            apps == null -> {
                Box(
                    Modifier.fillMaxSize().padding(padding),
                    contentAlignment = Alignment.Center
                ) { CircularProgressIndicator() }
            }
            !apps.isNullOrEmpty() -> {
                LazyColumn(
                    Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Box(
                            Modifier.fillMaxWidth()
                                .clip(RoundedCornerShape(20.dp))
                                .background(Brush.linearGradient(listOf(GradStart, GradEnd)))
                                .padding(16.dp)
                        ) {
                            Column {
                                Text(
                                    "خانواده‌ی اپ‌های ما 👋",
                                    fontFamily = Vazirmatn, fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp, color = androidx.compose.ui.graphics.Color.White
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    "ابزارهایی که ساختیم تا روزهایت راحت‌تر بگذرد",
                                    fontFamily = Vazirmatn, fontSize = 12.sp,
                                    color = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.85f)
                                )
                            }
                        }
                    }
                    item { Spacer(Modifier.height(2.dp)) }
                    items(apps!!, key = { it.title }) { app ->
                        FeedAppCard(app) {
                            if (app.url.isNotBlank()) {
                                context.startActivity(
                                    Intent(Intent.ACTION_VIEW, Uri.parse(app.url))
                                )
                            }
                        }
                    }
                    item {
                        Text(
                            "made with 💜 by stepyar.com",
                            fontFamily = Vazirmatn, fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp)
                        )
                    }
                }
            }
            else -> {
                Column(
                    Modifier.fillMaxSize().padding(padding).padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text("😕", fontSize = 44.sp)
                    Spacer(Modifier.height(12.dp))
                    Text(
                        error ?: "",
                        fontFamily = Vazirmatn, fontSize = 14.sp,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(16.dp))
                    Button(onClick = { reloadKey++ }) {
                        Text("تلاش دوباره", fontFamily = Vazirmatn)
                    }
                }
            }
        }
    }
}

@Composable
fun FeedAppCard(app: FeedApp, onOpen: () -> Unit) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                // آواتار گرادیانی با حرف اول اسم اپ
                Box(
                    Modifier.size(46.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Brush.linearGradient(listOf(GradStart, GradEnd))),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        app.title.trim().take(1),
                        fontFamily = Vazirmatn, fontWeight = FontWeight.Bold,
                        fontSize = 20.sp, color = androidx.compose.ui.graphics.Color.White
                    )
                }
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        app.title.trim(),
                        fontFamily = Vazirmatn, fontWeight = FontWeight.Bold, fontSize = 15.sp
                    )
                    if (app.tagline.isNotBlank()) {
                        Text(
                            app.tagline.trim(),
                            fontFamily = Vazirmatn, fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (app.badge.isNotBlank()) {
                    Box(
                        Modifier.clip(RoundedCornerShape(50))
                            .background(MaterialTheme.colorScheme.tertiary)
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            app.badge.trim(),
                            fontFamily = Vazirmatn, fontWeight = FontWeight.Bold,
                            fontSize = 10.sp, color = androidx.compose.ui.graphics.Color.White
                        )
                    }
                }
            }
            if (app.desc.isNotBlank()) {
                Spacer(Modifier.height(10.dp))
                Text(
                    app.desc.trim(),
                    fontFamily = Vazirmatn, fontSize = 13.sp, lineHeight = 21.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Spacer(Modifier.height(10.dp))
            Button(
                onClick = onOpen,
                modifier = Modifier.height(38.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp)
            ) {
                Icon(Icons.Default.OpenInNew, null, Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("مشاهده اپ", fontFamily = Vazirmatn, fontSize = 13.sp)
            }
        }
    }
}
