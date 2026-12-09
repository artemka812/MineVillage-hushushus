package com.minevillage.app

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun VillagePlayground(model: GameViewModel) {
    val game = model.game
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SectionTitle("Твоя деревня", "Нажми на постройку")
        game.buildings.chunked(2).forEach { buildings ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                buildings.forEach { building ->
                    val active = game.villagers.any { it.buildingId == building.id }
                    Surface(
                        onClick = { model.selectedBuildingId = building.id }, enabled = !model.busy,
                        modifier = Modifier.weight(1f).testTag("building-${building.id}"),
                        color = Panel, shape = RoundedCornerShape(20.dp), border = BorderStroke(1.dp, Border),
                    ) {
                        Column(Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            BuildingArt(building.type, Modifier.fillMaxWidth().height(92.dp), building.level)
                            Text(building.type.title, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                            Text("Ур. ${building.level} · " + when {
                                building.type == BuildingType.HOUSE -> "${game.villagers.size}/${game.capacity} жителей"
                                building.id in game.helpedBuildings -> "Сегодня помогли ✓"
                                active -> "Можно помочь ✦"
                                else -> "Нужен работник"
                            }, color = if (active) Lime else Muted, fontSize = 11.sp)
                        }
                    }
                }
                if (buildings.size == 1) Spacer(Modifier.weight(1f))
            }
        }
        OutlinedButton(onClick = { model.constructionOpen = true }, enabled = !model.busy, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Default.Add, null, Modifier.size(18.dp)); Text("Новая постройка")
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BuildingInteractionSheet(model: GameViewModel) {
    val building = model.game.buildings.firstOrNull { it.id == model.selectedBuildingId } ?: return
    ModalBottomSheet(
        onDismissRequest = { if (!model.busy) model.selectedBuildingId = null },
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true), containerColor = Forest,
    ) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(start = 20.dp, end = 20.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            if (building.type == BuildingType.HOUSE) {
                Text("Заглянуть к соседям", style = MaterialTheme.typography.titleLarge)
                Button(onClick = model::invite, enabled = !model.busy && model.game.invitationProblem == null, modifier = Modifier.fillMaxWidth().testTag("house-invite")) { Text("Пригласить жителя") }
                Cost(model.game.invitationCost, model.game.resources)
                model.game.invitationProblem?.let { Text(it, color = Muted) }
            } else {
                WorkInteraction(building, model)
                if (model.game.villagers.none { it.buildingId == building.id }) {
                    val free = model.game.villagers.firstOrNull { it.buildingId == null }
                    Button(onClick = { if (free != null) model.assign(free, building.id) else { model.selectedBuildingId = null; model.requestedTab = 1 } }, enabled = !model.busy, modifier = Modifier.fillMaxWidth().testTag("assign-here")) {
                        Text(if (free != null) "Назначить: ${free.name}" else "Выбрать работника")
                    }
                }
            }
            BuildingProgressCard(building, model)
        }
    }
}

@Composable
private fun WorkInteraction(building: Building, model: GameViewModel) {
    val game = model.game
    var hits by rememberSaveable(building.id, game.day) { mutableIntStateOf(0) }
    var feedback by rememberSaveable(building.id, game.day) { mutableStateOf("Нажимай на появившийся ресурс") }
    val kind = when (building.type) {
        BuildingType.FARM -> ResourceKind.FOOD
        BuildingType.SAWMILL -> ResourceKind.WOOD
        BuildingType.QUARRY -> ResourceKind.STONE
        else -> ResourceKind.EMERALD
    }
    val title = when (building.type) {
        BuildingType.FARM -> "Собери урожай"
        BuildingType.SAWMILL -> "Заготовь древесину"
        BuildingType.QUARRY -> "Добудь камень"
        else -> "Проверь дозор"
    }
    val problem = game.helpProblem(building)
    val target = Math.floorMod(building.id.hashCode() + hits * 2, 3)
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(title, style = MaterialTheme.typography.titleLarge)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(if (problem == null) feedback else problem, color = Muted, modifier = Modifier.weight(1f))
            Text("${hits.coerceAtMost(3)} / 3", color = Lime, fontWeight = FontWeight.SemiBold)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            repeat(3) { index ->
                val lit = index == target && hits < 3
                val color by animateColorAsState(if (lit && problem == null) Border else Panel, label = "work-target")
                val scale by animateFloatAsState(if (lit) 1f else .92f, label = "work-size")
                Surface(
                    onClick = {
                        if (index == target) { hits++; feedback = if (hits == 3) "Готово! Забирай добычу" else "Отлично! Ещё ${3 - hits}" }
                        else feedback = "Ресурс появился в другом месте"
                    },
                    enabled = problem == null && hits < 3 && !model.busy,
                    modifier = Modifier.weight(1f).height(88.dp).graphicsLayer { scaleX = scale; scaleY = scale }.testTag(if (lit) "work-target" else "work-empty-$index").semantics { contentDescription = if (lit && problem == null) "Собрать: ${kind.title}" else "Пустое место" },
                    shape = RoundedCornerShape(18.dp), color = color,
                    border = BorderStroke(1.dp, if (lit && problem == null) Lime else Border),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        AnimatedContent(targetState = lit && problem == null, label = "resource-appears") { visible ->
                            if (visible) ResourceIcon(kind, Modifier.size(48.dp)) else Text("·", color = Muted, fontSize = 32.sp)
                        }
                    }
                }
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Cost(game.helpReward(building))
            Button(onClick = { model.helpBuilding(building) }, enabled = hits == 3 && problem == null && !model.busy, modifier = Modifier.testTag("collect-work")) { Text("Забрать") }
        }
    }
}
