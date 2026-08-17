import Foundation

enum ChanError: LocalizedError {
    case network
    case notFound
    case server(String)

    var errorDescription: String? {
        switch self {
        case .network: return "Network error — check your connection."
        case .notFound: return "Not found (404). The board may be empty or the site doesn't expose the JSON API."
        case .server(let message): return message
        }
    }
}

/// Read client for any 4chan-JSON-compatible site, plus form posting for
/// sites that allow it (86chan).
final class ChanAPI: @unchecked Sendable {
    static let shared = ChanAPI()

    private func getData(_ url: String) async throws -> Data {
        guard let remote = URL(string: url) else { throw ChanError.network }
        var request = URLRequest(url: remote)
        request.cachePolicy = .reloadIgnoringLocalCacheData
        do {
            let (data, response) = try await URLSession.shared.data(for: request)
            if let http = response as? HTTPURLResponse, http.statusCode == 404 {
                throw ChanError.notFound
            }
            return data
        } catch let error as ChanError {
            throw error
        } catch {
            throw ChanError.network
        }
    }

    private func get<T: Decodable>(_ url: String) async throws -> T {
        let data = try await getData(url)
        do {
            return try JSONDecoder().decode(T.self, from: data)
        } catch {
            throw ChanError.server("Unexpected response — is this a 4chan-compatible API?")
        }
    }

    func boards(_ site: Site) async throws -> [ChanBoard] {
        let response: BoardsResponse = try await get("\(site.apiBase)/boards.json")
        return response.boards
    }

    /// Catalog pages flattened into one bump-ordered list of OPs.
    func catalog(_ site: Site, board: String) async throws -> [ChanPost] {
        let pages: [CatalogPage] = try await get("\(site.apiBase)/\(board)/catalog.json")
        return pages.flatMap(\.threads)
    }

    func thread(_ site: Site, board: String, no: Int) async throws -> [ChanPost] {
        let thread: ChanThread = try await get("\(site.apiBase)/\(board)/thread/\(no).json")
        return thread.posts
    }

    /// Homepage feed: newest posts (or replies only) across every board.
    func recent(_ site: Site, repliesOnly: Bool) async throws -> [RecentPost] {
        let path = repliesOnly ? "replies.json" : "recent.json"
        let response: RecentResponse = try await get("\(site.apiBase)/\(path)")
        return response.posts
    }

    // ── Posting (yotsuba form post; success = 301 redirect to the thread) ────

    func post(
        to site: Site,
        board: String,
        resto: Int?,
        name: String,
        subject: String,
        comment: String,
        imageData: Data?,
        imageName: String
    ) async throws {
        guard let url = URL(string: "\(site.webBase)/imgboard.php?board=\(board)") else {
            throw ChanError.network
        }
        let boundary = "----chanclient\(UUID().uuidString)"
        var request = URLRequest(url: url)
        request.httpMethod = "POST"
        request.setValue("multipart/form-data; boundary=\(boundary)", forHTTPHeaderField: "Content-Type")

        var fields: [(String, String)] = [
            ("MAX_FILE_SIZE", "4194304"),
            ("mode", "regist"),
            ("name", name),
            ("email", ""),
            ("sub", subject),
            ("com", comment),
            ("pwd", Self.postPassword),
        ]
        if let resto { fields.append(("resto", String(resto))) }

        var body = Data()
        func append(_ text: String) { body.append(Data(text.utf8)) }
        for (key, value) in fields {
            append("--\(boundary)\r\n")
            append("Content-Disposition: form-data; name=\"\(key)\"\r\n\r\n")
            append("\(value)\r\n")
        }
        append("--\(boundary)\r\n")
        append("Content-Disposition: form-data; name=\"upfile\"; filename=\"\(imageData == nil ? "" : imageName)\"\r\n")
        append("Content-Type: application/octet-stream\r\n\r\n")
        if let imageData { body.append(imageData) }
        append("\r\n--\(boundary)--\r\n")
        request.httpBody = body

        let (data, response): (Data, URLResponse)
        do {
            // The no-redirect session keeps the 301 visible as the success signal.
            (data, response) = try await Self.noRedirectSession.data(for: request)
        } catch {
            throw ChanError.network
        }

        let status = (response as? HTTPURLResponse)?.statusCode ?? 0
        if status == 301 || status == 302 { return }

        // Error page — surface the message inside <h1>/<h2>/<b> if present.
        let html = String(data: data, encoding: .utf8) ?? ""
        throw ChanError.server(Self.extractError(from: html))
    }

    private static let postPassword: String = {
        if let existing = UserDefaults.standard.string(forKey: "postPwd") { return existing }
        let generated = String(UUID().uuidString.prefix(8))
        UserDefaults.standard.set(generated, forKey: "postPwd")
        return generated
    }()

    private static let noRedirectSession: URLSession = {
        final class NoRedirect: NSObject, URLSessionTaskDelegate {
            func urlSession(
                _ session: URLSession, task: URLSessionTask,
                willPerformHTTPRedirection response: HTTPURLResponse,
                newRequest request: URLRequest,
                completionHandler: @escaping (URLRequest?) -> Void
            ) {
                completionHandler(nil)
            }
        }
        return URLSession(configuration: .default, delegate: NoRedirect(), delegateQueue: nil)
    }()

    private static func extractError(from html: String) -> String {
        // yotsuba renders the reason in <span id="errmsg">…</span>; fall back to
        // headings, then a bare "Error: …" line, before the generic message.
        let patterns = [
            "<span[^>]*id=\"errmsg\"[^>]*>(.*?)</span>",
            "<h1[^>]*>(.*?)</h1>",
            "<h2[^>]*>(.*?)</h2>",
            "Error:[^<\\n]{1,120}",
        ]
        for pattern in patterns {
            if let range = html.range(of: pattern, options: [.regularExpression, .caseInsensitive]) {
                let inner = String(html[range])
                    .replacingOccurrences(of: "<[^>]+>", with: "", options: .regularExpression)
                    .trimmingCharacters(in: .whitespacesAndNewlines)
                if !inner.isEmpty { return ChanHTML.plain(inner) }
            }
        }
        return "The post was rejected."
    }
}
