package com.wardrobeai.data.repository;

import com.wardrobeai.data.local.dao.OutfitDao;
import com.wardrobeai.data.local.dao.WearHistoryDao;
import com.wardrobeai.data.local.entity.ClothingItemWithTags;
import com.wardrobeai.data.local.entity.WearHistory;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

// аналитика истории ношения - используется для исключения недавних вещей
// и для потенциального будущего расширения рекомендаций
public class HistoryAnalyzer {

    private final WearHistoryDao wearHistoryDao;
    private final OutfitDao outfitDao;

    public HistoryAnalyzer(WearHistoryDao wearHistoryDao, OutfitDao outfitDao) {
        this.wearHistoryDao = wearHistoryDao;
        this.outfitDao = outfitDao;
    }

    // id вещей, надетых за последние N дней - передаются в движок как исключение
    public List<Long> getRecentlyWornIds(int days) {
        long since = System.currentTimeMillis() - TimeUnit.DAYS.toMillis(days);
        return wearHistoryDao.getRecentlyWornItemIds(since);
    }

    // контекстные подсказки по истории (чаще всего с какой целью, при какой температуре)
    public Map<Long, String> buildItemHistoryHints(List<ClothingItemWithTags> items) {
        Map<Long, String> hints = new HashMap<>();
        for (ClothingItemWithTags itemWithTags : items) {
            long id = itemWithTags.item.id;
            List<String> parts = new ArrayList<>();

            String topContext = wearHistoryDao.getMostCommonContextForItem(id);
            if (topContext != null) parts.add("чаще для: " + topContext);

            Float avgTemp = wearHistoryDao.getAvgTempForItem(id);
            if (avgTemp != null) parts.add(String.format("обычно при %.0f°C", avgTemp));

            int wearCount = wearHistoryDao.getWearCountForItem(id);
            if (wearCount > 0) parts.add("ношено " + wearCount + "р.");

            if (!parts.isEmpty()) hints.put(id, String.join(", ", parts));
        }
        return hints;
    }

    // часто встречающиеся пары вещей в одном образе
    public List<String> getProvenCombinations(int limit) {
        List<OutfitDao.CoOccurrence> pairs = outfitDao.getTopCoOccurrences(limit);
        List<String> result = new ArrayList<>();
        for (OutfitDao.CoOccurrence pair : pairs)
            result.add("id:" + pair.itemId1 + " + id:" + pair.itemId2 + " (" + pair.cnt + " раз вместе)");
        return result;
    }

    // распределение контекстов по всей истории - показывает паттерн использования
    public Map<String, Integer> getContextDistribution() {
        List<WearHistory> all = wearHistoryDao.getAllSync();
        Map<String, Integer> dist = new HashMap<>();
        for (WearHistory wh : all)
            if (wh.context != null) dist.merge(wh.context, 1, Integer::sum);
        return dist;
    }
}
