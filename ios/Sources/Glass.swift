import SwiftUI

extension View {
    @ViewBuilder func primaryGlass() -> some View {
        if #available(iOS 26,*) { self.buttonStyle(.glassProminent).controlSize(.large) }
        else { self.buttonStyle(.borderedProminent).controlSize(.large).buttonBorderShape(.capsule) }
    }
    @ViewBuilder func glassPanel(_ radius:CGFloat = 25) -> some View {
        if #available(iOS 26,*) { self.glassEffect(.regular,in:.rect(cornerRadius:radius)) }
        else { self.background(.regularMaterial,in:RoundedRectangle(cornerRadius:radius)) }
    }
    @ViewBuilder func floatingTabs() -> some View {
        if #available(iOS 26,*) { self.tabBarMinimizeBehavior(.onScrollDown) }
        else { self }
    }
    func page(_ title:String) -> some View {
        self.navigationBarTitleDisplayMode(.inline).toolbar {
            ToolbarItem(placement:.topBarLeading) {
                HStack(spacing:10) {
                    Image(systemName:"paperplane.fill").font(.title2.bold()).foregroundStyle(.tint)
                    Text(title).font(.system(size:25,weight:.bold,design:.rounded)).lineLimit(1).minimumScaleFactor(0.82)
                }.frame(minHeight:44,alignment:.leading)
            }
        }
    }
    func canvas() -> some View {
        self.scrollContentBackground(.hidden).background {
            LinearGradient(colors:[Color.accentColor.opacity(0.13),Color(uiColor:.systemGroupedBackground),Color.accentColor.opacity(0.055)],startPoint:.topLeading,endPoint:.bottomTrailing).ignoresSafeArea()
        }
    }
}
struct AccountCards: View {
    @EnvironmentObject var store: Store
    var body: some View {
        HStack(spacing:12) {
            NavigationLink { Profile() } label: {
                VStack(spacing:6) {
                    Thumbnail(file:store.avatar,symbol:"person.fill").frame(width:48,height:48).clipShape(Circle())
                    Text(store.name).font(.headline)
                    Text(store.tier > 0 ? "已登录 · 已验证" : "已登录").font(.caption).foregroundStyle(.secondary)
                }.frame(maxWidth:.infinity,maxHeight:.infinity).padding(.vertical,14).glassPanel()
            }.buttonStyle(.plain)
            Button { store.perform { try await store.verify() } } label: {
                VStack(spacing:6) {
                    Image(systemName:store.tier > 0 ? "checkmark.shield.fill" : "shield.lefthalf.filled")
                        .font(.system(size:38)).frame(height:48).foregroundStyle(store.tier > 0 ? Color.green : Color.accentColor)
                    Text(store.checking ? "正在验证" : store.tier > 0 ? "授权验证成功" : "点击验证").font(.headline)
                    Text(store.status).font(.caption.bold()).foregroundStyle(store.tier == 2 ? Color.orange : Color.secondary)
                }.frame(maxWidth:.infinity,maxHeight:.infinity).padding(.vertical,14)
                    .overlay(alignment:.topTrailing) { Image(systemName:"arrow.clockwise").font(.caption).padding(12).foregroundStyle(.tint) }.glassPanel()
            }.buttonStyle(.plain).disabled(store.checking)
        }.fixedSize(horizontal:false,vertical:true).multilineTextAlignment(.center)
    }
}

struct Profile: View {
    @EnvironmentObject var store: Store
    var body: some View {
        List {
            VStack(spacing:10) {
                Thumbnail(file:store.avatar,symbol:"person.fill").frame(width:88,height:88).clipShape(Circle())
                Text(store.name).font(.title2.bold()); Text(store.status).foregroundStyle(.secondary)
            }.frame(maxWidth:.infinity).listRowBackground(Color.clear)
            LabeledContent("账号 ID") { Text(String(store.account)).textSelection(.enabled) }
            if let link = URL(string:store.config.str("group")) { Link("打开验证群",destination:link) }
            Button("刷新验证") { store.perform { try await store.verify() } }
        }.navigationTitle("我的账号").canvas()
    }
}

