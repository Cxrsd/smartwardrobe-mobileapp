package com.wardrobeai.data.repository;

import androidx.lifecycle.LiveData;

import com.wardrobeai.data.local.dao.ClothingItemDao;
import com.wardrobeai.data.local.dao.OutfitDao;
import com.wardrobeai.data.local.dao.WearHistoryDao;
import com.wardrobeai.data.local.entity.ClothingItemWithTags;
import com.wardrobeai.data.local.entity.Outfit;
import com.wardrobeai.data.local.entity.OutfitItem;
import com.wardrobeai.data.local.entity.WearHistory;
import com.wardrobeai.data.remote.dto.WeatherResponse;
import com.wardrobeai.engine.LocalOutfitEngine;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class OutfitRepository {

    private final OutfitDao outfitDao;
    private final ClothingItemDao clothingItemDao;
    private final WearHistoryDao wearHistoryDao;
    private final HistoryAnalyzer historyAnalyzer;
    private final LocalOutfitEngine engine = new LocalOutfitEngine();
    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    public OutfitRepository(OutfitDao outfitDao, ClothingItemDao clothingItemDao,
                            WearHistoryDao wearHistoryDao) {
        this.outfitDao = outfitDao;
        this.clothingItemDao = clothingItemDao;
        this.wearHistoryDao = wearHistoryDao;
        this.historyAnalyzer = new HistoryAnalyzer(wearHistoryDao, outfitDao);
    }

    public LiveData<List<Outfit>> getAllOutfits()       { return outfitDao.getAll(); }
    public LiveData<List<Outfit>> getFavoriteOutfits()  { return outfitDao.getFavorites(); }
    public LiveData<List<OutfitItem>> getOutfitItems(long outfitId) {
        return outfitDao.getOutfitItemsLive(outfitId);
    }

    public interface GenerateCallback {
        void onResult(List<List<LocalOutfitEngine.Suggestion>> variants);
        void onError(String error);
    }

    // 3 варианта образа: каждый следующий исключает вещи из предыдущих
    public void generateOutfit(WeatherResponse weather, String context,
                               boolean excludeRecentlyWorn,
                               List<String> priorityTags,
                               List<String> excludedTags,
                               GenerateCallback callback) {
        executor.execute(() -> {
            List<ClothingItemWithTags> items = clothingItemDao.getAllCleanWithTagsSync();

            if (items.isEmpty()) {
                callback.onError("Нет подходящих чистых вещей. Добавьте вещи или отметьте их как свежие.");
                return;
            }

            List<Long> recentlyWorn = excludeRecentlyWorn
                    ? historyAnalyzer.getRecentlyWornIds(2)
                    : new ArrayList<>();

            List<List<LocalOutfitEngine.Suggestion>> variants = engine.generateVariants(
                    weather.getTemp(),
                    weather.getCondition(),
                    weather.getWindSpeed(),
                    context,
                    items,
                    excludeRecentlyWorn,
                    recentlyWorn,
                    priorityTags,
                    excludedTags,
                    3
            );

            if (variants.isEmpty()) {
                callback.onError("Не удалось подобрать образ. Попробуйте добавить больше вещей.");
                return;
            }

            callback.onResult(variants);
        });
    }

    public void acceptOutfit(String name, WeatherResponse weather, String context,
                             List<LocalOutfitEngine.Suggestion> suggestions, Runnable onDone) {
        executor.execute(() -> {
            Outfit outfit = new Outfit();
            outfit.name = name;
            outfit.createdAt = System.currentTimeMillis();
            outfit.weatherTemp = weather.getTemp();
            outfit.weatherCondition = weather.getCondition();
            outfit.context = context;
            long outfitId = outfitDao.insert(outfit);

            List<OutfitItem> outfitItems = new ArrayList<>();
            long now = System.currentTimeMillis();

            for (LocalOutfitEngine.Suggestion s : suggestions) {
                OutfitItem oi = new OutfitItem();
                oi.outfitId = outfitId;
                oi.itemId   = s.itemId;
                oi.slot     = s.slot;
                outfitItems.add(oi);

                clothingItemDao.incrementWearCount(s.itemId, now);

                WearHistory wh = new WearHistory();
                wh.itemId           = s.itemId;
                wh.wornDate         = now;
                wh.weatherTemp      = weather.getTemp();
                wh.weatherCondition = weather.getCondition();
                wh.context          = context;
                wearHistoryDao.insert(wh);
            }

            outfitDao.insertOutfitItems(outfitItems);
            if (onDone != null) onDone.run();
        });
    }

    public void toggleFavorite(Outfit outfit, Runnable onDone) {
        executor.execute(() -> {
            outfit.isFavorite = !outfit.isFavorite;
            outfitDao.update(outfit);
            if (onDone != null) onDone.run();
        });
    }

    public void deleteOutfit(Outfit outfit, Runnable onDone) {
        executor.execute(() -> {
            outfitDao.delete(outfit);
            if (onDone != null) onDone.run();
        });
    }
}
