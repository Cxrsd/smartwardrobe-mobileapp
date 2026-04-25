package com.wardrobeai.util;

import android.graphics.Bitmap;
import android.graphics.Color;

// доминирующий цвет фото — выборка сетки пикселей + евклидово расстояние до палитры RGB
public final class ColorExtractor {

    private ColorExtractor() {}

    // эталонные цвета палитры: {R, G, B}
    private static final int[][] PALETTE = {
            {15,  15,  15},   // black
            {245, 245, 245},  // white
            {130, 130, 130},  // gray
            {210, 45,  45},   // red
            {50,  80,  200},  // blue
            {50,  155, 60},   // green
            {240, 215, 40},   // yellow
            {240, 125, 25},   // orange
            {230, 100, 165},  // pink
            {130, 55,  175},  // purple
            {100, 60,  30},   // brown
            {215, 195, 155},  // beige
    };

    private static final String[] NAMES = {
            "black", "white", "gray", "red", "blue", "green",
            "yellow", "orange", "pink", "purple", "brown", "beige"
    };

    // возвращает ключ из Constants.COLORS; сетка 20×20 -> голосование по ближайшему цвету палитры
    public static String extractDominant(Bitmap bitmap) {
        if (bitmap == null) return "black";

        int w    = bitmap.getWidth();
        int h    = bitmap.getHeight();
        int step = Math.max(1, Math.min(w, h) / 20);

        int[] votes = new int[PALETTE.length];

        for (int y = 0; y < h; y += step) {
            for (int x = 0; x < w; x += step) {
                int pixel = bitmap.getPixel(x, y);
                votes[nearestIndex(Color.red(pixel), Color.green(pixel), Color.blue(pixel))]++;
            }
        }

        int best = 0;
        for (int i = 1; i < votes.length; i++) {
            if (votes[i] > votes[best]) best = i;
        }
        return NAMES[best];
    }

    private static int nearestIndex(int r, int g, int b) {
        int    best     = 0;
        double bestDist = Double.MAX_VALUE;
        for (int i = 0; i < PALETTE.length; i++) {
            int dr = r - PALETTE[i][0];
            int dg = g - PALETTE[i][1];
            int db = b - PALETTE[i][2];
            double dist = (double) dr * dr + (double) dg * dg + (double) db * db;
            if (dist < bestDist) { bestDist = dist; best = i; }
        }
        return best;
    }
}
