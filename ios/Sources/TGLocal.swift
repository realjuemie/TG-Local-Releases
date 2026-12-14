import SwiftUI
import AVKit
import QuickLook
import QuickLookThumbnailing

@main struct TGLocal: App {
    @StateObject private var store = Store()
    @Environment(\.scenePhase) private var phase
    @AppStorage("appearance") private var appearance = 0
    @AppStorage("lock") private var lock = false
    var body: some Scene {
        WindowGroup {
            Group {
                if store.locked {
                    ContentUnavailableView {
                        Label("TG Local 已锁定",systemImage:"lock.shield.fill")
                    } actions: {
                        Button("验证身份") { store.identify { store.locked = false } }.buttonStyle(.borderedProminent)
                    }
                } else {
                    TabView {
                        NavigationStack { Home() }.tabItem { Label("首页",systemImage:"house.fill") }
                        NavigationStack { Jobs() }.tabItem { Label("任务",systemImage:"arrow.down.circle.fill") }
                        NavigationStack { Gallery() }.tabItem { Label("媒体库",systemImage:"rectangle.stack.fill") }
                        NavigationStack { Preferences() }.tabItem { Label("设置",systemImage:"gearshape.fill") }
                    }
                }
            }
            .environmentObject(store)
            .preferredColorScheme(appearance == 0 ? nil : appearance == 1 ? .light : .dark)
            .privacySensitive()
            .blur(radius:phase == .inactive && lock ? 20 : 0)
            .onChange(of:phase) { _,new in
                if new == .background { store.save(); if lock { store.locked = true } }
            }
            .alert("TG Local",isPresented:Binding(get:{ !store.notice.isEmpty && !store.locked },set:{ if !$0 { store.notice = "" } })) {
                Button("好") { store.notice = "" }
            } message: { Text(store.notice) }
        }
    }
}

struct Setup: View {
    @EnvironmentObject var store: Store
    @State private var api = ""
    @State private var hash = ""
    @State private var group = ""
    @State private var input = ""
    var body: some View {
        Section {
            switch store.auth {
            case "setup":
                TextField("API ID",text:$api).keyboardType(.numberPad)
                SecureField("API Hash",text:$hash)
                TextField("验证群邀请链接",text:$group).keyboardType(.URL)
                Link("获取自己的 Telegram API 凭据",destination:URL(string:"https://my.telegram.org/apps")!)
                Button("保存并连接") {
                    guard let n = Int(api), n > 0, hash.count == 32, group.hasPrefix("https://t.me/") else { store.notice = "请检查 API ID、Hash 和验证群链接"; return }
                    store.perform {
                        let config: JSON = ["api_id":n,"api_hash":hash,"group":group]
                        try Vault.save(config); store.config = config; store.start()
                    }
                }
            case "authorizationStateClosed": Text("已退出，请重新启动应用")
            case "authorizationStateWaitTdlibParameters":
                Button("重新连接") { store.parameters() }
            case "authorizationStateWaitPhoneNumber","authorizationStateWaitCode","authorizationStateWaitPassword","authorizationStateWaitEmailAddress","authorizationStateWaitEmailCode":
                if store.auth.hasSuffix("Password") { SecureField("两步验证密码",text:$input) }
                else { TextField(store.auth.hasSuffix("PhoneNumber") ? "手机号（含国家区号）" : store.auth.hasSuffix("EmailAddress") ? "电子邮箱" : "验证码",text:$input) }
                Button("继续") {
                    let value = input
                    let state = store.auth
                    store.perform {
                        switch state {
                        case "authorizationStateWaitPhoneNumber": try await store.tg.call("setAuthenticationPhoneNumber",["phone_number":value])
                        case "authorizationStateWaitCode": try await store.tg.call("checkAuthenticationCode",["code":value])
                        case "authorizationStateWaitPassword": try await store.tg.call("checkAuthenticationPassword",["password":value])
                        case "authorizationStateWaitEmailAddress": try await store.tg.call("setAuthenticationEmailAddress",["email_address":value])
                        default: try await store.tg.call("checkAuthenticationEmailCode",["code":["@type":"emailAddressAuthenticationCode","code":value]])
                        }
                    }
                }.disabled(input.isEmpty)
            case "authorizationStateWaitRegistration": Text("请先在 Telegram 官方客户端完成注册。")
            default: ProgressView("正在连接 Telegram")
            }
        } header: { Text("连接 Telegram") } footer: { Text("凭据只保存在本机钥匙串。请使用自己的账号和 API 凭据。") }
        .onChange(of:store.auth) { _,_ in input = "" }
        .textInputAutocapitalization(.never).autocorrectionDisabled()
    }
}

