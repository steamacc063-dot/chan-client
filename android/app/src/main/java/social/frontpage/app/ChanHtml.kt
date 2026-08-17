package social.frontpage.app

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle

/** Post-HTML rendering the yotsuba way: greentext, >>quotelinks, <br>. */
object ChanHtml {
    fun plain(html: String): String = decodeEntities(
        html
            .replace(Regex("<br\\s*/?>", RegexOption.IGNORE_CASE), "\n")
            .replace(Regex("<[^>]+>"), "")
    )

    /**
     * Attributed rendering; quotelinks carry a "quote" string annotation with
     * the target post number so the thread view can jump on tap.
     */
    fun attributed(html: String): AnnotatedString {
        val normalized = html
            .replace(Regex("<br\\s*/?>", RegexOption.IGNORE_CASE), "\n")
            .replace(Regex("<wbr>", RegexOption.IGNORE_CASE), "")
        val anchor = Regex("<a[^>]*href=\"([^\"]*)\"[^>]*>(.*?)</a>", RegexOption.DOT_MATCHES_ALL)

        return buildAnnotatedString {
            var cursor = 0
            for (match in anchor.findAll(normalized)) {
                if (match.range.first > cursor) {
                    appendStyled(normalized.substring(cursor, match.range.first))
                }
                val href = match.groupValues[1]
                val label = plain(match.groupValues[2])
                val target = href.substringAfterLast("#", "").removePrefix("p")
                if (target.isNotEmpty()) pushStringAnnotation("quote", target)
                withStyle(SpanStyle(color = FP.Blue, textDecoration = TextDecoration.Underline)) {
                    append(label)
                }
                if (target.isNotEmpty()) pop()
                cursor = match.range.last + 1
            }
            if (cursor < normalized.length) appendStyled(normalized.substring(cursor))
        }
    }

    private fun androidx.compose.ui.text.AnnotatedString.Builder.appendStyled(html: String) {
        val stripped = decodeEntities(html.replace(Regex("<[^>]+>"), ""))
        val lines = stripped.split("\n")
        lines.forEachIndexed { index, line ->
            val green = line.startsWith(">") && !line.startsWith(">>")
            withStyle(SpanStyle(color = if (green) FP.Greentext else FP.Text)) {
                append(line)
            }
            if (index < lines.size - 1) append("\n")
        }
    }

    fun decodeEntities(text: String): String = text
        .replace("&gt;", ">")
        .replace("&lt;", "<")
        .replace("&quot;", "\"")
        .replace("&#039;", "'")
        .replace("&#44;", ",")
        .replace("&amp;", "&")
}
