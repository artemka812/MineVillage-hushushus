package com.minevillage.app

import org.junit.Assert.*
import org.junit.Test

class ProgressionTest {
    private fun rich(level: Int = 1) = Village(level = level, resources = Resources(1000, 1000, 1000, 1000))
    private fun worker(type: BuildingType, buildingLevel: Int = 1, villageLevel: Int = 1): Village {
        val game = rich(villageLevel).build(type)
        val building = game.buildings.last()
        return game.copy(buildings = game.buildings.dropLast(1) + building.copy(level = buildingLevel))
            .assign(game.villagers.first().id, building.id)
    }
    private fun rejected(block: () -> Unit) { assertThrows(IllegalArgumentException::class.java, block) }

    @Test fun upgradesHaveExactPricesForEveryBuilding() {
        val secondLevel = listOf(Resources(10, 5, 0, 1), Resources(25, 15, 0, 4), Resources(30, 15, 0, 4), Resources(25, 30, 0, 4), Resources(35, 40, 0, 6))
        val thirdLevel = listOf(Resources(15, 10, 0, 2), Resources(40, 25, 0, 8), Resources(50, 25, 0, 8), Resources(40, 50, 0, 8), Resources(55, 65, 0, 10))
        BuildingType.entries.forEachIndexed { index, type ->
            val game = rich(2).build(type)
            val building = game.buildings.last()
            assertEquals(secondLevel[index], game.buildingUpgradeCost(building))
            val upgraded = game.upgradeBuilding(building.id)
            assertEquals(game.resources - secondLevel[index], upgraded.resources)
            assertEquals(2, upgraded.buildings.last().level)
            assertEquals(thirdLevel[index], upgraded.buildingUpgradeCost(upgraded.buildings.last()))
            val maximum = upgraded.upgradeBuilding(building.id)
            assertEquals(upgraded.resources - thirdLevel[index], maximum.resources)
            assertEquals(3, maximum.buildings.last().level)
        }
    }
    @Test fun productionUsesBuildingAndVillageLevels() {
        val expected = mapOf(BuildingType.FARM to listOf(8, 12, 18), BuildingType.SAWMILL to listOf(6, 9, 13), BuildingType.QUARRY to listOf(5, 8, 12))
        expected.forEach { (type, outputs) ->
            outputs.forEachIndexed { index, output ->
                for (villageLevel in 1..3) {
                    val game = worker(type, index + 1, villageLevel)
                    val production = game.production
                    assertEquals(output + villageLevel - 1, production.food + production.wood + production.stone)
                    assertEquals(production, game.buildingOutput(game.buildings.last()))
                    assertEquals(game.resources + production - Resources(food = 6), game.nextDay(null).resources)
                }
            }
        }
    }
    @Test fun upgradedHouseCreatesUsableCapacity() {
        val game = rich()
        val houseId = game.buildings.single().id
        val upgraded = game.upgradeBuilding(houseId)
        assertEquals(5, upgraded.capacity)
        val full = upgraded.invite().invite().validate()
        rejected { full.invite() }
        val maximum = full.copy(level = 2).upgradeBuilding(houseId)
        assertEquals(8, maximum.capacity)
        assertEquals(8, maximum.invite().invite().invite().validate().villagers.size)
    }
    @Test fun upgradeKeepsWorkerAndBuildingIdentity() {
        val game = worker(BuildingType.FARM)
        val farmId = game.buildings.last().id
        val next = game.upgradeBuilding(farmId).validate()
        assertEquals(game.villagers, next.villagers)
        assertEquals(farmId, next.buildings.last().id)
        assertEquals(1, next.employed)
        assertEquals(12, next.production.food)
        rejected { next.assign(next.villagers[1].id, farmId) }
    }
    @Test fun thirdBuildingLevelRequiresSecondVillageLevelAndStopsAtThree() {
        val game = worker(BuildingType.FARM).let { it.upgradeBuilding(it.buildings.last().id) }
        val id = game.buildings.last().id
        assertNotNull(game.buildingUpgradeProblem(game.buildings.last()))
        rejected { game.upgradeBuilding(id) }
        val next = game.copy(level = 2).upgradeBuilding(id)
        assertNotNull(next.buildingUpgradeProblem(next.buildings.last()))
        rejected { next.upgradeBuilding(id) }
        assertEquals(3, next.buildings.last().level)
    }
    @Test fun failedUpgradeDoesNotChangeResourcesBuildingsOrJobs() {
        val game = worker(BuildingType.FARM).copy(resources = Resources(25, 15, 0, 3))
        val original = game.copy()
        rejected { game.upgradeBuilding(game.buildings.last().id) }
        rejected { game.upgradeBuilding("missing") }
        assertEquals(original, game)
    }
    @Test fun researchRequiresVillageLevelResourcesAndCannotBeRepeated() {
        val costs = listOf(Resources(35, 20, 0, 12), Resources(25, 30, 0, 12), Resources(35, 25, 0, 12), Resources(20, 20, 0, 5), Resources(45, 65, 0, 18), Resources(30, 0, 30, 5))
        Research.entries.forEachIndexed { index, item ->
            assertEquals(costs[index], item.cost)
            rejected { rich().research(item) }
            val poor = rich(2).copy(resources = Resources())
            rejected { poor.research(item) }
            assertTrue(poor.researches.isEmpty())
            val game = rich(2)
            val learned = game.research(item)
            assertEquals(game.resources - costs[index], learned.resources)
            assertEquals(setOf(item), learned.researches)
            rejected { learned.research(item) }
            assertEquals(game.resources - costs[index], learned.resources)
        }
    }
    @Test fun productionResearchAddsToBuildingAndVillageBonuses() {
        val cases = listOf(Triple(BuildingType.FARM, Research.AGRICULTURE, Resources(food = 23)), Triple(BuildingType.SAWMILL, Research.FORESTRY, Resources(wood = 17)), Triple(BuildingType.QUARRY, Research.MINING, Resources(stone = 16)))
        cases.forEach { (type, research, expected) ->
            val learned = worker(type, 3, 3).research(research)
            assertEquals(expected, learned.production)
            assertEquals(Resources(), learned.assign(learned.villagers.first().id, null).production)
        }
    }
    @Test fun masonryDiscountsOnlyNewConstruction() {
        val game = rich(2).research(Research.MASONRY)
        val expected = listOf(Resources(16, 8), Resources(12, 4), Resources(16, 4), Resources(12, 16), Resources(16, 20, 0, 5))
        BuildingType.entries.forEachIndexed { index, type ->
            assertEquals(expected[index], game.buildCost(type))
            assertEquals(game.resources - expected[index], game.build(type).resources)
            val building = Building(type = type)
            assertEquals(rich(2).buildingUpgradeCost(building), game.buildingUpgradeCost(building))
        }
    }
    @Test fun hospitalityChargesReducedInvitationPrice() {
        val game = rich(2).research(Research.HOSPITALITY).build(BuildingType.HOUSE)
        assertEquals(Resources(food = 10, emeralds = 3), game.invitationCost)
        val exact = game.copy(resources = Resources(food = 10, emeralds = 3))
        assertNull(exact.invitationProblem)
        assertEquals(Resources(), exact.invite().resources)
        assertEquals(4, exact.invite().villagers.size)
        val poor = exact.copy(resources = Resources(food = 9, emeralds = 3))
        rejected { poor.invite() }
        assertNotNull(poor.invitationProblem)
    }
    @Test fun emptyWorkplacesDoNotCompleteOccupationQuests() {
        val game = rich().build(BuildingType.FARM).build(BuildingType.SAWMILL).build(BuildingType.QUARRY)
        listOf(Quest.FIRST_HARVEST, Quest.WOODWORK, Quest.STONEWORK).forEach {
            assertFalse(it.isComplete(game))
            assertEquals(0, it.progress(game))
        }
        rejected { game.claimQuest(Quest.FIRST_HARVEST) }
        assertTrue(game.claimedQuests.isEmpty())
    }
    @Test fun questsMustBeClaimedInOrderAndRewardOnlyOnce() {
        var game = rich(3).build(BuildingType.HOUSE).invite().research(Research.AGRICULTURE)
        listOf(BuildingType.FARM, BuildingType.SAWMILL, BuildingType.QUARRY, BuildingType.TOWER).forEachIndexed { index, type ->
            game = game.build(type)
            val id = game.buildings.last().id
            game = game.assign(game.villagers[index].id, id).upgradeBuilding(id).upgradeBuilding(id)
        }
        game.validate()
        rejected { game.claimQuest(Quest.PROSPERITY) }
        Quest.entries.forEachIndexed { index, quest ->
            assertEquals(quest, game.activeQuest)
            assertTrue(quest.isComplete(game))
            assertEquals(quest.target, quest.progress(game))
            val stock = game.resources
            game = game.claimQuest(quest).validate()
            assertEquals(stock + quest.reward, game.resources)
            assertEquals(index + 1, game.completedQuestsCount)
            rejected { game.claimQuest(quest) }
            assertEquals(stock + quest.reward, game.resources)
        }
        assertNull(game.activeQuest)
        assertEquals(Quest.entries.size, game.claimedQuests.size)
    }
    @Test fun raidsEscalateAtTheNextDayBoundaryAndHaveACap() {
        listOf(1 to 2, 8 to 2, 9 to 3, 18 to 3, 19 to 4, 28 to 4, 29 to 5, 99 to 5).forEach { (day, requirement) ->
            val game = rich().copy(day = day)
            assertEquals(requirement, game.raidRequirement)
            val growth = requirement - 2
            assertEquals(game.resources - Resources(wood = 5 + 3 * growth, food = 6 + 10 + 5 * growth), game.nextDay(EventKind.RAID).resources)
        }
    }
    @Test fun towerUpgradesAndFortificationImproveActualRaidDefense() {
        val upgraded = worker(BuildingType.TOWER, 2, 2)
        assertEquals(2, upgraded.defense)
        assertEquals(upgraded.resources.emeralds + 3, upgraded.nextDay(EventKind.RAID).resources.emeralds)
        val later = upgraded.copy(day = 9)
        assertEquals(later.resources.emeralds, later.nextDay(EventKind.RAID).resources.emeralds)
        val fortified = later.research(Research.FORTIFICATION)
        assertEquals(3, fortified.defense)
        assertEquals(fortified.resources.emeralds + 4, fortified.nextDay(EventKind.RAID).resources.emeralds)
        assertEquals(0, fortified.assign(fortified.villagers.first().id, null).defense)
        val maximum = fortified.upgradeBuilding(fortified.buildings.last().id).copy(day = 19)
        assertEquals(4, maximum.defense)
        assertEquals(maximum.resources.emeralds + 5, maximum.nextDay(EventKind.RAID).resources.emeralds)
    }
    @Test fun validationRejectsInvalidBuildingRanksAndQuestNames() {
        val game = rich()
        listOf(0, 4, -1).forEach { rank ->
            rejected { game.copy(buildings = listOf(game.buildings.single().copy(level = rank))).validate() }
        }
        rejected { game.copy(claimedQuests = setOf("UNKNOWN_QUEST")).validate() }
        assertEquals(game, game.validate())
    }
    @Test fun marketRestoresProductionAfterSpendingStartingWoodOnThreeHouses() {
        var game = Village()
        repeat(3) { game = game.build(BuildingType.HOUSE).validate() }
        assertEquals(0, game.resources.wood)
        rejected { game.build(BuildingType.FARM) }
        repeat(2) { game = game.trade(Trade.BUY_WOOD).validate() }
        assertEquals(Resources(20, 10, 30, 4), game.resources)

        game = game.build(BuildingType.FARM)
        game = game.assign(game.villagers[0].id, game.buildings.last().id).claimQuest(Quest.FIRST_HARVEST).validate()
        game = game.build(BuildingType.SAWMILL)
        game = game.assign(game.villagers[1].id, game.buildings.last().id).claimQuest(Quest.WOODWORK).validate()
        game = game.trade(Trade.BUY_WOOD).trade(Trade.BUY_STONE).validate()
        assertEquals(Resources(20, 25, 30, 4), game.resources)
        game = game.build(BuildingType.QUARRY)
        game = game.assign(game.villagers[2].id, game.buildings.last().id).claimQuest(Quest.STONEWORK).validate()

        assertEquals(Resources(6, 5, 8), game.production)
        assertEquals(3, game.employed)
        val stock = game.resources
        game = game.nextDay(null).validate()
        assertEquals(stock + Resources(6, 5, 2), game.resources)
        assertTrue(game.resources.covers(Resources()))
    }