struct Home: View {
    @EnvironmentObject var store: Store
    @State private var links = ""
    @State private var sending = false
    var body: some View {
        Form {
            if !store.ready { Setup() }
            else {
                Section {
                    HStack(spacing:14) {
                        Thumbnail(file:store.avatar,symbol:"person.fill").frame(width:54,height:54).clipShape(Circle())
                        VStack(alignment:.leading,spacing:5) {
                            Text(store.name).font(.headline)
                            Text(store.status).font(.subheadline).foregroundStyle(store.tier == 2 ? Color.orange : Color.secondary)
                        }
                        Spacer()
                        Button { store.perform { try await store.verify() } } label: { Image(systemName:"arrow.clockwise") }.disabled(store.checking).accessibilityLabel("刷新验证")
                    }
                }
                Section("下载来源") {
                    if store.tier == 2 { NavigationLink { Chats() } label: { Label("群聊 / 机器人",systemImage:"person.2.fill") } }
                    else { Button { store.notice = "仅限高级会员。获得验证群管理员设置的 TAG 后，请刷新验证。" } label: { Label("群聊 / 机器人",systemImage:"lock.fill").foregroundStyle(.secondary) } }
                }
                Section {
                    TextField("https://t.me/username/12345",text:$links,axis:.vertical).lineLimit(3...8)
                        .autocorrectionDisabled().textInputAutocapitalization(.never)
                    PasteButton(payloadType:String.self) { links = $0.joined(separator:"\n") }
                    Button {
                        sending = true
                        store.perform { defer { sending = false }; try await store.links(links); links = "" }
                    } label: { Label(sending ? "正在解析" : "确认下载",systemImage:"arrow.down.to.line").frame(maxWidth:.infinity) }
                    .buttonStyle(.borderedProminent).controlSize(.large).disabled(links.isEmpty || sending || store.tier == 0)
                } header: { Text("粘贴 Telegram 链接") } footer: { Text("每行一条，最多 100 条。仅支持账号有权查看和保存的媒体。") }
            }
        }.navigationTitle("TG Local")
    }
}

struct Jobs: View {
    @EnvironmentObject var store: Store
    @State private var filter = "全部"
    var list: [Job] { store.jobs.reversed().filter { filter == "全部" || $0.state == filter } }
    var body: some View {
        List {
            Picker("状态",selection:$filter) { ForEach(["全部","下载中","已暂停","已完成","失败"],id:\.self) { Text($0) } }.pickerStyle(.segmented)
            if list.isEmpty { ContentUnavailableView("暂无任务",systemImage:"tray") }
            ForEach(list) { job in
                HStack {
                    VStack(alignment:.leading,spacing:6) {
                        Text(job.media.title).font(.headline)
                        Text(job.state+" · "+job.media.detail).font(.caption).foregroundStyle(.secondary)
                        if !job.error.isEmpty { Text(job.error).font(.caption).foregroundStyle(.red) }
                        if job.state == "下载中" { ProgressView(value:Double(job.bytes),total:Double(max(1,job.media.size,job.bytes))) }
                    }
                    Spacer()
                    if job.done { ShareLink(item:job.url) }
                    else if ["已暂停","失败"].contains(job.state) { Button("继续") { store.resume(job.id) } }
                    else { Button("暂停") { store.pause(job.id) } }
                }.buttonStyle(.borderless)
                .swipeActions { if !job.done { Button("取消",role:.destructive) { store.remove(job) } } }
            }
        }.navigationTitle("下载任务")
    }
}

