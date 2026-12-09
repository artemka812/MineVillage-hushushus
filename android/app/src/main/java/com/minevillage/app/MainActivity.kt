package com.minevillage.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.viewmodel.compose.viewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.rgb(12, 21, 18)))
        setContent { MineVillageTheme { MineVillageApp() } }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MineVillageApp(model: GameViewModel = viewModel()) {
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    val tabs = listOf("Деревня", "Жители", "Рынок", "Развитие", "Обзор")
    val tags = listOf("village", "residents", "market", "development", "stats")
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(model.notice) { model.notice?.let { snackbar.showSnackbar(it); model.dismissNotice() } }
    Scaffold(
        snackbarHost = { SnackbarHost(snackbar) },
        modifier = Modifier.fillMaxSize().testTag("game-root").semantics { testTagsAsResourceId = true; stateDescription = if (model.loading) "Загрузка" else if (model.busy) "Сохранение" else "Готово" },
        containerColor = Forest,
        bottomBar = {
            if (!model.loading && model.loadError == null) Column {
                if (selectedTab == 0) VillageActions(model)
                NavigationBar(containerColor = Panel, tonalElevation = 0.dp) {
                    tabs.forEachIndexed { index, title -> NavigationBarItem(
                    selected = selectedTab == index, onClick = { selectedTab = index }, enabled = !model.busy,
                    modifier = Modifier.testTag("tab-${tags[index]}"), label = { Text(title, fontSize = 11.sp) },
                    icon = { Icon(when (index) { 0 -> Icons.Default.Home; 1 -> Icons.Default.Person; 2 -> Icons.Default.ShoppingCart; 3 -> Icons.Default.Star; else -> Icons.Default.Info }, contentDescription = null) },
                    ) }
                }
            }
        },
    ) { insets ->
        when {
            model.loading -> Box(Modifier.fillMaxSize().padding(insets), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = Lime) }
            model.loadError != null -> Column(Modifier.fillMaxSize().padding(insets).padding(24.dp), verticalArrangement = Arrangement.Center) {
                Text("Прогресс недоступен", style = MaterialTheme.typography.headlineMedium)
                Text(model.loadError.orEmpty(), Modifier.padding(vertical = 16.dp), color = Muted)
                Button(onClick = model::load) { Text("Повторить загрузку") }
                TextButton(onClick = { model.dialog = GameDialog.Reset }) { Text("Начать заново") }
            }
            else -> when (selectedTab) {
                0 -> VillageScreen(model, Modifier.padding(insets))
                1 -> ResidentsScreen(model, Modifier.padding(insets))
                2 -> MarketScreen(model, Modifier.padding(insets))
                3 -> DevelopmentScreen(model, Modifier.padding(insets))
                else -> StatsScreen(model, Modifier.padding(insets))
            }
        }
    }

    if (model.constructionOpen) ModalBottomSheet(
        onDismissRequest = { if (!model.busy) model.constructionOpen = false },
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true), containerColor = Forest,
    ) {
        LazyColumn(contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 28.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item { ScreenHeading("Строительство", "Каждая постройка — новый шаг вперёд") }
            items(BuildingType.entries) { type -> BuildingCard(type, model) }
        }
    }

    if (model.error != null) AlertDialog(
        onDismissRequest = model::dismissError, title = { Text("Действие не выполнено") },
        text = { Text(model.error.orEmpty()) }, confirmButton = { TextButton(onClick = model::dismissError) { Text("Понятно") } },
    ) else GameDialogs(model)
}

@Composable
fun ScreenHeading(title: String, subtitle: String, trailing: @Composable () -> Unit = {}) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.headlineMedium)
            Text(subtitle, color = Muted, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 5.dp))
        }
        trailing()
    }
}

