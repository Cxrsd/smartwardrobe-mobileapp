package com.wardrobeai.ml;

import com.google.mlkit.vision.label.ImageLabel;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

// маппинг лейблов ML Kit на категории, диапазоны температур и сезоны
// температуры - предзаполнение для формы, пользователь корректирует сам
// потом можно будет добавить ранжирование по тегу (jeans или leater свои диапазоны)
public class LabelMapper {

    private static final Map<String, String[]> LABEL_TO_CATEGORY = new HashMap<>();
    private static final Map<String, int[]>    LABEL_TO_TEMP     = new HashMap<>();
    private static final Map<String, String>   LABEL_TO_SEASONS  = new HashMap<>();

    static {
        // верх
        put("T-shirt",   "TOP",       "t-shirt",   20, 35, "SUMMER");
        put("Shirt",     "TOP",       "shirt",     15, 30, "SPRING,SUMMER,AUTUMN");
        put("Top",       "TOP",       "top",       20, 35, "SUMMER");
        put("Blouse",    "TOP",       "blouse",    15, 30, "SPRING,SUMMER,AUTUMN");
        put("Sweater",   "TOP",       "sweater",    5, 18, "WINTER,SPRING,AUTUMN");
        put("Hoodie",    "TOP",       "hoodie",     8, 22, "SPRING,AUTUMN");
        put("Dress",     "TOP",       "dress",     18, 35, "SUMMER");

        // низ
        put("Jeans",     "BOTTOM",    "jeans",      5, 25, "WINTER,SPRING,AUTUMN");
        put("Trousers",  "BOTTOM",    "trousers",   5, 25, "WINTER,SPRING,AUTUMN");
        put("Shorts",    "BOTTOM",    "shorts",    22, 40, "SUMMER");
        put("Skirt",     "BOTTOM",    "skirt",     15, 30, "SPRING,SUMMER,AUTUMN");

        // верхняя одежда
        put("Outerwear", "OUTERWEAR", "outerwear", -10, 12, "WINTER,SPRING,AUTUMN");
        put("Jacket",    "OUTERWEAR", "jacket",      0, 15, "WINTER,SPRING,AUTUMN");
        put("Coat",      "OUTERWEAR", "coat",      -20,  8, "WINTER");
        put("Suit",      "OUTERWEAR", "suit",       10, 25, "SPRING,SUMMER,AUTUMN");

        // обувь
        put("Shoe",      "SHOES",     "shoes",      5, 25, "SPRING,SUMMER,AUTUMN");
        put("Footwear",  "SHOES",     "shoes",      5, 30, "UNIVERSAL");
        put("Boot",      "SHOES",     "boots",    -15, 12, "WINTER,SPRING,AUTUMN");
        put("Sneakers",  "SHOES",     "sneakers",   5, 30, "SPRING,SUMMER,AUTUMN");
        put("Sandal",    "SHOES",     "sandals",   22, 40, "SUMMER");

        // аксессуары
        put("Hat",       "ACCESSORY", "hat",       -20, 40, "UNIVERSAL");
        put("Scarf",     "ACCESSORY", "scarf",     -20, 10, "WINTER,SPRING,AUTUMN");
        put("Bag",       "ACCESSORY", "bag",       -20, 40, "UNIVERSAL");
        put("Glasses",   "ACCESSORY", "glasses",   -20, 40, "UNIVERSAL");
        put("Watch",     "ACCESSORY", "watch",     -20, 40, "UNIVERSAL");
        put("Belt",      "ACCESSORY", "belt",      -20, 40, "UNIVERSAL");
    }

    private static void put(String label, String category, String subcategory,
                            int tempMin, int tempMax, String seasons) {
        LABEL_TO_CATEGORY.put(label, new String[]{category, subcategory});
        LABEL_TO_TEMP.put(label, new int[]{tempMin, tempMax});
        LABEL_TO_SEASONS.put(label, seasons);
    }

    private static final Map<String, String> COLOR_LABELS = new HashMap<>();
    static {
        COLOR_LABELS.put("Red",    "red");
        COLOR_LABELS.put("Blue",   "blue");
        COLOR_LABELS.put("Green",  "green");
        COLOR_LABELS.put("Black",  "black");
        COLOR_LABELS.put("White",  "white");
        COLOR_LABELS.put("Yellow", "yellow");
        COLOR_LABELS.put("Pink",   "pink");
        COLOR_LABELS.put("Purple", "purple");
        COLOR_LABELS.put("Orange", "orange");
        COLOR_LABELS.put("Brown",  "brown");
        COLOR_LABELS.put("Gray",   "gray");
        COLOR_LABELS.put("Grey",   "gray");
        COLOR_LABELS.put("Beige",  "beige");
    }

    // более высокий порог чем у категории - снижает шум в тегах
    private static final float TAG_MIN_CONFIDENCE = 0.72f;
    private static final int   TAG_MAX_COUNT      = 4;

    public static ClothingClassification map(List<ImageLabel> labels) {
        String category       = null;
        String subcategory    = null;
        String color          = null;
        int    tempMin        = 10;
        int    tempMax        = 30;
        String defaultSeasons = "UNIVERSAL";
        List<String> tags     = new ArrayList<>();
        float bestConfidence  = 0f;

        for (ImageLabel label : labels) {
            String text = label.getText();
            float  conf = label.getConfidence();

            // категория определяется по наиболее уверенному совпадению
            String[] mapping = LABEL_TO_CATEGORY.get(text);
            if (mapping != null && conf > bestConfidence) {
                category       = mapping[0];
                subcategory    = mapping[1];
                bestConfidence = conf;
                int[] temps    = LABEL_TO_TEMP.get(text);
                if (temps != null) { tempMin = temps[0]; tempMax = temps[1]; }
                String seas    = LABEL_TO_SEASONS.get(text);
                if (seas != null) defaultSeasons = seas;
            }

            String colorVal = COLOR_LABELS.get(text);
            if (colorVal != null && color == null) color = colorVal;

            // в теги попадает только то, что не стало категорией/цветом и прошло порог
            if (mapping == null && !COLOR_LABELS.containsKey(text)
                    && conf >= TAG_MIN_CONFIDENCE
                    && tags.size() < TAG_MAX_COUNT) {
                tags.add(text.toLowerCase());
            }
        }

        return new ClothingClassification(category, subcategory, color, tags,
                bestConfidence, tempMin, tempMax, defaultSeasons);
    }
}
