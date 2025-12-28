package com.example.trinetraos.ai

import android.graphics.Bitmap
import com.google.mlkit.common.model.LocalModel
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.objects.ObjectDetection
import com.google.mlkit.vision.objects.custom.CustomObjectDetectorOptions
import com.google.mlkit.vision.objects.ObjectDetector

class MLKitObjectDetector {

    private val detector: ObjectDetector

    init {
        val localModel =
            LocalModel.Builder().setAssetFilePath("efficientdet_lite0.tflite").build()

        val options =
            CustomObjectDetectorOptions.Builder(localModel)
                .setDetectorMode(CustomObjectDetectorOptions.SINGLE_IMAGE_MODE)
                .enableMultipleObjects()
                .enableClassification()
                .setClassificationConfidenceThreshold(0.5f)
                .setMaxPerObjectLabelCount(3)
                .build()

        detector = ObjectDetection.getClient(options)
    }

    fun detect(bitmap: Bitmap, onDetected: (String) -> Unit) {
        val image = InputImage.fromBitmap(bitmap, 0)
        detector.process(image)
            .addOnSuccessListener { detectedObjects ->
                if (detectedObjects.isNotEmpty() && detectedObjects[0].labels.isNotEmpty()) {
                    val label = detectedObjects[0].labels[0].text
                    onDetected(label)
                }
            }
    }
}
