import SwiftUI
import SwiftData
import MineVillageCore

@MainActor @Observable final class GameViewModel {
    var village = Village()
    var message: String?
    var loadFailed = false
    var showVictory = false
    private let container: ModelContainer
    init(container: ModelContainer) {
        self.container = container
        reload()
    }
    func reload() {
        do {
            let context = ModelContext(container)
            if let record = try context.fetch(FetchDescriptor<VillageRecord>()).first { village = try record.value() }
            else { try save(village) }
            loadFailed = false
        } catch { loadFailed = true; message = "Не удалось загрузить сохранение: \(error.localizedDescription). Повторите загрузку в настройках." }
    }
    private func save(_ value: Village) throws {
        let record = try VillageRecord(value)
        let context = ModelContext(container)
        context.autosaveEnabled = false
        do {
            for previous in try context.fetch(FetchDescriptor<VillageRecord>()) { context.delete(previous) }
            context.insert(record)
            try context.save()
        } catch { context.rollback(); throw error }
    }
    func act(_ operation: (inout Village) throws -> Void) {
        guard !loadFailed else { message = "Сначала восстановите загрузку в настройках."; return }
        var next = village
        do { try operation(&next); try save(next); showVictory = village.level < 3 && next.level == 3; village = next }
        catch { message = error.localizedDescription }
    }
    func advance() {
        // Summary alert prevents another tap until the player closes the result.
        guard message == nil else { return }
        let event = GameConfig.randomEvent()
        var summary = ""
        act { summary = try $0.nextDay(event: event) }
        if message == nil { message = summary }
    }
    func reset() {
        do { let initial = Village(); try save(initial); village = initial; loadFailed = false }
        catch { message = "Не удалось начать заново: \(error.localizedDescription)" }
    }
}

@main struct MineVillageApp: App {
    private let container: ModelContainer?
    private let startupError: String?
    init() {
        do { container = try ModelContainer(for: VillageRecord.self); startupError = nil }
        catch { container = nil; startupError = error.localizedDescription }
    }
    var body: some Scene { WindowGroup {
        if let container { RootView(model: GameViewModel(container: container)) }
        else { ContentUnavailableView("Не удалось открыть сохранение", systemImage: "externaldrive.badge.exclamationmark", description: Text(startupError ?? "Перезапустите приложение. Сохранение не удалено.")) }
    } }
}

