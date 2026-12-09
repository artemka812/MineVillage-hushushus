package com.minevillage.app

enum class Research(
    val title: String,
    val description: String,
    val cost: Resources,
    val requiredVillageLevel: Int = 2,
) {
    AGRICULTURE("Земледелие", "Каждый фермер производит на 3 еды больше за день.", Resources(35, 20, 0, 12)),
    FORESTRY("Лесное дело", "Каждый лесоруб производит на 2 дерева больше за день.", Resources(25, 30, 0, 12)),
    MINING("Горное дело", "Каждый шахтёр производит на 2 камня больше за день.", Resources(35, 25, 0, 12)),
    MASONRY("Каменное строительство", "Новые здания требуют на 20% меньше дерева и камня. Улучшения стоят как прежде.", Resources(20, 20, 0, 5)),
    FORTIFICATION("Укрепления", "Каждый стражник даёт на 1 защиты больше.", Resources(45, 65, 0, 18)),
    HOSPITALITY("Гостеприимство", "Приглашение жителя стоит 10 еды и 3 изумруда.", Resources(30, 0, 30, 5)),
}

enum class Quest(val title: String, val description: String, val reward: Resources, val target: Int) {
    FIRST_HARVEST("Первый урожай", "Постройте ферму и назначьте фермера.", Resources(15, 10, 0, 3), 1),
    WOODWORK("Своя древесина", "Назначьте жителя лесорубом.", Resources(10, 5, 0, 3), 1),
    STONEWORK("Каменный запас", "Назначьте жителя шахтёром.", Resources(food = 15, emeralds = 4), 1),
    NEW_NEIGHBOR("Новый сосед", "Увеличьте население до 4 жителей.", Resources(food = 20, emeralds = 5), 4),
    FIRST_UPGRADE("Лучше, чем прежде", "Улучшите любое здание до 2-го уровня.", Resources(20, 15, 0, 5), 1),
    GROWING_VILLAGE("Растущая деревня", "Повысьте уровень деревни до 2-го.", Resources(30, 20, 0, 10), 2),
    FIRST_RESEARCH("Новые знания", "Завершите первое исследование.", Resources(food = 25, emeralds = 8), 1),
    PRODUCTIVE_VILLAGE("Деревня мастеров", "Производите суммарно 30 еды, дерева и камня за день.", Resources(25, 25, 0, 10), 30),
    SAFE_VILLAGE("Первые стражники", "Доведите защиту деревни до 2.", Resources(20, 20, 0, 12), 2),
    EMERALD_RESERVE("Изумрудный запас", "Накопите 35 изумрудов.", Resources(35, 35, 30), 35),
    MASTER_BUILDERS("Мастера строительства", "Улучшите 3 здания до 3-го уровня.", Resources(emeralds = 20), 3),
    PROSPERITY("Процветание", "Достигните 3-го уровня деревни.", Resources(emeralds = 35), 3);

    fun progress(game: Village): Int = when (this) {
        FIRST_HARVEST -> game.villagers.count { game.profession(it) == Profession.FARMER }
        WOODWORK -> game.villagers.count { game.profession(it) == Profession.LUMBERJACK }
        STONEWORK -> game.villagers.count { game.profession(it) == Profession.MINER }
        NEW_NEIGHBOR -> game.villagers.size
        FIRST_UPGRADE -> game.buildings.count { it.level >= 2 }
        GROWING_VILLAGE, PROSPERITY -> game.level
        FIRST_RESEARCH -> game.researches.size
        PRODUCTIVE_VILLAGE -> game.production.let { it.food + it.wood + it.stone }
        SAFE_VILLAGE -> game.defense
        EMERALD_RESERVE -> game.resources.emeralds
        MASTER_BUILDERS -> game.buildings.count { it.level == 3 }
    }.coerceIn(0, target)

    fun isComplete(game: Village) = progress(game) >= target
}
