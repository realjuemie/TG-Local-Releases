import SwiftUI
import LocalAuthentication
import AVFoundation
import CryptoKit
import Network
import UserNotifications

struct Chat: Identifiable, Hashable {
    let id: Int
    let title, category: String
    let avatar: Int
}
struct Media: Identifiable, Codable, Hashable {
    let chat, message, file, thumb, size, seconds, date: Int
    let kind, title, caption: String
    var id: String { "\(chat)_\(message)" }
    var detail: String {
        [kind, seconds > 0 ? String(format:"%d:%02d",seconds/60,seconds%60) : "",
         size > 0 ? ByteCountFormatter.string(fromByteCount:Int64(size),countStyle:.file) : ""]
            .filter { !$0.isEmpty }.joined(separator:" · ")
    }
    init?(_ value: JSON) {
        let c = value.obj("content")
        guard c["is_secret"] as? Bool != true, value.num("chat_id") != 0, value.num("id") != 0 else { return nil }
        let info, data: JSON
        let ext: String
        switch c.type {
        case "messagePhoto":
            let sizes = (c.obj("photo")["sizes"] as? [JSON] ?? []).sorted { $0.num("width") < $1.num("width") }
            info = c.obj("photo"); data = sizes.last?.obj("photo") ?? [:]
            thumb = sizes.count > 1 ? sizes.first!.obj("photo").num("id") : 0
            kind = "图片"; ext = "jpg"
        case "messageVideo", "messageAnimation", "messageDocument":
            let key = c.type == "messageDocument" ? "document" : c.type == "messageVideo" ? "video" : "animation"
            info = c.obj(key); data = info.obj(key)
            thumb = info.obj("thumbnail").obj("file").num("id")
            kind = key == "document" ? "文件" : "视频"
            ext = key == "document" ? "bin" : "mp4"
        default: return nil
        }
        guard data.num("id") > 0 else { return nil }
        file = data.num("id"); size = max(data.num("size"),data.num("expected_size"))
        chat = value.num("chat_id"); message = value.num("id"); date = value.num("date")
        seconds = info.num("duration"); caption = c.obj("caption").str("text")
        let name = (info.str("file_name") as NSString).lastPathComponent
        title = name.isEmpty ? "\(kind)-\(message).\(ext)" : name
    }
}

struct Job: Identifiable, Codable {
    var media: Media
    var id: String { media.id }
    var state = "等待中"
    var bytes = 0
    var error = ""
    var filename = ""
    var hidden: Bool?
    var created: Date?
    var premium: Bool?
    var cached: Bool?
    var available: Bool { done || cached == true }
    var previewURL: URL?
    var url: URL { previewURL ?? URL.documentsDirectory.appending(path:filename) }
    var done: Bool { !filename.isEmpty }
}

@MainActor final class Store: ObservableObject {
    let tg = Telegram()
    @Published var reading: Job?
    @Published var video: Job?
    @Published var sharing: ShareRequest?
    @Published var preparingShare = false

    func share(_ selection:[Job]) {
        guard !selection.isEmpty, !preparingShare else { return }
        preparingShare = true
        perform { [self] in
            defer { preparingShare = false }
            let user = account
            if selection.contains(where:{$0.cached == true}) { try await verify() }
            var urls = [URL]()
            for job in selection {
                guard ready, account == user, !locked else { return }
                let item = job.cached == true ? try await cachedItem(job) : job
                guard item.available, item.url.isFileURL, FileManager.default.isReadableFile(atPath:item.url.path) else {
                    throw Problem("文件不存在，请重新下载")
                }
                urls.append(item.url)
            }
            guard ready, account == user, !locked else { return }
            sharing = ShareRequest(urls:urls)
        }
    }

    func openCache(_ job: Job) {
        perform { [self] in
            try await verify()
            let item = try await cachedItem(job)
            if !locked {
                if item.media.kind == "视频" { video = item } else { reading = item }
            }
        }
    }

