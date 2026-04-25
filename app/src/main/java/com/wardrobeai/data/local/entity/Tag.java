package com.wardrobeai.data.local.entity;

import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.room.PrimaryKey;

@Entity(tableName = "tags",
        foreignKeys = @ForeignKey(
                entity = ClothingItem.class,
                parentColumns = "id",
                childColumns = "itemId",
                onDelete = ForeignKey.CASCADE),
        indices = @Index("itemId"))
public class Tag {

    @PrimaryKey(autoGenerate = true)
    public long id;

    public long itemId;
    public String name;
    public String source; // "ML_KIT" or "USER"
}
