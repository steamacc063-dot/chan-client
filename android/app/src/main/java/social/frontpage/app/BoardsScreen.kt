package social.frontpage.app

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Public
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BoardsScreen(nav: NavHostController) {
    var boards by remember { mutableStateOf<List<ChanBoard>?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var filter by remember { mutableStateOf("") }
    var reload by remember { mutableIntStateOf(0) }
    var siteMenu by remember { mutableStateOf(false) }
    val haptics = rememberHaptics()
    val site = SiteStore.current

    LaunchedEffect(SiteStore.currentId, reload) {
        boards = null
        try {
            boards = ChanApi.boards(SiteStore.current)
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
                actions = {
                    IconButton(onClick = { siteMenu = true }) {
                        Icon(Icons.Filled.Public, contentDescription = "Site", tint = FP.Text)
                    }
                    DropdownMenu(expanded = siteMenu, onDismissRequest = { siteMenu = false }) {
                        SiteStore.sites.forEach { candidate ->
                            DropdownMenuItem(
                                text = { Text(candidate.name) },
                                leadingIcon = { SiteLogo(candidate, 22.dp) },
                                trailingIcon = {
                                    if (candidate.id == SiteStore.currentId) {
                                        Icon(Icons.Filled.Check, contentDescription = null)
                                    }
                                },
                                onClick = {
                                    haptics.tap()
                                    SiteStore.select(candidate.id)
                                    siteMenu = false
                                },
                            )
                        }
                    }
                },
            )
        },
    ) { padding ->
        androidx.compose.foundation.layout.Column(
            Modifier.fillMaxSize().background(FP.Bg).padding(padding),
        ) {
            OutlinedTextField(
                value = filter,
                onValueChange = { filter = it },
                placeholder = { Text("Filter boards", color = FP.Meta) },
                singleLine = true,
                colors = fpFieldColors(),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 6.dp),
            )
            val current = boards
            if (current == null) {
                Box(Modifier.fillMaxSize()) {
                    val message = error
                    if (message != null) ErrorBox(message) { reload++ } else LoadingBox()
                }
                return@Column
            }
            val needle = filter.trim().lowercase()
            val visible = if (needle.isEmpty()) current else current.filter {
                it.board.lowercase().contains(needle) || it.title.lowercase().contains(needle)
            }
            LazyColumn(Modifier.fillMaxSize()) {
                items(visible, key = { it.board }) { board ->
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                haptics.tap()
                                nav.navigate("catalog/${board.board}")
                            }
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                    ) {
                        Text(
                            "/${board.board}/",
                            color = FP.Blue,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                            modifier = Modifier.width(72.dp),
                        )
                        Text(
                            board.title,
                            color = FP.Text,
                            fontSize = 15.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    HorizontalDivider(color = FP.Border, thickness = 0.5.dp)
                }
            }
        }
    }
}