struct RootView: View {
    @State var model: GameViewModel
    @State private var building = false
    @State private var selectedBuilding: BuildingType?
    @State private var settings = false
    @State private var resetConfirmation = false
    @State private var tradeConfirmation: Trade?
    private let background = Color(red: 0.055, green: 0.10, blue: 0.075)
    var body: some View {
        TabView {
            NavigationStack { villageView.navigationTitle("MineVillage").toolbar { Button("Настройки", systemImage: "gearshape") { settings = true } } }.tabItem { Label("Деревня",systemImage:"house.fill") }
            NavigationStack { residents.navigationTitle("Жители") }.tabItem { Label("Жители",systemImage:"person.2.fill") }
            NavigationStack { market.navigationTitle("Рынок") }.tabItem { Label("Рынок",systemImage:"basket.fill") }
            NavigationStack { statistics.navigationTitle("Статистика") }.tabItem { Label("Статистика",systemImage:"chart.bar.fill") }
        }
        .tint(.mint).preferredColorScheme(.dark)
        .sheet(isPresented: $building) { NavigationStack { construction.navigationTitle("Строительство").toolbar { Button("Готово") { building = false } } }
            .confirmationDialog("Подтвердите строительство",isPresented:Binding(get:{ selectedBuilding != nil },set:{ if !$0 { selectedBuilding = nil } }),titleVisibility:.visible) {
                if let type = selectedBuilding { Button("Построить: \(type.title)") { model.act { try $0.build(type) }; selectedBuilding = nil; if model.message == nil { building = false } } }
            }
            .alert("Действие не выполнено",isPresented:messageBinding(visible:building)) { Button("Понятно") { model.message = nil } } message: { Text(model.message ?? "") } }
        .sheet(isPresented: $settings) { NavigationStack { Form {
            Section("Как играть") { Text("Стройте здания, назначайте жителей на свободные места и завершайте день. Каждый житель съедает 2 еды. Приглашайте жителей и повышайте уровень. Цель — третий уровень деревни.") }
            Section("Сохранение") { Text("Прогресс сохраняется после каждого действия. Игра работает офлайн; время вне приложения не учитывается."); Button("Повторить загрузку") { model.reload() } }
            Button("Сбросить игру", role:.destructive) { resetConfirmation = true }
        }.navigationTitle("Настройки").toolbar { Button("Готово") { settings = false } }
        .confirmationDialog("Удалить прогресс и начать заново?",isPresented:$resetConfirmation,titleVisibility:.visible) { Button("Начать заново",role:.destructive) { model.reset() } }.alert("Сохранение",isPresented:messageBinding(visible:settings)) { Button("Понятно") { model.message = nil } } message: { Text(model.message ?? "") } } }
        .alert("MineVillage",isPresented:messageBinding(visible:!building && !settings)) { Button("Понятно") { model.message = nil } } message: { Text(model.message ?? "") }
        .alert("Деревня процветает!",isPresented:$model.showVictory) { Button("Продолжить игру") {} } message: { Text("Вы достигли третьего уровня. Можно продолжить развитие.") }
        .confirmationDialog("Подтвердите сделку",isPresented:Binding(get:{ tradeConfirmation != nil },set:{ if !$0 { tradeConfirmation = nil } }),titleVisibility:.visible) { if let trade = tradeConfirmation { Button(trade.title) { model.act { try $0.trade(trade) }; tradeConfirmation = nil } } }
    }
    private func messageBinding(visible: Bool) -> Binding<Bool> { Binding(get:{ visible && model.message != nil },set:{ if !$0 { model.message = nil } }) }
    private var resources: some View {
        LazyVGrid(columns:[GridItem(.flexible()),GridItem(.flexible())],alignment:.leading,spacing:12) {
            resource("Древесина",model.village.resources.wood,"tree.fill")
            resource("Камень",model.village.resources.stone,"mountain.2.fill")
            resource("Еда",model.village.resources.food,"carrot.fill")
            resource("Изумруды",model.village.resources.emeralds,"diamond.fill")
        }
    }
    private func resource(_ name:String,_ value:Int,_ icon:String) -> some View { VStack(alignment:.leading,spacing:8) { HStack { PixelResourceIcon(symbol:icon); Text(name).font(.caption).foregroundStyle(.mint) }; Text(value.formatted()).font(.title2.bold().monospacedDigit()) }.frame(maxWidth:.infinity,alignment:.leading).padding().background(background,in:RoundedRectangle(cornerRadius:8)).overlay(RoundedRectangle(cornerRadius:8).stroke(.mint.opacity(0.3))) }
    private var villageView: some View { ScrollView { VStack(alignment:.leading,spacing:20) {
        Text("День \(model.village.day) · Уровень \(model.village.level)").font(.title2.bold())
        resources
        Text("Жители: \(model.village.villagers.count)/\(model.village.capacity) · Защита: \(model.village.defense)")
        if model.village.day == 1 { Text("Постройте ферму и назначьте фермера во вкладке «Жители». Затем завершите день.").foregroundStyle(.secondary) }
        if model.village.pendingEvent == .trader { GroupBox("Странствующий торговец") { VStack { Text("10 еды за 1 изумруд"); Button("Купить") { model.act { try $0.resolveTrader(buy:true) } }.disabled(model.village.resources.emeralds < 1); Button("Отказаться") { model.act { try $0.resolveTrader(buy:false) } } } } }
        Button("Следующий день",systemImage:"sun.max.fill") { model.advance() }.buttonStyle(.borderedProminent).disabled(model.village.pendingEvent != nil || model.loadFailed)
        Button("Строить",systemImage:"hammer.fill") { building = true }.buttonStyle(.bordered)
        if model.village.level < 3 { Button("Повысить уровень") { model.act { try $0.upgrade() } }.disabled(!model.village.canUpgrade); Text("Нужно: \(model.village.upgradeRequirement)").font(.caption).foregroundStyle(.secondary) }
        Text("Постройки").font(.headline)
        ForEach(BuildingType.allCases) { type in HStack { Text(type.title); Spacer(); Text("\(model.village.buildings.filter { $0.type == type }.count)") } }
        Text("Журнал").font(.headline); logList
    }.padding() } }
    private var construction: some View { List(BuildingType.allCases) { type in VStack(alignment:.leading,spacing:10) {
        Text(type.title).font(.headline)
        Text(type == .house ? "+3 места для жителей" : "1 место: \(type.profession.title)")
        Text(type.cost.description).font(.caption)
        Text("Построено: \(model.village.buildings.filter { $0.type == type }.count)").font(.caption)
        Button("Построить") { selectedBuilding = type }.disabled(!model.village.resources.covers(type.cost))
        if !model.village.resources.covers(type.cost) { Text("Недостаточно ресурсов").foregroundStyle(.secondary) }
    }.padding(.vertical,6) } }
    private var residents: some View { List {
        Section { Text("Мест в домах: \(model.village.villagers.count)/\(model.village.capacity)"); Button("Пригласить: 10 еды + 5 изумрудов") { model.act { try $0.invite() } }.disabled(model.village.villagers.count >= model.village.capacity || !model.village.resources.covers(Resources(0,0,10,5))); if model.village.villagers.count >= model.village.capacity { Text("Постройте дом для новых жителей").font(.caption) } }
        ForEach(model.village.villagers) { person in Section(person.name) {
            Picker("Профессия",selection:Binding<UUID?>(get:{ person.buildingID },set:{ id in model.act { try $0.assign(person.id,buildingID:id) } })) {
                Text("Без профессии").tag(Optional<UUID>.none)
                ForEach(model.village.buildings.filter { model.village.available($0,for:person) }) { b in Text("\(b.type.profession.title) · \(b.id.uuidString.prefix(4))").tag(Optional(b.id)) }
            }
            Text("Потребление: 2 еды в день").font(.caption).foregroundStyle(.secondary)
        } }
    } }
    private var market: some View { List { Section { resources }; Section("Фиксированные сделки") { ForEach(Trade.allCases) { trade in VStack(alignment:.leading) { Button(trade.title) { tradeConfirmation = trade }.disabled(!model.village.resources.covers(trade.cost)); if !model.village.resources.covers(trade.cost) { Text("Недостаточно ресурсов").font(.caption).foregroundStyle(.secondary) } } } } } }
    private var statistics: some View { List {
        Section("Поселение") { Text("День: \(model.village.day), уровень: \(model.village.level)"); Text("Зданий: \(model.village.buildings.count)"); Text("Жителей: \(model.village.villagers.count)"); Text("Занято: \(model.village.villagers.filter { $0.buildingID != nil }.count)"); Text("Защита: \(model.village.defense)") }
        Section("Производство за день") { Text(model.village.production.description); Text("Расход еды: \(model.village.villagers.count * 2)") }
        Section("Запасы") { resources }; Section("Последние 30 дней") { logList }
    } }
    @ViewBuilder private var logList: some View { if model.village.logs.isEmpty { Text("Событий пока нет").foregroundStyle(.secondary) } else { ForEach(model.village.logs.reversed()) { log in VStack(alignment:.leading,spacing:6) { Text("День \(log.day)").font(.headline); Text(log.summary).font(.subheadline); Text("Жителей: \(log.population). \(log.resources.description)").font(.caption).foregroundStyle(.secondary) }.padding(.vertical,4) } } }
}

