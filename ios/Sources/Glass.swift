import SwiftUI

struct BrandMark: View {
    private static let artwork: UIImage = {
        if let path = Bundle.main.path(forResource:"Icon",ofType:"png"),
           let image = UIImage(contentsOfFile:path) { return image }
        return UIImage(systemName:"paperplane.fill") ?? UIImage()
    }()
    let size: CGFloat
    var body: some View {
        Image(uiImage:Self.artwork).renderingMode(.original).resizable().scaledToFit()
            .frame(width:size,height:size).accessibilityHidden(true)
    }
}

private struct PageHeading: View {
    let title: String
    var body: some View {
        HStack(spacing:8) {
            BrandMark(size:40).fixedSize().layoutPriority(1)
            Text(title).font(Ink.heading).foregroundStyle(Ink.ink)
                .lineLimit(1).minimumScaleFactor(0.8)
        }.frame(minHeight:44).accessibilityAddTraits(.isHeader)
    }
}

extension View {
    @ViewBuilder func primaryGlass() -> some View {
        if #available(iOS 26,*) { self.buttonStyle(.glassProminent).controlSize(.large) }
        else { self.buttonStyle(.borderedProminent).controlSize(.large).buttonBorderShape(.capsule) }
    }
    @ViewBuilder func glassPanel(_ radius:CGFloat = 22) -> some View {
        if #available(iOS 26,*) { self.glassEffect(.regular,in:.rect(cornerRadius:radius)) }
        else { self.background(.regularMaterial,in:RoundedRectangle(cornerRadius:radius)) }
    }
    @ViewBuilder func floatingTabs() -> some View {
        if #available(iOS 26,*) { self.tabBarMinimizeBehavior(.onScrollDown) }
        else { self }
    }
    func page(_ title:String) -> some View {
        page(title) { EmptyView() }
    }

    func page<Actions:View>(_ title:String, @ViewBuilder actions:() -> Actions) -> some View {
        VStack(spacing:0) {
            HStack(spacing:8) {
                PageHeading(title:title)
                Spacer(minLength:0)
                actions()
            }
            .padding(.horizontal,Ink.margin)
            .padding(.vertical,6)
            self
        }
        .navigationTitle(title)
        .navigationBarTitleDisplayMode(.inline)
        .toolbar(.hidden,for:.navigationBar)
    }
    func canvas() -> some View {
        self.scrollContentBackground(.hidden).background(Ink.canvas.ignoresSafeArea())
    }
}
struct MembershipBadge: View {
    @EnvironmentObject private var store: Store
    private var color: Color {
        if store.checking { return Ink.muted }
        return store.tier == 2 ? Ink.gold : store.tier == 1 ? Ink.member : Ink.muted
    }
    var body: some View {
        HStack(alignment:.center,spacing:5) {
            Image(systemName:store.tier > 0 && !store.checking ? "checkmark.shield.fill" : "shield")
                .imageScale(.small).accessibilityHidden(true)
            Text(store.status).fixedSize(horizontal:false,vertical:true)
        }
        .font(.caption.bold()).foregroundStyle(color)
        .padding(.horizontal,10).padding(.vertical,5)
        .background(color.opacity(0.12),in:Capsule())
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
                }.frame(maxWidth:.infinity,maxHeight:.infinity).padding(.vertical,14).background(Ink.paper,in:Ink.card)
            }.buttonStyle(.plain)
            Button { store.perform { try await store.verify() } } label: {
                VStack(spacing:6) {
                    Image(systemName:store.tier > 0 ? "checkmark.shield.fill" : "shield.lefthalf.filled")
                        .font(.system(size:38)).frame(height:48).foregroundStyle(store.tier > 0 ? Color.green : Color.accentColor)
                    Text(store.checking ? "授权验证" : store.tier > 0 ? "已验证" : "点击验证").font(.headline)
                    MembershipBadge()
                }.frame(maxWidth:.infinity,maxHeight:.infinity).padding(.vertical,14)
                    .overlay(alignment:.topTrailing) { Image(systemName:"arrow.clockwise").font(.caption).padding(10).foregroundStyle(.tint) }.background(Ink.paper,in:Ink.card)
            }.buttonStyle(.plain).disabled(store.checking)
        }.fixedSize(horizontal:false,vertical:true).multilineTextAlignment(.center)
    }
}

// A transparent row in the same section as ordinary cells steals their top corners.
private struct ClearSection<Content: View>: View {
    @ViewBuilder let content: () -> Content
    var body: some View {
        Section {
            content()
                .listRowBackground(Color.clear)
                .listRowSeparator(.hidden)
                .listRowInsets(EdgeInsets())
        }.listSectionSeparator(.hidden)
    }
}

struct FilterSection: View {
    let labels: [String]
    @Binding var current: String
    var body: some View {
        ClearSection {
            CategoryStrip(labels:labels,current:$current)
        }
    }
}

