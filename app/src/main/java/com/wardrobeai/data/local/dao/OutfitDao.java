package com.wardrobeai.data.local.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;

import com.wardrobeai.data.local.entity.Outfit;
import com.wardrobeai.data.local.entity.OutfitItem;

import java.util.List;

@Dao
public interface OutfitDao {

    @Insert
    long insert(Outfit outfit);

    @Insert
    void insertOutfitItems(List<OutfitItem> items);

    @Update
    void update(Outfit outfit);

    @Delete
    void delete(Outfit outfit);

    @Query("SELECT * FROM outfits ORDER BY createdAt DESC")
    LiveData<List<Outfit>> getAll();

    @Query("SELECT * FROM outfits WHERE isFavorite = 1 ORDER BY createdAt DESC")
    LiveData<List<Outfit>> getFavorites();

    @Query("SELECT * FROM outfit_items WHERE outfitId = :outfitId")
    List<OutfitItem> getOutfitItems(long outfitId);

    @Query("SELECT * FROM outfit_items WHERE outfitId = :outfitId")
    LiveData<List<OutfitItem>> getOutfitItemsLive(long outfitId);

    // вещи, которые чаще всего носили вместе с заданной; возвращает id партнёра и счётчик
    @Query("SELECT oi2.itemId as itemId, COUNT(*) as cnt " +
           "FROM outfit_items oi1 " +
           "JOIN outfit_items oi2 ON oi1.outfitId = oi2.outfitId AND oi1.itemId != oi2.itemId " +
           "WHERE oi1.itemId = :itemId " +
           "GROUP BY oi2.itemId " +
           "ORDER BY cnt DESC " +
           "LIMIT :limit")
    List<FrequentPartner> getFrequentPairs(long itemId, int limit);

    @Query("SELECT oi1.itemId as itemId1, oi2.itemId as itemId2, COUNT(*) as cnt " +
           "FROM outfit_items oi1 " +
           "JOIN outfit_items oi2 ON oi1.outfitId = oi2.outfitId AND oi1.itemId < oi2.itemId " +
           "GROUP BY oi1.itemId, oi2.itemId " +
           "ORDER BY cnt DESC " +
           "LIMIT :limit")
    List<CoOccurrence> getTopCoOccurrences(int limit);

    // детали вещей образа одним запросом для миниатюр (без N+1)
    @Query("SELECT ci.id as itemId, ci.imagePath, ci.name, oi.slot " +
           "FROM clothing_items ci " +
           "INNER JOIN outfit_items oi ON ci.id = oi.itemId " +
           "WHERE oi.outfitId = :outfitId")
    List<OutfitItemDetail> getOutfitItemDetails(long outfitId);

    class OutfitItemDetail {
        public long   itemId;
        public String imagePath;
        public String name;
        public String slot;
    }

    class FrequentPartner {
        public long itemId;
        public int  cnt;
    }

    class CoOccurrence {
        public long itemId1;
        public long itemId2;
        public int  cnt;
    }
}
