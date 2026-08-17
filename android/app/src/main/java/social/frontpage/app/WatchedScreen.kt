package social.frontpage.app

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WatchedScreen(nav: NavHostController) {
    val scope = rememberCoroutineScope()
    val haptics = rememberHaptics()

    LaunchedEffect(Unit) { WatchedStore.refreshCounts() }

    Scaffold(
        containerColor = FP.Bg,
        topBar = {
            TopAppBar(
                title = { Text("Watched", color = FP.Text) },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = FP.Bg),
                actions = {
                    IconButton(onClick = { scope.launch { WatchedStore.refreshCounts() } }) {
                        Icon(Icons.Filled.Refresh, contentDescription = "Refresh", tint = FP.Muted)
                    }
                },
            )
        },
    ) { padding ->
        val items = WatchedStore.items
        if (items.isEmpty()) {
            Centered { Text("Tap the eye in a thread to watch it.", color = FP.Meta, fontSize = 14.sp) }
            return@Scaffold
        }
        LazyColumn(Modifier.fillMaxSize().background(FP.Bg), contentPadding = padding) {
            items(items, key = { it.key }) { item ->
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            haptics.tap()
                            nav.navigate("thread/${item.siteId}/${item.board}/${item.no}")
                        }
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                ) {
                    if (item.thumb.isEmpty()) {
                        Box(
                            Modifier.size(44.dp).clip(RoundedCornerShape(8.dp)).background(FP.Panel2),
                            contentAlignment = Alignment.Center,
                        ) { Text("Aa", color = FP.Meta, fontWeight = FontWeight.Bold) }
                    } else {
                        RemoteImage(
                            url = item.thumb,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.size(44.dp).clip(RoundedCornerShape(8.dp)),
                        )
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            item.title, color = FP.Text, fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            "${SiteStore.site(item.siteId)?.name ?: item.siteId} · /${item.board}/${item.no}",
                            color = FP.Meta, fontSize = 11.sp, fontFamily = FontFamily.Monospace,
                        )
                    }
                    if (item.newReplies > 0) {
                        Text(
                            "+${item.newReplies}",
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.clip(CircleShape).background(FP.Blue).padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    } else if (item.newReplies == -1) {
                        Text("gone", color = FP.Upvote, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    }
                    IconButton(onClick = {
                        haptics.tap()
                        WatchedStore.toggle(item.siteId, item.board, item.no, item.title, item.thumb, item.knownReplies)
                    }) {
                        Icon(Icons.Filled.Delete, contentDescription = "Remove", tint = FP.Meta)
                    }
                }
                HorizontalDivider(color = FP.Border, thickness = 0.5.dp)
            }
        }
    }
}
