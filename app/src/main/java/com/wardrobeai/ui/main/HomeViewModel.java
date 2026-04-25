package com.wardrobeai.ui.main;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.wardrobeai.WardrobeApp;
import com.wardrobeai.data.remote.dto.ForecastResponse;
import com.wardrobeai.data.remote.dto.WeatherResponse;
import com.wardrobeai.data.repository.OutfitRepository;
import com.wardrobeai.data.repository.WeatherRepository;
import com.wardrobeai.engine.LocalOutfitEngine;

import java.util.ArrayList;
import java.util.List;

public class HomeViewModel extends AndroidViewModel {

    private final WeatherRepository weatherRepo;
    private final OutfitRepository  outfitRepo;
    private final WardrobeApp       app;

    private final MutableLiveData<WeatherResponse>                     weather            = new MutableLiveData<>();
    private final MutableLiveData<ForecastResponse>                    forecast           = new MutableLiveData<>();
    private final MutableLiveData<List<LocalOutfitEngine.Suggestion>>  currentSuggestions = new MutableLiveData<>();
    private final MutableLiveData<String>                              variantLabel       = new MutableLiveData<>();
    private final MutableLiveData<String>                              error              = new MutableLiveData<>();
    private final MutableLiveData<Boolean>                             loading            = new MutableLiveData<>(false);
    private final MutableLiveData<Boolean>                             outfitSaved        = new MutableLiveData<>(false);
    private final MutableLiveData<List<String>>                        priorityTags       = new MutableLiveData<>(new ArrayList<>());
    private final MutableLiveData<List<String>>                        excludedTags       = new MutableLiveData<>(new ArrayList<>());

    private List<List<LocalOutfitEngine.Suggestion>> allVariants        = new ArrayList<>();
    private int  currentVariantIndex = 0;
    private boolean useForecast      = false;

    // lat/lon для повторного запроса прогноза при необходимости
    private double lastLat = 55.75, lastLon = 37.62;

    public HomeViewModel(@NonNull Application application) {
        super(application);
        app         = (WardrobeApp) application;
        weatherRepo = app.getWeatherRepository();
        outfitRepo  = app.getOutfitRepository();
    }

    // геттеры

    public LiveData<WeatherResponse>                    getWeather()            { return weather;            }
    public LiveData<ForecastResponse>                   getForecast()           { return forecast;           }
    public LiveData<List<LocalOutfitEngine.Suggestion>> getCurrentSuggestions() { return currentSuggestions; }
    public LiveData<String>                             getVariantLabel()       { return variantLabel;       }
    public LiveData<String>                             getError()              { return error;              }
    public LiveData<Boolean>                            getLoading()            { return loading;            }
    public LiveData<Boolean>                            getOutfitSaved()        { return outfitSaved;        }
    public LiveData<List<String>>                       getPriorityTags()       { return priorityTags;       }
    public LiveData<List<String>>                       getExcludedTags()       { return excludedTags;       }

    // все уникальные имена тегов из БД для автодополнения в HomeFragment
    public LiveData<List<String>> getTagNames() {
        return app.getDatabase().tagDao().getAllTagNames();
    }

    // погода и прогноз

    public void loadWeather(double lat, double lon) {
        lastLat = lat; lastLon = lon;
        weatherRepo.getCurrentWeather(lat, lon, new WeatherRepository.WeatherCallback() {
            @Override public void onSuccess(WeatherResponse r) { weather.postValue(r); }
            @Override public void onError(String err)          { error.postValue(err); }
        });
        weatherRepo.getForecast(lat, lon, new WeatherRepository.ForecastCallback() {
            @Override public void onSuccess(ForecastResponse r) { forecast.postValue(r); }
            @Override public void onError(String err)           { /* прогноз необязателен */ }
        });
    }

    public void setUseForecast(boolean use) { this.useForecast = use; }

    // генерация образа

