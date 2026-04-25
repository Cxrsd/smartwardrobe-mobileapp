package com.wardrobeai.data.local.entity;

import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.room.PrimaryKey;

@Entity(tableName = "wear_history",
        foreignKeys = @ForeignKey(
                entity = ClothingItem.class,
                parentColumns = "id",
                childColumns = "itemId",
                onDelete = ForeignKey.CASCADE),
        indices = @Index("itemId"))
public class WearHistory {

    @PrimaryKey(autoGenerate = true)
    public long id;

    public long itemId;
    public long wornDate;
    public float weatherTemp;
    public String weatherCondition;
    public String context; // work, casual, sport, date, walk
}
