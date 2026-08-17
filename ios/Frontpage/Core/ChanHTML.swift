import SwiftUI

/// Renders post `com` HTML the yotsuba way: greentext, tappable >>quotelinks,
/// <br> line breaks, entities decoded. Quotelink taps come through as
/// chan://post/{no} URLs so the thread view can jump to the post.
enum ChanHTML {
    /// Strip tags + decode entities: for titles, snippets, error messages.
    static func plain(_ html: String) -> String {
        decodeEntities(
            html
                .replacingOccurrences(of: "<br\\s*/?>", with: "\n", options: [.regularExpression, .caseInsensitive])
                .replacingOccurrences(of: "<[^>]+>", with: "", options: .regularExpression)
        )
    }

    /// Full attributed rendering for post bodies.
    static func attributed(_ html: String, accent: Color, greentext: Color, text: Color) -> AttributedString {
        var result = AttributedString()

        // Normalize breaks, drop <wbr>, then walk anchor tags so quotelinks
        // stay tappable; everything else renders as styled plain text.
        let normalized = html
            .replacingOccurrences(of: "<br\\s*/?>", with: "\n", options: [.regularExpression, .caseInsensitive])
            .replacingOccurrences(of: "<wbr>", with: "", options: .caseInsensitive)

        var cursor = normalized.startIndex
        let anchorPattern = "<a[^>]*href=\"([^\"]*)\"[^>]*>(.*?)</a>"
        let regex = try? NSRegularExpression(pattern: anchorPattern, options: [.dotMatchesLineSeparators])
        let nsString = normalized as NSString
        let matches = regex?.matches(in: normalized, range: NSRange(location: 0, length: nsString.length)) ?? []

        for match in matches {
            guard let full = Range(match.range, in: normalized),
                  let hrefRange = Range(match.range(at: 1), in: normalized),
                  let labelRange = Range(match.range(at: 2), in: normalized)
            else { continue }
            if full.lowerBound > cursor {
                result += styledText(String(normalized[cursor..<full.lowerBound]), greentext: greentext, text: text)
            }
            let href = String(normalized[hrefRange])
            let label = plain(String(normalized[labelRange]))
            var link = AttributedString(label)
            link.foregroundColor = accent
            link.underlineStyle = .single
            // "#p123" or ".../thread/45#p123" → in-thread jump target.
            if let postNo = href.split(separator: "#").last, postNo.hasPrefix("p"),
               let url = URL(string: "chan://post/\(postNo.dropFirst())") {
                link.link = url
            }
            result += link
            cursor = full.upperBound
        }
        if cursor < normalized.endIndex {
            result += styledText(String(normalized[cursor...]), greentext: greentext, text: text)
        }
        return result
    }

    /// Line-based styling: quote-class spans are gone by now, so greentext is
    /// recognized the classic way — decoded lines starting with ">".
    private static func styledText(_ html: String, greentext: Color, text: Color) -> AttributedString {
        let stripped = decodeEntities(html.replacingOccurrences(of: "<[^>]+>", with: "", options: .regularExpression))
        var result = AttributedString()
        let lines = stripped.split(separator: "\n", omittingEmptySubsequences: false)
        for (index, line) in lines.enumerated() {
            var piece = AttributedString(String(line))
            piece.foregroundColor = line.hasPrefix(">") && !line.hasPrefix(">>") ? greentext : text
            result += piece
            if index < lines.count - 1 { result += AttributedString("\n") }
        }
        return result
    }

    static func decodeEntities(_ text: String) -> String {
        text
            .replacingOccurrences(of: "&gt;", with: ">")
            .replacingOccurrences(of: "&lt;", with: "<")
            .replacingOccurrences(of: "&quot;", with: "\"")
            .replacingOccurrences(of: "&#039;", with: "'")
            .replacingOccurrences(of: "&#44;", with: ",")
            .replacingOccurrences(of: "&amp;", with: "&")
    }
}
