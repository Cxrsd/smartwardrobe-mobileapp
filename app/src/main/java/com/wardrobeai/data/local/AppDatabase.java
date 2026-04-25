package com.wardrobeai.data.local;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;
import androidx.room.migration.Migration;
import androidx.sqlite.db.SupportSQLiteDatabase;

import com.wardrobeai.data.local.dao.ClothingItemDao;
import com.wardrobeai.data.local.dao.OutfitDao;
import com.wardrobeai.data.local.dao.TagDao;
import com.wardrobeai.data.local.dao.WearHistoryDao;
import com.wardrobeai.data.local.entity.ClothingItem;
import com.wardrobeai.data.local.entity.Outfit;
import com.wardrobeai.data.local.entity.OutfitItem;
import com.wardrobeai.data.local.entity.Tag;
import com.wardrobeai.data.local.entity.WearHistory;

@Database(
        entities = {
                ClothingItem.class,
                Tag.class,
                WearHistory.class,
                Outfit.class,
                OutfitItem.class
        },
        version = 3,
        exportSchema = false
)
public abstract class AppDatabase extends RoomDatabase {

    private static volatile AppDatabase INSTANCE;

    // миграция v1 -> v2: добавляем колонку status
    static final Migration MIGRATION_1_2 = new Migration(1, 2) {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase db) {
            db.execSQL("ALTER TABLE clothing_items ADD COLUMN status TEXT NOT NULL DEFAULT 'FRESH'");
        }
    };

    // миграция v2 -> v3: убираем warmthLevel и season, добавляем tempMin/tempMax/seasons
    //
    // SQLite не поддерживает DROP COLUMN (до Android 12), поэтому пересоздаём таблицу
    // новая схема без SQL DEFAULT - Room сверяет с entity, где дефолты на уровне Java,
    // поэтому ожидает defaultValue='undefined' в каждой колонке
    //
    // warmthLevel конвертируется в приблизительный диапазон tempMin/tempMax
    // season удаляется; все мигрированные вещи получают seasons = 'UNIVERSAL'
    static final Migration MIGRATION_2_3 = new Migration(2, 3) {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase db) {
            // 1. создаём новую таблицу с точной схемой, которую ожидает Room
            db.execSQL(
                "CREATE TABLE clothing_items_new (" +
                "  id           INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL," +
                "  imagePath    TEXT," +
                "  name         TEXT," +
                "  category     TEXT," +
                "  subcategory  TEXT," +
                "  color        TEXT," +
                "  style        TEXT," +
                "  tempMin      INTEGER NOT NULL," +
                "  tempMax      INTEGER NOT NULL," +
                "  seasons      TEXT," +
                "  timesSelected INTEGER NOT NULL," +
                "  createdAt    INTEGER NOT NULL," +
                "  lastWornAt   INTEGER," +
                "  status       TEXT" +
                ")"
            );

            // 2. копируем данные; warmthLevel 1-5 -> диапазон (tempMin, tempMax) °C
            //    1 = лёгкая (лето), 5 = очень тёплая (глубокая зима)
            db.execSQL(
                "INSERT INTO clothing_items_new " +
                "  (id, imagePath, name, category, subcategory, color, style," +
                "   tempMin, tempMax, seasons, timesSelected, createdAt, lastWornAt, status)" +
                " SELECT id, imagePath, name, category, subcategory, color, style," +
                "  CASE warmthLevel" +
                "    WHEN 1 THEN 20 WHEN 2 THEN 13 WHEN 3 THEN 8" +
                "    WHEN 4 THEN 0  WHEN 5 THEN -15 ELSE 10 END," +
                "  CASE warmthLevel" +
                "    WHEN 1 THEN 35 WHEN 2 THEN 25 WHEN 3 THEN 18" +
                "    WHEN 4 THEN 10 WHEN 5 THEN 2  ELSE 30 END," +
                "  'UNIVERSAL'," +
                "  timesSelected, createdAt, lastWornAt, status" +
                " FROM clothing_items"
            );

            // 3. меняем таблицы местами
            db.execSQL("DROP TABLE clothing_items");
            db.execSQL("ALTER TABLE clothing_items_new RENAME TO clothing_items");
        }
    };

    public abstract ClothingItemDao clothingItemDao();
    public abstract TagDao tagDao();
    public abstract WearHistoryDao wearHistoryDao();
    public abstract OutfitDao outfitDao();

    public static AppDatabase getInstance(Context context) {
        if (INSTANCE == null) {
            synchronized (AppDatabase.class) {
                if (INSTANCE == null) {
                    INSTANCE = Room.databaseBuilder(
                            context.getApplicationContext(),
                            AppDatabase.class,
                            "wardrobe_db"
                    )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                    .build();
                }
            }
        }
        return INSTANCE;
    }
}