@Composable
fun VillageScreen(model: GameViewModel, modifier: Modifier) {
    val game = model.game
    LazyColumn(modifier.fillMaxSize().testTag("village-list"), contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            AtlasImage(GameArt.logo, Modifier.weight(1f).height(60.dp))
            IconButton(onClick = { model.dialog = GameDialog.Settings }, modifier = Modifier.testTag("open-settings")) { Icon(Icons.Default.Settings, "Настройки", tint = Muted) }
        } }
        item { Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Pill("ДЕНЬ ${game.day}", Lime)
            Text("${game.levelTitle} · Ур. ${game.level}", color = Sand, fontSize = 12.sp)
        } }
        item { ResourceHud(game.resources) }
        item { QuestCard(model, compact = true) }
        item { Box(Modifier.fillMaxWidth().height(200.dp).clip(RoundedCornerShape(14.dp))) {
            VillageArt(game, Modifier.fillMaxSize())
            Row(Modifier.align(Alignment.BottomStart).fillMaxWidth().background(Color(0xB30C1512)).padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("${game.villagers.size}/${game.capacity} жителей", color = Color.White, fontSize = 12.sp)
                Text("${game.buildings.size} построек", color = Color.White, fontSize = 12.sp)
                Text("Защита ${game.defense}", color = Lime, fontSize = 12.sp)
            }
        } }
        item {
            val balance = game.production.food - game.foodConsumption
            Text("Еда за день: ${if (balance >= 0) "+" else ""}$balance · Дерево +${game.production.wood} · Камень +${game.production.stone}", color = if (balance >= 0) Muted else MaterialTheme.colorScheme.error, fontSize = 12.sp)
        }
        item { Tip("Защита ${game.defense} / ${game.raidRequirement}", "Для следующего набега нужно ${game.raidRequirement} защиты. Улучшай башни и назначай стражников. Требования растут каждые 10 дней.") }
        item { SectionTitle("Постройки", "Всё, что ты построил") }
        items(game.buildings, key = { it.id }) { BuildingProgressCard(it, model) }
        item { SectionTitle("Последние дни", "Дела твоей деревни") }
        if (game.logs.isEmpty()) item { EmptyHistory() }
        items(game.logs.takeLast(2).reversed(), key = { it.day }) { LogCard(it) }
    }
}

@Composable
fun VillageActions(model: GameViewModel) {
    Surface(color = Forest, tonalElevation = 0.dp) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedButton(onClick = { model.constructionOpen = true }, enabled = !model.busy,
                modifier = Modifier.weight(.4f).heightIn(min = 48.dp).testTag("open-construction"),
                shape = RoundedCornerShape(8.dp), border = BorderStroke(1.dp, Border), contentPadding = PaddingValues(10.dp)) {
                Icon(Icons.Default.Build, null, Modifier.size(16.dp)); Spacer(Modifier.width(6.dp)); Text("Строить", fontSize = 13.sp)
            }
            Button(onClick = model::nextDay, enabled = !model.busy && model.game.pendingEvent == null,
                modifier = Modifier.weight(.6f).heightIn(min = 48.dp).testTag("next-day"), shape = RoundedCornerShape(8.dp), contentPadding = PaddingValues(10.dp)) {
                if (model.busy) CircularProgressIndicator(Modifier.size(18.dp), color = Forest, strokeWidth = 2.dp)
                else { Text("Следующий день", fontSize = 13.sp, fontWeight = FontWeight.Bold); Spacer(Modifier.width(6.dp)); Icon(Icons.AutoMirrored.Filled.ArrowForward, null, Modifier.size(16.dp)) }
            }
        }
    }
}

@Composable
fun ResourceHud(stock: Resources) {
    Surface(color = Panel, shape = RoundedCornerShape(14.dp), border = BorderStroke(1.dp, Border)) {
        Row(Modifier.fillMaxWidth().padding(vertical = 12.dp)) {
            ResourceKind.entries.forEach { kind -> Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                ResourceIcon(kind, Modifier.size(26.dp))
                Text(kind.amount(stock).toString(), fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace, modifier = Modifier.testTag("resource-${kind.name}"))
                Text(kind.title, color = Muted, fontSize = 10.sp)
            } }
        }
    }
}

@Composable
fun ResourceGrid(stock: Resources) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        ResourceKind.entries.chunked(2).forEach { kinds -> Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            kinds.forEach { kind -> Surface(Modifier.weight(1f), shape = RoundedCornerShape(10.dp), color = Panel, border = BorderStroke(1.dp, Border.copy(alpha = .7f))) {
                Row(Modifier.padding(13.dp), verticalAlignment = Alignment.CenterVertically) {
                    ResourceIcon(kind, Modifier.size(28.dp)); Spacer(Modifier.width(11.dp))
                    Column { Text(kind.title, color = Muted, fontSize = 11.sp); Text(kind.amount(stock).toString(), fontFamily = FontFamily.Monospace, fontSize = 21.sp, fontWeight = FontWeight.Bold, modifier = Modifier.testTag("resource-${kind.name}")) }
                }
            } }
        } }
    }
}

