package com.minevillage.app

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp

@Composable
fun QuestCard(model: GameViewModel, compact: Boolean = false) {
    val game = model.game
    val quest = game.activeQuest
    Surface(
        color = Panel,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, Sand.copy(alpha = .45f)),
    ) {
        Column(
            Modifier.fillMaxWidth().padding(if (compact) 12.dp else 16.dp),
            verticalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 12.dp),
        ) {
            if (quest == null) {
                Text("Кампания пройдена · ${Quest.entries.size}/${Quest.entries.size}", color = Sand, style = MaterialTheme.typography.titleMedium)
                Text("Все награды получены. Можно продолжить улучшать деревню:", color = Muted, style = MaterialTheme.typography.bodyMedium)
                GoalRow("Исследования", game.researches.size, Research.entries.size)
                GoalRow("Защита", game.defense, 5)
                GoalRow("Здания максимального уровня", game.buildings.count { it.level == 3 }, game.buildings.size)
            } else {
                Text("ЗАДАНИЕ ${game.completedQuestsCount + 1} / ${Quest.entries.size}", color = Sand, style = MaterialTheme.typography.labelSmall)
                Text(quest.title, style = MaterialTheme.typography.titleLarge)
                if (!compact) Text(quest.description, color = Muted, style = MaterialTheme.typography.bodyMedium)
                GoalRow("Прогресс", quest.progress(game), quest.target)
                if (!compact) Text("Награда", color = Sand, style = MaterialTheme.typography.labelLarge)
                Cost(quest.reward)
                Button(
                    onClick = { model.claimQuest(quest) },
                    enabled = quest.isComplete(game) && !model.busy,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("claim-quest"),
                ) { Text("Забрать награду") }
                if (!quest.isComplete(game)) OutlinedButton(onClick = { model.pursueQuest(quest) }, enabled = !model.busy, modifier = Modifier.fillMaxWidth().testTag("pursue-quest")) { Text("К делу →") }
            }
        }
    }
}

@Composable
fun BuildingProgressCard(building: Building, model: GameViewModel) {
    val game = model.game
    val problem = game.buildingUpgradeProblem(building)
    val rank = when (building.level) { 1 -> "I"; 2 -> "II"; else -> "III" }
    Surface(
        color = Panel,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, Sand.copy(alpha = .3f)),
    ) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                BuildingArt(building.type, Modifier.size(80.dp), level = building.level)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(building.type.title, style = MaterialTheme.typography.titleMedium)
                    Text("УРОВЕНЬ $rank", color = Sand, style = MaterialTheme.typography.labelSmall, fontFamily = VillageFont)
                    Text(game.buildingEffect(building), color = Muted, style = MaterialTheme.typography.bodyMedium)
                }
            }
            if (building.type != BuildingType.HOUSE) {
                Text(
                    if (game.villagers.any { it.buildingId == building.id }) "Рабочее место занято" else "Нет работника — назначьте жителя",
                    color = Muted, style = MaterialTheme.typography.bodySmall,
                )
            }
            if (building.level < 3) {
                Surface(color = Forest, shape = RoundedCornerShape(10.dp)) {
                    Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("После улучшения", color = Sand, style = MaterialTheme.typography.labelLarge)
                        Text(game.buildingUpgradeEffect(building), style = MaterialTheme.typography.bodyMedium)
                        Cost(game.buildingUpgradeCost(building), game.resources)
                    }
                }
                if (problem != null) Text(problem, color = Muted, style = MaterialTheme.typography.bodySmall)
                OutlinedButton(
                    onClick = { model.dialog = GameDialog.BuildingUpgrade(building.id) },
                    enabled = problem == null && !model.busy,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("upgrade-building-${building.id}"),
                ) { Text("Улучшить") }
            } else {
                Text("✓ Максимальный уровень", color = Lime, style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
fun DevelopmentScreen(model: GameViewModel, modifier: Modifier) {
    val game = model.game
    LazyColumn(
        modifier.fillMaxSize().testTag("development-list"),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item { SectionTitle("Развитие", "Улучшай деревню, открывай знания, получай награды") }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Metric("Задания", "${game.completedQuestsCount}/${Quest.entries.size}", Modifier.weight(1f))
                Metric("Исследования", "${game.researches.size}/${Research.entries.size}", Modifier.weight(1f))
            }
        }
        item { QuestCard(model) }
        item { DevelopmentCard(model) }
        item { SectionTitle("Исследования", "Постоянные улучшения для всей деревни") }
        items(Research.entries, key = { it.name }) { item -> ResearchCard(item, model) }
    }
}

@Composable
private fun ResearchCard(item: Research, model: GameViewModel) {
    val game = model.game
    val learned = item in game.researches
    val unlocked = game.level >= item.requiredVillageLevel
    val affordable = game.resources.covers(item.cost)
    val art = when (item) {
        Research.AGRICULTURE -> BuildingType.FARM
        Research.FORESTRY -> BuildingType.SAWMILL
        Research.MINING -> BuildingType.QUARRY
        Research.MASONRY, Research.HOSPITALITY -> BuildingType.HOUSE
        Research.FORTIFICATION -> BuildingType.TOWER
    }
    Surface(
        color = Panel,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, if (learned) Lime.copy(alpha = .45f) else Border),
    ) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                BuildingArt(art, Modifier.size(56.dp), level = 2)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(item.title, style = MaterialTheme.typography.titleMedium)
                    Text(if (learned) "✓ Изучено" else "Знание для всей деревни", color = if (learned) Lime else Sand, style = MaterialTheme.typography.labelMedium)
                }
            }
            Text(item.description, color = Muted, style = MaterialTheme.typography.bodyMedium)
            if (!learned) {
                Cost(item.cost, game.resources)
                if (!unlocked) {
                    Text("Откроется на ${item.requiredVillageLevel}-м уровне деревни", color = Sand, style = MaterialTheme.typography.bodySmall)
                } else if (!affordable) {
                    Text("Недостаточно ресурсов", color = Muted, style = MaterialTheme.typography.bodySmall)
                }
                OutlinedButton(
                    onClick = { model.dialog = GameDialog.Study(item) },
                    enabled = unlocked && affordable && !model.busy,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("research-${item.name}"),
                ) { Text("Изучить") }
            } else {
                OutlinedButton(onClick = {}, enabled = false, modifier = Modifier.fillMaxWidth().testTag("research-${item.name}")) { Text("Изучено") }
            }
        }
    }
}
