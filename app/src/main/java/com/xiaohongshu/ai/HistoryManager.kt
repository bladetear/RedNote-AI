package com.xiaohongshu.ai

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject

data class HistoryRecord(
    val id: String,
    val topicName: String,
    val inputText: String,
    val style: String,
    val titles: List<String>,
    val bodies: List<String>,
    val tags: List<String>,
    val timestamp: Long
)

object HistoryManager {

    private const val PREFS_NAME = "xhs_history"
    private const val KEY_RECORDS = "records"

    private fun prefs(context: Context): SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun getAll(context: Context): List<HistoryRecord> {
        val json = prefs(context).getString(KEY_RECORDS, "[]") ?: "[]"
        val arr = JSONArray(json)
        val list = mutableListOf<HistoryRecord>()
        for (i in 0 until arr.length()) {
            val obj = arr.getJSONObject(i)
            list.add(
                HistoryRecord(
                    id = obj.getString("id"),
                    topicName = obj.getString("topicName"),
                    inputText = obj.getString("inputText"),
                    style = obj.getString("style"),
                    titles = jsonArrayToList(obj.getJSONArray("titles")),
                    bodies = jsonArrayToList(obj.getJSONArray("bodies")),
                    tags = jsonArrayToList(obj.getJSONArray("tags")),
                    timestamp = obj.getLong("timestamp")
                )
            )
        }
        return list.sortedByDescending { it.timestamp }
    }

    fun save(context: Context, record: HistoryRecord) {
        val list = getAll(context).toMutableList()
        list.add(0, record)
        val arr = JSONArray()
        list.forEach { arr.put(toJson(it)) }
        prefs(context).edit().putString(KEY_RECORDS, arr.toString()).apply()
    }

    fun delete(context: Context, id: String) {
        val list = getAll(context).filter { it.id != id }
        val arr = JSONArray()
        list.forEach { arr.put(toJson(it)) }
        prefs(context).edit().putString(KEY_RECORDS, arr.toString()).apply()
    }

    private fun toJson(r: HistoryRecord): JSONObject = JSONObject().apply {
        put("id", r.id)
        put("topicName", r.topicName)
        put("inputText", r.inputText)
        put("style", r.style)
        put("titles", JSONArray(r.titles))
        put("bodies", JSONArray(r.bodies))
        put("tags", JSONArray(r.tags))
        put("timestamp", r.timestamp)
    }

    private fun jsonArrayToList(arr: JSONArray): List<String> =
        (0 until arr.length()).map { arr.getString(it) }
}