@Composable
fun Cost(stock: Resources, available: Resources? = null, onLight: Boolean = false) {
    Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
        ResourceKind.entries.filter { it.amount(stock) > 0 }.forEach { kind -> Row(verticalAlignment = Alignment.CenterVertically) {
            ResourceIcon(kind, Modifier.size(16.dp)); Spacer(Modifier.width(4.dp))
            Text(kind.amount(stock).toString(), color = if (available != null && kind.amount(available) < kind.amount(stock)) { if (onLight) Color(0xFF9B3227) else MaterialTheme.colorScheme.error } else if (onLight) Ink else Sand, fontSize = 13.sp)
        } }
    }
}

@Composable
fun Pill(text: String, color: Color = Lime) {
    Text(text, color = color, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp,
        modifier = Modifier.clip(RoundedCornerShape(6.dp)).background(color.copy(alpha = .10f)).padding(horizontal = 10.dp, vertical = 6.dp))
}

@Composable
fun SectionTitle(title: String, subtitle: String? = null) {
    Column { Text(title, style = MaterialTheme.typography.titleLarge); if (subtitle != null) Text(subtitle, color = Muted, fontSize = 12.sp, modifier = Modifier.padding(top = 3.dp)) }
}

@Composable
fun Tip(title: String, text: String) {
    Surface(color = Color(0xFF253827), shape = RoundedCornerShape(10.dp)) {
        Column(Modifier.fillMaxWidth().padding(15.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text(title, color = Lime, style = MaterialTheme.typography.titleMedium)
            Text(text, color = Muted, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
fun DevelopmentCard(model: GameViewModel) {
    val game = model.game
    Surface(color = Panel, shape = RoundedCornerShape(12.dp), border = BorderStroke(1.dp, Border)) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(if (game.level < 3) "Путь к уровню ${game.level + 1}" else "Деревня процветает", style = MaterialTheme.typography.titleMedium)
                Text("${game.level}/3", color = Lime, fontFamily = FontFamily.Monospace)
            }
            if (game.level < 3) {
                GoalRow("Жители", game.villagers.size, game.upgradePopulation)
                GoalRow("Постройки", game.buildings.size, game.upgradeBuildings)
                GoalRow("Изумруды", game.resources.emeralds, game.upgradeEmeralds)
                Text("Бонус: +${game.level} к производству каждого работника", color = Muted, fontSize = 12.sp)
                OutlinedButton(onClick = model::upgrade, enabled = game.canUpgrade && !model.busy, modifier = Modifier.fillMaxWidth().testTag("upgrade-village")) { Text("Повысить уровень") }
            } else Text("Ты достиг цели! Жители производят на 2 ресурса больше. Продолжай строить свою историю.", color = Muted)
        }
    }
}

@Composable
fun GoalRow(label: String, current: Int, target: Int) {
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { Text(label, color = Muted, fontSize = 12.sp); Text("$current / $target", color = if (current >= target) Lime else Sand, fontSize = 12.sp) }
        LinearProgressIndicator(progress = { (current.toFloat() / target).coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth().height(4.dp), color = Lime, trackColor = Border)
    }
}

@Composable
fun BuildingCard(type: BuildingType, model: GameViewModel) {
    val cost = model.game.buildCost(type)
    val affordable = model.game.resources.covers(cost)
    Surface(color = Parchment, shape = RoundedCornerShape(8.dp), border = BorderStroke(2.dp, Color(0xFF927750))) {
        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                BuildingArt(type, Modifier.size(78.dp), 1); Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) { Text(type.title, style = MaterialTheme.typography.titleMedium, color = Ink); Text(type.purpose, fontSize = 12.sp, color = InkMuted) }
                Text("×${model.game.buildings.count { it.type == type }}", color = InkMuted, fontFamily = FontFamily.Monospace)
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Cost(cost, model.game.resources, onLight = true)
                Button(onClick = { model.dialog = GameDialog.Build(type) }, enabled = affordable && !model.busy, modifier = Modifier.testTag("build-${type.name}")) { Text("Строить") }
            }
            if (!affordable) Text("Недостаточно ресурсов", color = InkMuted, fontSize = 12.sp)
        }
    }
}

