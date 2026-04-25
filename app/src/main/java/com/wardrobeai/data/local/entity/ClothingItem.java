package com.wardrobeai.data.local.entity;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "clothing_items")
public class ClothingItem {

    @PrimaryKey(autoGenerate = true)
    public long id;

    public String imagePath;
    public String name;
    public String category;    // OUTERWEAR, TOP, BOTTOM, SHOES, ACCESSORY
    public String subcategory;
    public String color;       // один или несколько через запятую: "blue,white"
    public String style;       // CASUAL, FORMAL, SPORT, STREET или любая своя строка

    // комфортный диапазон уличной температуры (°C); по нему движок скорит совпадение
    public int tempMin = 10;
    public int tempMax = 30;

    // сезоны через запятую: "WINTER,AUTUMN" или "UNIVERSAL"; TEXT в SQLite — не массив
    public String seasons = "UNIVERSAL";

    public int  timesSelected;
    public long createdAt;
    public Long lastWornAt;

    // FRESH / SLIGHTLY_WORN / DIRTY; DIRTY исключается из генерации образа
    public String status = "FRESH";
}