    @Test fun helpingNeedsWorkerAndPaysOnlyOncePerBuildingPerDay() {
        var game = worker(BuildingType.FARM)
        val farm = game.buildings.last()
        rejected { game.assign(game.villagers.first().id, null).helpBuilding(farm.id) }
        rejected { game.helpBuilding(game.buildings.first().id) }
        rejected { game.helpBuilding("missing") }
        val stock = game.resources
        game = game.helpBuilding(farm.id).validate()
        assertEquals(stock + Resources(food = 4), game.resources)
        assertEquals(setOf(farm.id), game.helpedBuildings)
        rejected { game.helpBuilding(farm.id) }
        rejected { game.assign(game.villagers.first().id, null).assign(game.villagers.first().id, farm.id).helpBuilding(farm.id) }
        val tomorrow = game.nextDay(null)
        assertTrue(tomorrow.helpedBuildings.isEmpty())
        assertEquals(tomorrow.resources + Resources(food = 4), tomorrow.helpBuilding(farm.id).resources)
    }
    @Test fun helpBonusesAreBoundedAndTraderMustBeResolvedFirst() {
        val bonuses = mapOf(BuildingType.FARM to Resources(food = 4), BuildingType.SAWMILL to Resources(wood = 3), BuildingType.QUARRY to Resources(stone = 2), BuildingType.TOWER to Resources(emeralds = 1))
        bonuses.forEach { (type, reward) ->
            val game = worker(type)
            val building = game.buildings.last()
            assertEquals(game.resources + reward, game.helpBuilding(building.id).resources)
            rejected { game.copy(pendingEvent = EventKind.TRADER).helpBuilding(building.id) }
        }
        rejected { Village(helpedBuildings = setOf("unknown")).validate() }
    }
}