@Composable
fun ResidentsScreen(model: GameViewModel, modifier: Modifier) {
    val game = model.game
    LazyColumn(modifier.fillMaxSize().testTag("residents-list"), contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        item { ScreenHeading("Жители", "Хорошая деревня начинается с людей") }
        item { Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Metric("Работают", "${game.employed}", Modifier.weight(1f)); Metric("Свободны", "${game.villagers.size - game.employed}", Modifier.weight(1f))
        } }
        item { Surface(color = Panel, shape = RoundedCornerShape(12.dp)) { Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Место для нового соседа", style = MaterialTheme.typography.titleMedium)
            Text("Жильё занято: ${game.villagers.size} из ${game.capacity}. Каждый житель съедает 2 еды в день.", color = Muted, fontSize = 13.sp)
            Cost(game.invitationCost, game.resources)
            Button(onClick = model::invite, enabled = !model.busy && game.invitationProblem == null, modifier = Modifier.fillMaxWidth().testTag("invite-resident")) { Icon(Icons.Default.Add, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text("Пригласить жителя") }
            game.invitationProblem?.let { Text(it, color = Sand, fontSize = 12.sp) }
        } } }
        items(game.villagers, key = { it.id }) { ResidentCard(it, model) }
    }
}

@Composable
fun ResidentCard(person: Villager, model: GameViewModel) {
    var menu by remember { mutableStateOf(false) }
    val profession = model.game.profession(person)
    Surface(color = Panel, shape = RoundedCornerShape(12.dp), border = BorderStroke(1.dp, Border)) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                AtlasImage(GameArt.person(profession), Modifier.size(65.dp))
                Spacer(Modifier.width(12.dp)); Column { Text(person.name, style = MaterialTheme.typography.titleMedium); Text(profession.title, color = if (profession == Profession.NONE) Muted else Lime, fontSize = 13.sp) }
            }
            Box {
                OutlinedButton(onClick = { menu = true }, enabled = !model.busy, modifier = Modifier.fillMaxWidth().testTag("job-${person.number}"), border = BorderStroke(1.dp, Border)) {
                    Text("Выбрать профессию", Modifier.weight(1f)); Icon(Icons.Default.ArrowDropDown, null)
                }
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }, modifier = Modifier.heightIn(max = 350.dp)) {
                    DropdownMenuItem(text = { Text("Без профессии") }, onClick = { model.assign(person, null); menu = false })
                    model.game.buildings.filter { model.game.available(it, person) }.forEach { building ->
                        DropdownMenuItem(text = { Text("${building.type.profession.title} · №${model.game.buildings.indexOf(building) + 1}") }, onClick = { model.assign(person, building.id); menu = false })
                    }
                }
            }
            if (model.game.buildings.none { model.game.available(it, person) }) Text("Нет свободных рабочих мест. Построй рабочее здание.", color = Muted, fontSize = 12.sp)
        }
    }
}

@Composable
fun MarketScreen(model: GameViewModel, modifier: Modifier) {
    LazyColumn(modifier.fillMaxSize(), contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        item { ScreenHeading("Рынок", "Обменивай запасы. Развивай деревню.") }
        item { ResourceGrid(model.game.resources) }
        item { SectionTitle("Сегодня на прилавке", "Цены фиксированы, сделки мгновенные") }
        items(Trade.entries) { trade -> Surface(color = Panel, shape = RoundedCornerShape(12.dp), border = BorderStroke(1.dp, Border)) {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(trade.title, style = MaterialTheme.typography.titleMedium)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) { Cost(trade.cost, model.game.resources); Icon(Icons.AutoMirrored.Filled.ArrowForward, null, Modifier.size(18.dp), tint = Muted); Cost(trade.reward) }
                val affordable = model.game.resources.covers(trade.cost)
                OutlinedButton(onClick = { model.dialog = GameDialog.Deal(trade) }, enabled = affordable && !model.busy, modifier = Modifier.fillMaxWidth().testTag("trade-${trade.name}")) { Text("Обменять") }
                if (!affordable) Text("Недостаточно ресурсов для обмена", color = Muted, fontSize = 12.sp)
            }
        } }
    }
}

@Composable
fun Metric(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(modifier, color = Panel, shape = RoundedCornerShape(10.dp)) { Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(value, fontSize = 23.sp, fontFamily = FontFamily.Monospace, color = Lime); Text(label, fontSize = 12.sp, color = Muted)
    } }
}

