package social.frontpage.app

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Image
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import kotlinx.coroutines.launch

/** New thread (resto == null) or reply, posting the classic yotsuba way. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PostFormScreen(nav: NavHostController, board: String, resto: Long?) {
    var name by remember { mutableStateOf("") }
    var subject by remember { mutableStateOf("") }
    var comment by remember { mutableStateOf("") }
    var imageBytes by remember { mutableStateOf<ByteArray?>(null) }
    var sending by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val haptics = rememberHaptics()
    val context = LocalContext.current

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        // Re-encode to JPEG (some phones deliver HEIC), which the yotsuba
        // engine's getimagesize() reads; downscale to stay under the 4MB cap.
        if (uri != null) {
            val raw = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            imageBytes = raw?.let { bytes ->
                val bitmap = android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                if (bitmap == null) bytes else {
                    val largest = maxOf(bitmap.width, bitmap.height)
                    val scaled = if (largest > 2048) {
                        val f = 2048f / largest
                        android.graphics.Bitmap.createScaledBitmap(bitmap, (bitmap.width * f).toInt(), (bitmap.height * f).toInt(), true)
                    } else bitmap
                    java.io.ByteArrayOutputStream().also {
                        scaled.compress(android.graphics.Bitmap.CompressFormat.JPEG, 85, it)
                    }.toByteArray()
                }
            }
        }
    }

    val canSubmit = !sending && if (resto == null) imageBytes != null
        else (comment.isNotBlank() || imageBytes != null)

    fun submit() {
        sending = true
        scope.launch {
            try {
                ChanApi.post(
                    SiteStore.current, board, resto,
                    name, subject, comment, imageBytes, "image.jpg",
                )
                haptics.success()
                nav.popBackStack()
            } catch (e: Exception) {
                haptics.error()
                error = e.message
            } finally {
                sending = false
            }
        }
    }

    Scaffold(
        containerColor = FP.Bg,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        if (resto == null) "New thread /$board/" else "Reply to /$board/$resto",
                        color = FP.Text, fontSize = 16.sp,
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = FP.Bg),
                navigationIcon = {
                    IconButton(onClick = { nav.popBackStack() }) {
                        Icon(Icons.Filled.Close, contentDescription = "Cancel", tint = FP.Text)
                    }
                },
                actions = {
                    TextButton(onClick = { submit() }, enabled = canSubmit) {
                        Text("Post", color = FP.Blue)
                    }
                },
            )
        },
    ) { padding ->
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxSize()
                .background(FP.Bg)
                .padding(padding)
                .padding(14.dp)
                .verticalScroll(rememberScrollState()),
        ) {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Name", color = FP.Meta) },
                placeholder = { Text("Anonymous", color = FP.Meta) },
                singleLine = true,
                colors = fpFieldColors(),
                modifier = Modifier.fillMaxWidth(),
            )
            if (resto == null) {
                OutlinedTextField(
                    value = subject,
                    onValueChange = { subject = it },
                    label = { Text("Subject", color = FP.Meta) },
                    singleLine = true,
                    colors = fpFieldColors(),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            OutlinedTextField(
                value = comment,
                onValueChange = { comment = it },
                label = { Text("Comment (>greentext, >>quotes)", color = FP.Meta) },
                minLines = 6,
                colors = fpFieldColors(),
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedButton(onClick = { picker.launch("image/*") }) {
                Icon(Icons.Filled.Image, contentDescription = null, tint = FP.Muted)
                Text(
                    if (imageBytes == null) "  Attach image" else "  Image attached (${(imageBytes!!.size) / 1024} KB)",
                    color = FP.Text,
                )
            }
            if (resto == null) {
                Text("New threads require an image.", color = FP.Meta, fontSize = 12.sp)
            }
            val message = error
            if (message != null) Text(message, color = FP.Upvote, fontSize = 13.sp)
        }
    }
}