struct Profile: View {
    @EnvironmentObject var store: Store
    var body: some View {
        List {
            ClearSection {
                VStack(spacing:10) {
                    Thumbnail(file:store.avatar,symbol:"person.fill").frame(width:88,height:88).clipShape(Circle())
                    Text(store.name).font(.title2.bold()); MembershipBadge()
                }.frame(maxWidth:.infinity).padding(.vertical,12)
            }
            Section {
                LabeledContent("账号 ID") { Text(String(store.account)).textSelection(.enabled) }
                if let link = URL(string:store.config.str("group")) { Link("打开验证群",destination:link) }
                Button("刷新验证") { store.perform { try await store.verify() } }
            }
        }.listStyle(.insetGrouped).navigationTitle("我的账号").canvas()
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
    @Environment(\.accessibilityReduceMotion) private var reduced
    @FocusState private var focused: Bool
    var body: some View {
        ScrollView {
            VStack(alignment:.leading,spacing:16) {
                if store.ready { AccountCards() }
                else {
                    Button { login = true } label: {
                        HStack(spacing:14) {
                            BrandMark(size:60).frame(width:44)
                            VStack(alignment:.leading,spacing:4) {
                                Text("登录 Telegram").font(.headline)
                                Text("登录后开始下载").font(.subheadline).foregroundStyle(.secondary)
                            }
                            Spacer(); Image(systemName:"chevron.right").foregroundStyle(.secondary)
                        }.padding(18).background(Ink.paper,in:Ink.card)
                    }.buttonStyle(.plain)
                }
                VStack(alignment:.leading,spacing:12) {
                    Text("下载来源").font(.headline).padding(.leading,4)
                    HStack(spacing:10) {
                        Button { focused = true } label: {
                            Label("粘贴链接",systemImage:"link").frame(maxWidth:.infinity,minHeight:48)
                                .background(Ink.ink,in:Capsule()).foregroundStyle(Ink.inverse)
                        }
                        Button {
                            if !store.ready { login = true }
                            else if store.tier == 2 { chats = true }
                            else { upgrade = true }
                        } label: {
                            Label("群聊 / 机器人",systemImage:"person.2.fill").frame(maxWidth:.infinity,minHeight:48)
                                .foregroundStyle(store.tier == 2 ? Color.primary : Color.secondary).background(Ink.paper,in:Capsule())
                        }
                    }.font(.subheadline.weight(.semibold)).minimumScaleFactor(0.82)
                }
                VStack(alignment:.leading,spacing:14) {
                    HStack {
                        Text(batch ? "批量下载" : "Telegram 链接").font(.title3.weight(.semibold))
                        Spacer()
                        Button { withAnimation(reduced ? nil : .snappy(duration:0.26)) { batch.toggle() } } label: {
                            Label(batch ? "单条" : "批量",systemImage:"list.bullet").font(.subheadline.weight(.medium)).frame(minHeight:44)
                        }.accessibilityLabel("批量链接")
                    }
                    Text(batch ? "每行一条消息链接，最多 100 条。" : "粘贴消息链接，下载图片、视频或文件。").font(.subheadline).foregroundStyle(.secondary)
                    HStack(spacing:10) {
                        Image(systemName:"link.badge.plus").foregroundStyle(.secondary)
                        TextField("https://t.me/username/12345",text:$links,axis:.vertical).focused($focused)
                            .lineLimit(batch ? 4...9 : 1...4).keyboardType(batch ? .default : .URL).font(.subheadline)
                            .textInputAutocapitalization(.never).autocorrectionDisabled()
                        PasteButton(payloadType:String.self) { links = $0.joined(separator:"\n") }.labelStyle(.iconOnly)
                    }.padding(12).background(Ink.canvas,in:RoundedRectangle(cornerRadius:16))
                    .overlay { if focused { RoundedRectangle(cornerRadius:16).stroke(.tint,lineWidth:1.5) } }
                    Label("私密链接需有访问权限。",systemImage:"info.circle.fill").font(.footnote).foregroundStyle(.secondary)
                    Button {
                        if !store.ready { login = true; return }
                        focused = false; sending = true
                        store.perform { defer { sending = false }; try await store.links(links); links = "" }
                    } label: {
                        Label(sending ? "正在解析" : "确认下载",systemImage:"arrow.down.to.line").frame(maxWidth:.infinity)
                    }.buttonStyle(DownloadAction()).disabled(links.trimmingCharacters(in:.whitespacesAndNewlines).isEmpty || sending)
                }.padding(.horizontal,16).padding(.bottom,18).padding(.top,8).background(Ink.paper,in:Ink.plate)
            }.frame(maxWidth:640).padding(.horizontal,Ink.margin).padding(.top,12).padding(.bottom,24)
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
            ClearSection {
                VStack(spacing:12) {
                BrandMark(size:88)
                    Text("登录 Telegram").font(.title.bold())
                    Text("使用当前账号访问自己的媒体").foregroundStyle(.secondary)
                }.frame(maxWidth:.infinity).padding(.vertical,12)
            }
            Setup()
        }.canvas().navigationBarTitleDisplayMode(.inline)
    }
}
struct CategoryStrip: View {
    let labels: [String]
    @Binding var current: String
    @Environment(\.accessibilityReduceMotion) private var reduced
    @Namespace private var indicator
    var body: some View {
        HStack(spacing:0) {
            ForEach(labels,id:\.self) { label in
                Button {
                    withAnimation(reduced ? nil : .snappy(duration:0.28)) { current = label }
                } label: {
                    Text(label).font(.system(size:labels.count > 4 ? 15 : 16,weight:.semibold))
                        .lineLimit(1).minimumScaleFactor(0.76).frame(maxWidth:.infinity,minHeight:44)
                        .foregroundStyle(current == label ? Ink.ink : Ink.muted)
                        .background {
                            if current == label {
                                Capsule().fill(Ink.well).matchedGeometryEffect(id:"selection",in:indicator)
                            }
                        }.contentShape(Capsule())
                }.buttonStyle(.plain).accessibilityAddTraits(current == label ? .isSelected : [])
            }
        }.padding(4).background(Ink.paper,in:Capsule()).clipShape(Capsule())
    }
}