@Composable
fun StatsScreen(model: GameViewModel, modifier: Modifier) {
    val game = model.game
    LazyColumn(modifier.fillMaxSize(), contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        item { ScreenHeading("Статистика", "Каждый день оставляет свою историю") }
        item { Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) { Metric("Уровень", "${game.level} / 3", Modifier.weight(1f)); Metric("Постройки", "${game.buildings.size}", Modifier.weight(1f)) } }
        item { Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) { Metric("Жители", "${game.villagers.size} / ${game.capacity}", Modifier.weight(1f)); Metric("Занятость", "${game.employed} / ${game.villagers.size}", Modifier.weight(1f)) } }
        item { SectionTitle("Производство за день") }
        item { ResourceGrid(game.production) }
        item { Tip("Баланс деревни", "Расход еды: ${game.foodConsumption} за день. Защита: ${game.defense}. Для следующего набега нужно ${game.raidRequirement} защиты. Требование растёт до 5; очки защиты не накапливаются.") }
        item { SectionTitle("Запасы деревни") }
        item { ResourceGrid(game.resources) }
        item { SectionTitle("Журнал", "Последние 30 игровых дней") }
        if (game.logs.isEmpty()) item { EmptyHistory() }
        items(game.logs.reversed(), key = { it.day }) { LogCard(it) }
    }
}

@Composable
fun EmptyHistory() { Text("Событий пока нет. Заверши первый день, чтобы начать историю деревни.", color = Muted, style = MaterialTheme.typography.bodyMedium) }