private struct PixelResourceIcon: View {
    let symbol: String
    private var pixels: [String] {
        switch symbol {
        case "tree.fill": return ["00011000","00122100","01222210","12222221","01222210","00033000","00033000","00333300"]
        case "mountain.2.fill": return ["00000000","00111100","01222210","12221221","12222221","12212221","01111110","00000000"]
        case "carrot.fill": return ["00011010","00012100","00111100","01222100","01221000","01210000","01100000","01000000"]
        default: return ["00011000","00122100","01222210","12222221","01222210","00122100","00011000","00000000"]
        }
    }
    private var palette: [Character: Color] {
        if symbol == "tree.fill" { return ["1":.init(red:0.16,green:0.35,blue:0.12),"2":.init(red:0.45,green:0.68,blue:0.24),"3":.init(red:0.60,green:0.38,blue:0.19)] }
        if symbol == "mountain.2.fill" { return ["1":.gray,"2":.init(white:0.75)] }
        if symbol == "carrot.fill" { return ["1":.init(red:0.85,green:0.44,blue:0.14),"2":.yellow] }
        return ["1":.init(red:0.12,green:0.48,blue:0.30),"2":.mint]
    }
    var body: some View {
        Canvas { context, size in
            for (row, line) in pixels.enumerated() {
                for (column, pixel) in line.enumerated() {
                    if let color = palette[pixel] { context.fill(Path(CGRect(x:CGFloat(column)*size.width/8,y:CGFloat(row)*size.height/8,width:size.width/8,height:size.height/8)),with:.color(color),style:FillStyle(antialiased:false)) }
                }
            }
        }.frame(width:24,height:24).accessibilityHidden(true)
    }
}
