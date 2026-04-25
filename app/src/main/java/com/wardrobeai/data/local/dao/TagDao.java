package com.wardrobeai.data.local.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;

import com.wardrobeai.data.local.entity.Tag;

import java.util.List;

@Dao
public interface TagDao {

    @Insert
    long insert(Tag tag);

    @Insert
    void insertAll(List<Tag> tags);

    @Delete
    void delete(Tag tag);

    @Query("SELECT * FROM tags WHERE itemId = :itemId")
    LiveData<List<Tag>> getTagsForItem(long itemId);

    @Query("SELECT * FROM tags WHERE itemId = :itemId")
    List<Tag> getTagsForItemSync(long itemId);

    @Query("DELETE FROM tags WHERE itemId = :itemId AND source = :source")
    void deleteByItemAndSource(long itemId, String source);

    @Query("SELECT DISTINCT name FROM tags ORDER BY name")
    LiveData<List<String>> getAllTagNames();
}