@Composable
fun LogCard(log: DayLog) {
    var expanded by rememberSaveable(log.day) { mutableStateOf(false) }
    Surface(onClick = { expanded = !expanded }, color = Panel, shape = RoundedCornerShape(10.dp)) {
        Column(Modifier.fillMaxWidth().padding(15.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { Text("День ${log.day}", color = Sand, fontWeight = FontWeight.SemiBold); Text("${log.population} жителей", color = Muted, fontSize = 12.sp) }
            Text(if (expanded) log.summary else log.summary.substringAfterLast("\n\n"), style = MaterialTheme.typography.bodyMedium)
            if (expanded) Text(log.resources.summary(), color = Muted, fontSize = 12.sp)
            Text(if (expanded) "Свернуть" else "Итоги дня ↓", color = Lime, fontSize = 11.sp)
        }
    }
}

@Composable
fun GameDialogs(model: GameViewModel) {
    when (val dialog = model.dialog) {
        is GameDialog.Build -> AlertDialog(onDismissRequest = { if (!model.busy) model.dialog = null },
            title = { Text("Построить: ${dialog.type.title}?") }, text = { Column(verticalArrangement = Arrangement.spacedBy(14.dp)) { Text(dialog.type.purpose); Cost(model.game.buildCost(dialog.type), model.game.resources) } },
            confirmButton = { TextButton(onClick = { model.build(dialog.type) }, enabled = !model.busy, modifier = Modifier.testTag("confirm-build")) { Text("Построить") } },
            dismissButton = { TextButton(onClick = { model.dialog = null }, enabled = !model.busy) { Text("Отмена") } })
        is GameDialog.BuildingUpgrade -> {
            val building = model.game.buildings.firstOrNull { it.id == dialog.buildingId }
            if (building != null) AlertDialog(onDismissRequest = { if (!model.busy) model.dialog = null },
                title = { Text("${building.type.title}: уровень ${building.level + 1}") },
                text = { Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    BuildingArt(building.type, Modifier.fillMaxWidth().height(110.dp), building.level + 1)
                    Text(model.game.buildingUpgradeEffect(building))
                    Cost(model.game.buildingUpgradeCost(building), model.game.resources)
                } },
                confirmButton = { TextButton(onClick = { model.upgradeBuilding(building) }, enabled = !model.busy && model.game.buildingUpgradeProblem(building) == null, modifier = Modifier.testTag("confirm-upgrade-building")) { Text("Улучшить") } },
                dismissButton = { TextButton(onClick = { model.dialog = null }, enabled = !model.busy) { Text("Отмена") } })
        }
        is GameDialog.Study -> AlertDialog(onDismissRequest = { if (!model.busy) model.dialog = null },
            title = { Text(dialog.item.title) }, text = { Column(verticalArrangement = Arrangement.spacedBy(12.dp)) { Text(dialog.item.description); Cost(dialog.item.cost, model.game.resources) } },
            confirmButton = { TextButton(onClick = { model.research(dialog.item) }, enabled = !model.busy, modifier = Modifier.testTag("confirm-research")) { Text("Изучить") } },
            dismissButton = { TextButton(onClick = { model.dialog = null }, enabled = !model.busy) { Text("Отмена") } })
        is GameDialog.Reward -> AlertDialog(onDismissRequest = { model.dialog = null }, title = { Text("Задание выполнено!") },
            text = { Column(verticalArrangement = Arrangement.spacedBy(16.dp)) { Text(dialog.title); Text("Награда уже в запасах деревни", color = Lime); Cost(dialog.reward) } },
            confirmButton = { TextButton(onClick = { model.dialog = null }, modifier = Modifier.testTag("dismiss-reward")) { Text("Отлично") } })
        is GameDialog.Deal -> AlertDialog(onDismissRequest = { if (!model.busy) model.dialog = null }, title = { Text("Подтвердить обмен?") }, text = { Text(dialog.trade.subtitle) },
            confirmButton = { TextButton(onClick = { model.trade(dialog.trade) }, enabled = !model.busy, modifier = Modifier.testTag("confirm-trade")) { Text("Обменять") } },
            dismissButton = { TextButton(onClick = { model.dialog = null }, enabled = !model.busy) { Text("Отмена") } })
        is GameDialog.Day -> AlertDialog(onDismissRequest = model::dismissDay, title = { Text("День ${dialog.log.day} начинается") },
            text = { Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(14.dp)) { dialog.log.event?.let { AtlasImage(GameArt.event(it), Modifier.fillMaxWidth().height(125.dp)) }; Text(dialog.log.summary) } },
            confirmButton = { TextButton(onClick = model::dismissDay, modifier = Modifier.testTag("dismiss-day")) { Text("Продолжить") } })
        GameDialog.Trader -> AlertDialog(onDismissRequest = {}, properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false),
            title = { Text("Странствующий торговец") }, text = { Column(verticalArrangement = Arrangement.spacedBy(12.dp)) { AtlasImage(GameArt.event(EventKind.TRADER), Modifier.fillMaxWidth().height(125.dp)); Text("На площади остановился караван. Сегодня можно купить 10 еды всего за 1 изумруд."); Cost(Resources(emeralds = 1), model.game.resources) } },
            confirmButton = { TextButton(onClick = { model.trader(true) }, enabled = !model.busy && model.game.resources.emeralds >= 1) { Text("Купить еду") } },
            dismissButton = { TextButton(onClick = { model.trader(false) }, enabled = !model.busy) { Text("Отказаться") } })
        GameDialog.Victory -> AlertDialog(onDismissRequest = { model.dialog = null }, title = { Text("Деревня процветает!") },
            text = { Column(verticalArrangement = Arrangement.spacedBy(16.dp)) { VillageArt(model.game, Modifier.fillMaxWidth().height(140.dp).clip(RoundedCornerShape(10.dp))); Text("Ты достиг третьего уровня. Жители сыты, дома растут, а поселение стало настоящей деревней. Можно продолжать игру!") } },
            confirmButton = { TextButton(onClick = { model.dialog = null }) { Text("Продолжить историю") } })
        GameDialog.Settings -> AlertDialog(onDismissRequest = { model.dialog = null }, title = { Text("О деревне") },
            text = { Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text("Строй → назначай жителей → завершай день → торгуй и развивай деревню.")
                Text("Каждый житель съедает 2 еды в день. Не хватает еды — один житель уходит. Строй дома для новых соседей и рабочие здания для профессий.")
                Text("Прогресс сохраняется после каждого действия. Игра работает без интернета и не идёт в фоне.", color = Muted)
                TextButton(onClick = { model.dialog = GameDialog.Reset }, modifier = Modifier.testTag("request-reset")) { Text("Начать новую игру", color = MaterialTheme.colorScheme.error) }
            } }, confirmButton = { TextButton(onClick = { model.dialog = null }) { Text("Понятно") } })
        GameDialog.Reset -> AlertDialog(onDismissRequest = { if (!model.busy) model.dialog = null }, title = { Text("Начать заново?") },
            text = { Text("Прогресс этой деревни будет удалён. Новая игра начнётся с трёх жителей и одного дома.") },
            confirmButton = { TextButton(onClick = model::reset, enabled = !model.busy, modifier = Modifier.testTag("confirm-reset")) { Text("Начать заново", color = MaterialTheme.colorScheme.error) } },
            dismissButton = { TextButton(onClick = { model.dialog = null }, enabled = !model.busy) { Text("Отмена") } })
        null -> Unit
    }
}
