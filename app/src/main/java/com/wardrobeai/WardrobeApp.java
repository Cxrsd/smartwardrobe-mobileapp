package com.wardrobeai;

import android.app.Application;

import com.wardrobeai.data.local.AppDatabase;
import com.wardrobeai.data.repository.ClothingRepository;
import com.wardrobeai.data.repository.OutfitRepository;
import com.wardrobeai.data.repository.WeatherRepository;

public class WardrobeApp extends Application {

    private AppDatabase database;
    private ClothingRepository clothingRepository;
    private WeatherRepository weatherRepository;
    private OutfitRepository outfitRepository;

    @Override
    public void onCreate() {
        super.onCreate();
        database = AppDatabase.getInstance(this);
        clothingRepository = new ClothingRepository(
                database.clothingItemDao(), database.tagDao());
        weatherRepository = new WeatherRepository();
        outfitRepository = new OutfitRepository(
                database.outfitDao(), database.clothingItemDao(), database.wearHistoryDao());
    }

    public AppDatabase getDatabase() { return database; }
    public ClothingRepository getClothingRepository() { return clothingRepository; }
    public WeatherRepository getWeatherRepository() { return weatherRepository; }
    public OutfitRepository getOutfitRepository() { return outfitRepository; }
}
