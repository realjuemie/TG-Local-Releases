import SwiftUI

struct Thumbnail: View {
    @EnvironmentObject var store: Store
    let file: Int
    let symbol: String
    @State private var image: UIImage?
    var body: some View {
        ZStack {
            Color.accentColor.opacity(0.10)
            if let image { Image(uiImage:image).resizable().scaledToFit() }
            else { Image(systemName:symbol).foregroundStyle(Color.accentColor) }
        }.task(id:file) {
            image = nil
            guard file > 0 else { return }
            let result = try? await store.tg.call("downloadFile",["file_id":file,"priority":2,"synchronous":true])
            if let path = result?.obj("local").str("path"), !Task.isCancelled { image = UIImage(contentsOfFile:path); store.trimSoon() }
        }
    }
}

struct Chats: View {
    @EnvironmentObject var store: Store
    @State private var rows = [Chat]()
    @State private var type = "全部"
    @State private var query = ""
    @State private var count = 80
    @State private var busy = false
    @State private var error = ""
    @State private var refresh = UUID()
    var body: some View {
        List {
            FilterSection(labels:["全部","群聊","频道","私聊","机器人"],current:$type)
            Section {
                if busy { ProgressView() }
                if !error.isEmpty { Text(error).foregroundStyle(.secondary) }
                ForEach(rows.filter { type == "全部" || type == $0.category }) { row in
                    NavigationLink { Browser(chat:row) } label: {
                        HStack(spacing:12) {
                            Thumbnail(file:row.avatar,symbol:"person.fill").frame(width:48,height:48).clipShape(Circle())
                            VStack(alignment:.leading) {
                                Text(row.title).font(.headline)
                                Text(row.category).font(.caption).foregroundStyle(.secondary)
                            }
                        }
                    }
                }
                if !busy { Button("载入更多聊天") { count += 80 } }
            }.listSectionSeparator(.hidden)
        }
        .listStyle(.insetGrouped).listSectionSpacing(12)
        .rhythm().canvas().navigationTitle("选择聊天").navigationBarTitleDisplayMode(.inline).toolbar(.visible,for:.navigationBar)
        .searchable(text:$query,placement:.navigationBarDrawer(displayMode:.always),prompt:"名称或用户名")
        .refreshable { refresh = UUID() }
        .task(id:"\(query)-\(count)-\(refresh)") {
            busy = true; error = ""
            defer { if !Task.isCancelled { busy = false } }
            do {
                try await Task.sleep(for:.milliseconds(280))
                var ids = [Int]()
                if query.isEmpty {
                    for list in ["chatListMain","chatListArchive"] {
                        let args: JSON = ["chat_list":["@type":list],"limit":count]
                        _ = try? await store.tg.call("loadChats",args)
                        let result = try await store.tg.call("getChats",args)
                        ids += result["chat_ids"] as? [Int] ?? []
                    }
                } else {
                    for method in ["searchChats","searchChatsOnServer"] {
                        let result = try await store.tg.call(method,["query":query,"limit":count])
                        ids += result["chat_ids"] as? [Int] ?? []
                    }
                }
                var seen = Set<Int>()
                var result = [Chat]()
                for id in ids where seen.insert(id).inserted {
                    try Task.checkCancellation()
                    guard let c = try? await store.tg.call("getChat",["chat_id":id]) else { continue }
                    let t = c.obj("type")
                    var category = t["is_channel"] as? Bool == true ? "频道" : "群聊"
                    if t.type == "chatTypePrivate" {
                        let u = try? await store.tg.call("getUser",["user_id":t.num("user_id")])
                        category = u?.obj("type").type == "userTypeBot" ? "机器人" : "私聊"
                    } else if t.type == "chatTypeSecret" { continue }
                    result.append(Chat(id:id,title:c.str("title"),category:category,avatar:c.obj("photo").obj("small").num("id")))
                }
                try Task.checkCancellation()
                rows = result
                if rows.isEmpty { error = "未找到聊天，请刷新或重新搜索" }
            } catch { if !Task.isCancelled { self.error = error.localizedDescription } }
        }
    }
}

