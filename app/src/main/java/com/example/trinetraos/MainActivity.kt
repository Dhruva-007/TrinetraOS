package com.example.trinetraos

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.provider.Settings
import android.speech.tts.TextToSpeech
import android.widget.Button
import android.widget.Switch
import androidx.appcompat.app.AppCompatActivity
import androidx.camera.core.*
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.example.trinetraos.detection.SimpleMotionDetector
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.label.ImageLabeling
import com.google.mlkit.vision.label.defaults.ImageLabelerOptions
import java.util.*
import java.util.concurrent.Executors

@androidx.camera.core.ExperimentalGetImage
class MainActivity : AppCompatActivity() {

    private lateinit var previewView: PreviewView
    private lateinit var tts: TextToSpeech
    private lateinit var modeSwitch: Switch
    private lateinit var enableButton: Button

    private val motionDetector = SimpleMotionDetector()
    private val cameraExecutor = Executors.newSingleThreadExecutor()

    private var lastSpoken = 0L
    private var navigationMode = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        previewView = findViewById(R.id.cameraPreview)
        modeSwitch = findViewById(R.id.modeSwitch)
        enableButton = findViewById(R.id.enableService)

        // ENABLE BUTTON
        enableButton.setOnClickListener {
            speak("Opening accessibility settings")
            openAccessibilitySettings()
        }

        // MODE TOGGLE
        modeSwitch.setOnCheckedChangeListener { _, isChecked ->
            navigationMode = isChecked
            speak(if (isChecked) "Navigation mode on" else "Object mode on")
        }

        tts = TextToSpeech(this) {
            if (it == TextToSpeech.SUCCESS) {
                tts.language = Locale.US
            }
        }

        if (hasCameraPermission()) startCamera()
        else ActivityCompat.requestPermissions(
            this,
            arrayOf(Manifest.permission.CAMERA),
            100
        )
    }

    private fun hasCameraPermission(): Boolean =
        ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED

    private fun startCamera() {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(this)

        cameraProviderFuture.addListener({
            val cameraProvider = cameraProviderFuture.get()

            val preview = Preview.Builder().build()
            preview.setSurfaceProvider(previewView.surfaceProvider)

            val analyzer = ImageAnalysis.Builder()
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                .build()

            analyzer.setAnalyzer(cameraExecutor) { image ->
                analyzeFrame(image)
            }

            cameraProvider.bindToLifecycle(
                this,
                CameraSelector.DEFAULT_BACK_CAMERA,
                preview,
                analyzer
            )
        }, ContextCompat.getMainExecutor(this))
    }

    private fun analyzeFrame(image: ImageProxy) {
        val mediaImage = image.image ?: run {
            image.close()
            return
        }

        val inputImage =
            InputImage.fromMediaImage(mediaImage, image.imageInfo.rotationDegrees)

        val labeler = ImageLabeling.getClient(ImageLabelerOptions.DEFAULT_OPTIONS)

        labeler.process(inputImage)
            .addOnSuccessListener { labels ->
                if (labels.isNotEmpty() && canSpeak()) {
                    val best = labels.maxByOrNull { it.confidence } ?: return@addOnSuccessListener
                    val direction = estimateDirection(image.width)
                    val distance = estimateDistance(best.confidence)

                    val message = if (navigationMode) {
                        "$distance object on the $direction"
                    } else {
                        "${best.text} detected"
                    }

                    speak(message)
                }
            }

        if (motionDetector.detectMotion(image) && canSpeak()) {
            speak("Movement detected")
        }

        image.close()
    }

    private fun estimateDirection(width: Int): String {
        val center = width / 2
        return when {
            center < width * 0.33 -> "left"
            center > width * 0.66 -> "right"
            else -> "center"
        }
    }

    private fun estimateDistance(confidence: Float): String {
        return when {
            confidence > 0.85 -> "very close"
            confidence > 0.65 -> "near"
            else -> "far"
        }
    }

    private fun canSpeak(): Boolean {
        val now = System.currentTimeMillis()
        if (now - lastSpoken > 3500) {
            lastSpoken = now
            return true
        }
        return false
    }

    private fun speak(text: String) {
        tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "TRINETRA")
    }

    private fun openAccessibilitySettings() {
        try {
            val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            startActivity(intent)
        } catch (e: Exception) {
            speak("Unable to open accessibility settings")
        }
    }

    override fun onDestroy() {
        cameraExecutor.shutdown()
        tts.shutdown()
        super.onDestroy()
    }
}
