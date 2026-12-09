package com.minevillage.app

import android.content.Context
import android.graphics.BitmapFactory
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import kotlin.math.roundToInt

/** Original 2D boards are kept intact. Only the selected sprite region is drawn. */
data class ArtRegion(val file: String, val x: Int, val y: Int, val width: Int, val height: Int)

object GameArt {
    private const val resources = "04_Resource_Icons_Sheet.png"
    val logo = ArtRegion(resources, 275, 0, 875, 328)
    fun resource(kind: ResourceKind) = when (kind) {
        ResourceKind.WOOD -> ArtRegion(resources, 65, 335, 310, 298)
        ResourceKind.STONE -> ArtRegion(resources, 398, 335, 310, 298)
        ResourceKind.FOOD -> ArtRegion(resources, 733, 318, 322, 318)
        ResourceKind.EMERALD -> ArtRegion(resources, 1095, 328, 280, 303)
    }
    fun building(type: BuildingType, level: Int): ArtRegion {
        val column = when (level.coerceIn(1, 3)) { 1 -> 158 to 225; 2 -> 394 to 260; else -> 668 to 342 }
        val row = when (type) {
            BuildingType.HOUSE -> 240 to 216
            BuildingType.FARM -> 467 to 186
            BuildingType.SAWMILL -> 665 to 184
            BuildingType.QUARRY -> 864 to 186
            BuildingType.TOWER -> 1062 to 222
        }
        return ArtRegion("02_Building_Upgrade_Sheet.png", column.first, row.first, column.second, row.second)
    }
    fun person(profession: Profession): ArtRegion {
        val row = when (profession) {
            Profession.FARMER -> 142 to 165
            Profession.LUMBERJACK -> 353 to 154
            Profession.MINER -> 553 to 149
            Profession.GUARD -> 742 to 146
            Profession.NONE -> 920 to 128
        }
        return ArtRegion("03_Character_Sheet.png", 205, row.first, 146, row.second)
    }
    val trader = ArtRegion("03_Character_Sheet.png", 205, 1080, 146, 132)
    fun event(event: EventKind) = when (event) {
        EventKind.HARVEST -> ArtRegion("06_Events_And_Day_Effects.png", 42, 615, 280, 120)
        EventKind.TRADER -> ArtRegion("06_Events_And_Day_Effects.png", 375, 615, 277, 120)
        EventKind.RAID -> ArtRegion("06_Events_And_Day_Effects.png", 703, 615, 270, 120)
    }
}

private object Sheets {
    private val bitmaps = mutableMapOf<String, ImageBitmap>()
    @Synchronized fun load(context: Context, name: String): ImageBitmap = bitmaps.getOrPut(name) {
        context.assets.open("art/$name").use { stream ->
            requireNotNull(BitmapFactory.decodeStream(stream)) { "Не удалось прочитать $name" }.asImageBitmap()
        }
    }
}

@Composable
fun AtlasImage(region: ArtRegion, modifier: Modifier = Modifier) {
    val context = LocalContext.current.applicationContext
    val image = remember(region.file) { Sheets.load(context, region.file) }
    Canvas(modifier) {
        val scale = minOf(size.width / region.width, size.height / region.height)
        val width = (region.width * scale).roundToInt().coerceAtLeast(1)
        val height = (region.height * scale).roundToInt().coerceAtLeast(1)
        drawImage(image, srcOffset = IntOffset(region.x, region.y), srcSize = IntSize(region.width, region.height),
            dstOffset = IntOffset(((size.width - width) / 2).roundToInt(), ((size.height - height) / 2).roundToInt()),
            dstSize = IntSize(width, height), filterQuality = FilterQuality.Medium)
    }
}

@Composable
fun ResourceIcon(kind: ResourceKind, modifier: Modifier = Modifier) = AtlasImage(GameArt.resource(kind), modifier)

@Composable
fun BuildingArt(type: BuildingType, modifier: Modifier = Modifier, level: Int = 1) = AtlasImage(GameArt.building(type, level), modifier)

@Composable
fun VillageArt(game: Village, modifier: Modifier = Modifier) {
    val context = LocalContext.current.applicationContext
    val image = remember { Sheets.load(context, "01_Hero_Village_Map.png") }
    Image(image, contentDescription = "Панорама мира MineVillage, уровень поселения ${game.level}", modifier = modifier, contentScale = ContentScale.Crop)
}
