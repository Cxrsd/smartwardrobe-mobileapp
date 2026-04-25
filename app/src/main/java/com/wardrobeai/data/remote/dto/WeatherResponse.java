package com.wardrobeai.data.remote.dto;

import com.google.gson.annotations.SerializedName;

import java.util.List;

public class WeatherResponse {

    @SerializedName("main")
    public Main main;

    @SerializedName("weather")
    public List<Weather> weather;

    @SerializedName("wind")
    public Wind wind;

    @SerializedName("name")
    public String cityName;

    public static class Main {
        @SerializedName("temp")
        public float temp;

        @SerializedName("feels_like")
        public float feelsLike;

        @SerializedName("humidity")
        public int humidity;
    }

    public static class Wind {
        @SerializedName("speed")
        public float speed;
    }

    public static class Weather {
        @SerializedName("id")
        public int id;

        @SerializedName("main")
        public String main;

        @SerializedName("description")
        public String description;

        @SerializedName("icon")
        public String icon;
    }

    public float  getTemp()      { return main != null ? main.temp     : 0f; }
    public float  getWindSpeed() { return wind != null ? wind.speed    : 0f; }
    public int    getHumidity()  { return main != null ? main.humidity : 0;  }

    public String getCondition() {
        return (weather != null && !weather.isEmpty()) ? weather.get(0).main : "Unknown";
    }

    public String getDescription() {
        return (weather != null && !weather.isEmpty()) ? weather.get(0).description : "";
    }

    public String getIconUrl() {
        if (weather != null && !weather.isEmpty())
            return "https://openweathermap.org/img/wn/" + weather.get(0).icon + "@2x.png";
        return null;
    }
}
