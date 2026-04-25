package com.wardrobeai.ml;

import java.util.List;

// результат классификации ML Kit, переведённый в домен приложения
// tempMin/tempMax и defaultSeasons - предложения; пользователь редактирует в форме
public class ClothingClassification {
    public String       category;       // OUTERWEAR, TOP, BOTTOM, SHOES, ACCESSORY
    public String       subcategory;    // jacket, t-shirt, jeans, sneakers…
    public String       color;
    public List<String> tags;           // дополнительные лейблы ML Kit
    public float        confidence;
    public int          tempMin        = 10;
    public int          tempMax        = 30;
    public String       defaultSeasons = "UNIVERSAL";

    public ClothingClassification() {}

    public ClothingClassification(String category, String subcategory, String color,
                                  List<String> tags, float confidence,
                                  int tempMin, int tempMax, String defaultSeasons) {
        this.category       = category;
        this.subcategory    = subcategory;
        this.color          = color;
        this.tags           = tags;
        this.confidence     = confidence;
        this.tempMin        = tempMin;
        this.tempMax        = tempMax;
        this.defaultSeasons = defaultSeasons;
    }
}
