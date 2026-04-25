package com.wardrobeai.data.repository;

import com.wardrobeai.BuildConfig;
import com.wardrobeai.data.remote.WeatherApiService;
import com.wardrobeai.data.remote.dto.ForecastResponse;
import com.wardrobeai.data.remote.dto.WeatherResponse;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

public class WeatherRepository {

    private static final String BASE_URL        = "https://api.openweathermap.org/";
    private static final long   CACHE_MS        = 30 * 60 * 1000L; // 30 мин
    private static final int    FORECAST_SLOTS  = 8;                // 24 ч

    private final WeatherApiService api;

    private WeatherResponse  cachedWeather;
    private ForecastResponse cachedForecast;
    private long             weatherCacheTs;
    private long             forecastCacheTs;

    public WeatherRepository() {
        api = new Retrofit.Builder()
                .baseUrl(BASE_URL)
                .addConverterFactory(GsonConverterFactory.create())
                .build()
                .create(WeatherApiService.class);
    }

    // callbacks

    public interface WeatherCallback {
        void onSuccess(WeatherResponse response);
        void onError(String error);
    }

    public interface ForecastCallback {
        void onSuccess(ForecastResponse response);
        void onError(String error);
    }

    // текущая погода

    public void getCurrentWeather(double lat, double lon, WeatherCallback callback) {
        if (cachedWeather != null && age(weatherCacheTs) < CACHE_MS) {
            callback.onSuccess(cachedWeather);
            return;
        }
        api.getCurrentWeather(lat, lon, BuildConfig.WEATHER_API_KEY, "metric", "ru")
                .enqueue(new Callback<WeatherResponse>() {
                    @Override
                    public void onResponse(Call<WeatherResponse> call, Response<WeatherResponse> r) {
                        if (r.isSuccessful() && r.body() != null) {
                            cachedWeather    = r.body();
                            weatherCacheTs   = System.currentTimeMillis();
                            callback.onSuccess(r.body());
                        } else {
                            callback.onError("Ошибка API погоды: " + r.code());
                        }
                    }
                    @Override public void onFailure(Call<WeatherResponse> call, Throwable t) {
                        callback.onError("Нет сети: " + t.getMessage());
                    }
                });
    }

    // прогноз на 24 ч

    public void getForecast(double lat, double lon, ForecastCallback callback) {
        if (cachedForecast != null && age(forecastCacheTs) < CACHE_MS) {
            callback.onSuccess(cachedForecast);
            return;
        }
        api.getForecast(lat, lon, BuildConfig.WEATHER_API_KEY, "metric", "ru", FORECAST_SLOTS)
                .enqueue(new Callback<ForecastResponse>() {
                    @Override
                    public void onResponse(Call<ForecastResponse> call, Response<ForecastResponse> r) {
                        if (r.isSuccessful() && r.body() != null) {
                            cachedForecast    = r.body();
                            forecastCacheTs   = System.currentTimeMillis();
                            callback.onSuccess(r.body());
                        } else {
                            callback.onError("Ошибка прогноза: " + r.code());
                        }
                    }
                    @Override public void onFailure(Call<ForecastResponse> call, Throwable t) {
                        callback.onError("Нет сети: " + t.getMessage());
                    }
                });
    }

    public WeatherResponse  getCachedWeather()  { return cachedWeather;  }
    public ForecastResponse getCachedForecast() { return cachedForecast; }

    private static long age(long ts) { return System.currentTimeMillis() - ts; }
}
