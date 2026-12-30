package com.powerlock.security

import com.powerlock.security.core.IntruderPhotoCodec
import com.powerlock.security.model.IntruderPhoto
import com.powerlock.security.model.NormalizedFaceBox
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class IntruderPhotoCodecTest {

    @Test
    fun roundTripPreservesPhotoMetadataAndFaceBoxSortedNewestFirst() {
        val older = IntruderPhoto(
            id = "p1",
            timestamp = 1000L,
            fileName = "intruder_1.enc",
            eventId = "e1",
            failedAttemptNumber = 1,
            faceDetected = false,
            faceCount = 0,
            faceBox = null,
            imageWidth = 640,
            imageHeight = 480,
            encrypted = true
        )
        val newer = IntruderPhoto(
            id = "p2",
            timestamp = 5000L,
            fileName = "intruder_2.enc",
            eventId = "e2",
            failedAttemptNumber = 3,
            faceDetected = true,
            faceCount = 1,
            faceBox = NormalizedFaceBox(0.2f, 0.1f, 0.7f, 0.8f),
            imageWidth = 1080,
            imageHeight = 1440,
            encrypted = true
        )

        val encoded = IntruderPhotoCodec.encode(listOf(older, newer))
        val decoded = IntruderPhotoCodec.decode(encoded)

        assertEquals(2, decoded.size)
        assertEquals("p2", decoded[0].id)
        assertEquals("e2", decoded[0].eventId)
        assertEquals(3, decoded[0].failedAttemptNumber)
        assertTrue(decoded[0].faceDetected)
        assertNotNull(decoded[0].faceBox)
        assertEquals(0.2f, decoded[0].faceBox!!.left, 0.001f)
        assertEquals("p1", decoded[1].id)
        assertNull(decoded[1].faceBox)
    }

    @Test
    fun decodeHandlesCorruptedOrEmptyJsonSafely() {
        assertTrue(IntruderPhotoCodec.decode(null).isEmpty())
        assertTrue(IntruderPhotoCodec.decode("").isEmpty())
        assertTrue(IntruderPhotoCodec.decode("invalid{{{json").isEmpty())
    }
}
