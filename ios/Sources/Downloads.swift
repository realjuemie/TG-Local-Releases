import SwiftUI
import QuickLook
import Network
import UserNotifications

struct DownloadSettings: View {
    @EnvironmentObject var store: Store
    @AppStorage("parallel") var parallel = 1
    @AppStorage("wifi") var wifi = false
    @AppStorage("retry") var retry = false
    @AppStorage("notify") var notify = false
    @AppStorage("privateNames") var privateNames = true
    @AppStorage("album") var album = false
    @AppStorage("groupBy") var groupBy = 0
    var body: some View {
        Form {
            Section("下载队列") {
                Stepper("同时下载 \(parallel) 项",value:$parallel,in:1...5).onChange(of:parallel) { _,_ in store.pump() }
                Toggle("仅 Wi-Fi 下载",isOn:$wifi).onChange(of:wifi) { _,_ in store.networkChanged() }
                Toggle("失败自动重试",isOn:$retry)
                Toggle("链接下载整个相册",isOn:$album)
            }
            Section("保存位置") {
                Picker("自动分类",selection:$groupBy) { Text("不分类").tag(0); Text("按聊天").tag(1); Text("按月份").tag(2) }
                Text("文件保存在应用内。通过媒体库分享菜单可导出到「文件」或相册。卸载前请导出重要文件。").font(.footnote).foregroundStyle(.secondary)
            }
            Section("通知") {
                Toggle("下载完成提醒",isOn:$notify).onChange(of:notify) { _,enabled in
                    if enabled { Task { notify = (try? await UNUserNotificationCenter.current().requestAuthorization(options:[.alert,.sound])) == true } }
                }
                Toggle("隐藏通知文件名",isOn:$privateNames)
            }
        }.navigationTitle("下载与存储").canvas()
    }
}

private struct HoldSelection: ViewModifier {
    @Environment(\.accessibilityReduceMotion) private var reduced
    @State private var pressing = false
    @State private var completed = false
    let selected: Bool
    let action: () -> Void

    func body(content:Content) -> some View {
        content
            .overlay {
                RoundedRectangle(cornerRadius:16,style:.continuous)
                    .fill(Color.accentColor.opacity(pressing ? 0.16 : selected ? 0.09 : 0))
                    .overlay {
                        if selected {
                            RoundedRectangle(cornerRadius:16,style:.continuous)
                                .strokeBorder(Color.accentColor.opacity(0.75),lineWidth:1.5)
                        }
                    }
                    .allowsHitTesting(false)
            }
            .scaleEffect(pressing && !reduced ? 0.97 : 1)
            .animation(reduced ? nil : .snappy(duration:0.2),value:pressing)
            .animation(.easeOut(duration:0.15),value:selected)
            .onLongPressGesture(minimumDuration:0.42,maximumDistance:10) {
                completed.toggle()
                action()
            } onPressingChanged: { pressing = $0 }
            .sensoryFeedback(.impact(weight:.light),trigger:completed)
            .accessibilityAction(named:"多选") { action() }
    }
}

private struct TaskMarker: View {
    let kind: String
    let selecting: Bool
    let selected: Bool
    @Environment(\.accessibilityReduceMotion) private var reduced

    var body: some View {
        ZStack {
            if selecting {
                Image(systemName:selected ? "checkmark.circle.fill" : "circle")
                    .font(.title2.weight(.medium))
                    .foregroundStyle(selected ? Color.accentColor : Ink.muted)
                    .contentTransition(.symbolEffect(.replace))
            } else {
                Image(systemName:kind == "视频" ? "play.fill" : kind == "图片" ? "photo.fill" : "doc.fill")
                    .foregroundStyle(.tint)
                    .frame(width:44,height:44)
                    .background(Color.accentColor.opacity(0.12),in:Circle())
            }
        }
        .frame(width:44,height:44)
        .animation(reduced ? nil : .snappy(duration:0.2),value:selecting)
        .accessibilityHidden(true)
    }
}

