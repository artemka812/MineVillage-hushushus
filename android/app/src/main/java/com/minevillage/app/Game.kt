package com.minevillage.app

import java.util.UUID
import kotlin.random.Random

data class Resources(val wood: Int = 0, val stone: Int = 0, val food: Int = 0, val emeralds: Int = 0) {
    fun covers(cost: Resources) = wood >= cost.wood && stone >= cost.stone && food >= cost.food && emeralds >= cost.emeralds
    operator fun plus(other: Resources) = Resources(wood + other.wood, stone + other.stone, food + other.food, emeralds + other.emeralds)
    operator fun minus(other: Resources) = Resources(wood - other.wood, stone - other.stone, food - other.food, emeralds - other.emeralds)
    fun summary() = "Дерево: $wood · Камень: $stone · Еда: $food · Изумруды: $emeralds"
}

enum class Profession(val title: String) {
    NONE("Без профессии"), FARMER("Фермер"), LUMBERJACK("Лесоруб"), MINER("Шахтёр"), GUARD("Стражник")
}

enum class BuildingType(val title: String, val purpose: String, val cost: Resources, val profession: Profession) {
    HOUSE("Дом", "+3 места для жителей", Resources(20, 10), Profession.NONE),
    FARM("Ферма", "Фермер: +8 еды за день", Resources(15, 5), Profession.FARMER),
    SAWMILL("Лесопилка", "Лесоруб: +6 дерева за день", Resources(20, 5), Profession.LUMBERJACK),
    QUARRY("Каменоломня", "Шахтёр: +5 камня за день", Resources(15, 20), Profession.MINER),
    TOWER("Сторожевая башня", "Стражник: +1 к защите", Resources(20, 25, 0, 5), Profession.GUARD)
}

enum class Trade(val title: String, val subtitle: String, val cost: Resources, val reward: Resources) {
    SELL_WOOD("Продать древесину", "10 дерева → 2 изумруда", Resources(10), Resources(emeralds = 2)),
    SELL_STONE("Продать камень", "10 камня → 2 изумруда", Resources(stone = 10), Resources(emeralds = 2)),
    SELL_FOOD("Продать еду", "10 еды → 1 изумруд", Resources(food = 10), Resources(emeralds = 1)),
    BUY_FOOD("Купить еду", "3 изумруда → 10 еды", Resources(emeralds = 3), Resources(food = 10))
}

object GameConfig {
    val startingResources = Resources(60, 40, 30, 10)
    val invitationCost = Resources(food = 10, emeralds = 5)
    const val housing = 3
    const val foodPerResident = 2
    const val historyDays = 30
    fun randomEvent(random: Random = Random.Default): EventKind? =
        if (random.nextInt(4) == 0) EventKind.entries[random.nextInt(3)] else null
}

enum class EventKind { HARVEST, TRADER, RAID }
data class Building(val id: String = UUID.randomUUID().toString(), val type: BuildingType)
data class Villager(val id: String = UUID.randomUUID().toString(), val number: Int, val buildingId: String? = null) {
    val name get() = "Житель $number"
}
data class DayLog(val day: Int, val population: Int, val resources: Resources, val summary: String, val event: EventKind? = null)

