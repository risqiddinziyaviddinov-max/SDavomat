package uz.unidavomat.app.ui.components

import android.graphics.Bitmap
import android.graphics.Rect
import android.util.Log
import androidx.annotation.OptIn
import androidx.camera.core.CameraSelector
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.face.FaceDetection
import com.google.mlkit.vision.face.FaceDetectorOptions
import uz.unidavomat.app.ml.FaceRecognizer
import java.util.concurrent.Executors

@Composable
fun FaceCameraPreview(
    modifier: Modifier = Modifier,
    lensFacing: Int = CameraSelector.LENS_FACING_FRONT,
    onFaceDetected: (faceBitmap: Bitmap, boundingBox: Rect) -> Unit,
    onNoFace: () -> Unit = {}
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val cameraExecutor = remember { Executors.newSingleThreadExecutor() }

    val faceDetector = remember {
        val options = FaceDetectorOptions.Builder()
            .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_FAST)
            .setMinFaceSize(0.10f)
            .build()
        FaceDetection.getClient(options)
    }

    DisposableEffect(Unit) {
        onDispose {
            cameraExecutor.shutdown()
            faceDetector.close()
        }
    }

    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            val previewView = PreviewView(ctx).apply {
                scaleType = PreviewView.ScaleType.FILL_CENTER
            }
            val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
            cameraProviderFuture.addListener({
                val cameraProvider = cameraProviderFuture.get()
                val preview = Preview.Builder().build().also {
                    it.setSurfaceProvider(previewView.surfaceProvider)
                }

                val imageAnalysis = ImageAnalysis.Builder()
                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                    .setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_RGBA_8888)
                    .build()

                var lastProcessedTime = 0L

                imageAnalysis.setAnalyzer(cameraExecutor) { imageProxy ->
                    val now = System.currentTimeMillis()
                    if (now - lastProcessedTime < 450L) {
                        imageProxy.close()
                        return@setAnalyzer
                    }
                    lastProcessedTime = now
                    processImageProxy(
                        imageProxy = imageProxy,
                        lensFacing = lensFacing,
                        faceDetector = faceDetector,
                        mainExecutor = ContextCompat.getMainExecutor(ctx),
                        onFaceDetected = onFaceDetected,
                        onNoFace = onNoFace
                    )
                }

                val cameraSelector = CameraSelector.Builder()
                    .requireLensFacing(lensFacing)
                    .build()

                try {
                    cameraProvider.unbindAll()
                    cameraProvider.bindToLifecycle(
                        lifecycleOwner,
                        cameraSelector,
                        preview,
                        imageAnalysis
                    )
                } catch (e: Exception) {
                    Log.e("FaceCameraPreview", "Camera bind failed", e)
                }
            }, ContextCompat.getMainExecutor(ctx))
            previewView
        }
    )
}

@OptIn(ExperimentalGetImage::class)
private fun processImageProxy(
    imageProxy: ImageProxy,
    lensFacing: Int,
    faceDetector: com.google.mlkit.vision.face.FaceDetector,
    mainExecutor: java.util.concurrent.Executor,
    onFaceDetected: (Bitmap, Rect) -> Unit,
    onNoFace: () -> Unit
) {
    val bitmap = imageProxy.toBitmap()
    val rotation = imageProxy.imageInfo.rotationDegrees
    val rotatedBitmap = FaceRecognizer.rotateBitmap(
        bitmap = bitmap,
        rotationDegrees = rotation,
        flipHorizontal = (lensFacing == CameraSelector.LENS_FACING_FRONT)
    )

    val inputImage = InputImage.fromBitmap(rotatedBitmap, 0)
    faceDetector.process(inputImage)
        .addOnSuccessListener { faces ->
            val primaryFace = faces.maxByOrNull { it.boundingBox.width() * it.boundingBox.height() }
            if (primaryFace != null) {
                val cropped = FaceRecognizer.cropFace(rotatedBitmap, primaryFace.boundingBox)
                mainExecutor.execute { onFaceDetected(cropped, primaryFace.boundingBox) }
            } else {
                mainExecutor.execute { onNoFace() }
            }
        }
        .addOnFailureListener {
            mainExecutor.execute { onNoFace() }
        }
        .addOnCompleteListener {
            imageProxy.close()
        }
}
