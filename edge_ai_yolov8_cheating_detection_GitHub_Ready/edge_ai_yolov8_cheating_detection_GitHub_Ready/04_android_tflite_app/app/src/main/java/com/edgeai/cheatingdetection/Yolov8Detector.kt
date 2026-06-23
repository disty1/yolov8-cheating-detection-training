package com.edgeai.cheatingdetection

import android.content.Context
import android.graphics.Bitmap
import android.os.SystemClock
import android.util.Log
import org.tensorflow.lite.Interpreter
import java.io.FileInputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.channels.FileChannel
import java.util.Locale
import kotlin.math.max
import kotlin.math.min

class Yolov8Detector(
    private val context: Context,
    private val modelPath: String,
    private val labelPath: String,
    private val detectorListener: DetectorListener
) {

    interface DetectorListener {
        fun onEmptyDetect()
        fun onDetect(boundingBoxes: List<BoundingBox>, inferenceTime: Long)
        fun onError(error: String)
    }

    data class BoundingBox(
        val x1: Float,
        val y1: Float,
        val x2: Float,
        val y2: Float,
        val cx: Float,
        val cy: Float,
        val w: Float,
        val h: Float,
        val cnf: Float,
        val classId: Int,
        val className: String
    )

    private var interpreter: Interpreter? = null
    private var labels = mutableListOf<String>()

    private var inputWidth = 640
    private var inputHeight = 640

    private val numThreads = 4
    private val confThreshold = 0.55f
    private val iouThreshold = 0.45f

    /*
     * Variabel untuk menghitung rata-rata performa.
     * Hasil rata-rata ini yang paling cocok dimasukkan ke tabel laporan.
     */
    private var metricFrameCount = 0
    private var totalModelLatencyMs = 0.0
    private var totalFps = 0.0
    private var totalMemoryMb = 0.0
    private var totalEndToEndTimeMs = 0.0
    private val metricAverageWindow = 30

    init {
        loadLabels()
        loadModel()
    }

    private fun loadLabels() {
        try {
            labels.clear()

            context.assets.open(labelPath).bufferedReader().useLines { lines ->
                lines.forEach { line ->
                    val trimmed = line.trim()
                    if (trimmed.isNotEmpty()) {
                        labels.add(trimmed)
                    }
                }
            }

            if (labels.isEmpty()) {
                labels = mutableListOf("cheating", "normal")
            }

            Log.d(TAG, "Labels loaded: $labels")

        } catch (e: Exception) {
            labels = mutableListOf("cheating", "normal")
            Log.d(TAG, "labels.txt not found. Using default labels: $labels")
        }
    }

    private fun loadModel() {
        try {
            val options = Interpreter.Options().apply {
                setNumThreads(numThreads)
            }

            val modelBuffer = loadModelFile(context, modelPath)
            interpreter = Interpreter(modelBuffer, options)

            val inputShape = interpreter?.getInputTensor(0)?.shape()
            val outputShape = interpreter?.getOutputTensor(0)?.shape()

            if (inputShape != null && inputShape.size >= 4) {
                inputHeight = inputShape[1]
                inputWidth = inputShape[2]
            }

            Log.d(TAG, "Model loaded: $modelPath")
            Log.d(TAG, "Input shape: ${inputShape?.contentToString()}")
            Log.d(TAG, "Output shape: ${outputShape?.contentToString()}")
            Log.d(TAG, "Input size: ${inputWidth}x${inputHeight}")

        } catch (e: Exception) {
            Log.e(TAG, "Failed to load model", e)
            detectorListener.onError("Failed to load model: ${e.message}")
        }
    }

    private fun loadModelFile(context: Context, modelPath: String): ByteBuffer {
        val fileDescriptor = context.assets.openFd(modelPath)
        val inputStream = FileInputStream(fileDescriptor.fileDescriptor)
        val fileChannel = inputStream.channel
        val startOffset = fileDescriptor.startOffset
        val declaredLength = fileDescriptor.declaredLength

        return fileChannel.map(
            FileChannel.MapMode.READ_ONLY,
            startOffset,
            declaredLength
        )
    }

    fun detect(bitmap: Bitmap) {
        val currentInterpreter = interpreter ?: return

        /*
         * startTime ini menghitung waktu keseluruhan proses detect(),
         * mulai dari resize, preprocessing, inference, parsing, sampai NMS.
         */
        val startTime = SystemClock.uptimeMillis()

        try {
            val resizedBitmap = Bitmap.createScaledBitmap(
                bitmap,
                inputWidth,
                inputHeight,
                true
            )

            val inputBuffer = convertBitmapToByteBuffer(resizedBitmap)

            val outputShape = currentInterpreter.getOutputTensor(0).shape()
            Log.d(TAG, "Output shape runtime: ${outputShape.contentToString()}")

            if (outputShape.size != 3) {
                detectorListener.onError("Unsupported output shape: ${outputShape.contentToString()}")
                return
            }

            val dim1 = outputShape[1]
            val dim2 = outputShape[2]

            val outputBuffer = Array(1) {
                Array(dim1) {
                    FloatArray(dim2)
                }
            }

            /*
             * Bagian ini mengukur latensi khusus model TFLite.
             * Ini yang paling tepat dimasukkan ke kolom "Latensi (ms)".
             */
            val modelStartTime = SystemClock.elapsedRealtimeNanos()

            currentInterpreter.run(inputBuffer, outputBuffer)

            val modelEndTime = SystemClock.elapsedRealtimeNanos()

            val modelLatencyMs = (modelEndTime - modelStartTime) / 1_000_000.0
            val fps = if (modelLatencyMs > 0) 1000.0 / modelLatencyMs else 0.0

            /*
             * inferenceTime ini menghitung total proses dari awal detect().
             * Nilai ini tetap dikirim ke MainActivity seperti kode awal.
             */
            val inferenceTime = SystemClock.uptimeMillis() - startTime

            val usedMemoryMB = getUsedMemoryMB()

            logEdgeMetrics(
                modelLatencyMs = modelLatencyMs,
                fps = fps,
                usedMemoryMB = usedMemoryMB,
                endToEndTimeMs = inferenceTime
            )

            val boxes = parseYoloOutput(
                output = outputBuffer,
                dim1 = dim1,
                dim2 = dim2
            )

            val nmsBoxes = applyNMS(boxes)

            Log.d(TAG, "Raw boxes: ${boxes.size}, NMS boxes: ${nmsBoxes.size}")

            if (nmsBoxes.isEmpty()) {
                detectorListener.onEmptyDetect()
            } else {
                detectorListener.onDetect(nmsBoxes, inferenceTime)
            }

        } catch (e: Exception) {
            Log.e(TAG, "Detection error", e)
            detectorListener.onError("Detection error: ${e.message}")
        }
    }

    private fun getUsedMemoryMB(): Double {
        val runtime = Runtime.getRuntime()
        return (runtime.totalMemory() - runtime.freeMemory()) / (1024.0 * 1024.0)
    }

    private fun logEdgeMetrics(
        modelLatencyMs: Double,
        fps: Double,
        usedMemoryMB: Double,
        endToEndTimeMs: Long
    ) {
        Log.d(
            "EDGE_METRIC",
            String.format(
                Locale.US,
                "Model Latency: %.2f ms | FPS: %.2f | Memory: %.2f MB | End-to-End: %d ms",
                modelLatencyMs,
                fps,
                usedMemoryMB,
                endToEndTimeMs
            )
        )

        metricFrameCount++
        totalModelLatencyMs += modelLatencyMs
        totalFps += fps
        totalMemoryMb += usedMemoryMB
        totalEndToEndTimeMs += endToEndTimeMs.toDouble()

        if (metricFrameCount >= metricAverageWindow) {
            val avgLatency = totalModelLatencyMs / metricFrameCount
            val avgFps = totalFps / metricFrameCount
            val avgMemory = totalMemoryMb / metricFrameCount
            val avgEndToEnd = totalEndToEndTimeMs / metricFrameCount

            Log.d(
                "EDGE_METRIC_AVG",
                String.format(
                    Locale.US,
                    "Average %d frames -> Latency: %.2f ms | FPS: %.2f | Memory: %.2f MB | End-to-End: %.2f ms",
                    metricFrameCount,
                    avgLatency,
                    avgFps,
                    avgMemory,
                    avgEndToEnd
                )
            )

            metricFrameCount = 0
            totalModelLatencyMs = 0.0
            totalFps = 0.0
            totalMemoryMb = 0.0
            totalEndToEndTimeMs = 0.0
        }
    }

    private fun parseYoloOutput(
        output: Array<Array<FloatArray>>,
        dim1: Int,
        dim2: Int
    ): List<BoundingBox> {
        val boxes = mutableListOf<BoundingBox>()
        val numClasses = labels.size

        val isChannelFirst = dim1 < dim2
        val numCandidates = if (isChannelFirst) dim2 else dim1
        val numAttributes = if (isChannelFirst) dim1 else dim2

        Log.d(
            TAG,
            "Parser mode: ${if (isChannelFirst) "[1, attrs, candidates]" else "[1, candidates, attrs]"}, attrs=$numAttributes, candidates=$numCandidates"
        )

        if (numAttributes < 4 + numClasses) {
            Log.e(
                TAG,
                "Output attributes tidak cukup. attrs=$numAttributes, classes=$numClasses"
            )
            return boxes
        }

        for (i in 0 until numCandidates) {
            val cxRaw = getOutputValue(output, isChannelFirst, 0, i)
            val cyRaw = getOutputValue(output, isChannelFirst, 1, i)
            val wRaw = getOutputValue(output, isChannelFirst, 2, i)
            val hRaw = getOutputValue(output, isChannelFirst, 3, i)

            var maxScore = -1f
            var classId = -1

            for (cls in 0 until numClasses) {
                val score = getOutputValue(output, isChannelFirst, 4 + cls, i)

                if (score > maxScore) {
                    maxScore = score
                    classId = cls
                }
            }

            if (maxScore < confThreshold || classId < 0) {
                continue
            }

            val normalized = cxRaw <= 1.5f &&
                    cyRaw <= 1.5f &&
                    wRaw <= 1.5f &&
                    hRaw <= 1.5f

            val cx = if (normalized) cxRaw * inputWidth else cxRaw
            val cy = if (normalized) cyRaw * inputHeight else cyRaw
            val w = if (normalized) wRaw * inputWidth else wRaw
            val h = if (normalized) hRaw * inputHeight else hRaw

            var x1 = cx - w / 2f
            var y1 = cy - h / 2f
            var x2 = cx + w / 2f
            var y2 = cy + h / 2f

            x1 = x1.coerceIn(0f, inputWidth.toFloat())
            y1 = y1.coerceIn(0f, inputHeight.toFloat())
            x2 = x2.coerceIn(0f, inputWidth.toFloat())
            y2 = y2.coerceIn(0f, inputHeight.toFloat())

            val boxWidth = x2 - x1
            val boxHeight = y2 - y1

            if (boxWidth <= 1f || boxHeight <= 1f) {
                continue
            }

            val className = labels.getOrNull(classId) ?: "unknown"

            boxes.add(
                BoundingBox(
                    x1 = x1,
                    y1 = y1,
                    x2 = x2,
                    y2 = y2,
                    cx = cx,
                    cy = cy,
                    w = boxWidth,
                    h = boxHeight,
                    cnf = maxScore,
                    classId = classId,
                    className = className
                )
            )
        }

        return boxes
    }

    private fun getOutputValue(
        output: Array<Array<FloatArray>>,
        isChannelFirst: Boolean,
        attributeIndex: Int,
        candidateIndex: Int
    ): Float {
        return if (isChannelFirst) {
            output[0][attributeIndex][candidateIndex]
        } else {
            output[0][candidateIndex][attributeIndex]
        }
    }

    private fun convertBitmapToByteBuffer(bitmap: Bitmap): ByteBuffer {
        val byteBuffer = ByteBuffer.allocateDirect(
            1 * inputWidth * inputHeight * 3 * 4
        )

        byteBuffer.order(ByteOrder.nativeOrder())

        val intValues = IntArray(inputWidth * inputHeight)

        bitmap.getPixels(
            intValues,
            0,
            bitmap.width,
            0,
            0,
            bitmap.width,
            bitmap.height
        )

        var pixel = 0

        for (y in 0 until inputHeight) {
            for (x in 0 until inputWidth) {
                val value = intValues[pixel++]

                val r = ((value shr 16) and 0xFF) / 255.0f
                val g = ((value shr 8) and 0xFF) / 255.0f
                val b = (value and 0xFF) / 255.0f

                byteBuffer.putFloat(r)
                byteBuffer.putFloat(g)
                byteBuffer.putFloat(b)
            }
        }

        byteBuffer.rewind()
        return byteBuffer
    }

    private fun applyNMS(boxes: List<BoundingBox>): List<BoundingBox> {
        if (boxes.isEmpty()) return emptyList()

        val sortedBoxes = boxes.sortedByDescending { it.cnf }.toMutableList()
        val selectedBoxes = mutableListOf<BoundingBox>()

        while (sortedBoxes.isNotEmpty()) {
            val bestBox = sortedBoxes.removeAt(0)
            selectedBoxes.add(bestBox)

            val iterator = sortedBoxes.iterator()

            while (iterator.hasNext()) {
                val nextBox = iterator.next()

                if (calculateIoU(bestBox, nextBox) > iouThreshold) {
                    iterator.remove()
                }
            }
        }

        return selectedBoxes
            .sortedByDescending { it.cnf }
            .take(15)
    }

    private fun calculateIoU(box1: BoundingBox, box2: BoundingBox): Float {
        val x1 = max(box1.x1, box2.x1)
        val y1 = max(box1.y1, box2.y1)
        val x2 = min(box1.x2, box2.x2)
        val y2 = min(box1.y2, box2.y2)

        val intersectionWidth = max(0f, x2 - x1)
        val intersectionHeight = max(0f, y2 - y1)
        val intersectionArea = intersectionWidth * intersectionHeight

        val box1Area = max(0f, box1.x2 - box1.x1) * max(0f, box1.y2 - box1.y1)
        val box2Area = max(0f, box2.x2 - box2.x1) * max(0f, box2.y2 - box2.y1)

        val unionArea = box1Area + box2Area - intersectionArea

        if (unionArea <= 0f) return 0f

        return intersectionArea / unionArea
    }

    fun close() {
        try {
            interpreter?.close()
            interpreter = null
        } catch (e: Exception) {
            Log.e(TAG, "Error closing interpreter", e)
        }
    }

    companion object {
        private const val TAG = "Yolov8Detector"
    }
}