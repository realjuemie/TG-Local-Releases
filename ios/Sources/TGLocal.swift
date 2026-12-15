import SwiftUI
import AVKit
import QuickLook
import QuickLookThumbnailing

let palette: [Color] = [.blue,.cyan,.teal,.green,.orange,.pink,.purple,.indigo]
@main struct TGLocal: App {
    @AppStorage("accent") private var accent = 0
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
                    TabView(selection:$store.tab) {
                        NavigationStack { Home() }.tabItem { Label("首页",systemImage:"house.fill") }.tag(0)
                        NavigationStack { Jobs() }.tabItem { Label("任务",systemImage:"arrow.down.circle.fill") }.tag(1)
                        NavigationStack { Gallery() }.tabItem { Label("媒体库",systemImage:"rectangle.stack.fill") }.tag(2)
                        NavigationStack { Preferences() }.tabItem { Label("设置",systemImage:"gearshape.fill") }.tag(3)
                    }.floatingTabs()
                }
            }
            .tint(palette[min(max(0,accent),palette.count-1)])
            .task(id:store.locked) {
                if !store.locked && phase == .active { await store.checkUpdate() }
            }
            .background { PlaybackHost(video:$store.video).allowsHitTesting(false) }
            .fullScreenCover(item:$store.reading) { CachedPicture(job:$0) }
            .sheet(item:$store.sharing) { ShareSheet(urls:$0.urls) }
            .sheet(item:$store.update) { UpdatePanel(release:$0) }
            .environmentObject(store)
            .preferredColorScheme(appearance == 0 ? nil : appearance == 1 ? .light : .dark)
            .privacySensitive()
            .blur(radius:phase == .inactive && lock ? 20 : 0)
            .onChange(of:phase,initial:true) { _,new in
                if new == .active {
                    if store.locked { store.unlockAutomatically() }
                    else { Task { await store.checkUpdate() } }
                }
                if new == .background { store.enteredBackground(); store.reading = nil; store.video = nil; store.save(); if lock { store.sharing = nil; store.locked = true } }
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
        } header: { Text("连接 Telegram") } footer: { Text("验证码和两步验证密码仅用于登录 Telegram。") }
        .onChange(of:store.auth) { _,_ in input = "" }
        .textInputAutocapitalization(.never).autocorrectionDisabled()
    }
}

