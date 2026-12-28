package org.opti.weather;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.drawable.GradientDrawable;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkInfo;
import android.net.NetworkRequest;
import android.os.AsyncTask;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

import org.json.JSONException;

public class MainActivity extends Activity {
    private static final long FRESH = 15 * 60 * 1000;
    private static final int[] CLEAR = {0xff2f78d0, 0xff6fb1ee}, GREY = {0xff56697f, 0xff8b9db0}, NIGHT = {0xff141b3c, 0xff37427a};

    private SharedPreferences prefs;
    private EditText city;
    private Forecast shown;
    private Load load;
    /** Nothing could be loaded because there is no network. */
    private boolean waiting;

    private final ConnectivityManager.NetworkCallback network = new ConnectivityManager.NetworkCallback() {
        @Override
        public void onAvailable(Network n) {
            runOnUiThread(() -> {
                if (waiting) load();
            });
        }
    };

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.main);
        prefs = getSharedPreferences("weather", MODE_PRIVATE);
        city = (EditText) findViewById(R.id.city);
        city.setText(prefs.getString("city", ""));
        city.setOnEditorActionListener((v, action, event) -> {
            find();
            return true;
        });
        findViewById(R.id.find).setOnClickListener(v -> find());
        findViewById(R.id.retry).setOnClickListener(v -> load());
        background(CLEAR);
        String kept = prefs.getString("forecast", null);
        if (kept != null) {
            try {
                show(new Forecast(kept));
            } catch (JSONException e) {
                prefs.edit().remove("forecast").apply();
            }
        }
    }

    @Override
    protected void onStart() {
        super.onStart();
        connectivity().registerNetworkCallback(new NetworkRequest.Builder().build(), network);
        if (city.length() > 0 && (shown == null || System.currentTimeMillis() - shown.loaded > FRESH)) load();
    }

    @Override
    protected void onStop() {
        connectivity().unregisterNetworkCallback(network);
        super.onStop();
    }

    @Override
    protected void onDestroy() {
        if (load != null) load.cancel(true);
        super.onDestroy();
    }

    private ConnectivityManager connectivity() {
        return (ConnectivityManager) getSystemService(Context.CONNECTIVITY_SERVICE);
    }

    private void find() {
        String s = city.getText().toString().trim();
        if (s.isEmpty()) return;
        city.clearFocus();
        ((InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(city.getWindowToken(), 0);
        prefs.edit().putString("city", s).apply();
        load();
    }

    private void load() {
        if (load != null) load.cancel(true);
        waiting = false;
        visible(R.id.problem, false);
        visible(R.id.start, false);
        visible(R.id.progress, true);
        load = new Load();
        load.execute(prefs.getString("city", ""));
    }

    private class Load extends AsyncTask<String, Void, Forecast> {
        private Exception problem;

        @Override
        protected Forecast doInBackground(String... city) {
            try {
                return Forecast.load(city[0], Locale.getDefault().getLanguage());
            } catch (IOException | JSONException | SecurityException e) {
                problem = e;
                return null;
            }
        }

        @Override
        protected void onPostExecute(Forecast f) {
            visible(R.id.progress, false);
            if (f == null) {
                explain(problem);
                return;
            }
            prefs.edit().putString("forecast", f.json).apply();
            show(f);
        }
    }

    private void explain(Exception e) {
        NetworkInfo n = connectivity().getActiveNetworkInfo();
        waiting = n == null || !n.isConnected();
        boolean denied = e instanceof SecurityException || n != null && n.getDetailedState() == NetworkInfo.DetailedState.BLOCKED;
        text(R.id.message, e instanceof Forecast.NotFound ? getString(R.string.not_found, e.getMessage())
            : denied ? getString(R.string.denied)
            : waiting ? getString(R.string.offline) : getString(R.string.failed, e.getMessage()));
        visible(R.id.problem, true);
    }

    private void show(Forecast f) {
        shown = f;
        visible(R.id.start, false);
        visible(R.id.weather, true);
        int kind = Forecast.kind(f.code);
        background(!f.light ? NIGHT : kind < 2 ? CLEAR : GREY);
        ((SkyView) findViewById(R.id.sky)).show(kind, f.light);
        text(R.id.place, f.place);
        text(R.id.temperature, degrees(f.temperature));
        text(R.id.about, getResources().getStringArray(R.array.sky)[kind]);
        text(R.id.feels, getString(R.string.feels, degrees(f.feels)));
        text(R.id.humidity, getString(R.string.percent, f.humidity));
        text(R.id.wind, getString(R.string.speed, Math.round(f.wind)));
        boolean today = new SimpleDateFormat("D y").format(new Date(f.loaded)).equals(new SimpleDateFormat("D y").format(new Date()));
        text(R.id.updated, getString(R.string.updated, new SimpleDateFormat(today ? "HH:mm" : "d MMMM, HH:mm").format(new Date(f.loaded))));

        double min = 100, max = -100;
        for (Forecast.Day d : f.days) {
            min = Math.min(min, d.low);
            max = Math.max(max, d.high);
        }
        LinearLayout days = (LinearLayout) findViewById(R.id.days);
        days.removeAllViews();
        SimpleDateFormat name = new SimpleDateFormat("EEE, d");
        for (Forecast.Day d : f.days) {
            View row = getLayoutInflater().inflate(R.layout.day, days, false);
            ((TextView) row.findViewById(R.id.day)).setText(days.getChildCount() == 0 ? getString(R.string.today) : name.format(d.date));
            ((SkyView) row.findViewById(R.id.sky)).show(Forecast.kind(d.code), true);
            ((TextView) row.findViewById(R.id.chance)).setText(d.chance < 10 ? "" : getString(R.string.percent, d.chance));
            ((TextView) row.findViewById(R.id.low)).setText(degrees(d.low));
            ((TextView) row.findViewById(R.id.high)).setText(degrees(d.high));
            ((RangeView) row.findViewById(R.id.range)).show(d.low, d.high, min, max);
            days.addView(row);
        }
    }

    private static String degrees(double t) {
        long n = Math.round(t);
        return (n < 0 ? "−" : "") + Math.abs(n) + "°";
    }

    private void background(int[] colors) {
        ((ViewGroup) findViewById(R.id.page)).setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, colors));
        getWindow().setStatusBarColor(colors[0]);
    }

    private void text(int id, String s) {
        ((TextView) findViewById(id)).setText(s);
    }

    private void visible(int id, boolean on) {
        findViewById(id).setVisibility(on ? View.VISIBLE : View.GONE);
    }
}