data class Village(
    val day: Int = 1,
    val level: Int = 1,
    val resources: Resources = GameConfig.startingResources,
    val buildings: List<Building> = listOf(Building(type = BuildingType.HOUSE)),
    val villagers: List<Villager> = (1..3).map { Villager(number = it) },
    val logs: List<DayLog> = emptyList(),
    val pendingEvent: EventKind? = null,
    val nextVillagerNumber: Int = 4,
) {
    val capacity get() = buildings.count { it.type == BuildingType.HOUSE } * GameConfig.housing
    fun profession(person: Villager) = buildings.find { it.id == person.buildingId }?.type?.profession ?: Profession.NONE
    val defense get() = villagers.count { profession(it) == Profession.GUARD }
    val employed get() = villagers.count { it.buildingId != null }
    val levelTitle get() = listOf("Поселение", "Деревня", "Процветающая деревня")[level - 1]
    val production: Resources get() {
        var result = Resources()
        villagers.forEach {
            result += when (profession(it)) {
                Profession.FARMER -> Resources(food = 8 + level - 1)
                Profession.LUMBERJACK -> Resources(wood = 6 + level - 1)
                Profession.MINER -> Resources(stone = 5 + level - 1)
                else -> Resources()
            }
        }
        return result
    }
    val foodConsumption get() = villagers.size * GameConfig.foodPerResident
    val upgradePopulation get() = if (level == 1) 6 else 9
    val upgradeBuildings get() = if (level == 1) 5 else 9
    val upgradeEmeralds get() = if (level == 1) 10 else 20
    val canUpgrade get() = level < 3 && villagers.size >= upgradePopulation && buildings.size >= upgradeBuildings && resources.emeralds >= upgradeEmeralds
    val invitationProblem: String? get() = when {
        villagers.size >= capacity -> "Нужен ещё один дом"
        !resources.covers(GameConfig.invitationCost) -> "Нужно 10 еды и 5 изумрудов"
        else -> null
    }

    private fun pay(cost: Resources): Resources {
        require(resources.covers(cost)) { "Недостаточно ресурсов" }
        return resources - cost
    }

    fun build(type: BuildingType) = copy(resources = pay(type.cost), buildings = buildings + Building(type = type))
    fun available(building: Building, person: Villager) = building.type != BuildingType.HOUSE && villagers.none { it.id != person.id && it.buildingId == building.id }
    fun assign(personId: String, buildingId: String?): Village {
        val person = requireNotNull(villagers.find { it.id == personId }) { "Житель не найден" }
        if (buildingId != null) {
            val building = requireNotNull(buildings.find { it.id == buildingId }) { "Здание не найдено" }
            require(available(building, person)) { "Рабочее место занято или недоступно" }
        }
        return copy(villagers = villagers.map { if (it.id == personId) it.copy(buildingId = buildingId) else it })
    }

    fun invite(): Village {
        require(villagers.size < capacity) { "Постройте дом: все места заняты" }
        return copy(resources = pay(GameConfig.invitationCost), villagers = villagers + Villager(number = nextVillagerNumber), nextVillagerNumber = nextVillagerNumber + 1)
    }
    fun trade(offer: Trade) = copy(resources = pay(offer.cost) + offer.reward)
    fun upgrade(): Village {
        require(level < 3) { "Достигнут максимальный уровень" }
        require(villagers.size >= upgradePopulation && buildings.size >= upgradeBuildings) { "Нужно $upgradePopulation жителей и $upgradeBuildings зданий" }
        return copy(level = level + 1, resources = pay(Resources(emeralds = upgradeEmeralds)))
    }

    fun nextDay(event: EventKind?): Village {
        require(pendingEvent == null) { "Сначала ответьте странствующему торговцу" }
        var stock = resources + production
        var people = villagers
        val notes = mutableListOf("Произведено: ${production.summary()}", "Потрачено еды: $foodConsumption")
        if (stock.food < foodConsumption) {
            stock = stock.copy(food = 0)
            if (people.size > 1) {
                val victim = people.firstOrNull { it.buildingId == null } ?: people.maxBy { it.id }
                people = people.filterNot { it.id == victim.id }
                notes += "Из-за нехватки еды один житель покинул деревню. Его рабочее место свободно."
            } else notes += "Не хватает еды. В деревне остался один житель."
        } else stock = stock.copy(food = stock.food - foodConsumption)
        val currentDefense = people.count { profession(it) == Profession.GUARD }
        when (event) {
            EventKind.HARVEST -> { stock += Resources(food = 10); notes += "Хороший урожай! Получено 10 еды." }
            EventKind.TRADER -> notes += "Прибыл странствующий торговец: 10 еды за 1 изумруд."
            EventKind.RAID -> if (currentDefense >= 2) {
                stock += Resources(emeralds = 3); notes += "Набег отражён! Стражники принесли 3 изумруда."
            } else {
                val loss = Resources(wood = minOf(5, stock.wood), food = minOf(10, stock.food))
                stock -= loss; notes += "Набег разбойников. Потеряно ${loss.wood} дерева и ${loss.food} еды. Для защиты нужны 2 стражника."
            }
            null -> notes += "В деревне прошёл спокойный день."
        }
        return copy(day = day + 1, resources = stock, villagers = people,
            pendingEvent = event.takeIf { it == EventKind.TRADER },
            logs = (logs + DayLog(day + 1, people.size, stock, notes.joinToString("\n\n"), event)).takeLast(GameConfig.historyDays))
    }

    fun resolveTrader(buy: Boolean): Village {
        require(pendingEvent == EventKind.TRADER) { "Торговца сейчас нет" }
        val stock = if (buy) pay(Resources(emeralds = 1)) + Resources(food = 10) else resources
        val note = if (buy) "У торговца куплено 10 еды за 1 изумруд." else "От предложения торговца отказались."
        return copy(resources = stock, pendingEvent = null, logs = logs.mapIndexed { index, log ->
            if (index == logs.lastIndex) log.copy(population = villagers.size, resources = stock, summary = "${log.summary}\n\n$note") else log
        })
    }

    fun validate(): Village {
        require(day >= 1 && level in 1..3 && resources.covers(Resources())) { "Некорректные параметры сохранения" }
        require(villagers.isNotEmpty() && villagers.size <= capacity) { "Некорректное население" }
        require(buildings.map { it.id }.distinct().size == buildings.size && villagers.map { it.id }.distinct().size == villagers.size) { "Повторяющиеся идентификаторы" }
        val jobs = villagers.mapNotNull { it.buildingId }
        require(jobs.distinct().size == jobs.size && jobs.all { id -> buildings.any { it.id == id && it.type != BuildingType.HOUSE } }) { "Некорректные рабочие места" }
        require(logs.size <= GameConfig.historyDays && nextVillagerNumber > villagers.maxOf { it.number }) { "Некорректный журнал или номер жителя" }
        require(pendingEvent == null || pendingEvent == EventKind.TRADER) { "Некорректное ожидающее событие" }
        return this
    }
}