struct Gallery: View {
    @EnvironmentObject var store: Store
    @AppStorage("columns") var columns = 2
    @State private var search = ""
    @State private var kind = "全部"
    @State private var preview: URL?
    @State private var deleting: Job?
    var body: some View {
        ScrollView {
            Picker("类别",selection:$kind) { ForEach(["全部","视频","图片","文件"],id:\.self) { Text($0) } }.pickerStyle(.segmented)
            let list = store.jobs.reversed().filter { $0.done && (kind == "全部" || $0.media.kind == kind) && (search.isEmpty || $0.media.title.localizedCaseInsensitiveContains(search)) }
            if list.isEmpty { ContentUnavailableView("暂无媒体",systemImage:"photo.stack") }
            LazyVGrid(columns:Array(repeating:GridItem(.flexible()),count:columns),spacing:16) {
                ForEach(list) { job in
                    VStack(alignment:.leading) {
                        Button { preview = job.url } label: {
                            LocalCover(job:job).frame(height:145).clipShape(RoundedRectangle(cornerRadius:16))
                        }
                        Text(job.media.title).font(.subheadline.weight(.medium))
                        HStack {
                            Text(job.media.detail).font(.caption).foregroundStyle(.secondary)
                            Spacer()
                            Menu {
                                ShareLink(item:job.url)
                                Button("删除文件",role:.destructive) { deleting = job }
                            } label: { Image(systemName:"ellipsis.circle").padding(6) }
                        }
                    }
                }
            }
        }.padding(.horizontal).searchable(text:$search).navigationTitle("媒体库")
        .toolbar { Button { columns = columns == 2 ? 1 : 2 } label: { Image(systemName:columns == 2 ? "rectangle.grid.1x2" : "square.grid.2x2") } }
        .quickLookPreview($preview)
        .alert("删除本地文件和记录？",isPresented:Binding(get:{ deleting != nil },set:{ if !$0 { deleting = nil } }),presenting:deleting) { item in
            Button("删除",role:.destructive) { store.remove(item) }; Button("取消",role:.cancel) {}
        }
    }
}

struct LocalCover: View {
    let job: Job
    @State private var cover: UIImage?
    var body: some View {
        ZStack {
            Color.secondary.opacity(0.1)
            if let cover { Image(uiImage:cover).resizable().scaledToFit() }
            else { Image(systemName:"doc.fill").font(.largeTitle) }
        }.task(id:job.id) {
            let request = QLThumbnailGenerator.Request(fileAt:job.url,size:CGSize(width:600,height:400),scale:1,representationTypes:.thumbnail)
            cover = try? await QLThumbnailGenerator.shared.generateBestRepresentation(for:request).uiImage
        }
    }
}

struct Preferences: View {
    @EnvironmentObject var store: Store
    @AppStorage("appearance") var theme = 0
    @AppStorage("parallel") var parallel = 1
    @AppStorage("lock") var lock = false
    @State private var group = ""
    @State private var confirm = false
    var body: some View {
        Form {
            Picker("外观",selection:$theme) { Text("跟随系统").tag(0); Text("浅色").tag(1); Text("深色").tag(2) }
            Stepper("同时下载 \(parallel) 项",value:$parallel,in:1...5).onChange(of:parallel) { _,_ in store.pump() }
            Toggle("应用锁",isOn:Binding(get:{ lock },set:{ value in store.identify { lock = value } }))
            if store.ready {
                Section("账号") {
                    Text(store.name)
                    TextField("验证群邀请链接",text:$group).textInputAutocapitalization(.never).autocorrectionDisabled()
                    Button("更新验证链接") {
                        store.perform {
                            store.config["group"] = group; try Vault.save(store.config); try await store.verify()
                        }
                    }.disabled(group.isEmpty)
                    Button("退出登录",role:.destructive) { confirm = true }
                }
            }
            if !store.ready {
                Button("清除连接配置",role:.destructive) { store.perform { try Vault.save([:]); store.notice = "配置已清除，请重新启动应用" } }
            }
            Section { Text("TG Local · iOS 2.2.0"); Text("文件保存在应用内。通过分享菜单可保存到「文件」或相册。卸载前请导出重要文件。").font(.footnote) }
        }.navigationTitle("设置").confirmationDialog("确定退出 Telegram？",isPresented:$confirm) {
            Button("退出登录",role:.destructive) { store.perform { try await store.tg.call("logOut") } }
        }
    }
}
