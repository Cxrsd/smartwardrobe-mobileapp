package com.wardrobeai.data.remote;

import com.wardrobeai.data.remote.dto.ForecastResponse;
import com.wardrobeai.data.remote.dto.WeatherResponse;

import retrofit2.Call;
import retrofit2.http.GET;
import retrofit2.http.Query;

public interface WeatherApiService {

    @GET("data/2.5/weather")
    Call<WeatherResponse> getCurrentWeather(
            @Query("lat")   double lat,
            @Query("lon")   double lon,
            @Query("appid") String apiKey,
            @Query("units") String units,
            @Query("lang")  String lang
    );

    // cnt=8 -> ближайшие 24 часа (3-часовые слоты)
    @GET("data/2.5/forecast")
    Call<ForecastResponse> getForecast(
            @Query("lat")   double lat,
            @Query("lon")   double lon,
            @Query("appid") String apiKey,
            @Query("units") String units,
            @Query("lang")  String lang,
            @Query("cnt")   int cnt
    );
}
