package com.minevillage.app

import android.util.AtomicFile
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/** A single atomic snapshot keeps related changes together. */
class GameStore(directory: File) {
    private val file = AtomicFile(File(directory, "village-v1.json"))

    fun load(): Village {
        if (!file.baseFile.exists() && !File(file.baseFile.path + ".bak").exists()) return Village().also(::save)
        val root = JSONObject(file.openRead().bufferedReader(Charsets.UTF_8).use { it.readText() })
        require(root.getInt("schema") == 1) { "Сохранение создано другой версией приложения" }
        return Village(
            day = root.getInt("day"), level = root.getInt("level"),
            resources = readResources(root.getJSONObject("resources")),
            buildings = objects(root.getJSONArray("buildings")).map { Building(it.getString("id"), BuildingType.valueOf(it.getString("type")), it.optInt("level", 1)) },
            villagers = objects(root.getJSONArray("villagers")).map { Villager(it.getString("id"), it.getInt("number"), it.optionalString("buildingId")) },
            logs = objects(root.getJSONArray("logs")).map { DayLog(it.getInt("day"), it.getInt("population"), readResources(it.getJSONObject("resources")), it.getString("summary"), it.optionalString("event")?.let(EventKind::valueOf)) },
            pendingEvent = root.optionalString("pendingEvent")?.let(EventKind::valueOf),
            nextVillagerNumber = root.getInt("nextVillagerNumber"),
            researches = strings(root.optJSONArray("researches")).map(Research::valueOf).toSet(),
            claimedQuests = strings(root.optJSONArray("claimedQuests")).toSet(),
            helpedBuildings = strings(root.optJSONArray("helpedBuildings")).toSet(),
        ).validate()
    }

    fun save(game: Village) {
        game.validate()
        val root = JSONObject().apply {
            put("schema", 1); put("day", game.day); put("level", game.level)
            put("resources", writeResources(game.resources)); put("nextVillagerNumber", game.nextVillagerNumber)
            put("pendingEvent", game.pendingEvent?.name ?: JSONObject.NULL)
            put("buildings", JSONArray(game.buildings.map { JSONObject().put("id", it.id).put("type", it.type.name).put("level", it.level) }))
            put("researches", JSONArray(game.researches.map { it.name }))
            put("claimedQuests", JSONArray(game.claimedQuests.toList()))
            put("helpedBuildings", JSONArray(game.helpedBuildings.toList()))
            put("villagers", JSONArray(game.villagers.map { JSONObject().put("id", it.id).put("number", it.number).put("buildingId", it.buildingId ?: JSONObject.NULL) }))
            put("logs", JSONArray(game.logs.map { JSONObject().put("day", it.day).put("population", it.population).put("resources", writeResources(it.resources)).put("summary", it.summary).put("event", it.event?.name ?: JSONObject.NULL) }))
        }
        val bytes = root.toString().toByteArray(Charsets.UTF_8)
        val stream = file.startWrite()
        try { stream.write(bytes); file.finishWrite(stream) }
        catch (error: Exception) { file.failWrite(stream); throw error }
    }

    private fun JSONObject.optionalString(name: String) = if (isNull(name)) null else getString(name)
    private fun objects(array: JSONArray) = (0 until array.length()).map(array::getJSONObject)
    private fun strings(array: JSONArray?) = if (array == null) emptyList() else (0 until array.length()).map(array::getString)
    private fun readResources(json: JSONObject) = Resources(json.getInt("wood"), json.getInt("stone"), json.getInt("food"), json.getInt("emeralds"))
    private fun writeResources(stock: Resources) = JSONObject().put("wood", stock.wood).put("stone", stock.stone).put("food", stock.food).put("emeralds", stock.emeralds)
}