struct Jobs: View {
    @EnvironmentObject var store: Store
    @State private var filter = "全部"
    @State private var holdFeedback = false
    @State private var selected = Set<String>()
    @State private var confirm = false
    var list: [Job] { store.jobs.reversed().filter { $0.hidden != true && (filter == "全部" || $0.state == filter || (filter == "已完成" && $0.available) || (filter == "进行中" && !$0.available && $0.state != "失败")) } }
    func day(_ job:Job) -> Date { Calendar.current.startOfDay(for:job.created ?? Date(timeIntervalSince1970:Double(job.media.date))) }
    @State private var swipeID: String?
    func remove(_ files:Bool) {
        let targets = swipeID.map { Set([$0]) } ?? selected
        for job in store.jobs where targets.contains(job.id) {
            if job.available && !files {
                if let i = store.jobs.firstIndex(where:{$0.id == job.id}) { store.jobs[i].hidden = true }
            } else { store.remove(job) }
        }
        store.save(); selected.removeAll(); swipeID = nil
    }
    var body: some View {
        List {
            FilterSection(labels:["全部","进行中","已完成","失败"],current:$filter)
            if list.isEmpty { ContentUnavailableView("暂无下载任务",systemImage:"arrow.down.circle",description:Text("从首页粘贴链接或选择聊天媒体")).listRowBackground(Color.clear).listRowSeparator(.hidden) }
            let grouped = Dictionary(grouping:list,by:day)
            ForEach(grouped.keys.sorted(by:>),id:\.self) { date in
                Section(Calendar.current.isDateInToday(date) ? "今天" : date.formatted(date:.abbreviated,time:.omitted)) {
                    ForEach(grouped[date] ?? []) { job in
                        HStack(spacing:12) {
                            TaskMarker(kind:job.media.kind,selecting:!selected.isEmpty,selected:selected.contains(job.id))
                            VStack(alignment:.leading,spacing:6) {
                                Text(job.media.title).font(.subheadline.weight(.semibold))
                                Text(job.state+" · "+job.media.detail).font(.caption).foregroundStyle(.secondary)
                                if !job.error.isEmpty { Text(job.error).font(.caption).foregroundStyle(.red) }
                                if job.state == "下载中" {
                                    ProgressView(value:Double(job.bytes),total:Double(max(1,job.media.size,job.bytes)))
                                    Text(ByteCountFormatter.string(fromByteCount:Int64(store.speeds[job.id] ?? 0),countStyle:.file)+"/s").font(.caption.monospacedDigit())
                                }
                            }
                            Spacer()
                            if selected.isEmpty {
                                if job.available { Image(systemName:"chevron.right").foregroundStyle(.secondary) }
                                else if ["已暂停","失败"].contains(job.state) { Button("继续") { store.resume(job.id) } }
                                else { Button("暂停") { store.pause(job.id) } }
                            }
                        }.buttonStyle(.borderless).contentShape(Rectangle())
                        .onTapGesture {
                            if !selected.isEmpty { if !selected.insert(job.id).inserted { selected.remove(job.id) } }
                            else if job.available { store.focusID = job.id; store.tab = 2 }
                        }
                        // Do not draw a pressed overlay: List owns the entire swipe transition.
                        .onLongPressGesture(minimumDuration:0.42,maximumDistance:8) {
                            if selected.insert(job.id).inserted { holdFeedback.toggle() }
                        }
                        .accessibilityAction(named:"多选") { selected.insert(job.id) }
                        .accessibilityAddTraits(selected.contains(job.id) ? .isSelected : [])
                        .listRowBackground(
                            Ink.paper.overlay {
                                if selected.contains(job.id) { Color.accentColor.opacity(0.10) }
                            }
                        )
                        .swipeActions(edge:.trailing,allowsFullSwipe:false) {
                            if selected.isEmpty {
                                Button {
                                    swipeID = job.id
                                    confirm = true
                                } label: { Image(systemName:"trash.fill") }
                                .tint(.red).accessibilityLabel("删除任务")
                            }
                        }
                    }
                }
            }
        }.listStyle(.insetGrouped).listSectionSpacing(12).rhythm().onChange(of:filter) { _,_ in selected.removeAll() }
        .sensoryFeedback(.impact(weight:.light),trigger:holdFeedback)
        .page("任务") {
            Menu {
                Button("全部暂停") { for job in store.jobs where ["等待中","下载中"].contains(job.state) { store.pause(job.id) } }
                Button("全部继续") { store.perform {
                    try await store.verify()
                    for i in store.jobs.indices where store.jobs[i].state == "已暂停" && (store.jobs[i].premium != true || store.tier == 2) { store.jobs[i].state = "等待中" }
                    store.pump()
                } }
                Button("全选") { selected = Set(list.map(\.id)) }
            } label: {
                Image(systemName:"ellipsis").font(.headline).frame(width:44,height:44)
                    .background(Ink.paper,in:Circle())
            }.accessibilityLabel("任务操作")
        }.canvas()
        .safeAreaInset(edge:.bottom) {
            if !selected.isEmpty {
                HStack { Button("取消") { selected.removeAll() }; Spacer(); Button("删除 \(selected.count) 项",role:.destructive) { swipeID = nil; confirm = true } }.padding().glassPanel().padding()
            }
        }
        .confirmationDialog("删除所选任务？",isPresented:$confirm,titleVisibility:.visible) {
            Button("只删除任务，保留媒体库文件") { remove(false) }
            Button("同时删除本地文件",role:.destructive) { remove(true) }
            Button("取消",role:.cancel) { swipeID = nil }
        }
    }
}

