package social.frontpage.app

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(nav: NavHostController) {
    val haptics = rememberHaptics()
    var newName by remember { mutableStateOf("") }
    var newBase by remember { mutableStateOf("") }
    var newStyle by remember { mutableStateOf(MediaStyle.subdir) }
    var newCanPost by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = FP.Bg,
        topBar = {
            TopAppBar(
                title = { Text("Settings", color = FP.Text) },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = FP.Bg),
            )
        },
    ) { padding ->
        Column(
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier
                .fillMaxSize()
                .background(FP.Bg)
                .padding(padding)
                .padding(14.dp)
                .verticalScroll(rememberScrollState()),
        ) {
            Text("SITES", color = FP.Meta, fontSize = 12.sp, fontWeight = FontWeight.Black)
            SiteStore.sites.forEach { site ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            haptics.tap()
                            SiteStore.select(site.id)
                        },
                ) {
                    SiteLogo(site, 30.dp)
                    Spacer(Modifier.size(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(site.name, color = FP.Text, fontSize = 15.sp)
                        Text(site.apiBase, color = FP.Meta, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                    }
                    if (site.canPost) {
                        Text("posting", color = FP.Greentext, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                    if (site.id == SiteStore.currentId) {
                        Icon(Icons.Filled.Check, contentDescription = null, tint = FP.Blue, modifier = Modifier.padding(start = 6.dp).size(18.dp))
                    }
                    if (site.id.startsWith("custom-")) {
                        IconButton(onClick = { SiteStore.removeCustom(site) }) {
                            Icon(Icons.Filled.Delete, contentDescription = "Delete", tint = FP.Upvote)
                        }
                    }
                }
            }

            Text("ADD SITE", color = FP.Meta, fontSize = 12.sp, fontWeight = FontWeight.Black)
            OutlinedTextField(
                value = newName, onValueChange = { newName = it },
                label = { Text("Name", color = FP.Meta) },
                singleLine = true, colors = fpFieldColors(), modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = newBase, onValueChange = { newBase = it },
                label = { Text("Base URL (where boards.json lives)", color = FP.Meta) },
                singleLine = true, colors = fpFieldColors(), modifier = Modifier.fillMaxWidth(),
            )
            TabRow(
                selectedTabIndex = if (newStyle == MediaStyle.subdir) 0 else 1,
                containerColor = FP.Bg, contentColor = FP.Text,
            ) {
                Tab(selected = newStyle == MediaStyle.subdir, onClick = { newStyle = MediaStyle.subdir }, text = { Text("subdir media") })
                Tab(selected = newStyle == MediaStyle.cdn, onClick = { newStyle = MediaStyle.cdn }, text = { Text("cdn media") })
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Allows posting (yotsuba form)", color = FP.Text, modifier = Modifier.weight(1f))
                Switch(checked = newCanPost, onCheckedChange = { newCanPost = it })
            }
            Button(
                onClick = {
                    haptics.success()
                    SiteStore.addCustom(newName.trim(), newBase.trim(), newStyle, newCanPost)
                    newName = ""; newBase = ""; newCanPost = false
                },
                enabled = newName.isNotBlank() && newBase.startsWith("http"),
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Add site") }

            Text("APPEARANCE", color = FP.Meta, fontSize = 12.sp, fontWeight = FontWeight.Black)
            ThemeSwatches()
            Spacer(Modifier.size(70.dp))
        }
    }
}

/** Swatch grid for the app theme — the chan presets are the natural fit here. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ThemeSwatches() {
    val haptics = rememberHaptics()
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        ThemeCatalog.options.forEach { option ->
            val selected = ThemeManager.themeBg == option.bg
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Box(
                        Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(option.swatch)
                            .border(
                                width = if (selected) 3.dp else 1.dp,
                                color = if (selected) FP.Blue else FP.Border,
                                shape = CircleShape,
                            )
                            .clickable {
                                haptics.tap()
                                ThemeManager.set(option.bg)
                            },
                    )
                    if (selected) {
                        Icon(
                            Icons.Filled.Check,
                            contentDescription = null,
                            tint = if (option.swatch.luminance() > 0.55f) Color.Black else Color.White,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
                Text(option.title, color = FP.Muted, fontSize = 11.sp, fontWeight = FontWeight.Medium)
            }
        }
    }
}
