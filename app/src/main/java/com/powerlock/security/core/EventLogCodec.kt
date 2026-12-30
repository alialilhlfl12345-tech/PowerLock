package com.powerlock.security.core

import com.powerlock.security.model.EventCategory
import com.powerlock.security.model.EventSeverity
import com.powerlock.security.model.SecurityEvent
import org.json.JSONArray
import org.json.JSONObject

/**
 * Pure JSON codec for persistent audit events. Separated from Android Context
 * so it can be thoroughly unit-tested on the JVM.
 */
object EventLogCodec {

    const val MAX_EVENTS = 250

    fun encode(events: List<SecurityEvent>): String {
        val array = JSONArray()
        events.take(MAX_EVENTS).forEach { event ->
            val obj = JSONObject()
                .put("id", event.id)
                .put("timestamp", event.timestamp)
                .put("category", event.category.name)
                .put("severity", event.severity.name)
                .put("code", event.code)
                .put("detail", event.detail)
                .put("linkedPhotoId", event.linkedPhotoId)
            array.put(obj)
        }
        return array.toString()
    }

    fun decode(raw: String?): List<SecurityEvent> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    val id = obj.optString("id")
                    val timestamp = obj.optLong("timestamp", 0L)
                    if (id.isBlank() || timestamp <= 0L) continue
                    val category = runCatching {
                        EventCategory.valueOf(obj.optString("category", EventCategory.SYSTEM.name))
                    }.getOrDefault(EventCategory.SYSTEM)
                    val severity = runCatching {
                        EventSeverity.valueOf(obj.optString("severity", EventSeverity.INFO.name))
                    }.getOrDefault(EventSeverity.INFO)
                    add(
                        SecurityEvent(
                            id = id,
                            timestamp = timestamp,
                            category = category,
                            severity = severity,
                            code = obj.optString("code", "UNKNOWN"),
                            detail = obj.optString("detail", ""),
                            linkedPhotoId = obj.optString("linkedPhotoId", "")
                        )
                    )
                }
            }.sortedByDescending { it.timestamp }.take(MAX_EVENTS)
        }.getOrDefault(emptyList())
    }
}
