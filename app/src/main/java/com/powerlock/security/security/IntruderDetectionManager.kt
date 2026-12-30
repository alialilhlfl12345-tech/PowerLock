package com.powerlock.security.security

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleOwner
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.face.FaceDetection
import com.google.mlkit.vision.face.FaceDetectorOptions
import com.powerlock.security.model.IntruderPhoto
import com.powerlock.security.model.NormalizedFaceBox
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.util.UUID
import java.util.concurrent.Executors
import kotlin.coroutines.resume

sealed interface IntruderCaptureOutcome {
    data class Captured(val photo: IntruderPhoto) : IntruderCaptureOutcome
    data class Skipped(val reason: String) : IntruderCaptureOutcome
}

/**
 * Intruder Detection AI engine:
 * - Runs ONLY inside PowerLock's active foreground Guard UI session.
 * - Requires explicit user-granted CAMERA permission.
 * - Captures a single front-camera frame via CameraX.
 * - Runs offline on-device ML Kit Face Detection (presence & bounding box ONLY;
 *   NO face recognition, NO identity matching, NO naming).
 * - Encrypts the resulting JPEG in app-private storage via AndroidKeyStore AES-256-GCM.
 */
class IntruderDetectionManager(
    private val context: Context,
    private val photoStorage: EncryptedPhotoStorage
) {

    private val appContext = context.applicationContext
    private val captureExecutor = Executors.newSingleThreadExecutor()

    private val detectorOptions = FaceDetectorOptions.Builder()
        .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_FAST)
        .setContourMode(FaceDetectorOptions.CONTOUR_MODE_NONE)
        .setClassificationMode(FaceDetectorOptions.CLASSIFICATION_MODE_NONE)
        .setLandmarkMode(FaceDetectorOptions.LANDMARK_MODE_NONE)
        .setMinFaceSize(0.15f)
        .build()

    fun hasCameraPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            appContext,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun hasFrontCamera(): Boolean {
        return appContext.packageManager.hasSystemFeature(PackageManager.FEATURE_CAMERA_FRONT)
    }

    suspend fun captureAndAnalyze(
        lifecycleOwner: LifecycleOwner,
        eventId: String,
        failedAttemptNumber: Int
    ): IntruderCaptureOutcome {
        if (!hasCameraPermission()) {
            return IntruderCaptureOutcome.Skipped("CAMERA_PERMISSION_DENIED")
        }
        if (!hasFrontCamera()) {
            return IntruderCaptureOutcome.Skipped("NO_FRONT_CAMERA")
        }

        val capturedFrame = withContext(Dispatchers.Main) {
            captureSingleFrontFrame(lifecycleOwner)
        } ?: return IntruderCaptureOutcome.Skipped("CAMERA_UNAVAILABLE")

        return withContext(Dispatchers.Default) {
            val bitmap = capturedFrame
            val detection = detectFaces(bitmap)
            val jpegBytes = compressJpeg(bitmap)
            val width = bitmap.width
            val height = bitmap.height
            bitmap.recycle()

            if (jpegBytes == null || jpegBytes.isEmpty()) {
                return@withContext IntruderCaptureOutcome.Skipped("ENCODE_FAILED")
            }

            val photoId = UUID.randomUUID().toString()
            val fileName = "intruder_${System.currentTimeMillis()}_${photoId.take(8)}.enc"
            val saved = photoStorage.saveEncrypted(fileName, jpegBytes)
            if (!saved) {
                return@withContext IntruderCaptureOutcome.Skipped("ENCRYPT_SAVE_FAILED")
            }

            val photo = IntruderPhoto(
                id = photoId,
                timestamp = System.currentTimeMillis(),
                fileName = fileName,
                eventId = eventId,
                failedAttemptNumber = failedAttemptNumber,
                faceDetected = detection.faceCount > 0,
                faceCount = detection.faceCount,
                faceBox = detection.primaryBox,
                imageWidth = width,
                imageHeight = height,
                encrypted = true
            )
            IntruderCaptureOutcome.Captured(photo)
        }
    }

    private suspend fun captureSingleFrontFrame(lifecycleOwner: LifecycleOwner): Bitmap? {
        return suspendCancellableCoroutine { continuation ->
            val providerFuture = ProcessCameraProvider.getInstance(appContext)
            providerFuture.addListener({
                val provider = runCatching { providerFuture.get() }.getOrNull()
                if (provider == null) {
                    if (continuation.isActive) continuation.resume(null)
                    return@addListener
                }

                val imageCapture = ImageCapture.Builder()
                    .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                    .build()

                val selector = CameraSelector.Builder()
                    .requireLensFacing(CameraSelector.LENS_FACING_FRONT)
                    .build()

                try {
                    provider.unbindAll()
                    provider.bindToLifecycle(lifecycleOwner, selector, imageCapture)
                } catch (_: Exception) {
                    runCatching { provider.unbindAll() }
                    if (continuation.isActive) continuation.resume(null)
                    return@addListener
                }

                imageCapture.takePicture(
                    captureExecutor,
                    object : ImageCapture.OnImageCapturedCallback() {
                        override fun onCaptureSuccess(image: ImageProxy) {
                            val bitmap = runCatching { imageProxyToBitmap(image) }.getOrNull()
                            image.close()
                            ContextCompat.getMainExecutor(appContext).execute {
                                runCatching { provider.unbindAll() }
                            }
                            if (continuation.isActive) continuation.resume(bitmap)
                        }

                        override fun onError(exception: ImageCaptureException) {
                            ContextCompat.getMainExecutor(appContext).execute {
                                runCatching { provider.unbindAll() }
                            }
                            if (continuation.isActive) continuation.resume(null)
                        }
                    }
                )
            }, ContextCompat.getMainExecutor(appContext))
        }
    }

    private fun imageProxyToBitmap(image: ImageProxy): Bitmap? {
        val plane = image.planes.firstOrNull() ?: return null
        val buffer = plane.buffer
        val bytes = ByteArray(buffer.remaining())
        buffer.get(bytes)
        val raw = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return null
        val rotation = image.imageInfo.rotationDegrees
        val matrix = Matrix().apply {
            if (rotation != 0) postRotate(rotation.toFloat())
            // Mirror front camera horizontally so the image matches natural orientation
            postScale(-1f, 1f)
        }
        val transformed = Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, matrix, true)
        if (transformed != raw) raw.recycle()
        return transformed
    }

    private data class DetectionSummary(
        val faceCount: Int,
        val primaryBox: NormalizedFaceBox?
    )

    private suspend fun detectFaces(bitmap: Bitmap): DetectionSummary {
        return suspendCancellableCoroutine { continuation ->
            val detector = FaceDetection.getClient(detectorOptions)
            val inputImage = InputImage.fromBitmap(bitmap, 0)
            detector.process(inputImage)
                .addOnSuccessListener { faces ->
                    val primary = faces.maxByOrNull { it.boundingBox.width() * it.boundingBox.height() }
                    val normalized = primary?.let { face ->
                        val w = bitmap.width.toFloat().coerceAtLeast(1f)
                        val h = bitmap.height.toFloat().coerceAtLeast(1f)
                        val box = face.boundingBox
                        NormalizedFaceBox(
                            left = (box.left / w).coerceIn(0f, 1f),
                            top = (box.top / h).coerceIn(0f, 1f),
                            right = (box.right / w).coerceIn(0f, 1f),
                            bottom = (box.bottom / h).coerceIn(0f, 1f)
                        )
                    }
                    detector.close()
                    if (continuation.isActive) {
                        continuation.resume(DetectionSummary(faces.size, normalized))
                    }
                }
                .addOnFailureListener {
                    detector.close()
                    if (continuation.isActive) {
                        continuation.resume(DetectionSummary(0, null))
                    }
                }
        }
    }

    private fun compressJpeg(bitmap: Bitmap): ByteArray? {
        return runCatching {
            val out = ByteArrayOutputStream()
            bitmap.compress(Bitmap.CompressFormat.JPEG, 82, out)
            out.toByteArray()
        }.getOrNull()
    }
}
