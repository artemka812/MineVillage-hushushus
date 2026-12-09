import Foundation

public enum GameConfig {
    public static let startingResources = Resources(60,40,30,10)
    public static let housingPerHouse = 3
    public static let dailyFoodPerResident = 2
    public static let invitationCost = Resources(0,0,10,5)
    public static let farmerOutput = 8
    public static let lumberjackOutput = 6
    public static let minerOutput = 5
    public static let journalDays = 30
    public static let eventFrequency = 4 // One event in four days on average.
    public static func randomEvent() -> EventKind? {
        Int.random(in:0..<eventFrequency) == 0 ? EventKind.allCases.randomElement() : nil
    }
}

public enum BuildingType: String, Codable, CaseIterable, Identifiable, Sendable {
    case house, farm, sawmill, quarry, tower
    public var id: String { rawValue }
    public var title: String { switch self { case .house: return "Дом"; case .farm: return "Ферма"; case .sawmill: return "Лесопилка"; case .quarry: return "Каменоломня"; case .tower: return "Сторожевая башня" } }
    public var cost: Resources { switch self { case .house: return .init(20,10); case .farm: return .init(15,5); case .sawmill: return .init(20,5); case .quarry: return .init(15,20); case .tower: return .init(20,25,0,5) } }
    public var profession: Profession { switch self { case .house: return .none; case .farm: return .farmer; case .sawmill: return .lumberjack; case .quarry: return .miner; case .tower: return .guarding } }
}
public enum Profession: String, Codable, CaseIterable, Sendable {
    case none, farmer, lumberjack, miner, guarding
    public var title: String { switch self { case .none: return "Без профессии"; case .farmer: return "Фермер"; case .lumberjack: return "Лесоруб"; case .miner: return "Шахтёр"; case .guarding: return "Стражник" } }
}
public struct Resources: Codable, Equatable, Sendable {
    public var wood: Int; public var stone: Int; public var food: Int; public var emeralds: Int
    public init(_ wood: Int = 0, _ stone: Int = 0, _ food: Int = 0, _ emeralds: Int = 0) { self.wood = wood; self.stone = stone; self.food = food; self.emeralds = emeralds }
    public var description: String { "Дерево: \(wood)  Камень: \(stone)  Еда: \(food)  Изумруды: \(emeralds)" }
    public func covers(_ cost: Resources) -> Bool { wood >= cost.wood && stone >= cost.stone && food >= cost.food && emeralds >= cost.emeralds }
    public static func + (a: Self, b: Self) -> Self { .init(a.wood+b.wood,a.stone+b.stone,a.food+b.food,a.emeralds+b.emeralds) }
    public static func - (a: Self, b: Self) -> Self { .init(a.wood-b.wood,a.stone-b.stone,a.food-b.food,a.emeralds-b.emeralds) }
}
public struct Building: Codable, Identifiable, Sendable { public let id: UUID; public let type: BuildingType; public init(type: BuildingType) { id = UUID(); self.type = type } }
public struct Villager: Codable, Identifiable, Sendable { public let id: UUID; public let number: Int; public var buildingID: UUID?; public var name: String { "Житель \(number)" }; public init(number: Int) { id = UUID(); self.number = number } }
public struct DayLog: Codable, Identifiable, Sendable { public let id: UUID; public let day: Int; public let population: Int; public var resources: Resources; public var summary: String }
public enum EventKind: String, Codable, CaseIterable, Sendable { case harvest, trader, raid }
public enum Trade: String, CaseIterable, Identifiable, Sendable {
    case wood, stone, food, buyFood
    public var id: String { rawValue }
    public var title: String { switch self { case .wood: return "10 дерева → 2 изумруда"; case .stone: return "10 камня → 2 изумруда"; case .food: return "10 еды → 1 изумруд"; case .buyFood: return "3 изумруда → 10 еды" } }
    public var cost: Resources { switch self { case .wood: return .init(10); case .stone: return .init(0,10); case .food: return .init(0,0,10); case .buyFood: return .init(0,0,0,3) } }
    public var reward: Resources { switch self { case .wood,.stone: return .init(0,0,0,2); case .food: return .init(0,0,0,1); case .buyFood: return .init(0,0,10) } }
}
public struct GameError: LocalizedError { public let errorDescription: String?; public init(_ text: String) { errorDescription = text } }
public struct Village: Codable, Sendable {
    public var id = UUID()
    public var day = 1; public var level = 1
    public var resources = GameConfig.startingResources
    public var buildings = [Building(type: .house)]
    public var villagers = (1...3).map { Villager(number: $0) }
    public var logs: [DayLog] = []
    public var pendingEvent: EventKind?
    public var nextVillagerNumber = 4
    public init() {}
    public var capacity: Int { buildings.filter { $0.type == .house }.count * GameConfig.housingPerHouse }
    public func profession(of person: Villager) -> Profession { buildings.first { $0.id == person.buildingID }?.type.profession ?? .none }
    public var defense: Int { villagers.filter { profession(of: $0) == .guarding }.count }
    public var production: Resources {
        var result = Resources()
        for person in villagers { switch profession(of: person) { case .farmer: result.food += GameConfig.farmerOutput + level - 1; case .lumberjack: result.wood += GameConfig.lumberjackOutput + level - 1; case .miner: result.stone += GameConfig.minerOutput + level - 1; default: break } }
        return result
    }
    public func available(_ building: Building, for person: Villager) -> Bool { building.type != .house && !villagers.contains { $0.id != person.id && $0.buildingID == building.id } }
    private mutating func pay(_ cost: Resources) throws { guard resources.covers(cost) else { throw GameError("Недостаточно ресурсов. Нужно: \(cost.description)") }; resources = resources - cost }
    public mutating func build(_ type: BuildingType) throws { try pay(type.cost); buildings.append(Building(type: type)) }
    public mutating func assign(_ personID: UUID, buildingID: UUID?) throws {
        guard let index = villagers.firstIndex(where: { $0.id == personID }) else { throw GameError("Житель не найден") }
        if let buildingID { guard let building = buildings.first(where: { $0.id == buildingID }), available(building, for: villagers[index]) else { throw GameError("Рабочее место занято или недоступно") } }
        villagers[index].buildingID = buildingID
    }
    public mutating func invite() throws { guard villagers.count < capacity else { throw GameError("Нет места. Постройте дом.") }; try pay(GameConfig.invitationCost); villagers.append(Villager(number: nextVillagerNumber)); nextVillagerNumber += 1 }
    public mutating func trade(_ offer: Trade) throws { try pay(offer.cost); resources = resources + offer.reward }
    public var upgradeRequirement: String { level == 1 ? "6 жителей, 5 зданий и 10 изумрудов" : "9 жителей, 9 зданий и 20 изумрудов" }
    public var canUpgrade: Bool { level < 3 && villagers.count >= (level == 1 ? 6 : 9) && buildings.count >= (level == 1 ? 5 : 9) && resources.emeralds >= (level == 1 ? 10 : 20) }
    public mutating func upgrade() throws {
        guard level < 3 else { throw GameError("Достигнут максимальный уровень") }
        guard villagers.count >= (level == 1 ? 6 : 9), buildings.count >= (level == 1 ? 5 : 9) else { throw GameError("Нужно: \(upgradeRequirement)") }
        try pay(.init(0,0,0,level == 1 ? 10 : 20)); level += 1
    }
    @discardableResult public mutating func nextDay(event: EventKind? = nil) throws -> String {
        guard pendingEvent == nil else { throw GameError("Сначала ответьте торговцу") }
        let output = production; let consumption = villagers.count * GameConfig.dailyFoodPerResident
        resources = resources + output
        var summary = "Производство: \(output.description). Расход еды: \(consumption)."
        if resources.food < consumption {
            resources.food = 0
            if villagers.count > 1 { let victim = villagers.first(where: { $0.buildingID == nil }) ?? villagers.max(by: { $0.id.uuidString < $1.id.uuidString })!; villagers.removeAll { $0.id == victim.id }; summary += " Один житель покинул деревню из-за голода." }
        } else { resources.food -= consumption }
        day += 1
        switch event {
        case .harvest: resources.food += 10; summary += " Хороший урожай: +10 еды."
        case .trader: pendingEvent = .trader; summary += " Торговец предлагает 10 еды за 1 изумруд."
        case .raid: if defense >= 2 { resources.emeralds += 3; summary += " Набег отражён: +3 изумруда." } else { let food = min(10,resources.food); let wood = min(5,resources.wood); resources.food -= food; resources.wood -= wood; summary += " Набег: потеря \(food) еды и \(wood) дерева." }
        case nil: summary += " День прошёл спокойно."
        }
        logs.append(DayLog(id: UUID(), day: day, population: villagers.count, resources: resources, summary: summary)); logs = Array(logs.suffix(GameConfig.journalDays))
        return summary
    }
    public mutating func resolveTrader(buy: Bool) throws {
        guard pendingEvent == .trader else { throw GameError("Торговца нет") }
        if buy { try pay(.init(0,0,0,1)); resources.food += 10 }
        pendingEvent = nil
        if !logs.isEmpty { logs[logs.count-1].summary += buy ? " Сделка принята: +10 еды, −1 изумруд." : " От сделки отказались."; logs[logs.count-1].resources = resources }
    }
}
