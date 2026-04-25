package com.wardrobeai.data.local.entity;

import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;

@Entity(tableName = "outfit_items",
        primaryKeys = {"outfitId", "itemId"},
        foreignKeys = {
                @ForeignKey(entity = Outfit.class,
                        parentColumns = "id",
                        childColumns = "outfitId",
                        onDelete = ForeignKey.CASCADE),
                @ForeignKey(entity = ClothingItem.class,
                        parentColumns = "id",
                        childColumns = "itemId",
                        onDelete = ForeignKey.CASCADE)
        },
        indices = {@Index("outfitId"), @Index("itemId")})
public class OutfitItem {

    public long outfitId;
    public long itemId;
    public String slot; // OUTERWEAR, TOP, BOTTOM, SHOES, ACCESSORY
}
