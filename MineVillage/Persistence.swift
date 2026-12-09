import Foundation
import SwiftData
import MineVillageCore

// Relationships are stored explicitly; the value model remains platform independent.
@Model final class VillageRecord {
    var id: UUID
    var day: Int
    var level: Int
    var wood: Int
    var stone: Int
    var food: Int
    var emeralds: Int
    var nextVillagerNumber: Int
    @Relationship(deleteRule: .cascade) var buildings: [BuildingRecord] = []
    @Relationship(deleteRule: .cascade) var villagers: [VillagerRecord] = []
    @Relationship(deleteRule: .cascade) var logs: [DayLogRecord] = []
    @Relationship(deleteRule: .cascade) var pendingEvent: PendingEventRecord?
    init(_ value: Village) throws {
        id = value.id; day = value.day; level = value.level
        wood = value.resources.wood; stone = value.resources.stone
        food = value.resources.food; emeralds = value.resources.emeralds
        nextVillagerNumber = value.nextVillagerNumber
        let storedBuildings = try value.buildings.map { try BuildingRecord($0) }
        buildings = storedBuildings
        villagers = try value.villagers.map { person in try VillagerRecord(person, building: storedBuildings.first { $0.id == person.buildingID }) }
        logs = try value.logs.map { try DayLogRecord($0) }
        if let event = value.pendingEvent { pendingEvent = PendingEventRecord(type: event.rawValue, day: value.day) }
    }
    func value() throws -> Village {
        var result = Village()
        result.id = id; result.day = day; result.level = level
        result.resources = Resources(wood,stone,food,emeralds)
        result.nextVillagerNumber = nextVillagerNumber
        result.buildings = try buildings.map { try JSONDecoder().decode(Building.self, from: $0.payload) }
        result.villagers = try villagers.map { try JSONDecoder().decode(Villager.self, from: $0.payload) }.sorted { $0.number < $1.number }
        result.logs = try logs.sorted { $0.day < $1.day }.map { try JSONDecoder().decode(DayLog.self, from: $0.payload) }
        if let pendingEvent { guard let kind = EventKind(rawValue:pendingEvent.type) else { throw GameError("Неизвестный тип события в сохранении") }; result.pendingEvent = kind }
        return result
    }
}
@Model final class BuildingRecord {
    var id: UUID
    var type: String
    var payload: Data
    init(_ value: Building) throws { id = value.id; type = value.type.rawValue; payload = try JSONEncoder().encode(value) }
}
@Model final class VillagerRecord {
    var id: UUID
    var name: String
    var payload: Data
    var building: BuildingRecord?
    init(_ value: Villager, building: BuildingRecord?) throws { id = value.id; name = value.name; payload = try JSONEncoder().encode(value); self.building = building }
}
@Model final class DayLogRecord {
    var id: UUID
    var day: Int
    var payload: Data
    init(_ value: DayLog) throws { id = value.id; day = value.day; payload = try JSONEncoder().encode(value) }
}
@Model final class PendingEventRecord {
    var type: String
    var day: Int
    init(type: String, day: Int) { self.type = type; self.day = day }
}
