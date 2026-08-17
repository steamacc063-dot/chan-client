package social.frontpage.app

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CatalogScreen(nav: NavHostController, board: String) {
    var threads by remember { mutableStateOf<List<ChanPost>?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var filter by remember { mutableStateOf("") }
    var reload by remember { mutableIntStateOf(0) }
    val haptics = rememberHaptics()
    val site = SiteStore.current

    LaunchedEffect(board, reload) {
        try {
            threads = ChanApi.catalog(site, board)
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
                    Text("/$board/", color = FP.Text, fontFamily = FontFamily.Monospace, fontSize = 16.sp)
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = FP.Bg),
                navigationIcon = {
                    IconButton(onClick = { nav.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = FP.Text)
                    }
                },
                actions = {
                    IconButton(onClick = { threads = null; reload++ }) {
                        Icon(Icons.Filled.Refresh, contentDescription = "Refresh", tint = FP.Muted)
                    }
                    if (site.canPost) {
                        IconButton(onClick = {
                            haptics.tap()
                            nav.navigate("compose/$board/0")
                        }) {
                            Icon(Icons.Filled.Edit, contentDescription = "New thread", tint = FP.Text)
                        }
                    }
                },
            )
        },
    ) { padding ->
        Column(Modifier.fillMaxSize().background(FP.Bg).padding(padding)) {
            OutlinedTextField(
                value = filter,
                onValueChange = { filter = it },
                placeholder = { Text("Filter threads", color = FP.Meta) },
                singleLine = true,
                colors = fpFieldColors(),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 6.dp),
            )
            val current = threads
            if (current == null) {
                Box(Modifier.fillMaxSize()) {
                    val message = error
                    if (message != null) ErrorBox(message) { reload++ } else LoadingBox()
                }
                return@Column
            }
            val needle = filter.trim().lowercase()
            val visible = if (needle.isEmpty()) current else current.filter {
                (it.sub ?: "").lowercase().contains(needle) || (it.com ?: "").lowercase().contains(needle)
            }
            LazyVerticalGrid(
                columns = GridCells.Adaptive(110.dp),
                verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(10.dp),
                horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(10.dp),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(10.dp),
                modifier = Modifier.fillMaxSize(),
            ) {
                items(visible, key = { it.no }) { op ->
                    CatalogCell(op, site, board) {
                        haptics.tap()
                        nav.navigate("thread/${site.id}/$board/${op.no}")
                    }
                }
            }
        }
    }
}

@Composable
private fun CatalogCell(op: ChanPost, site: Site, board: String, onOpen: () -> Unit) {
    Column(
        horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally,
        verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(6.dp),
        modifier = Modifier
            .clip(RoundedCornerShape(FP.RadiusThumb))
            .background(FP.Panel)
            .border(0.5.dp, FP.Border.copy(alpha = 0.6f), RoundedCornerShape(FP.RadiusThumb))
            .clickable(onClick = onOpen)
            .padding(6.dp),
    ) {
        if (op.tim != null) {
            RemoteImage(
                url = site.thumbUrl(board, op.tim),
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxWidth().height(110.dp).clip(RoundedCornerShape(10.dp)),
            )
        } else {
            Box(
                Modifier.fillMaxWidth().height(110.dp).clip(RoundedCornerShape(10.dp)).background(FP.Panel2),
                contentAlignment = androidx.compose.ui.Alignment.Center,
            ) {
                Text("Aa", color = FP.Meta, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            }
        }
        if (op.subject.isNotEmpty()) {
            Text(
                op.subject,
                color = FP.Text,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Text(
            ChanHtml.plain(op.com ?: ""),
            color = FP.Muted,
            fontSize = 11.sp,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
        Text(
            "R: ${op.replies}  I: ${op.images}",
            color = FP.Meta,
            fontSize = 10.sp,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.SemiBold,
        )
    }
}
