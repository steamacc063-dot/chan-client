package social.frontpage.app

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import java.time.Instant
import kotlin.math.abs

// ── Formatting ───────────────────────────────────────────────────────────────

/** Compact Alien Blue-style age: 5m, 2h, 3d, 4mo, 1y. */
fun timeAgo(iso: String): String {
    val then = try {
        Instant.parse(iso)
    } catch (_: Exception) {
        return ""
    }
    val seconds = (System.currentTimeMillis() - then.toEpochMilli()) / 1000
    return when {
        seconds < 60 -> "now"
        seconds < 3_600 -> "${seconds / 60}m"
        seconds < 86_400 -> "${seconds / 3_600}h"
        seconds < 86_400L * 30 -> "${seconds / 86_400}d"
        seconds < 86_400L * 365 -> "${seconds / (86_400L * 30)}mo"
        else -> "${seconds / (86_400L * 365)}y"
    }
}

/** 1234 -> "1.2k", 3_400_000 -> "3.4m". */
fun compact(n: Int): String {
    val a = abs(n)
    val sign = if (n < 0) "-" else ""
    return when {
        a < 1_000 -> "$n"
        a < 1_000_000 -> sign + trimmed(a / 1000.0) + "k"
        else -> sign + trimmed(a / 1_000_000.0) + "m"
    }
}

private fun trimmed(value: Double): String {
    val rounded = Math.round(value * 10) / 10.0
    return if (rounded == Math.floor(rounded)) "${rounded.toInt()}" else "$rounded"
}

// ── Text with 4chan conventions ──────────────────────────────────────────────

/** ">>" lines style as quotelinks, ">" lines as greentext. */
fun styledBody(body: String): AnnotatedString = buildAnnotatedString {
    body.split("\n").forEachIndexed { index, line ->
        if (index > 0) append("\n")
        when {
            line.startsWith(">>") -> withStyle(
                SpanStyle(color = FP.Blue, textDecoration = TextDecoration.Underline)
            ) { append(line) }

            line.startsWith(">") -> withStyle(
                SpanStyle(color = FP.Greentext)
            ) { append(line) }

            else -> withStyle(SpanStyle(color = FP.Text)) { append(line) }
        }
    }
}

// ── Shared composables ───────────────────────────────────────────────────────

/** One place for the app's haptic vocabulary, mirroring the iOS client. */
class Haptics(private val view: android.view.View) {
    fun tap() = view.performHapticFeedback(android.view.HapticFeedbackConstants.VIRTUAL_KEY)
    fun thump() = view.performHapticFeedback(android.view.HapticFeedbackConstants.CONTEXT_CLICK)

    fun success() = view.performHapticFeedback(
        if (android.os.Build.VERSION.SDK_INT >= 30) android.view.HapticFeedbackConstants.CONFIRM
        else android.view.HapticFeedbackConstants.VIRTUAL_KEY
    )

    fun error() = view.performHapticFeedback(
        if (android.os.Build.VERSION.SDK_INT >= 30) android.view.HapticFeedbackConstants.REJECT
        else android.view.HapticFeedbackConstants.LONG_PRESS
    )
}

@Composable
fun rememberHaptics(): Haptics {
    val view = androidx.compose.ui.platform.LocalView.current
    return remember(view) { Haptics(view) }
}

/** Failed background actions surface as a toast instead of dying silently. */
fun toastError(context: android.content.Context, message: String?) {
    android.widget.Toast.makeText(
        context,
        message ?: "Something went wrong.",
        android.widget.Toast.LENGTH_SHORT,
    ).show()
}

@Composable
private fun crossfading(url: String) =
    coil.request.ImageRequest.Builder(androidx.compose.ui.platform.LocalContext.current)
        .data(url)
        .crossfade(200)
        .build()

@Composable
fun RemoteImage(url: String, contentScale: ContentScale, modifier: Modifier = Modifier) {
    Box(modifier.background(FP.Panel2)) {
        if (url.isNotEmpty()) {
            AsyncImage(
                model = crossfading(url),
                contentDescription = null,
                contentScale = contentScale,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

/** Tumblr-style rounded-square avatar (31% corner radius, per the web tokens). */
@Composable
fun Avatar(url: String, name: String, size: Dp) {
    val shape = RoundedCornerShape(size * 0.31f)
    Box(
        modifier = Modifier.size(size).clip(shape).background(FP.Panel2),
        contentAlignment = Alignment.Center,
    ) {
        if (url.isEmpty()) {
            Text(
                text = name.take(1).uppercase(),
                color = FP.Muted,
                fontWeight = FontWeight.Bold,
                fontSize = (size.value * 0.45f).sp,
            )
        } else {
            AsyncImage(
                model = crossfading(url),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

@Composable
fun Centered(content: @Composable () -> Unit) {
    Box(Modifier.fillMaxSize().background(FP.Bg), contentAlignment = Alignment.Center) {
        content()
    }
}

@Composable
fun LoadingBox() {
    Centered { CircularProgressIndicator(color = FP.Blue) }
}

/** Shared dark outlined-field styling. */
@Composable
fun fpFieldColors() = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
    focusedTextColor = FP.Text,
    unfocusedTextColor = FP.Text,
    focusedBorderColor = FP.Blue,
    unfocusedBorderColor = FP.Border,
)

@Composable
fun ErrorBox(message: String, onRetry: () -> Unit) {
    Centered {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(24.dp),
        ) {
            Text(message, color = FP.Muted, fontSize = 14.sp)
            Button(onClick = onRetry) { Text("Retry") }
        }
    }
}

/** A site's logo/favicon with a rounded-tile look and letter fallback. */
@Composable
fun SiteLogo(site: Site, size: androidx.compose.ui.unit.Dp) {
    androidx.compose.foundation.layout.Box(
        Modifier
            .size(size)
            .clip(androidx.compose.foundation.shape.RoundedCornerShape(size * 0.24f))
            .background(FP.Panel2),
        contentAlignment = Alignment.Center,
    ) {
        if (site.iconUrl.isEmpty()) {
            Text(
                site.name.take(1).uppercase(),
                color = FP.Muted,
                fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                fontSize = (size.value * 0.5f).sp,
            )
        } else {
            AsyncImage(
                model = crossfading(site.iconUrl),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize().padding(size * 0.1f),
            )
        }
    }
}
