package com.wardrobeai.engine;

import com.wardrobeai.data.local.entity.ClothingItem;
import com.wardrobeai.data.local.entity.ClothingItemWithTags;
import com.wardrobeai.data.local.entity.Tag;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class LocalOutfitEngine {

    public static class Suggestion {
        public final long itemId;
        public final String slot;
        Suggestion(long itemId, String slot) { this.itemId = itemId; this.slot = slot; }
    }

    // веса скоринга (сумма -> победитель в каждом слоте):
    //   темп.диапазон  - до 5 pt  (совпадение с текущей температурой)
    //   стиль/контекст - до 6 pt  (casual/work/sport/date/walk/party)
    //   статус         - 1.5 pt   (FRESH предпочтительнее)
    //   разнообразие   - 1 pt    (реже ношенное чуть приоритетнее)
    //   приоритетный тег - 10 pt  (почти всегда выигрывает в своём слоте)
    //   погодный тег   - 1.5 pt   (водостойкость в дождь, ветрозащита при ветре)

    private static final Map<String, Map<String, Integer>> CONTEXT_STYLE = new HashMap<>();
    static {
        // casual, formal, sport, street
        CONTEXT_STYLE.put("casual", styleMap(3, 1, 2, 0));
        CONTEXT_STYLE.put("work",   styleMap(2, 3, 0, 0));
        CONTEXT_STYLE.put("sport",  styleMap(1, 0, 3, 2));
        CONTEXT_STYLE.put("date",   styleMap(2, 3, 0, 2));
        CONTEXT_STYLE.put("walk",   styleMap(3, 0, 2, 3));
        CONTEXT_STYLE.put("party",  styleMap(1, 3, 0, 3));
    }

    private static Map<String, Integer> styleMap(int casual, int formal, int sport, int street) {
        Map<String, Integer> m = new HashMap<>();
        m.put("CASUAL", casual); m.put("FORMAL", formal);
        m.put("SPORT", sport);   m.put("STREET", street);
        return m;
    }

    // каждый вариант исключает вещи, уже использованные в предыдущих -> разнообразие
    public List<List<Suggestion>> generateVariants(
            float tempC, String condition, float windSpeed, String context,
            List<ClothingItemWithTags> items,
            boolean excludeRecent, List<Long> recentIds,
            List<String> priorityTags, List<String> excludedTags,
            int count) {

        List<List<Suggestion>> results = new ArrayList<>();
        Set<Long> usedAcrossVariants = new HashSet<>();

        for (int i = 0; i < count; i++) {
            List<Suggestion> outfit = generateOne(
                    tempC, condition, windSpeed, context,
                    items, excludeRecent, recentIds,
                    usedAcrossVariants, priorityTags, excludedTags);
            if (outfit.isEmpty()) break;
            results.add(outfit);
            for (Suggestion s : outfit) usedAcrossVariants.add(s.itemId);
        }
        return results;
    }

    private List<Suggestion> generateOne(
            float tempC, String condition, float windSpeed, String context,
            List<ClothingItemWithTags> items,
            boolean excludeRecent, List<Long> recentIds,
            Set<Long> usedAcrossVariants,
            List<String> priorityTags, List<String> excludedTags) {

        boolean needOuterwear = tempC < 15f || isWet(condition);
        Map<String, Integer> styleScores =
                CONTEXT_STYLE.getOrDefault(context, CONTEXT_STYLE.get("casual"));

        Map<String, List<ScoredItem>> pools = new HashMap<>();
        pools.put("TOP",       new ArrayList<>());
        pools.put("BOTTOM",    new ArrayList<>());
        pools.put("SHOES",     new ArrayList<>());
        pools.put("OUTERWEAR", new ArrayList<>());

        for (ClothingItemWithTags cwt : items) {
            ClothingItem item = cwt.item;
            List<Tag> tags = cwt.tags != null ? cwt.tags : new ArrayList<>();

            if ("DIRTY".equals(item.status)) continue;
            if (excludeRecent && recentIds.contains(item.id)) continue;
            if (usedAcrossVariants.contains(item.id)) continue;
            if (hasExcludedTag(tags, excludedTags)) continue;

            String slot = toSlot(item.category);
            if (slot == null || !pools.containsKey(slot)) continue;
            if ("OUTERWEAR".equals(slot) && !needOuterwear) continue;

            float score = score(item, tags, tempC, condition, windSpeed,
                    styleScores, slot, priorityTags);
            pools.get(slot).add(new ScoredItem(item, score));
        }

        List<Suggestion> result = new ArrayList<>();
        String[] slots = needOuterwear
                ? new String[]{"OUTERWEAR", "TOP", "BOTTOM", "SHOES"}
                : new String[]{"TOP", "BOTTOM", "SHOES"};

        for (String slot : slots) {
            List<ScoredItem> pool = pools.get(slot);
            if (pool == null || pool.isEmpty()) continue;
            ScoredItem best = pool.get(0);
            for (ScoredItem si : pool) if (si.score > best.score) best = si;
            result.add(new Suggestion(best.item.id, slot));
        }
        return result;
    }

    private float score(ClothingItem item, List<Tag> tags, float tempC,
                        String condition, float windSpeed,
                        Map<String, Integer> styleScores, String slot,
                        List<String> priorityTags) {
        float s = 0;

        // температура: полное попадание в диапазон = 5pt, за каждые 8°C мимо - линейный штраф
        if (tempC >= item.tempMin && tempC <= item.tempMax) {
            s += 5.0f;
        } else {
            float dist = tempC < item.tempMin ? item.tempMin - tempC : tempC - item.tempMax;
            s += Math.max(0f, 1f - dist / 8f) * 5.0f;
        }

        Integer style = styleScores.get(item.style);
        s += (style != null ? style : 0) * 2.0f;

        if ("FRESH".equals(item.status))              s += 1.5f;
        else if ("SLIGHTLY_WORN".equals(item.status)) s += 0.5f;

        s += 1f / (1f + item.timesSelected * 0.3f);

        // 10pt почти гарантируют победу в слоте над любой «идеально подходящей» вещью
        if (hasPriorityTag(tags, priorityTags)) s += 10.0f;

        if ("OUTERWEAR".equals(slot) && isWet(condition)) {
            s += item.tempMin <= 5 ? 1.5f : 0.5f;
            if (hasWeatherTag(tags, "waterproof", "непромокаем", "водонепроницаем")) s += 1.5f;
        }

        if (windSpeed > 5f && hasWeatherTag(tags, "windproof", "ветрозащит", "windbr")) s += 1.0f;

        return s;
    }

    private static boolean hasExcludedTag(List<Tag> tags, List<String> excluded) {
        if (excluded == null || excluded.isEmpty()) return false;
        for (Tag t : tags)
            for (String ex : excluded)
                if (t.name.equalsIgnoreCase(ex)) return true;
        return false;
    }

    private static boolean hasPriorityTag(List<Tag> tags, List<String> priority) {
        if (priority == null || priority.isEmpty()) return false;
        for (Tag t : tags)
            for (String p : priority)
                if (t.name.equalsIgnoreCase(p)) return true;
        return false;
    }

    private static boolean hasWeatherTag(List<Tag> tags, String... keywords) {
        for (Tag t : tags) {
            String lower = t.name.toLowerCase();
            for (String kw : keywords) if (lower.contains(kw)) return true;
        }
        return false;
    }

    private static boolean isWet(String condition) {
        if (condition == null) return false;
        String c = condition.toLowerCase();
        return c.contains("rain") || c.contains("snow")
                || c.contains("drizzle") || c.contains("thunderstorm");
    }

    private static String toSlot(String category) {
        if (category == null) return null;
        switch (category) {
            case "TOP":       return "TOP";
            case "BOTTOM":    return "BOTTOM";
            case "SHOES":     return "SHOES";
            case "OUTERWEAR": return "OUTERWEAR";
            default:          return null;
        }
    }

    private static class ScoredItem {
        final ClothingItem item;
        final float score;
        ScoredItem(ClothingItem item, float score) { this.item = item; this.score = score; }
    }
}
