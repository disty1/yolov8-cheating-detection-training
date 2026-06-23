package com.edgeai.cheatingdetection

import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.Matrix
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.core.content.ContextCompat
import com.edgeai.cheatingdetection.databinding.ActivityMainBinding
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

class MainActivity : AppCompatActivity(), Yolov8Detector.DetectorListener {

    private lateinit var binding: ActivityMainBinding
    private var detector: Yolov8Detector? = null
    private lateinit var imageSaver: ImageSaver
    private val personTracker = UniquePersonTracker()
    private lateinit var cameraExecutor: ExecutorService

    private var latestFrameBitmap: Bitmap? = null
    private var dismissRunnable: Runnable? = null

    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val cameraGranted = permissions[android.Manifest.permission.CAMERA] ?: false

        if (cameraGranted) {
            startCamera()
        } else {
            Toast.makeText(
                this,
                "Izin kamera diperlukan untuk menjalankan aplikasi.",
                Toast.LENGTH_LONG
            ).show()
            finish()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.overlayView.bringToFront()
        binding.statusHeader.bringToFront()
        binding.notificationBar.bringToFront()

        imageSaver = ImageSaver(this)
        cameraExecutor = Executors.newSingleThreadExecutor()

        detector = Yolov8Detector(
            context = this,
            modelPath = "best_yolov8n_seg_cheating_float32.tflite",
            labelPath = "labels.txt",
            detectorListener = this
        )

        checkPermissions()
    }

    private fun checkPermissions() {
        val permissions = mutableListOf(android.Manifest.permission.CAMERA)

        if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.P) {
            permissions.add(android.Manifest.permission.WRITE_EXTERNAL_STORAGE)
        }

        val missingPermissions = permissions.filter {
            ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED
        }