struct Browser: View {
    @EnvironmentObject var store: Store
    let chat: Chat
    @State private var rows = [Media]()
    @State private var selected = Set<String>()
    @State private var kind = "全部"
    @State private var query = ""
    @State private var cursor = 0
    @State private var token = UUID()
    @State private var busy = false
    @State private var sending = false
    @State private var message = ""
    @State private var more = true
    @State private var page = 0
    @State private var sort = "最新优先"
    @State private var minutes = 0
    @State private var megabytes = 0
    @State private var filterOpen = false
    @State private var date = Date()
    @State private var anchor = 0
    var visibleRows: [Media] {
        let matches = rows.filter { $0.seconds >= minutes*60 && $0.size >= megabytes*1048576 }
        switch sort {
        case "最早优先": return matches.sorted { $0.date < $1.date }
        case "文件最大": return matches.sorted { $0.size > $1.size }
        case "时长最长": return matches.sorted { $0.seconds > $1.seconds }
        default: return matches.sorted { $0.date > $1.date }
        }
    }
    var body: some View {
        ScrollView {
            CategoryStrip(labels:["全部","视频","图片","文件"],current:$kind).padding(.bottom,12)
            LazyVGrid(columns:Array(repeating:GridItem(.flexible(),spacing:Ink.gap),count:2),spacing:16) {
                ForEach(visibleRows) { m in
                    Button {
                        if !selected.insert(m.id).inserted { selected.remove(m.id) }
                    } label: {
                        VStack(alignment:.leading) {
                            Thumbnail(file:m.thumb,symbol:m.kind == "视频" ? "play.fill" : "doc.fill")
                                .frame(height:132).clipShape(Ink.tile)
                                .overlay(alignment:.topTrailing) {
                                    Image(systemName:selected.contains(m.id) ? "checkmark.circle.fill" : "circle")
                                        .font(.title2).foregroundStyle(.white,Color.accentColor).shadow(radius:3).padding(8)
                                }
                            Text(m.caption.isEmpty ? m.title : m.caption).font(.subheadline)
                            if let job = store.jobs.first(where:{$0.id == m.id}) { Text(job.cached == true ? "已缓存 · 长按查看" : job.done ? "已下载" : job.state).font(.caption.bold()).foregroundStyle(.tint) }
                            Text(m.detail).font(.caption).foregroundStyle(.secondary)
                        }
                    }.buttonStyle(.plain).contextMenu {
                        if let job = store.jobs.first(where:{$0.id == m.id && $0.cached == true}) { Button("打开缓存预览") { store.openCache(job) } }
                    }
                }
            }
            if !message.isEmpty { Text(message).foregroundStyle(.secondary) }
            if busy { ProgressView() }
            else if more { Button("加载更多") { page += 1 }.padding() }
        }.rhythm()
        .canvas().navigationTitle(chat.title).navigationBarTitleDisplayMode(.inline)
        .searchable(text:$query,prompt:"搜索消息")
        .sheet(isPresented:$filterOpen) {
            NavigationStack {
                Form {
                    Section("仅筛选已加载的媒体") {
                        Picker("排序",selection:$sort) { ForEach(["最新优先","最早优先","文件最大","时长最长"],id:\.self) { Text($0) } }
                        Stepper("最短 \(minutes) 分钟",value:$minutes,in:0...240)
                        Stepper("最小 \(megabytes) MB",value:$megabytes,in:0...5000,step:5)
                        Button("重置") { minutes = 0; megabytes = 0; sort = "最新优先"; anchor = 0; token = UUID() }
                    }
                    DatePicker("日期",selection:$date,in:...Date(),displayedComponents:.date)
                    Button("跳转到该日期") {
                        filterOpen = false
                        store.perform {
                            let end = Calendar.current.startOfDay(for:date).addingTimeInterval(86399)
                            let m = try await store.tg.call("getChatMessageByDate",["chat_id":chat.id,"date":Int(end.timeIntervalSince1970)])
                            anchor = m.num("id"); query = ""; token = UUID()
                        }
                    }
                }.navigationTitle("筛选媒体").toolbar { Button("完成") { filterOpen = false } }
            }.presentationDetents([.medium,.large])
        }
        .toolbar {
            Button { filterOpen = true } label: { Image(systemName:"line.3.horizontal.decrease") }
            Button { anchor = 0; token = UUID() } label: { Image(systemName:"arrow.clockwise") }
            Menu {
                Button("全选已显示") { selected = Set(visibleRows.map(\.id)) }
                Button("反选") { selected = Set(visibleRows.map(\.id)).subtracting(selected) }
                Button("取消选择") { selected.removeAll() }
            } label: { Image(systemName:"checkmark.circle") }
        }
        .safeAreaInset(edge:.bottom) {
            if !selected.isEmpty {
                Button("下载所选 \(selected.count) 项") {
                    sending = true
                    let snapshot = rows.filter { selected.contains($0.id) }
                    store.perform {
                        defer { sending = false }
                        try await store.enqueue(snapshot,premium:true)
                        selected.subtract(snapshot.map(\.id))
                    }
                }.buttonStyle(DownloadAction()).disabled(sending).padding(.horizontal,Ink.margin).padding(.vertical,10)
                    .transition(.opacity).sensoryFeedback(.selection,trigger:selected.count)
            }
        }
        .animation(.easeOut(duration:0.18),value:selected.isEmpty)
        .task(id:"\(kind)-\(query)-\(token)-\(page)") {
            await load()
        }
        .onChange(of:minutes) { _,_ in selected.removeAll() }
        .onChange(of:megabytes) { _,_ in selected.removeAll() }
        .onChange(of:kind) { _,_ in selected.removeAll() }
        .onChange(of:query) { _,_ in selected.removeAll() }
    }
    @State private var previousKey = ""
    @State private var previousPage = 0
    func load() async {
        let key = "\(kind)-\(query)-\(token)"
        let append = key == previousKey && page > previousPage
        busy = true; message = ""
        defer { if !Task.isCancelled { busy = false } }
        do {
            try await Task.sleep(for:.milliseconds(260))
            var start = append ? cursor : anchor
            var result: [Media] = append ? rows : []
            var seen = Set(result.map(\.id))
            let before = result.count
            let filter = ["视频":"Video","图片":"Photo","文件":"Document"][kind]
            for _ in 0..<8 {
                var args: JSON = ["chat_id":chat.id,"limit":60,"from_message_id":start,"query":query]
                if let filter { args["filter"] = ["@type":"searchMessagesFilter"+filter] }
                let history = filter == nil && query.isEmpty
                let response = try await store.tg.call(history ? "getChatHistory" : "searchChatMessages",args)
                try Task.checkCancellation()
                let messages = response["messages"] as? [JSON] ?? []
                for m in messages.compactMap(Media.init) where seen.insert(m.id).inserted { result.append(m) }
                let next = history ? (messages.last?.num("id") ?? 0) : response.num("next_from_message_id")
                if next == start || next == 0 { start = 0; break }
                start = next
                if result.count - before >= 20 { break }
            }
            rows = result; cursor = start; more = start != 0
            selected.formIntersection(seen)
            previousKey = key; previousPage = page
            if result.isEmpty { message = more ? "本段没有媒体，可继续加载" : "没有匹配的媒体" }
        } catch { if !Task.isCancelled { message = error.localizedDescription } }
    }
}
