package com.wardrobeai.data.local.entity;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "outfits")
public class Outfit {

    @PrimaryKey(autoGenerate = true)
    public long id;

    public String name;
    public long createdAt;
    public float weatherTemp;
    public String weatherCondition;
    public String context;
    public boolean isFavorite;
}