        if (missingPermissions.isNotEmpty()) {
            requestPermissionLauncher.launch(missingPermissions.toTypedArray())
        } else {
            startCamera()
        }
    }

    private fun startCamera() {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(this)

        cameraProviderFuture.addListener({
            val cameraProvider = cameraProviderFuture.get()

            val preview = Preview.Builder()
                .build()
                .also {
                    it.setSurfaceProvider(binding.viewFinder.surfaceProvider)
                }

            val imageAnalyzer = ImageAnalysis.Builder()
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                .build()
                .also { analysis ->
                    analysis.setAnalyzer(cameraExecutor) { imageProxy ->
                        try {
                            val rotationDegrees = imageProxy.imageInfo.rotationDegrees

                            val bitmap = imageProxy.toBitmap()

                            val rotatedBitmap = if (rotationDegrees != 0) {
                                val matrix = Matrix().apply {
                                    postRotate(rotationDegrees.toFloat())
                                }

                                Bitmap.createBitmap(
                                    bitmap,
                                    0,
                                    0,
                                    bitmap.width,
                                    bitmap.height,
                                    matrix,
                                    true
                                )
                            } else {
                                bitmap
                            }

                            latestFrameBitmap = rotatedBitmap
                            detector?.detect(rotatedBitmap)

                        } catch (e: Exception) {
                            Log.e(TAG, "Frame analysis error", e)
                        } finally {
                            imageProxy.close()
                        }
                    }
                }

            val cameraSelector = CameraSelector.DEFAULT_BACK_CAMERA

            try {
                cameraProvider.unbindAll()

                cameraProvider.bindToLifecycle(
                    this,
                    cameraSelector,
                    preview,
                    imageAnalyzer
                )

                runOnUiThread {
                    binding.tvStatus.text = "SITUASI AMAN"
                    binding.tvStatus.setTextColor(Color.GREEN)

                    binding.overlayView.bringToFront()
                    binding.statusHeader.bringToFront()
                    binding.notificationBar.bringToFront()
                }

            } catch (e: Exception) {
                Log.e(TAG, "Camera binding failed", e)

                runOnUiThread {
                    binding.tvStatus.text = "KAMERA ERROR"
                    binding.tvStatus.setTextColor(Color.RED)
                }
            }

        }, ContextCompat.getMainExecutor(this))
    }

    override fun onEmptyDetect() {
        runOnUiThread {
            personTracker.update(emptyList())

            binding.overlayView.setResults(emptyList())
            binding.overlayView.bringToFront()

            binding.tvStatus.text = "SITUASI AMAN"
            binding.tvStatus.setTextColor(Color.GREEN)
            binding.tvInference.text = "Inference: -- ms"
            binding.tvFps.text = "Status: Memantau"

            Log.d(TAG, "Detection result: 0 box")
        }
    }

    override fun onDetect(
        boundingBoxes: List<Yolov8Detector.BoundingBox>,
        inferenceTime: Long
    ) {
        runOnUiThread {
            Log.d(TAG, "Detection result: ${boundingBoxes.size} box")

            for (box in boundingBoxes) {
                Log.d(
                    TAG,
                    "Box: ${box.className}, conf=${box.cnf}, x1=${box.x1}, y1=${box.y1}, x2=${box.x2}, y2=${box.y2}"
                )
            }

            val trackedDetections = personTracker.update(boundingBoxes)

            binding.overlayView.setResults(trackedDetections)
            binding.overlayView.bringToFront()

            binding.tvInference.text = "Inference: ${inferenceTime} ms"
            binding.tvFps.text = "Status: ${trackedDetections.size} objek"

            val cheatingDetections = trackedDetections.filter {
                it.box.className.equals("cheating", ignoreCase = true)
            }

            if (cheatingDetections.isNotEmpty()) {
                binding.tvStatus.text = "KECURANGAN TERDETEKSI!"
                binding.tvStatus.setTextColor(Color.RED)

                val newCheatingTracks = cheatingDetections.filter {
                    it.shouldSaveCheating
                }

                val bitmapToSave = latestFrameBitmap

                if (bitmapToSave != null) {
                    for (tracked in newCheatingTracks) {
                        val trackId = tracked.trackId

                        imageSaver.saveCheatingImageWithOverlay(
                            originalBitmap = bitmapToSave,
                            trackedBoxes = trackedDetections,
                            targetTrackId = trackId
                        ) { uri ->
                            val success = uri != null

                            personTracker.onSaveResult(trackId, success)

                            if (success) {
                                showSavedToast(
                                    personId = trackId,
                                    fileName = uri?.lastPathSegment ?: "BuktiFoto"
                                )
                            } else {
                                Log.e(TAG, "Failed saving image for ID $trackId")
                            }
                        }
                    }
                } else {
                    for (tracked in newCheatingTracks) {
                        personTracker.onSaveResult(tracked.trackId, false)
                    }

                    Log.e(TAG, "latestFrameBitmap is null, cannot save image")
                }

            } else {
                binding.tvStatus.text = "SITUASI AMAN"
                binding.tvStatus.setTextColor(Color.GREEN)
            }
        }
    }

    override fun onError(error: String) {
        runOnUiThread {
            Toast.makeText(
                this,
                "AI Detector Error: $error",
                Toast.LENGTH_SHORT
            ).show()

            Log.e(TAG, "Detector error: $error")
        }
    }

    private fun showSavedToast(personId: Int, fileName: String) {
        binding.tvNotificationTitle.text = "ID $personId - BUKTI KECURANGAN DISIMPAN"
        binding.tvNotificationPath.text =
            "Foto: $fileName disimpan ke Pictures/CheatingDetections"

        binding.notificationBar.visibility = View.VISIBLE
        binding.notificationBar.bringToFront()

        dismissRunnable?.let {
            binding.notificationBar.removeCallbacks(it)
        }

        dismissRunnable = Runnable {
            binding.notificationBar.visibility = View.GONE
        }

        binding.notificationBar.postDelayed(dismissRunnable, 4000)
    }

    override fun onDestroy() {
        super.onDestroy()

        detector?.close()
        cameraExecutor.shutdown()
    }

    companion object {
        private const val TAG = "CheatingMainActivity"
    }
}