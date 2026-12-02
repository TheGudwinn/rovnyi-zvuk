package ru.guddion.rovno;

import android.content.Context;
import android.content.SharedPreferences;
import android.media.AudioManager;

/** Громкость ТВ при включении и точная подстройка уровня. */
final class Settings {
    /** Значение «громкость не трогать». */
    static final int KEEP = 0;
    private static final int TRIM_MIN = -24, TRIM_MAX = 6;

    private static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences("rovno", Context.MODE_PRIVATE);
    }

    static int startVolume(Context c) {
        return prefs(c).getInt("startVolume", KEEP);
    }

    static void setStartVolume(Context c, int value) {
        int max = c.getSystemService(AudioManager.class).getStreamMaxVolume(AudioManager.STREAM_MUSIC);
        prefs(c).edit().putInt("startVolume", Math.max(KEEP, Math.min(max, value))).apply();
        applyStartVolume(c);
    }

    static void applyStartVolume(Context c) {
        int value = startVolume(c);
        if (value == KEEP || Mode.load(c) == Mode.OFF) return;
        c.getSystemService(AudioManager.class).setStreamVolume(AudioManager.STREAM_MUSIC, value, 0);
    }

    /** Сдвиг всего выровненного звука, дБ. */
    static int trim(Context c) {
        return prefs(c).getInt("trim", 0);
    }

    static void setTrim(Context c, int value) {
        prefs(c).edit().putInt("trim", Math.max(TRIM_MIN, Math.min(TRIM_MAX, value))).apply();
    }
}
