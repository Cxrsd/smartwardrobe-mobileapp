package com.wardrobeai.data.local.entity;

import androidx.room.Embedded;
import androidx.room.Relation;

import java.util.List;

public class ClothingItemWithTags {

    @Embedded
    public ClothingItem item;

    @Relation(parentColumn = "id", entityColumn = "itemId")
    public List<Tag> tags;
}
