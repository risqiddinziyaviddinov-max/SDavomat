package uz.unidavomat.app.ml

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Matrix
import android.graphics.Rect
import org.tensorflow.lite.Interpreter
import java.io.FileInputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.MappedByteBuffer
import java.nio.channels.FileChannel
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

class FaceRecognizer(context: Context) {

    private val interpreter: Interpreter
    private val inputSize: Int
    private val outputSize: Int

    init {
        val modelBuffer = loadModelFile(context, "mobile_face_net.tflite")
        val options = Interpreter.Options().apply {
            numThreads = 4
        }
        interpreter = Interpreter(modelBuffer, options)
        val inputShape = interpreter.getInputTensor(0).shape() // [1, H, W, 3]
        inputSize = inputShape[1]
        val outputShape = interpreter.getOutputTensor(0).shape() // [1, D]
        outputSize = outputShape[1]
    }

    private fun loadModelFile(context: Context, modelName: String): MappedByteBuffer {
        val fileDescriptor = context.assets.openFd(modelName)
        FileInputStream(fileDescriptor.fileDescriptor).use { inputStream ->
            val fileChannel = inputStream.channel
            return fileChannel.map(
                FileChannel.MapMode.READ_ONLY,
                fileDescriptor.startOffset,
                fileDescriptor.declaredLength
            )
        }
    }

    fun getEmbedding(faceBitmap: Bitmap): FloatArray {
        val resized = Bitmap.createScaledBitmap(faceBitmap, inputSize, inputSize, true)
        val inputBuffer = ByteBuffer.allocateDirect(4 * inputSize * inputSize * 3).apply {
            order(ByteOrder.nativeOrder())
        }

        val intValues = IntArray(inputSize * inputSize)
        resized.getPixels(intValues, 0, inputSize, 0, 0, inputSize, inputSize)

        for (pixel in intValues) {
            val r = ((pixel shr 16) and 0xFF)
            val g = ((pixel shr 8) and 0xFF)
            val b = (pixel and 0xFF)
            inputBuffer.putFloat((r - 127.5f) / 128.0f)
            inputBuffer.putFloat((g - 127.5f) / 128.0f)
            inputBuffer.putFloat((b - 127.5f) / 128.0f)
        }

        val output = Array(1) { FloatArray(outputSize) }
        interpreter.run(inputBuffer, output)
        return l2Normalize(output[0])
    }

    private fun l2Normalize(embedding: FloatArray): FloatArray {
        var sum = 0f
        for (v in embedding) sum += v * v
        val norm = sqrt(sum).coerceAtLeast(1e-6f)
        return FloatArray(embedding.size) { i -> embedding[i] / norm }
    }

    fun cosineSimilarity(a: FloatArray, b: FloatArray): Float {
        if (a.size != b.size || a.isEmpty()) return 0f
        var dot = 0f
        for (i in a.indices) {
            dot += a[i] * b[i]
        }
        return dot
    }

    fun close() {
        interpreter.close()
    }

    companion object {
        const val MATCH_THRESHOLD = 0.90f

        fun rotateBitmap(bitmap: Bitmap, rotationDegrees: Int, flipHorizontal: Boolean = false): Bitmap {
            val matrix = Matrix().apply {
                if (rotationDegrees != 0) postRotate(rotationDegrees.toFloat())
                if (flipHorizontal) postScale(-1f, 1f, bitmap.width / 2f, bitmap.height / 2f)
            }
            return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
        }

        fun cropFace(bitmap: Bitmap, boundingBox: Rect): Bitmap {
            val left = max(0, boundingBox.left)
            val top = max(0, boundingBox.top)
            val right = min(bitmap.width, boundingBox.right)
            val bottom = min(bitmap.height, boundingBox.bottom)
            val width = max(1, right - left)
            val height = max(1, bottom - top)
            return Bitmap.createBitmap(bitmap, left, top, width, height)
        }
    }
}
