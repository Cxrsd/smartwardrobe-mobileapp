package com.wardrobeai.util;

public final class Constants {

    private Constants() {}

    // категории

    public static final String CAT_OUTERWEAR = "OUTERWEAR";
    public static final String CAT_TOP       = "TOP";
    public static final String CAT_BOTTOM    = "BOTTOM";
    public static final String CAT_SHOES     = "SHOES";
    public static final String CAT_ACCESSORY = "ACCESSORY";

    public static final String[] CATEGORIES = {
            CAT_OUTERWEAR, CAT_TOP, CAT_BOTTOM, CAT_SHOES, CAT_ACCESSORY
    };
    public static final String[] CATEGORY_LABELS_RU = {
            "Верхняя одежда", "Верх", "Низ", "Обувь", "Аксессуары"
    };

    // стили
    // пресеты; пользователь может добавить любую строку — она тоже сохранится

    public static final String STYLE_CASUAL = "CASUAL";
    public static final String STYLE_FORMAL = "FORMAL";
    public static final String STYLE_SPORT  = "SPORT";
    public static final String STYLE_STREET = "STREET";

    // индексы совпадают с STYLE_LABELS_RU
    public static final String[] STYLES          = { STYLE_CASUAL, STYLE_FORMAL, STYLE_SPORT, STYLE_STREET };
    public static final String[] STYLE_LABELS_RU = { "Кэжуал", "Формальный", "Спорт", "Уличный" };

    // сезоны

    public static final String SEASON_WINTER    = "WINTER";
    public static final String SEASON_SPRING    = "SPRING";
    public static final String SEASON_SUMMER    = "SUMMER";
    public static final String SEASON_AUTUMN    = "AUTUMN";
    public static final String SEASON_UNIVERSAL = "UNIVERSAL";

    // индексы совпадают с SEASON_LABELS_RU и с boolean[] selectedSeasons в форме
    public static final String[] SEASONS = {
            SEASON_WINTER, SEASON_SPRING, SEASON_SUMMER, SEASON_AUTUMN, SEASON_UNIVERSAL
    };
    public static final String[] SEASON_LABELS_RU = {
            "Зима", "Весна", "Лето", "Осень", "Универсально"
    };

    // контексты ношения

    public static final String[] CONTEXTS = {
            "casual", "work", "sport", "date", "walk", "party"
    };
    public static final String[] CONTEXT_LABELS_RU = {
            "На каждый день", "На работу", "Спорт", "Свидание", "Прогулка", "Вечеринка"
    };

    // статус вещи

    public static final String STATUS_FRESH         = "FRESH";
    public static final String STATUS_SLIGHTLY_WORN = "SLIGHTLY_WORN";
    public static final String STATUS_DIRTY         = "DIRTY";

    // источники тегов

    public static final String TAG_SOURCE_ML   = "ML_KIT";
    public static final String TAG_SOURCE_USER = "USER";

    // цвета

    public static final String[] COLORS = {
            "black", "white", "gray", "red", "blue", "green",
            "yellow", "orange", "pink", "purple", "brown", "beige"
    };
    public static final String[] COLOR_LABELS_RU = {
            "Чёрный", "Белый", "Серый", "Красный", "Синий", "Зелёный",
            "Жёлтый", "Оранжевый", "Розовый", "Фиолетовый", "Коричневый", "Бежевый"
    };

    // хелперы для сезонов

    public static boolean seasonsContain(String seasons, String season) {
        if (seasons == null || seasons.isEmpty()) return true;
        for (String s : seasons.split(",")) {
            String t = s.trim();
            if (SEASON_UNIVERSAL.equals(t) || season.equals(t)) return true;
        }
        return false;
    }

    // из boolean[] -> строка "WINTER,SPRING"; если ничего не выбрано -> "UNIVERSAL"
    public static String buildSeasonsString(boolean[] selected) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < SEASONS.length; i++) {
            if (selected[i]) { if (sb.length() > 0) sb.append(","); sb.append(SEASONS[i]); }
        }
        String result = sb.toString();
        return result.isEmpty() ? SEASON_UNIVERSAL : result;
    }

    // из строки "WINTER,SPRING" -> заполняет boolean[]
    public static void parseSeasonsInto(String seasons, boolean[] out) {
        if (seasons == null || seasons.isEmpty()) { out[4] = true; return; }
        for (String s : seasons.split(",")) {
            String t = s.trim();
            for (int i = 0; i < SEASONS.length; i++) {
                if (SEASONS[i].equals(t)) { out[i] = true; break; }
            }
        }
    }

    // "WINTER,AUTUMN" -> "Зима, Осень" для отображения в UI
    public static String seasonsLabel(String seasons) {
        if (seasons == null || seasons.isEmpty() || SEASON_UNIVERSAL.equals(seasons))
            return SEASON_LABELS_RU[4];
        StringBuilder sb = new StringBuilder();
        for (String s : seasons.split(",")) {
            String t = s.trim();
            for (int i = 0; i < SEASONS.length; i++) {
                if (SEASONS[i].equals(t)) { if (sb.length() > 0) sb.append(", "); sb.append(SEASON_LABELS_RU[i]); break; }
            }
        }
        return sb.length() > 0 ? sb.toString() : SEASON_LABELS_RU[4];
    }
}
