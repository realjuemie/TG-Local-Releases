import SwiftUI

struct ReleaseInfo: Identifiable {
    let id: String
    let notes: String
    let url: URL
    static let current = Bundle.main.infoDictionary?["CFBundleShortVersionString"] as? String ?? "2.2.1"
    static let repo = "realjuemie/TG-Local-Releases"
    static func read(_ link:String) async throws -> JSON {
        let (data,response) = try await URLSession.shared.data(for:URLRequest(url:URL(string:link)!,timeoutInterval:15))
        guard (response as? HTTPURLResponse)?.statusCode == 200, let raw = try JSONSerialization.jsonObject(with:data) as? JSON else { throw Problem("无法获取更新信息") }
        return raw
    }
    static func latest() async throws -> ReleaseInfo? {
        let raw: JSON
        do { raw = try await read("https://raw.githubusercontent.com/\(repo)/main/latest.json?check=\(Int(Date().timeIntervalSince1970)/300)") }
        catch { raw = try await read("https://api.github.com/repos/\(repo)/releases/latest") }
        let data = raw.obj("ios").isEmpty ? raw : raw.obj("ios")
        let v = (data.str("version").isEmpty ? data.str("tag_name") : data.str("version")).trimmingCharacters(in:CharacterSet(charactersIn:"vV"))
        guard v.range(of:#"^\d+\.\d+(\.\d+)?$"#,options:.regularExpression) != nil else { throw Problem("版本信息无效") }
        guard v.compare(current,options:.numeric) == .orderedDescending else { return nil }
        var links = [data.str("url"),data.obj("assets").str("ios"),data.obj("assets_v2").obj("ios").str("url")]
        links += (data["assets"] as? [JSON] ?? []).map { $0.str("browser_download_url") }
        if !links.contains(where:{$0.hasSuffix(".ipa")}), raw.obj("ios").isEmpty {
            let release = try await read("https://api.github.com/repos/\(repo)/releases/tags/v\(v)")
            links += (release["assets"] as? [JSON] ?? []).map { $0.str("browser_download_url") }
        }
        guard let link = links.first(where: { $0.hasPrefix("https://github.com/\(repo)/releases/download/") && $0.hasSuffix(".ipa") && !$0.contains("..") }),
              let url = URL(string:link) else { return nil }
        return ReleaseInfo(id:v,notes:data.str("notes").isEmpty ? raw.str("body") : data.str("notes"),url:url)
    }
}
extension Store {
    func checkUpdate(manual:Bool = false) async {
        guard !locked, !updating, manual || Date().timeIntervalSince(lastCheck) > 300 else { return }
        updating = true; lastCheck = Date()
        defer { updating = false }
        do {
            let result = try await ReleaseInfo.latest()
            guard !locked else { return }
            update = result
            if manual && update == nil { notice = "暂无可用的 iOS 更新" }
        } catch { if manual { notice = "更新检查失败，请检查网络后重试" } }
    }
}
struct UpdatePanel: View {
    let release: ReleaseInfo
    @Environment(\.dismiss) var dismiss
    var body: some View {
        VStack(spacing:20) {
            Image(systemName:"arrow.down.app.fill").font(.largeTitle).foregroundStyle(.tint)
            Text("TG Local \(release.id)").font(.title2.bold())
            ScrollView { Text(release.notes).frame(maxWidth:.infinity,alignment:.leading) }
            Text("下载 IPA 后需签名安装。").font(.footnote).foregroundStyle(.secondary)
            Link("下载 iOS 版本",destination:release.url).primaryGlass()
            Button("稍后提醒") { dismiss() }
        }.padding(24).background(Ink.canvas).presentationCornerRadius(28).presentationDetents([.medium,.large])
    }
}
