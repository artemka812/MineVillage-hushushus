package com.minevillage.app

import org.junit.Assert.*
import org.junit.Test

class GameTest {
    private fun rich() = Village(resources = Resources(1000, 1000, 1000, 1000))
    private fun withWorker(game: Village, type: BuildingType, number: Int = 1): Village {
        val built = game.build(type)
        return built.assign(built.villagers.first { it.number == number }.id, built.buildings.last().id)
    }
    private fun rejected(block: () -> Unit) { assertThrows(IllegalArgumentException::class.java, block) }

    @Test fun initialVillage() {
        val game = Village().validate()
        assertEquals(1, game.day); assertEquals(1, game.level)
        assertEquals(3, game.capacity); assertEquals(3, game.villagers.size)
        assertEquals(Resources(60, 40, 30, 10), game.resources)
        assertEquals(0, game.employed)
    }
    @Test fun buildPaysExactlyOnce() {
        val game = Village().build(BuildingType.FARM)
        assertEquals(Resources(45, 35, 30, 10), game.resources)
        assertEquals(2, game.buildings.size)
    }
    @Test fun failedActionsKeepOriginalState() {
        val game = Village(resources = Resources())
        rejected { game.build(BuildingType.TOWER) }; rejected { game.trade(Trade.BUY_FOOD) }; rejected { game.upgrade() }
        assertEquals(Resources(), game.resources); assertEquals(1, game.buildings.size)
    }
    @Test fun workplaceCannotBeShared() {
        val game = withWorker(Village(), BuildingType.FARM)
        rejected { game.assign(game.villagers[1].id, game.buildings.last().id) }
        assertEquals(1, game.employed)
    }
    @Test fun houseIsNotAWorkplace() {
        val game = Village()
        rejected { game.assign(game.villagers.first().id, game.buildings.first().id) }
    }
    @Test fun reassignmentReleasesPreviousJob() {
        val game = withWorker(rich(), BuildingType.FARM).build(BuildingType.SAWMILL)
        val next = game.assign(game.villagers.first().id, game.buildings.last().id)
        assertEquals(Resources(wood = 6), next.production)
        assertTrue(next.available(next.buildings[1], next.villagers[1]))
    }
    @Test fun clearProfessionStopsProduction() {
        val game = withWorker(Village(), BuildingType.FARM)
        assertEquals(Resources(), game.assign(game.villagers.first().id, null).production)
    }
    @Test fun recruitmentRequiresHousingAndPayment() {
        rejected { Village().invite() }
        val house = Village().build(BuildingType.HOUSE)
        val next = house.invite()
        assertEquals(4, next.villagers.size); assertEquals(6, next.capacity)
        assertEquals(house.resources - GameConfig.invitationCost, next.resources)
        assertEquals(Profession.NONE, next.profession(next.villagers.last()))
        rejected { house.copy(resources = Resources()).invite() }
    }
    @Test fun everyTradeUsesFixedPrices() {
        Trade.entries.forEach { offer ->
            val game = rich()
            assertEquals(game.resources - offer.cost + offer.reward, game.trade(offer).resources)
        }
    }
    @Test fun farmerAndThreeResidentsGainTwoFood() {
        val game = withWorker(Village(), BuildingType.FARM).nextDay(null)
        assertEquals(32, game.resources.food); assertEquals(2, game.day)
    }
    @Test fun enoughFoodDoesNotRemoveResidents() {
        val game = Village(resources = Resources(food = 6)).nextDay(null)
        assertEquals(0, game.resources.food); assertEquals(3, game.villagers.size)
    }
    @Test fun hungerRemovesIdleResidentFirst() {
        val game = withWorker(Village(resources = Resources(100, 100, 0, 0)), BuildingType.SAWMILL)
        val next = game.nextDay(null)
        assertEquals(2, next.villagers.size); assertEquals(1, next.employed)
        assertEquals(0, next.resources.food)
    }
    @Test fun hungerFreesHighestIdWhenEveryoneWorks() {
        val people = listOf(Villager("a", 1), Villager("b", 2), Villager("c", 3))
        var game = rich().copy(villagers = people, resources = Resources(100, 100, 0, 0))
        people.forEach { game = withWorker(game, BuildingType.SAWMILL, it.number) }
        val freedId = game.villagers.last().buildingId
        val next = game.nextDay(null).validate()
        assertFalse(next.villagers.any { it.id == "c" })
        assertTrue(next.villagers.none { it.buildingId == freedId })
    }
    @Test fun populationNeverDropsBelowOneAndHistoryIsLimited() {
        var game = Village(resources = Resources())
        repeat(45) { game = game.nextDay(null).validate() }
        assertEquals(1, game.villagers.size); assertEquals(0, game.resources.food)
        assertEquals(30, game.logs.size); assertEquals(game.day, game.logs.last().day)
    }
    @Test fun harvestAddsTenAfterConsumption() {
        assertEquals(34, Village().nextDay(EventKind.HARVEST).resources.food)
    }
    @Test fun undefendedRaidCannotMakeStocksNegative() {
        val next = Village(resources = Resources()).nextDay(EventKind.RAID).validate()
        assertEquals(Resources(), next.resources)
    }
    @Test fun twoGuardsRepelRaidAndDoNotAccumulateDefense() {
        val game = withWorker(withWorker(rich(), BuildingType.TOWER, 1), BuildingType.TOWER, 2)
        val next = game.nextDay(EventKind.RAID)
        assertEquals(game.resources.emeralds + 3, next.resources.emeralds)
        assertEquals(2, next.defense); assertEquals(2, next.nextDay(null).defense)
    }
    @Test fun starvationIsResolvedBeforeRaidDefense() {
        val people = listOf(Villager("a", 1), Villager("b", 2), Villager("z", 3))
        var game = rich().copy(villagers = people)
        game = withWorker(withWorker(withWorker(game, BuildingType.TOWER, 1), BuildingType.SAWMILL, 2), BuildingType.TOWER, 3)
        game = game.copy(resources = Resources(50, 50, 0, 10))
        val next = game.nextDay(EventKind.RAID)
        assertEquals(1, next.defense); assertEquals(10, next.resources.emeralds)
        assertEquals(51, next.resources.wood) // 50 + 6 from lumberjack - 5 from raid.
    }
    @Test fun traderBlocksDayAndOffersDiscount() {
        val game = Village().nextDay(EventKind.TRADER)
        rejected { game.nextDay(null) }
        val next = game.resolveTrader(true).validate()
        assertNull(next.pendingEvent)
        assertEquals(game.resources.food + 10, next.resources.food)
        assertEquals(game.resources.emeralds - 1, next.resources.emeralds)
        assertEquals(next.resources, next.logs.last().resources)
    }
    @Test fun poorPlayerCanRefuseTrader() {
        val game = Village(resources = Resources(food = 30)).nextDay(EventKind.TRADER)
        rejected { game.resolveTrader(true) }
        assertNull(game.resolveTrader(false).pendingEvent)
    }
    @Test fun villageLevelsBonusAndContinuesAfterVictory() {
        var game = withWorker(rich(), BuildingType.FARM)
        repeat(2) { game = game.build(BuildingType.HOUSE) }
        repeat(3) { game = game.invite() }
        game = game.build(BuildingType.FARM).upgrade().validate()
        assertEquals(2, game.level); assertEquals(9, game.production.food)
        repeat(3) { game = game.invite() }
        repeat(4) { game = game.build(BuildingType.FARM) }
        game = game.upgrade().validate()
        assertEquals(3, game.level); assertEquals(10, game.production.food)
        assertEquals(game.day + 1, game.nextDay(null).day)
        rejected { game.upgrade() }
    }
    @Test fun validationRejectsBrokenSave() {
        rejected { Village(resources = Resources(food = -1)).validate() }
        rejected { Village(level = 9).validate() }
        rejected { Village().copy(villagers = emptyList()).validate() }
    }
}
