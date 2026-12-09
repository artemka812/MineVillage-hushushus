import XCTest
@testable import MineVillageCore
final class GameTests: XCTestCase {
    func testStart() { let g = Village(); XCTAssertEqual(g.villagers.count,3); XCTAssertEqual(g.capacity,3); XCTAssertEqual(g.resources,Resources(60,40,30,10)) }
    func testFarmer() throws { var g = Village(); try g.build(.farm); try g.assign(g.villagers[0].id,buildingID:g.buildings.last!.id); try g.nextDay(); XCTAssertEqual(g.resources.food,32) }
    func testOccupiedSlot() throws { var g = Village(); try g.build(.farm); let id = g.buildings.last!.id; try g.assign(g.villagers[0].id,buildingID:id); XCTAssertThrowsError(try g.assign(g.villagers[1].id,buildingID:id)) }
    func testFailedTrade() { var g = Village(); g.resources = Resources(); XCTAssertThrowsError(try g.trade(.buyFood)); XCTAssertEqual(g.resources,Resources()) }
    func testStarvation() throws { var g = Village(); g.resources.food = 0; try g.nextDay(); XCTAssertEqual(g.villagers.count,2); XCTAssertEqual(g.resources.food,0) }
    func testTraderBlocksDayAndPersists() throws { var g = Village(); try g.nextDay(event:.trader); XCTAssertThrowsError(try g.nextDay()); let loaded = try JSONDecoder().decode(Village.self,from:JSONEncoder().encode(g)); XCTAssertEqual(loaded.pendingEvent,.trader); try g.resolveTrader(buy:true); XCTAssertNil(g.pendingEvent) }
    func testRaidClamps() throws { var g = Village(); g.resources = Resources(); try g.nextDay(event:.raid); XCTAssertEqual(g.resources,Resources()) }
    func testLogsAndPopulationFloor() throws { var g = Village(); g.resources = Resources(); for _ in 0..<40 { try g.nextDay() }; XCTAssertEqual(g.logs.count,30); XCTAssertEqual(g.villagers.count,1) }
    func testUpgradeRequirements() { var g = Village(); let before = g.resources; XCTAssertThrowsError(try g.upgrade()); XCTAssertEqual(g.resources,before) }
    func testGuardVictory() throws {
        var g = Village(); g.resources = Resources(500,500,500,500)
        try g.build(.tower); let first = g.buildings.last!.id
        try g.build(.tower); let second = g.buildings.last!.id
        try g.assign(g.villagers[0].id,buildingID:first); try g.assign(g.villagers[1].id,buildingID:second)
        let emeralds = g.resources.emeralds; try g.nextDay(event:.raid)
        XCTAssertEqual(g.resources.emeralds,emeralds+3)
    }
    func testLevelBonusAndVictory() throws {
        var g = Village(); g.resources = Resources(1000,1000,1000,1000)
        try g.build(.house); try g.build(.house); try g.build(.farm)
        try g.assign(g.villagers[0].id,buildingID:g.buildings.last!.id)
        for _ in 0..<3 { try g.invite() }; try g.build(.farm); try g.upgrade()
        XCTAssertEqual(g.production.food,9)
        for _ in 0..<3 { try g.invite() }; for _ in 0..<4 { try g.build(.farm) }; try g.upgrade()
        XCTAssertEqual(g.level,3); XCTAssertEqual(g.production.food,10)
        XCTAssertThrowsError(try g.upgrade())
    }
    func testHousingAndFailedBuild() {
        var g = Village(); XCTAssertThrowsError(try g.invite()); g.resources = Resources()
        XCTAssertThrowsError(try g.build(.farm)); XCTAssertEqual(g.buildings.count,1)
    }
    func testTraderCannotBuyWithoutEmeralds() throws {
        var g = Village(); g.resources.emeralds = 0; try g.nextDay(event:.trader)
        let food = g.resources.food
        XCTAssertThrowsError(try g.resolveTrader(buy:true))
        XCTAssertEqual(g.resources.food,food); XCTAssertEqual(g.pendingEvent,.trader)
        try g.resolveTrader(buy:false); XCTAssertNil(g.pendingEvent)
    }
    func testStarvationFreesAssignedWorkplace() throws {
        var g = Village(); g.resources = Resources(100,100,0,10)
        for person in g.villagers { try g.build(.sawmill); try g.assign(person.id,buildingID:g.buildings.last!.id) }
        let victim = g.villagers.max { $0.id.uuidString < $1.id.uuidString }!
        let buildingID = victim.buildingID!
        try g.nextDay()
        XCTAssertFalse(g.villagers.contains { $0.id == victim.id })
        XCTAssertFalse(g.villagers.contains { $0.buildingID == buildingID })
    }
}