struct Home: View {
    @EnvironmentObject var store: Store
    @State private var links = ""
    @State private var sending = false
    @State private var login = false
    @State private var chats = false
    @State private var upgrade = false
    @State private var batch = false
    @FocusState private var focused: Bool
    var body: some View {
        ScrollView {
            VStack(alignment:.leading,spacing:20) {
                if store.ready { AccountCards() }
                else {
                    Button { login = true } label: {
                        HStack(spacing:14) {
                            Image(systemName:"paperplane.circle.fill").font(.system(size:46)).foregroundStyle(.tint)
                            VStack(alignment:.leading,spacing:4) {
                                Text("登录 Telegram").font(.headline)
                                Text("登录后开始下载").font(.subheadline).foregroundStyle(.secondary)
                            }
                            Spacer(); Image(systemName:"chevron.right").foregroundStyle(.secondary)
                        }.padding(18).glassPanel()
                    }.buttonStyle(.plain)
                }
                VStack(alignment:.leading,spacing:12) {
                    Label("选择下载来源",systemImage:"arrow.down.to.line").font(.subheadline.bold()).foregroundStyle(.tint)
                    HStack(spacing:10) {
                        Button { focused = true } label: {
                            Label("粘贴链接",systemImage:"link").frame(maxWidth:.infinity,minHeight:48)
                                .background(Color.accentColor.opacity(0.15),in:Capsule())
                        }
                        Button {
                            if !store.ready { login = true }
                            else if store.tier == 2 { chats = true }
                            else { upgrade = true }
                        } label: {
                            Label("群聊 / 机器人",systemImage:"person.2.fill").frame(maxWidth:.infinity,minHeight:48)
                                .foregroundStyle(store.tier == 2 ? Color.primary : Color.secondary).glassPanel(24)
                        }
                    }.font(.subheadline.weight(.semibold)).minimumScaleFactor(0.82)
                }
                VStack(alignment:.leading,spacing:14) {
                    HStack {
                        Text("粘贴 Telegram 链接").font(.headline)
                        Spacer()
                        Button { withAnimation { batch.toggle() } } label: {
                            Image(systemName:batch ? "list.bullet.circle.fill" : "list.bullet.circle").font(.title2)
                        }.accessibilityLabel("批量链接")
                    }
                    Text(batch ? "每行一条消息链接，最多 100 条。" : "支持频道、群组中的图片、视频和文件。").font(.subheadline).foregroundStyle(.secondary)
                    HStack(spacing:10) {
                        Image(systemName:"link.badge.plus").foregroundStyle(.secondary)
                        TextField("https://t.me/username/12345",text:$links,axis:.vertical).focused($focused)
                            .lineLimit(batch ? 4...9 : 1...4).keyboardType(batch ? .default : .URL).font(.subheadline)
                            .textInputAutocapitalization(.never).autocorrectionDisabled()
                        PasteButton(payloadType:String.self) { links = $0.joined(separator:"\n") }.labelStyle(.iconOnly)
                    }.padding(12).background(Color.accentColor.opacity(0.09),in:RoundedRectangle(cornerRadius:18))
                    Label("私密链接需当前账号有查看和保存权限。",systemImage:"info.circle.fill").font(.footnote).foregroundStyle(.secondary)
                    Button {
                        if !store.ready { login = true; return }
                        focused = false; sending = true
                        store.perform { defer { sending = false }; try await store.links(links); links = "" }
                    } label: {
                        Label(sending ? "正在解析" : "确认下载",systemImage:"arrow.down.to.line").frame(maxWidth:.infinity)
                    }.primaryGlass().disabled(links.trimmingCharacters(in:.whitespacesAndNewlines).isEmpty || sending)
                }.padding(18).background(Color(uiColor:.secondarySystemGroupedBackground),in:RoundedRectangle(cornerRadius:26))
            }.padding(.horizontal,20).padding(.top,12).padding(.bottom,24)
        }.scrollBounceBehavior(.basedOnSize).scrollDismissesKeyboard(.interactively).page("TG Local").canvas()
        .navigationDestination(isPresented:$login) { LoginScreen() }
        .navigationDestination(isPresented:$chats) { Chats() }
        .onChange(of:store.ready) { _,ready in if ready { login = false } else { chats = false } }
        .alert("高级会员功能",isPresented:$upgrade) {
            if let url = URL(string:store.config.str("group")) { Link("打开验证群",destination:url) }
            Button("知道了",role:.cancel) {}
        } message: { Text("群聊和机器人媒体浏览、批量下载仅限高级会员。请向验证群群主或管理员申请 TAG，再回首页刷新验证。") }
    }
}

struct LoginScreen: View {
    @EnvironmentObject var store: Store
    var body: some View {
        Form {
            VStack(spacing:12) {
                Image(systemName:"paperplane.fill").font(.system(size:48)).foregroundStyle(.tint).padding(22).glassPanel(44)
                Text("登录 Telegram").font(.title.bold())
                Text("使用当前账号访问自己的媒体").foregroundStyle(.secondary)
            }.frame(maxWidth:.infinity).listRowBackground(Color.clear)
            Setup()
        }.canvas().navigationBarTitleDisplayMode(.inline)
    }
}
struct CategoryStrip: View {
    let labels: [String]
    @Binding var current: String
    @Namespace private var indicator
    var body: some View {
        HStack(spacing:0) {
            ForEach(labels,id:\.self) { label in
                Button {
                    withAnimation(.snappy(duration:0.28)) { current = label }
                } label: {
                    Text(label).font(.system(size:labels.count > 4 ? 15 : 16,weight:.semibold))
                        .lineLimit(1).minimumScaleFactor(0.76).frame(maxWidth:.infinity,minHeight:44)
                        .foregroundStyle(current == label ? Color.accentColor : Color.secondary)
                        .background {
                            if current == label {
                                Capsule().fill(Color.accentColor.opacity(0.15)).matchedGeometryEffect(id:"selection",in:indicator)
                            }
                        }.contentShape(Capsule())
                }.buttonStyle(.plain).accessibilityAddTraits(current == label ? .isSelected : [])
            }
        }.padding(4).glassPanel(26).padding(.bottom,12)
    }
}
