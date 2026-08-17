package social.frontpage.app

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(nav: NavHostController) {
    var replies by remember { mutableStateOf(false) }
    var rows by remember { mutableStateOf<List<RecentPost>?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var reload by remember { mutableIntStateOf(0) }
    val haptics = rememberHaptics()
    val site = SiteStore.current

    LaunchedEffect(SiteStore.currentId, replies, reload) {
        if (!site.hasHomeFeed) return@LaunchedEffect
        rows = null
        try {
            rows = ChanApi.recent(site, replies)
            error = null
        } catch (e: Exception) {
            error = e.message
        }
    }

    Scaffold(
        containerColor = FP.Bg,
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                        SiteLogo(site, 22.dp)
                        Text(site.name, color = FP.Text)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = FP.Bg),
            )
        },
    ) { padding ->
        if (!site.hasHomeFeed) {
            Centered {
                Text(
                    "${site.name} has no recent feed.\nBrowse it from the Boards tab.",
                    color = FP.Meta, fontSize = 14.sp,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                )
            }
            return@Scaffold
        }
        Column(Modifier.fillMaxSize().background(FP.Bg).padding(padding)) {
            TabRow(
                selectedTabIndex = if (replies) 1 else 0,
                containerColor = FP.Bg,
                contentColor = FP.Text,
            ) {
                Tab(selected = !replies, onClick = { haptics.tap(); rows = null; replies = false }, text = { Text("Recent Posts") })
                Tab(selected = replies, onClick = { haptics.tap(); rows = null; replies = true }, text = { Text("Replies") })
            }
            val current = rows
            if (current == null) {
                Box(Modifier.fillMaxSize()) {
                    val message = error
                    if (message != null) ErrorBox(message) { reload++ } else LoadingBox()
                }
                return@Column
            }
            LazyColumn(Modifier.fillMaxSize()) {
                items(current, key = { "${it.board}-${it.no}" }) { row ->
                    RecentRow(row, site) {
                        haptics.tap()
                        nav.navigate("thread/${site.id}/${row.board}/${row.thread}")
                    }
                    HorizontalDivider(color = FP.Border, thickness = 0.5.dp)
                }
            }
        }
    }
}

@Composable
private fun RecentRow(row: RecentPost, site: Site, onOpen: () -> Unit) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpen)
            .padding(horizontal = 14.dp, vertical = 8.dp),
    ) {
        if (row.tim != null) {
            RemoteImage(
                url = site.thumbUrl(row.board, row.tim),
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(52.dp).clip(RoundedCornerShape(8.dp)),
            )
        } else {
            Box(
                Modifier.size(52.dp).clip(RoundedCornerShape(8.dp)).background(FP.Panel2),
                contentAlignment = Alignment.Center,
            ) { Text("Aa", color = FP.Meta, fontWeight = FontWeight.Bold) }
        }
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("/${row.board}/", color = FP.Blue, fontSize = 12.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                if (row.resto == 0L) {
                    Text("thread", color = FP.Greentext, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.width(4.dp))
                Text(row.timeAgo, color = FP.Meta, fontSize = 11.sp)
            }
            if (row.subject.isNotEmpty()) {
                Text(row.subject, color = FP.Text, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Text(
                ChanHtml.plain(row.com ?: ""),
                color = FP.Muted, fontSize = 13.sp, maxLines = 2, overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
