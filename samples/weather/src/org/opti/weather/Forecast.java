package org.opti.weather;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

import android.net.Uri;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/** The weather of one city, from Open-Meteo, which needs no key. */
class Forecast {
    static class Day {
        Date date;
        int code, chance;
        double low, high;
    }

    static class NotFound extends IOException {
        NotFound(String city) {
            super(city);
        }
    }

    /** What was downloaded, to keep it. */
    final String json;
    String place;
    long loaded;
    int code, humidity;
    double temperature, feels, wind;
    boolean light;
    final List<Day> days = new ArrayList<>();

    Forecast(String json) throws JSONException {
        this.json = json;
        JSONObject o = new JSONObject(json), now = o.getJSONObject("current"), daily = o.getJSONObject("daily");
        place = o.getString("place");
        loaded = o.getLong("loaded");
        temperature = now.getDouble("temperature_2m");
        feels = now.getDouble("apparent_temperature");
        humidity = now.getInt("relative_humidity_2m");
        wind = now.getDouble("wind_speed_10m");
        code = now.getInt("weather_code");
        light = now.getInt("is_day") == 1;
        SimpleDateFormat f = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
        JSONArray time = daily.getJSONArray("time"), low = daily.getJSONArray("temperature_2m_min"), high = daily.getJSONArray("temperature_2m_max");
        JSONArray codes = daily.getJSONArray("weather_code"), chance = daily.optJSONArray("precipitation_probability_max");
        for (int i = 0; i < time.length(); i++) {
            Day d = new Day();
            try {
                d.date = f.parse(time.getString(i));
            } catch (ParseException e) {
                throw new JSONException(e.getMessage());
            }
            d.low = low.getDouble(i);
            d.high = high.getDouble(i);
            d.code = codes.getInt(i);
            d.chance = chance == null ? 0 : chance.optInt(i);
            days.add(d);
        }
    }

    /** Asks the service; not for the main thread. */
    static Forecast load(String city, String language) throws IOException, JSONException {
        Uri find = Uri.parse("https://geocoding-api.open-meteo.com/v1/search").buildUpon()
            .appendQueryParameter("name", city).appendQueryParameter("count", "1")
            .appendQueryParameter("language", language).appendQueryParameter("format", "json").build();
        JSONArray found = new JSONObject(get(find)).optJSONArray("results");
        if (found == null || found.length() == 0) throw new NotFound(city);
        JSONObject at = found.getJSONObject(0);
        Uri ask = Uri.parse("https://api.open-meteo.com/v1/forecast").buildUpon()
            .appendQueryParameter("latitude", at.getString("latitude")).appendQueryParameter("longitude", at.getString("longitude"))
            .appendQueryParameter("current", "temperature_2m,apparent_temperature,relative_humidity_2m,is_day,weather_code,wind_speed_10m")
            .appendQueryParameter("daily", "weather_code,temperature_2m_max,temperature_2m_min,precipitation_probability_max")
            .appendQueryParameter("wind_speed_unit", "ms").appendQueryParameter("timezone", "auto").build();
        JSONObject o = new JSONObject(get(ask));
        o.put("place", at.getString("name"));
        o.put("loaded", System.currentTimeMillis());
        return new Forecast(o.toString());
    }

    private static String get(Uri u) throws IOException {
        HttpURLConnection c = (HttpURLConnection) new URL(u.toString()).openConnection();
        c.setConnectTimeout(10000);
        c.setReadTimeout(10000);
        try {
            if (c.getResponseCode() != 200) throw new IOException("HTTP " + c.getResponseCode());
            try (InputStream in = c.getInputStream()) {
                BufferedReader r = new BufferedReader(new InputStreamReader(in, "UTF-8"));
                StringBuilder b = new StringBuilder();
                for (String l = r.readLine(); l != null; l = r.readLine()) b.append(l).append('\n');
                return b.toString();
            }
        } finally {
            c.disconnect();
        }
    }

    /** The WMO code as an index into the array sky: clear, partly, overcast, fog, drizzle, rain, snow, thunder. */
    static int kind(int code) {
        if (code <= 1) return 0;
        if (code == 2) return 1;
        if (code == 3) return 2;
        if (code <= 48) return 3;
        if (code <= 57) return 4;
        if (code <= 67 || code >= 80 && code <= 82) return 5;
        if (code <= 77 || code == 85 || code == 86) return 6;
        return 7;
    }
}