    public void generateOutfit(String context, boolean excludeRecentlyWorn) {
        WeatherResponse w = weather.getValue();
        if (w == null) { error.setValue("Сначала загрузите погоду"); return; }

        loading.setValue(true);
        currentVariantIndex = 0;

        // если включён прогноз - берём худшие условия дня (макс. ветер, дождь если есть)
        final String effectiveCondition;
        final float  effectiveWind;
        if (useForecast && forecast.getValue() != null) {
            effectiveCondition = worstConditionToday(forecast.getValue(), w.getCondition());
            effectiveWind      = maxWindToday(forecast.getValue(), w.getWindSpeed());
        } else {
            effectiveCondition = w.getCondition();
            effectiveWind      = w.getWindSpeed();
        }

        // создаём временную WeatherResponse-обёртку с эффективными значениями
        // (проще передать напрямую - OutfitRepository принимает WeatherResponse
        WeatherResponse effective = new WeatherResponse() {
            @Override public float  getTemp()      { return w.getTemp(); }
            @Override public String getCondition() { return effectiveCondition; }
            @Override public float  getWindSpeed() { return effectiveWind; }
            @Override public int    getHumidity()  { return w.getHumidity(); }
        };

        List<String> pTags = safeList(priorityTags.getValue());
        List<String> eTags = safeList(excludedTags.getValue());

        outfitRepo.generateOutfit(effective, context, excludeRecentlyWorn, pTags, eTags,
                new OutfitRepository.GenerateCallback() {
                    @Override
                    public void onResult(List<List<LocalOutfitEngine.Suggestion>> variants) {
                        allVariants = variants;
                        loading.postValue(false);
                        showVariant(0);
                    }
                    @Override
                    public void onError(String err) {
                        loading.postValue(false);
                        error.postValue(err);
                    }
                });
    }

    public void nextVariant() {
        if (allVariants.isEmpty()) return;
        currentVariantIndex = (currentVariantIndex + 1) % allVariants.size();
        showVariant(currentVariantIndex);
    }

    private void showVariant(int idx) {
        if (idx < 0 || idx >= allVariants.size()) return;
        currentSuggestions.postValue(allVariants.get(idx));
        variantLabel.postValue((idx + 1) + " из " + allVariants.size());
    }

    // принятие образа

    public void acceptOutfit(String name, String context) {
        WeatherResponse w           = weather.getValue();
        List<LocalOutfitEngine.Suggestion> sugg = currentSuggestions.getValue();
        if (w == null || sugg == null) return;
        String n = (name != null && !name.trim().isEmpty()) ? name.trim() : "Образ";
        outfitRepo.acceptOutfit(n, w, context, sugg, () -> outfitSaved.postValue(true));
    }

    // теги фильтра

    public void addPriorityTag(String tag) {
        List<String> l = new ArrayList<>(safeList(priorityTags.getValue()));
        if (!l.contains(tag)) { l.add(tag); priorityTags.setValue(l); }
    }
    public void removePriorityTag(String tag) {
        List<String> l = new ArrayList<>(safeList(priorityTags.getValue()));
        l.remove(tag); priorityTags.setValue(l);
    }
    public void addExcludedTag(String tag) {
        List<String> l = new ArrayList<>(safeList(excludedTags.getValue()));
        if (!l.contains(tag)) { l.add(tag); excludedTags.setValue(l); }
    }
    public void removeExcludedTag(String tag) {
        List<String> l = new ArrayList<>(safeList(excludedTags.getValue()));
        l.remove(tag); excludedTags.setValue(l);
    }

    // хелперы прогноза

    // если хоть один слот сегодня с осадками - возвращаем rain, иначе текущее состояние
    private static String worstConditionToday(ForecastResponse fc, String fallback) {
        if (fc.list == null) return fallback;
        boolean hasRain = false;
        for (ForecastResponse.Slot s : fc.list) {
            String c = s.getCondition().toLowerCase();
            if (c.contains("rain") || c.contains("drizzle") ||
                c.contains("snow") || c.contains("thunderstorm")) {
                hasRain = true; break;
            }
        }
        return hasRain ? "Rain" : fallback;
    }

    private static float maxWindToday(ForecastResponse fc, float fallback) {
        if (fc.list == null) return fallback;
        float max = fallback;
        for (ForecastResponse.Slot s : fc.list) max = Math.max(max, s.getWindSpeed());
        return max;
    }

    private static List<String> safeList(List<String> l) {
        return l != null ? l : new ArrayList<>();
    }
}
