package social.frontpage.app

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.ClickableText
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Reply
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChanThreadScreen(nav: NavHostController, siteId: String, board: String, no: Long) {
    var posts by remember { mutableStateOf<List<ChanPost>?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var reload by remember { mutableIntStateOf(0) }
    var viewerUrl by remember { mutableStateOf<String?>(null) }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val haptics = rememberHaptics()
    val site = SiteStore.site(siteId) ?: SiteStore.current
    val watching = WatchedStore.isWatching(siteId, board, no)

    LaunchedEffect(siteId, board, no, reload) {
        try {
            val loaded = ChanApi.thread(site, board, no)
            posts = loaded
            error = null
            WatchedStore.markRead(siteId, board, no, (loaded.size - 1).coerceAtLeast(0))
        } catch (e: Exception) {
            error = e.message
        }
    }

    fun jumpTo(target: Long) {
        val index = posts?.indexOfFirst { it.no == target } ?: -1
        if (index >= 0) {
            haptics.tap()
            scope.launch { listState.animateScrollToItem(index) }
        }
    }

    Scaffold(
        containerColor = FP.Bg,
        topBar = {
            TopAppBar(
                title = {
                    Text("/$board/$no", color = FP.Text, fontFamily = FontFamily.Monospace, fontSize = 15.sp)
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = FP.Bg),
                navigationIcon = {
                    IconButton(onClick = { nav.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = FP.Text)
                    }
                },
                actions = {
                    IconButton(onClick = { threadsWatchToggle(siteId, board, no, posts, site, haptics) }) {
                        Icon(
                            if (watching) Icons.Filled.Visibility else Icons.Filled.VisibilityOff,
                            contentDescription = "Watch",
                            tint = if (watching) FP.Blue else FP.Muted,
                        )
                    }
                    IconButton(onClick = { reload++ }) {
                        Icon(Icons.Filled.Refresh, contentDescription = "Refresh", tint = FP.Muted)
                    }
                    if (site.canPost) {
                        IconButton(onClick = {
                            haptics.tap()
                            nav.navigate("compose/$board/$no")
                        }) {
                            Icon(Icons.AutoMirrored.Filled.Reply, contentDescription = "Reply", tint = FP.Text)
                        }
                    }
                },
            )
        },
    ) { padding ->
        val current = posts
        if (current == null) {
            Box(Modifier.fillMaxSize().padding(padding)) {
                val message = error
                if (message != null) ErrorBox(message) { reload++ } else LoadingBox()
            }
            return@Scaffold
        }
        LazyColumn(
            state = listState,
            contentPadding = androidx.compose.foundation.layout.PaddingValues(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxSize().background(FP.Bg).padding(padding),
        ) {
            itemsIndexed(current, key = { _, p -> p.no }) { _, post ->
                PostCell(
                    post = post,
                    site = site,
                    board = board,
                    onImageTap = { url -> haptics.tap(); viewerUrl = url },
                    onQuoteTap = { target -> jumpTo(target) },
                )
            }
        }
    }

    val shownUrl = viewerUrl
    if (shownUrl != null) {
        FullscreenImage(url = shownUrl) { viewerUrl = null }
    }
}

private fun threadsWatchToggle(
    siteId: String, board: String, no: Long,
    posts: List<ChanPost>?, site: Site, haptics: Haptics,
) {
    haptics.tap()
    val op = posts?.firstOrNull()
    val title = op?.let { it.subject.ifEmpty { ChanHtml.plain(it.com ?: "Thread $no") } } ?: "Thread $no"
    val thumb = op?.tim?.let { site.thumbUrl(board, it) } ?: ""
    WatchedStore.toggle(siteId, board, no, title.take(80), thumb, ((posts?.size ?: 1) - 1).coerceAtLeast(0))
}

@Composable
private fun PostCell(
    post: ChanPost,
    site: Site,
    board: String,
    onImageTap: (String) -> Unit,
    onQuoteTap: (Long) -> Unit,
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(FP.RadiusThumb))
            .background(FP.Panel)
            .border(0.5.dp, FP.Border.copy(alpha = 0.6f), RoundedCornerShape(FP.RadiusThumb))
            .padding(10.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            if (post.subject.isNotEmpty()) {
                Text(post.subject, color = FP.Blue, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1)
            }
            Text(ChanHtml.plain(post.name), color = FP.Greentext, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            post.trip?.let {
                Text(it, color = FP.Meta, fontSize = 12.sp, fontFamily = FontFamily.Monospace)
            }
            Spacer(Modifier.weight(1f))
            Text(post.timeAgo, color = FP.Meta, fontSize = 12.sp)
            Text("No.${post.no}", color = FP.Meta, fontSize = 12.sp, fontFamily = FontFamily.Monospace)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (post.tim != null && post.ext != null) {
                RemoteImage(
                    url = site.thumbUrl(board, post.tim),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(90.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onImageTap(site.imageUrl(board, post.tim, post.ext)) },
                )
            }
            val com = post.com
            if (!com.isNullOrEmpty()) {
                val rendered = ChanHtml.attributed(com)
                ClickableText(
                    text = rendered,
                    style = TextStyle(fontSize = 15.sp, lineHeight = 20.sp, color = FP.Text),
                    modifier = Modifier.weight(1f),
                ) { offset ->
                    rendered.getStringAnnotations("quote", offset, offset).firstOrNull()?.let { annotation ->
                        annotation.item.toLongOrNull()?.let(onQuoteTap)
                    }
                }
            }
        }
    }
}

/** Simple fullscreen image overlay: tap anywhere to dismiss. */
@Composable
private fun FullscreenImage(url: String, onDismiss: () -> Unit) {
    androidx.compose.ui.window.Dialog(onDismissRequest = onDismiss) {
        Box(
            Modifier
                .fillMaxSize()
                .background(androidx.compose.ui.graphics.Color.Black)
                .clickable(onClick = onDismiss),
            contentAlignment = Alignment.Center,
        ) {
            RemoteImage(
                url = url,
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}
