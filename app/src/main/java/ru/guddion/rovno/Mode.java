package ru.guddion.rovno;

import android.content.Context;
import android.content.SharedPreferences;

/** Пороги заданы относительно громкости самой записи (дБ от максимума). */
enum Mode {
    OFF("Выключено", 0, 1, 0),
    SOFT("Мягко", -32, 2.5f, 8),
    NIGHT("Ночь", -38, 6, 12),
    STRONG("Максимально ровно", -44, 12, 15);

    final String title;
    final float threshold, ratio, makeup;

    Mode(String title, float threshold, float ratio, float makeup) {
        this.title = title;
        this.threshold = threshold;
        this.ratio = ratio;
        this.makeup = makeup;
    }

    static Mode load(Context c) {
        SharedPreferences p = c.getSharedPreferences("rovno", Context.MODE_PRIVATE);
        return valueOf(p.getString("mode", NIGHT.name()));
    }

    void save(Context c) {
        c.getSharedPreferences("rovno", Context.MODE_PRIVATE).edit().putString("mode", name()).apply();
    }
}
