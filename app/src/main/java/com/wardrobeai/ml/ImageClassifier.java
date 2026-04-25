package com.wardrobeai.ml;

import android.graphics.Bitmap;

import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.label.ImageLabeler;
import com.google.mlkit.vision.label.ImageLabeling;
import com.google.mlkit.vision.label.defaults.ImageLabelerOptions;

public class ImageClassifier {

    public interface OnClassificationResult {
        void onResult(ClothingClassification classification);
        void onError(Exception e);
    }

    private final ImageLabeler labeler;

    public ImageClassifier() {
        ImageLabelerOptions options = new ImageLabelerOptions.Builder()
                .setConfidenceThreshold(0.60f) // чтобы не было мусора
                .build();
        this.labeler = ImageLabeling.getClient(options);
    }

    public void classify(Bitmap bitmap, OnClassificationResult callback) {
        InputImage image = InputImage.fromBitmap(bitmap, 0);
        labeler.process(image)
                .addOnSuccessListener(labels -> {
                    ClothingClassification result = LabelMapper.map(labels);
                    callback.onResult(result);
                })
                .addOnFailureListener(callback::onError);
    }

    public void close() {
        labeler.close();
    }
}