    private func cachedItem(_ job:Job) async throws -> Job {
            let user = account
            guard job.premium != true || tier == 2 else { throw Problem("此功能仅限高级会员") }
            let message = try await tg.call("getMessage",["chat_id":job.media.chat,"message_id":job.media.message])
            guard let media = Media(message), media.id == job.id, media.kind == job.media.kind,
                  ready, account == user, let i = jobs.firstIndex(where:{$0.id == job.id}) else { throw Problem("媒体已更改或无法访问，请重新加载") }
            jobs[i].media = media
            let file = try await tg.call("getFile",["file_id":media.file])
            guard ready, user == account, jobs.indices.contains(i), jobs[i].id == job.id else { throw Problem("媒体已更改，请重试") }
            let local = file.obj("local")
            let url = URL(fileURLWithPath:local.str("path"))
            guard local["is_downloading_completed"] as? Bool == true, FileManager.default.isReadableFile(atPath:url.path) else {
                jobs[i].cached = nil; jobs[i].state = "等待中"; pump(); throw Problem("缓存已过期，正在重新加载")
            }
            var session = jobs[i]
            session.previewURL = url
            return session
    }
    @Published var auth = "setup"
    @Published var name = ""
    @Published var avatar = 0
    @Published var tier = 0
    @Published var status = "尚未验证"
    @Published var notice = ""
    @Published var jobs: [Job] = []
    @Published var locked = UserDefaults.standard.bool(forKey:"lock")
    @Published var checking = false
    let bundled = Store.localConfiguration()
    var config: JSON = [:]
    static func localConfiguration() -> JSON {
        guard let url = Bundle.main.url(forResource:"LocalConfig",withExtension:"json"),
              let data = try? Data(contentsOf:url),
              let c = try? JSONSerialization.jsonObject(with:data) as? JSON,
              c.num("api_id") > 0, c.str("api_hash").count == 32, c.str("group").hasPrefix("https://t.me/") else { return [:] }
        return c
    }
    @Published var tab = 0
    @Published var focusID: String?
    @Published var update: ReleaseInfo?
    @Published var updating = false
    var lastCheck = Date.distantPast
    @Published var speeds: [String:Int] = [:]
    var samples: [String:(Date,Int)] = [:]
    let monitor = NWPathMonitor()
    var wifiAvailable = false
    var retries: [String:Int] = [:]
    var wifiBlocked: Bool { UserDefaults.standard.bool(forKey:"wifi") && !wifiAvailable }
    func networkChanged() {
        if wifiBlocked {
            for id in Array(active.keys) {
                pause(id)
                if let i = jobs.firstIndex(where:{$0.id == id}) { jobs[i].state = "等待中" }
            }
        } else { pump() }
    }
    var cleanup: Task<Void,Never>?
    func trimSoon() {
        guard UserDefaults.standard.object(forKey:"autoClean") as? Bool != false else { return }
        cleanup?.cancel()
        cleanup = Task {
            do { try await Task.sleep(for:.seconds(3)); try await self.trim(false) } catch {}
        }
    }
    func trim(_ all:Bool) async throws {
        guard ready else { throw Problem("请先登录") }
        let limit = UserDefaults.standard.integer(forKey:"cacheMB")
        let bytes = all ? 0 : (limit > 0 ? limit : 20)*1048576
        try await tg.call("optimizeStorage",["size":bytes,"ttl":Int32.max,"count":Int32.max,
            "immunity_delay":0,"file_types":[["@type":"fileTypeThumbnail"]],"chat_limit":0])
        if all { notice = "已清理可删除的缩略图缓存" }
    }
    var account = 0
    var active: [String:Task<Void,Never>] = [:]
    var generations: [String:UUID] = [:]
    var index: URL { URL.applicationSupportDirectory.appending(path:"library-\(account).json") }
    var ready: Bool { auth == "authorizationStateReady" }
    init() {
        monitor.pathUpdateHandler = { [weak self] path in
            let wifi = path.status == .satisfied && path.usesInterfaceType(.wifi)
            Task { @MainActor in self?.wifiAvailable = wifi; self?.networkChanged() }
        }
        monitor.start(queue:DispatchQueue(label:"Local.network"))
        config = bundled.isEmpty ? Vault.read() : bundled
        tg.update = { [weak self] event in self?.event(event) }
        if config.num("api_id") > 0 { start() }
    }
    func start() {
        auth = "连接中"
        tg.start()
    }
    func perform(_ block: @escaping @MainActor () async throws -> Void) {
        Task { do { try await block() } catch is CancellationError {} catch { notice = error.localizedDescription } }
    }
    func event(_ e: JSON) {
        switch e.type {
        case "updateAuthorizationState":
            auth = e.obj("authorization_state").type
            switch auth {
            case "authorizationStateWaitTdlibParameters": parameters()
            case "authorizationStateReady":
                perform { [self] in
                    let me = try await tg.call("getMe")
                    guard ready else { return }
                    account = me.num("id")
                    name = me.str("first_name")+" "+me.str("last_name")
                    avatar = me.obj("profile_photo").obj("small").num("id")
                    if let data = try? Data(contentsOf:index), let restored = try? JSONDecoder().decode([Job].self,from:data) {
                        jobs = restored
                        for i in jobs.indices where !jobs[i].available { jobs[i].state = "已暂停" }
                    }
                    try await verify()
                }
            case "authorizationStateLoggingOut", "authorizationStateClosed":
                tier = 0
                for key in Array(active.keys) { pause(key) }
                reading = nil; video = nil; sharing = nil; jobs = []; account = 0; tier = 0; name = ""; avatar = 0
            default: break
            }
        case "updateFile":
            let f = e.obj("file")
            if let i = jobs.firstIndex(where: { $0.media.file == f.num("id") && $0.state == "下载中" }) {
                let bytes = f.obj("local").num("downloaded_size"), key = jobs[i].id
                let now = Date()
                if let (date,old) = samples[key] {
                    let elapsed = now.timeIntervalSince(date)
                    if elapsed >= 0.5 { speeds[key] = Int(Double(max(0,bytes-old))/elapsed); samples[key] = (now,bytes) }
                } else { samples[key] = (now,bytes) }
                jobs[i].bytes = bytes
            }
        default: break
        }
    }
    func parameters() {
        perform { [self] in
            let folder = URL.applicationSupportDirectory.appending(path:"Telegram",directoryHint:.isDirectory)
            try FileManager.default.createDirectory(at:folder,withIntermediateDirectories:true)
            try await tg.call("setTdlibParameters",["api_id":config.num("api_id"),"api_hash":config.str("api_hash"),
                "database_directory":folder.path,"files_directory":URL.cachesDirectory.appending(path:"TD").path,
                "use_file_database":true,"use_chat_info_database":true,"use_message_database":true,
                "system_language_code":"zh","device_model":UIDevice.current.model,
                "system_version":UIDevice.current.systemVersion,"application_version":ReleaseInfo.current])
        }
    }
    func verify() async throws {
        guard !checking, ready, account != 0 else { throw Problem("请稍候再验证") }
        checking = true
        defer { checking = false }
        let user = account
        status = "正在验证"
        do {
            let group = try await tg.call("checkChatInviteLink",["invite_link":config.str("group")],timeout:10)
            let digest = SHA256.hash(data:Data(String(group.num("chat_id")).utf8)).map { String(format:"%02X",$0) }.joined()
            guard digest == "F5B44125DA4AB3DBC9C08F83B8AEE00FCE50245F1B479B8645CC823AD56C1B60" else { throw Problem("请先加入验证群") }
            let member = try await tg.call("getChatMember",["chat_id":group.num("chat_id"),
                "member_id":["@type":"messageSenderUser","user_id":user] as JSON],timeout:10)
            let s = member.obj("status")
            guard ready, account == user, ["chatMemberStatusMember","chatMemberStatusAdministrator"].contains(s.type)
                || s["is_member"] as? Bool == true else { throw Problem("请先加入验证群") }
            tier = member.str("tag").trimmingCharacters(in:.whitespacesAndNewlines).isEmpty ? 1 : 2
            status = tier == 2 ? "高级会员" : "普通会员"
        } catch { tier = 0; status = "验证未通过"; throw error }
    }
    func save() {
        guard account != 0 else { return }
        do { try JSONEncoder().encode(jobs).write(to:index,options:[.atomic,.completeFileProtection]) }
        catch { notice = "无法保存任务记录" }
    }
    func enqueue(_ media: [Media], premium: Bool) async throws {
        try await verify()
        guard !premium || tier == 2 else { throw Problem("此功能仅限高级会员") }
        var added = 0
        for m in media where !jobs.contains(where: { $0.id == m.id }) {
            jobs.append(Job(media:m,created:Date(),premium:premium)); added += 1
        }
        save(); pump()
        notice = added == 0 ? "没有可新增的任务" : "已添加 \(added) 项，重复项已跳过"
    }
    func links(_ text: String) async throws {
        let urls = text.split(whereSeparator: { $0.isWhitespace }).map(String.init)
        guard !urls.isEmpty, urls.count <= 100, urls.allSatisfy({ URL(string:$0)?.host?.lowercased() == "t.me" && URL(string:$0)?.scheme == "https" }) else { throw Problem("请输入 1 至 100 条 https://t.me/ 消息链接") }
        try await verify()
        var items = [Media]()
        for url in urls {
            let result = try await tg.call("getMessageLinkInfo",["url":url])
            let message = result.obj("message")
            if let m = Media(message) {
                items.append(m)
                let album = message.str("media_album_id")
                if UserDefaults.standard.bool(forKey:"album"), !album.isEmpty, album != "0" {
                    let history = try await tg.call("getChatHistory",["chat_id":m.chat,"from_message_id":m.message,"offset":-10,"limit":21])
                    items += (history["messages"] as? [JSON] ?? []).filter { $0.str("media_album_id") == album }.compactMap(Media.init)
                }
            }
        }
        guard !items.isEmpty else { throw Problem("没有找到支持的媒体") }
        try await enqueue(items,premium:false)
    }
    func pump() {
        guard tier > 0, ready, !wifiBlocked else { return }
        let limit = max(1,UserDefaults.standard.integer(forKey:"parallel"))
        for job in jobs where job.state == "等待中" && active.count < limit {
            let id = job.id, token = UUID(), user = account
            guard active[id] == nil, job.premium != true || tier == 2 else { continue }
            samples[id] = nil; speeds[id] = nil
            generations[id] = token
            active[id] = Task { [self] in
                defer {
                    if generations[id] == token { active[id] = nil; generations[id] = nil; save(); pump() }
                }
                do {
                    let args: JSON = ["chat_id":job.media.chat,"message_id":job.media.message]
                    let message = try await tg.call("getMessage",args)
                    let rights = try await tg.call("getMessageProperties",args)
                    guard let savable = rights["can_be_saved"] as? Bool else { throw Problem("无法核实媒体权限") }
                    guard let m = Media(message) else { throw Problem("媒体不可用") }
                    guard savable || m.kind == "视频" || m.kind == "图片" else { throw Problem("此文件不允许保存或预览") }
                    try Task.checkCancellation()
                    guard let i = jobs.firstIndex(where:{$0.id == id}), account == user else { return }
                    jobs[i].media = m; jobs[i].state = "下载中"; jobs[i].error = ""
                    let result = try await tg.call("downloadFile",["file_id":m.file,"priority":20,"synchronous":true],timeout:7200)
                    try Task.checkCancellation()
                    let local = result.obj("local")
                    guard local["is_downloading_completed"] as? Bool == true else { throw Problem("下载中断") }
                    if !savable {
                        guard let j = jobs.firstIndex(where:{$0.id == id}), user == account else { return }
                        jobs[j].cached = true; jobs[j].state = "已缓存"; jobs[j].error = ""
                        retries[id] = nil
                        return
                    }
                    let grouping = UserDefaults.standard.integer(forKey:"groupBy")
                    let date = Date(timeIntervalSince1970:Double(m.date))
                    let parts = Calendar.current.dateComponents([.year,.month],from:date)
                    let prefix = grouping == 1 ? "\(m.chat)/" : grouping == 2 ? String(format:"%04d-%02d/",parts.year ?? 0,parts.month ?? 0) : ""
                    let name = prefix + UUID().uuidString + "_"+String(m.title.suffix(55))
                    let destination = URL.documentsDirectory.appending(path:name)
                    try FileManager.default.createDirectory(at:destination.deletingLastPathComponent(),withIntermediateDirectories:true)
                    let source = URL(fileURLWithPath:local.str("path"))
                    try await Task.detached { try FileManager.default.copyItem(at:source,to:destination) }.value
                    guard !Task.isCancelled, account == user, let j = jobs.firstIndex(where:{$0.id == id}) else {
                        try? FileManager.default.removeItem(at:destination); return
                    }
                    jobs[j].filename = name; jobs[j].state = "已完成"
                    retries[id] = nil
                    if UserDefaults.standard.bool(forKey:"notify") {
                        let note = UNMutableNotificationContent()
                        note.title = "下载完成"
                        note.body = UserDefaults.standard.object(forKey:"privateNames") as? Bool == false ? m.title : "已保存到媒体库"
                        try? await UNUserNotificationCenter.current().add(UNNotificationRequest(identifier:id,content:note,trigger:nil))
                    }
                } catch {
                    if !Task.isCancelled, let j = jobs.firstIndex(where:{$0.id == id}) {
                        let detail = error.localizedDescription
                        let temporary = ["超时","中断","NETWORK","TIMEOUT"].contains { detail.contains($0) }
                        if UserDefaults.standard.bool(forKey:"retry"), (retries[id] ?? 0) < 2, temporary {
                            retries[id,default:0] += 1
                            jobs[j].state = "等待重试"
                            try? await Task.sleep(for:.seconds(3))
                            if !Task.isCancelled, let k = jobs.firstIndex(where:{$0.id == id}) { jobs[k].state = "等待中" }
                        } else { jobs[j].state = "失败"; jobs[j].error = detail }
                    }
                }
            }
        }
    }
    func pause(_ id: String) {
        guard let i = jobs.firstIndex(where:{$0.id == id}), !jobs[i].available else { return }
        active.removeValue(forKey:id)?.cancel(); generations[id] = nil
        let file = jobs[i].media.file
        if jobs[i].state == "下载中" && !jobs.contains(where:{$0.id != id && $0.media.file == file && $0.state == "下载中"}) { Task { _ = try? await tg.call("cancelDownloadFile",["file_id":file]) } }
        jobs[i].state = "已暂停"; save()
    }
    func resume(_ id: String) {
        perform { [self] in
            try await verify()
            if let i = jobs.firstIndex(where:{$0.id == id && !$0.available}) {
                guard jobs[i].premium != true || tier == 2 else { throw Problem("此功能仅限高级会员") }
                jobs[i].state = "等待中"; pump() }
        }
    }
    func remove(_ job: Job) {
        do {
            if job.done && FileManager.default.fileExists(atPath:job.url.path) { try FileManager.default.removeItem(at:job.url) }
            pause(job.id); jobs.removeAll { $0.id == job.id }; save()
        } catch { notice = error.localizedDescription }
    }
    private var authentication: LAContext?
    private var autoUnlockPending = true

    func enteredBackground() {
        authentication?.invalidate()
        authentication = nil
        autoUnlockPending = true
    }

    func unlockAutomatically() {
        guard locked, autoUnlockPending, authentication == nil else { return }
        autoUnlockPending = false
        identify { [weak self] in self?.locked = false }
    }

    func identify(_ success: @escaping () -> Void) {
        guard authentication == nil else { return }
        let ctx = LAContext()
        authentication = ctx
        ctx.evaluatePolicy(.deviceOwnerAuthentication,localizedReason:"验证身份以访问 TG Local") { [weak self] ok,_ in
            DispatchQueue.main.async {
                guard let self, self.authentication === ctx else { return }
                self.authentication = nil
                if ok { success() }
            }
        }
    }
}
