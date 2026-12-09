package com.minevillage.app

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed interface GameDialog {
    data class Build(val type: BuildingType) : GameDialog
    data class BuildingUpgrade(val buildingId: String) : GameDialog
    data class Study(val item: Research) : GameDialog
    data class Reward(val title: String, val reward: Resources) : GameDialog
    data class Deal(val trade: Trade) : GameDialog
    data class Day(val log: DayLog) : GameDialog
    data object Trader : GameDialog
    data object Reset : GameDialog
    data object Victory : GameDialog
    data object Settings : GameDialog
}

class GameViewModel(application: Application) : AndroidViewModel(application) {
    private val store = GameStore(application.filesDir)
    var game by mutableStateOf(Village()); private set
    var loading by mutableStateOf(true); private set
    var busy by mutableStateOf(false); private set
    var loadError by mutableStateOf<String?>(null); private set
    var error by mutableStateOf<String?>(null); private set
    var notice by mutableStateOf<String?>(null); private set
    var dialog by mutableStateOf<GameDialog?>(null)
    var selectedBuildingId by mutableStateOf<String?>(null)
    var requestedTab by mutableStateOf<Int?>(null)
    var constructionOpen by mutableStateOf(false)

    init { load() }

    fun load() {
        if (busy) return
        loading = true; busy = true
        viewModelScope.launch {
            try {
                game = withContext(Dispatchers.IO) { store.load() }
                loadError = null
                dialog = if (game.pendingEvent == EventKind.TRADER) GameDialog.Trader else null
            } catch (failure: Exception) {
                loadError = "Не удалось загрузить прогресс. ${failure.localizedMessage ?: "Попробуйте ещё раз."}"
            } finally { loading = false; busy = false }
        }
    }

    private fun change(allowReset: Boolean = false, operation: (Village) -> Village, success: (Village) -> Unit = {}) {
        if (busy || loading || (loadError != null && !allowReset)) return
        busy = true
        viewModelScope.launch {
            try {
                val updated = operation(game).validate()
                withContext(Dispatchers.IO) { store.save(updated) }
                game = updated; loadError = null
                success(updated)
            } catch (failure: Exception) {
                error = failure.localizedMessage ?: "Не удалось сохранить прогресс. Повторите действие."
            } finally { busy = false }
        }
    }

    fun build(type: BuildingType) = change(operation = { it.build(type) }) { dialog = null; constructionOpen = false; selectedBuildingId = null }
    fun upgradeBuilding(building: Building) = change(operation = { it.upgradeBuilding(building.id) }) { dialog = null; notice = "${building.type.title}: уровень ${building.level + 1}" }
    fun research(item: Research) = change(operation = { it.research(item) }) { dialog = null; notice = "Изучено: ${item.title}" }
    fun claimQuest(quest: Quest) = change(operation = { it.claimQuest(quest) }) { dialog = GameDialog.Reward(quest.title, quest.reward) }
    fun dismissNotice() { notice = null }
    fun helpBuilding(building: Building) = change(operation = { it.helpBuilding(building.id) }) { selectedBuildingId = null; dialog = GameDialog.Reward("Отличная работа!", it.helpReward(building)) }
    fun pursueQuest(quest: Quest) {
        val type = when (quest) { Quest.FIRST_HARVEST -> BuildingType.FARM; Quest.WOODWORK -> BuildingType.SAWMILL; Quest.STONEWORK -> BuildingType.QUARRY; else -> null }
        when {
            type != null -> if (game.buildings.none { it.type == type }) constructionOpen = true else requestedTab = 1
            quest == Quest.NEW_NEIGHBOR -> requestedTab = 1
            quest == Quest.FIRST_UPGRADE || quest == Quest.MASTER_BUILDERS -> selectedBuildingId = game.buildings.firstOrNull { it.level < 3 }?.id
            quest == Quest.EMERALD_RESERVE -> requestedTab = 2
            else -> requestedTab = 3
        }
    }
    fun assign(person: Villager, buildingId: String?) = change(operation = { it.assign(person.id, buildingId) })
    fun invite() = change(operation = { it.invite() })
    fun trade(trade: Trade) = change(operation = { it.trade(trade) }) { dialog = null }
    fun upgrade() = change(operation = { it.upgrade() }) { if (it.level == 3) dialog = GameDialog.Victory }
    fun nextDay() {
        if (dialog != null || game.pendingEvent != null) return
        change(operation = { it.nextDay(GameConfig.randomEvent()) }) { dialog = GameDialog.Day(it.logs.last()) }
    }
    fun dismissDay() { dialog = if (game.pendingEvent == EventKind.TRADER) GameDialog.Trader else null }
    fun trader(buy: Boolean) = change(operation = { it.resolveTrader(buy) }) { dialog = null }
    fun reset() = change(allowReset = true, operation = { Village() }) { dialog = null; constructionOpen = false; selectedBuildingId = null }
    fun dismissError() { error = null }
}