struct Gallery: View {
    @EnvironmentObject var store: Store
    @AppStorage("columns") var columns = 2
    @State private var search = ""
    @State private var searching = false
    @FocusState private var searchFocus: Bool
    @State private var kind = "全部"
    @State private var preview: URL?
    @State private var selected = Set<String>()
    @State private var choosing = false
    @State private var confirm = false
    @State private var highlight: String?
    @State private var video: Job?
    @Environment(\.accessibilityReduceMotion) private var reduced
    var items: [Job] { store.jobs.reversed().filter { $0.available && (kind == "全部" || $0.media.kind == kind) && (search.isEmpty || $0.media.title.localizedCaseInsensitiveContains(search)) } }
    var body: some View {
        ScrollViewReader { proxy in
            ScrollView {
                CategoryStrip(labels:["全部","视频","图片","文件"],current:$kind).padding(.bottom,12)
                if items.isEmpty { ContentUnavailableView("暂无媒体",systemImage:"photo.stack") }
                LazyVGrid(columns:Array(repeating:GridItem(.flexible(),spacing:Ink.gap),count:columns),spacing:Ink.gap) {
                    ForEach(items) { job in tile(job).id(job.id) }
                }.animation(reduced ? nil : .snappy(duration:0.26),value:columns).padding(.bottom,84)
            }.rhythm()
            .task(id:store.focusID) {
                guard let id = store.focusID else { return }
                search = ""; kind = "全部"
                try? await Task.sleep(for:.milliseconds(160))
                guard !Task.isCancelled else { return }
                withAnimation { proxy.scrollTo(id,anchor:.center); highlight = id }
                try? await Task.sleep(for:.seconds(1.2))
                withAnimation { highlight = nil }
                if store.focusID == id { store.focusID = nil }
            }
        }.safeAreaInset(edge:.top,spacing:0) {
            if searching {
                HStack(spacing:10) {
                    Image(systemName:"magnifyingglass").foregroundStyle(Ink.muted)
                    TextField("搜索文件名",text:$search).focused($searchFocus)
                        .autocorrectionDisabled().submitLabel(.search)
                        .onAppear { searchFocus = true }
                    if !search.isEmpty {
                        Button { search = "" } label: {
                            Image(systemName:"xmark.circle.fill").frame(width:44,height:44)
                        }.accessibilityLabel("清空搜索")
                    }
                }.padding(.leading,16).frame(minHeight:46).background(Ink.paper,in:Capsule())
                    .padding(.horizontal,Ink.margin).padding(.bottom,8).background(Ink.canvas)
            }
        }.page("媒体库") {
            Button {
                if searching { searchFocus = false; search = "" }
                withAnimation(reduced ? nil : .easeOut(duration:0.18)) { searching.toggle() }
            } label: {
                Image(systemName:searching ? "xmark" : "magnifyingglass").font(.headline)
                    .frame(width:44,height:44).background(Ink.paper,in:Circle())
            }.accessibilityLabel(searching ? "关闭搜索" : "搜索文件名")
        }.canvas()
        .overlay(alignment:.bottomTrailing) {
            HStack(spacing:12) {
                if choosing {
                    Button("取消") { selected.removeAll(); choosing = false }
                    Button("全选") { selected = Set(items.map(\.id)) }
                    Button { store.share(items.filter { selected.contains($0.id) }) } label: {
                        if store.preparingShare { ProgressView() } else { Image(systemName:"square.and.arrow.up").frame(width:44,height:44) }
                    }.accessibilityLabel("分享所选").disabled(selected.isEmpty || store.preparingShare)
                    Button("删除 \(selected.count)",role:.destructive) { confirm = true }.disabled(selected.isEmpty)
                } else {
                    Button { columns = columns == 2 ? 1 : 2 } label: { Image(systemName:columns == 2 ? "rectangle.grid.1x2" : "square.grid.2x2") }.accessibilityLabel("切换布局")
                    Button { choosing = true } label: { Image(systemName:"checkmark.circle") }.accessibilityLabel("多选")
                }
            }.font(.subheadline.bold()).padding(.horizontal,16).frame(minHeight:52).glassPanel(26).padding()
        }
        .onChange(of:kind) { _,_ in selected.removeAll() }
        .onChange(of:search) { _,_ in selected.removeAll() }
        .quickLookPreview($preview)
        .animation(reduced ? nil : .snappy(duration:0.22),value:choosing)
        .confirmationDialog("播放方式",isPresented:Binding(get:{video != nil},set:{if !$0 { video = nil }}),presenting:video) { job in
            Button("应用内播放") { store.video = job }
            Button("系统预览") { preview = job.url }
        }
        .confirmationDialog("删除本地文件和记录？",isPresented:$confirm,titleVisibility:.visible) {
            Button("删除 \(selected.count) 项",role:.destructive) {
                for job in items where selected.contains(job.id) { store.remove(job) }
                selected.removeAll(); choosing = false
            }
            Button("取消",role:.cancel) { if !choosing { selected.removeAll() } }
        }
    }
    func tile(_ job:Job) -> some View {
        VStack(alignment:.leading,spacing:8) {
            LocalCover(job:job).frame(height:columns == 2 ? 145 : 225)
                .overlay(alignment:.topTrailing) {
                    Button {
                        if choosing { toggle(job) } else { selected = [job.id]; confirm = true }
                    } label: {
                        Image(systemName:choosing ? (selected.contains(job.id) ? "checkmark.circle.fill":"circle") : "trash")
                            .padding(10).glassPanel(20)
                    }.padding(6)
                }
            Text(job.media.title).font(.subheadline.weight(.semibold)).padding(.horizontal,10)
            HStack {
                Text(job.cached == true ? "已缓存 · "+job.media.detail : job.media.detail).font(.caption).foregroundStyle(Ink.muted)
                Spacer(minLength:0)
                if !choosing {
                    Button { store.share([job]) } label: {
                        Image(systemName:"square.and.arrow.up").frame(width:44,height:44)
                    }.buttonStyle(.borderless).accessibilityLabel("分享").disabled(store.preparingShare)
                }
            }.padding(.leading,10).padding(.bottom,6)
        }.background(Ink.paper,in:Ink.tile)
        .clipShape(Ink.tile).overlay { if highlight == job.id { Ink.tile.stroke(Color.accentColor,lineWidth:3) } }
        .onTapGesture { if choosing { toggle(job) } else if job.cached == true { store.openCache(job) } else if job.media.kind == "视频" { video = job } else { preview = job.url } }
        .modifier(HoldSelection(selected:choosing && selected.contains(job.id)) { choosing = true; selected.insert(job.id) })
    }
    func toggle(_ job:Job) { if !selected.insert(job.id).inserted { selected.remove(job.id) } }
}
