package com.wardrobeai.data.remote.dto;

import com.google.gson.annotations.SerializedName;

import java.util.List;

public class ForecastResponse {

    @SerializedName("list")
    public List<Slot> list;

    public static class Slot {
        @SerializedName("dt")
        public long dt; // unix

        @SerializedName("main")
        public WeatherResponse.Main main;

        @SerializedName("weather")
        public List<WeatherResponse.Weather> weather;

        @SerializedName("wind")
        public WeatherResponse.Wind wind;

        @SerializedName("dt_txt")
        public String dtTxt; // текстовый datetime от OWM, например "2024-01-15 12:00:00"

        public float  getTemp()      { return main   != null ? main.temp   : 0f; }
        public float  getWindSpeed() { return wind   != null ? wind.speed  : 0f; }
        public String getCondition() {
            return (weather != null && !weather.isEmpty()) ? weather.get(0).main : "Clear";
        }

        public String conditionEmoji() {
            String c = getCondition().toLowerCase();
            if (c.contains("thunderstorm")) return "⛈️";
            if (c.contains("snow"))         return "🌨️";
            if (c.contains("rain"))         return "🌧️";
            if (c.contains("drizzle"))      return "🌦️";
            if (c.contains("mist") || c.contains("fog") || c.contains("haze")) return "🌫️";
            if (c.contains("cloud"))        return "⛅";
            return "☀️";
        }
    }
}
