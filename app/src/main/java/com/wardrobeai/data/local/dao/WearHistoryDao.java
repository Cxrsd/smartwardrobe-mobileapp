package com.wardrobeai.data.local.dao;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;

import com.wardrobeai.data.local.entity.ContextCount;
import com.wardrobeai.data.local.entity.WearHistory;

import java.util.List;

@Dao
public interface WearHistoryDao {

    @Insert
    void insert(WearHistory history);

    @Query("SELECT context, COUNT(*) as cnt FROM wear_history WHERE itemId = :itemId GROUP BY context ORDER BY cnt DESC")
    List<ContextCount> getTopContextsForItem(long itemId);

    @Query("SELECT DISTINCT itemId FROM wear_history WHERE wornDate > :since")
    List<Long> getRecentlyWornItemIds(long since);

    @Query("SELECT AVG(weatherTemp) FROM wear_history WHERE itemId = :itemId")
    Float getAvgTempForItem(long itemId);

    @Query("SELECT context FROM wear_history WHERE itemId = :itemId GROUP BY context ORDER BY COUNT(*) DESC LIMIT 1")
    String getMostCommonContextForItem(long itemId);

    @Query("SELECT * FROM wear_history ORDER BY wornDate DESC")
    List<WearHistory> getAllSync();

    @Query("SELECT * FROM wear_history WHERE itemId = :itemId ORDER BY wornDate DESC")
    List<WearHistory> getHistoryForItemSync(long itemId);

    @Query("SELECT COUNT(*) FROM wear_history WHERE itemId = :itemId")
    int getWearCountForItem(long itemId);
}
