package com.powerlock.security.core

import com.powerlock.security.model.IntruderPhoto
import com.powerlock.security.model.NormalizedFaceBox
import org.json.JSONArray
import org.json.JSONObject

/**
 * Pure JSON codec for intruder photo metadata index.
 * Kept separate from Android Context for JVM unit testing.
 */
object IntruderPhotoCodec {

    const val MAX_PHOTOS = 100

    fun encode(photos: List<IntruderPhoto>): String {
        val array = JSONArray()
        photos.sortedByDescending { it.timestamp }.take(MAX_PHOTOS).forEach { photo ->
            val obj = JSONObject()
                .put("id", photo.id)
                .put("timestamp", photo.timestamp)
                .put("fileName", photo.fileName)
                .put("eventId", photo.eventId)
                .put("failedAttemptNumber", photo.failedAttemptNumber)
                .put("faceDetected", photo.faceDetected)
                .put("faceCount", photo.faceCount)
                .put("imageWidth", photo.imageWidth)
                .put("imageHeight", photo.imageHeight)
                .put("encrypted", photo.encrypted)

            photo.faceBox?.let { box ->
                obj.put(
                    "faceBox",
                    JSONObject()
                        .put("left", box.left.toDouble())
                        .put("top", box.top.toDouble())
                        .put("right", box.right.toDouble())
                        .put("bottom", box.bottom.toDouble())
                )
            }
            array.put(obj)
        }
        return array.toString()
    }

    fun decode(raw: String?): List<IntruderPhoto> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    val id = obj.optString("id")
                    val fileName = obj.optString("fileName")
                    val timestamp = obj.optLong("timestamp", 0L)
                    if (id.isBlank() || fileName.isBlank() || timestamp <= 0L) continue

                    val boxObj = obj.optJSONObject("faceBox")
                    val faceBox = boxObj?.let {
                        NormalizedFaceBox(
                            left = it.optDouble("left", 0.0).toFloat().coerceIn(0f, 1f),
                            top = it.optDouble("top", 0.0).toFloat().coerceIn(0f, 1f),
                            right = it.optDouble("right", 0.0).toFloat().coerceIn(0f, 1f),
                            bottom = it.optDouble("bottom", 0.0).toFloat().coerceIn(0f, 1f)
                        )
                    }

                    add(
                        IntruderPhoto(
                            id = id,
                            timestamp = timestamp,
                            fileName = fileName,
                            eventId = obj.optString("eventId", ""),
                            failedAttemptNumber = obj.optInt("failedAttemptNumber", 1).coerceAtLeast(1),
                            faceDetected = obj.optBoolean("faceDetected", false),
                            faceCount = obj.optInt("faceCount", 0).coerceAtLeast(0),
                            faceBox = faceBox,
                            imageWidth = obj.optInt("imageWidth", 0).coerceAtLeast(0),
                            imageHeight = obj.optInt("imageHeight", 0).coerceAtLeast(0),
                            encrypted = obj.optBoolean("encrypted", true)
                        )
                    )
                }
            }.sortedByDescending { it.timestamp }.take(MAX_PHOTOS)
        }.getOrDefault(emptyList())
    }
}
