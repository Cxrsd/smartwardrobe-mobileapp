package com.wardrobeai.data.local.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Transaction;
import androidx.room.Update;

import com.wardrobeai.data.local.entity.ClothingItem;
import com.wardrobeai.data.local.entity.ClothingItemWithTags;

import java.util.List;

@Dao
public interface ClothingItemDao {

    @Insert
    long insert(ClothingItem item);

    @Update
    void update(ClothingItem item);

    @Delete
    void delete(ClothingItem item);

    @Query("SELECT * FROM clothing_items ORDER BY createdAt DESC")
    LiveData<List<ClothingItem>> getAll();

    @Query("SELECT * FROM clothing_items WHERE category = :category ORDER BY createdAt DESC")
    LiveData<List<ClothingItem>> getByCategory(String category);

    @Query("SELECT * FROM clothing_items WHERE status = :status ORDER BY createdAt DESC")
    LiveData<List<ClothingItem>> getByStatus(String status);

    @Query("SELECT * FROM clothing_items WHERE id = :id")
    LiveData<ClothingItem> getById(long id);

    @Query("SELECT * FROM clothing_items WHERE id = :id")
    ClothingItem getByIdSync(long id);

    @Transaction
    @Query("SELECT * FROM clothing_items")
    List<ClothingItemWithTags> getAllWithTagsSync();

    // для генерации образа; сезонная фильтрация - в LocalOutfitEngine через tempMin/tempMax,
    // поэтому отдельный параметр сезона на уровне БД не нужен
    @Transaction
    @Query("SELECT * FROM clothing_items WHERE status != 'DIRTY'")
    List<ClothingItemWithTags> getAllCleanWithTagsSync();

    @Query("UPDATE clothing_items SET timesSelected = timesSelected + 1, lastWornAt = :now WHERE id = :id")
    void incrementWearCount(long id, long now);

    @Query("UPDATE clothing_items SET status = :status WHERE id IN (:ids)")
    void updateStatusBatch(String status, List<Long> ids);

    @Query("UPDATE clothing_items SET status = :status WHERE id = :id")
    void updateStatus(long id, String status);

    @Query("SELECT COUNT(*) FROM clothing_items")
    LiveData<Integer> getItemCount();
}