struct LocalCover: View {
    let job: Job
    @EnvironmentObject var store: Store
    @State private var thumbnail = 0
    @State private var cover: UIImage?
    var body: some View {
        ZStack {
            Color.secondary.opacity(0.1)
            if job.cached == true { Thumbnail(file:thumbnail,symbol:job.media.kind == "视频" ? "play.fill" : "photo") }
            else if let cover { Image(uiImage:cover).resizable().scaledToFit() }
            else { Image(systemName:"doc.fill").font(.largeTitle) }
        }.task(id:job.id) {
            if job.cached == true {
                thumbnail = 0
                let message = try? await store.tg.call("getMessage",["chat_id":job.media.chat,"message_id":job.media.message])
                if let message, let media = Media(message), media.id == job.id, !Task.isCancelled { thumbnail = media.thumb }
                return
            }
            guard job.done else { return }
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
    @AppStorage("accent") var accent = 0
    @State private var group = ""
    @AppStorage("autoClean") var autoClean = true
    @AppStorage("cacheMB") var cacheMB = 20
    @State private var confirm = false
    var body: some View {
        List {
            if store.ready {
                NavigationLink { Profile() } label: {
                    HStack(spacing:14) {
                        Thumbnail(file:store.avatar,symbol:"person.fill").frame(width:60,height:60).clipShape(Circle())
                        VStack(alignment:.leading,spacing:5) {
                            Text(store.name).font(.title3.bold())
                            MembershipBadge()
                        }
                    }.padding(.vertical,8)
                }
            }
            else { NavigationLink { LoginScreen() } label: {
                Label { Text("登录 Telegram") } icon: { BrandMark(size:36).frame(width:26) }
            } }
            Section("下载与隐私") {
                NavigationLink { DownloadSettings() } label: { Label("下载与存储",systemImage:"slider.horizontal.3") }
                NavigationLink {
                    Form {
                        Toggle("应用锁",isOn:Binding(get:{ lock },set:{ value in store.identify { lock = value } }))
                        Text("返回后台时立即锁定。应用锁不会加密已导出的文件。").font(.footnote)
                        if lock { Button("立即锁定") { store.locked = true } }
                    }.navigationTitle("隐私与应用锁").canvas()
                } label: { Label("隐私与应用锁",systemImage:"lock.shield") }
                Link(destination:URL(string:UIApplication.openSettingsURLString)!) { Label("系统权限与通知",systemImage:"bell") }
            }
            Section("缩略图缓存") {
                Toggle(isOn:$autoClean) { Label("自动清理",systemImage:"photo.stack") }
                    .onChange(of:autoClean) { _,value in if value { store.trimSoon() } else { store.cleanup?.cancel() } }
                Picker(selection:$cacheMB) {
                    ForEach([10,20,50,100,200,500],id:\.self) { Text("\($0) MB") }
                } label: { Label("缓存上限",systemImage:"internaldrive") }
                .onChange(of:cacheMB) { _,_ in store.trimSoon() }
                Button { store.perform { try await store.trim(true) } } label: { Label("立即清理缩略图",systemImage:"trash") }.disabled(!store.ready)
            }
            Section("外观") {
                Picker(selection:$theme) { Text("跟随系统").tag(0); Text("浅色").tag(1); Text("深色").tag(2) } label: { Label("显示模式",systemImage:"circle.lefthalf.filled") }
                AccentPicker(accent:$accent)
            }
            Section("关于") {
                Button { Task { await store.checkUpdate(manual:true) } } label: {
                    HStack {
                        Label("软件更新",systemImage:"arrow.triangle.2.circlepath").foregroundStyle(.primary)
                        Spacer(); Text(store.updating ? "检查中" : "检查 · "+ReleaseInfo.current).font(.subheadline)
                    }
                }.disabled(store.updating)
                Link(destination:URL(string:"https://github.com/realjuemie/TG-Local-Releases")!) { Label("关于 TG Local",systemImage:"info.circle") }
            }
            if store.bundled.isEmpty {
                Section("连接配置") {
                    if store.ready {
                        TextField("验证群邀请链接",text:$group).textInputAutocapitalization(.never).autocorrectionDisabled()
                        Button("更新验证链接") {
                            store.perform { store.config["group"] = group; try Vault.save(store.config); try await store.verify() }
                        }.disabled(group.isEmpty)
                    } else {
                        Button("清除连接配置",role:.destructive) { store.perform { try Vault.save([:]); store.notice = "配置已清除，请重新启动应用" } }
                    }
                }
            }
            if store.ready { Button("退出 Telegram",role:.destructive) { confirm = true } }
        }.listSectionSpacing(16).environment(\.defaultMinListRowHeight,52).rhythm().page("设置").canvas().confirmationDialog("确定退出 Telegram？",isPresented:$confirm) {
            Button("退出登录",role:.destructive) { store.perform { try await store.tg.call("logOut") } }
        }
    }
}
private struct AccentPicker: View {
    @Binding var accent:Int
    var body: some View {
        VStack(alignment:.leading,spacing:8) {
            Text("主题色").font(.subheadline.weight(.medium)).foregroundStyle(Ink.muted)
            LazyVGrid(columns:Array(repeating:GridItem(.flexible(),spacing:4),count:4),spacing:4) {
                ForEach(palette.indices,id:\.self) { i in
                    Button { accent = i } label: {
                        Circle().fill(palette[i]).frame(width:29,height:29)
                            .overlay { if accent == i { Circle().stroke(Ink.ink,lineWidth:2).padding(-4) } }
                            .frame(width:44,height:44).contentShape(Circle())
                    }.buttonStyle(.plain)
                    .accessibilityLabel(["天空蓝","冰川青","孔雀青","薄荷绿","暖橙","玫瑰粉","紫罗兰","靛蓝"][i])
                    .accessibilityAddTraits(accent == i ? .isSelected : [])
                }
            }.animation(.easeOut(duration:0.16),value:accent).sensoryFeedback(.selection,trigger:accent)
        }.padding(.vertical,6)
    }
}

struct CachedPicture: View {
    let job: Job
    @Environment(\.dismiss) private var dismiss
    @State private var image: UIImage?
    @State private var failed = false
    var body: some View {
        ZStack {
            Color.black.ignoresSafeArea()
            if let image { Image(uiImage:image).resizable().scaledToFit() }
            else if failed { Text("图片暂时不可用").foregroundStyle(.white) }
            else { ProgressView() }
        }.overlay(alignment:.topTrailing) {
            Button { dismiss() } label: { Image(systemName:"xmark").padding(14).glassPanel(24) }.padding()
        }.preferredColorScheme(.dark).task {
            let path = job.url.path
            image = await Task.detached { UIImage(contentsOfFile:path) }.value
            failed = image == nil
        }
    }
}
