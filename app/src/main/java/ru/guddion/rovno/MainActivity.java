package ru.guddion.rovno;

import android.app.Activity;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.function.IntConsumer;
import java.util.function.Supplier;

/** Слева настройки, справа объяснение той строки, на которой стоит пульт. */
public class MainActivity extends Activity {
    private static final int DARK = Color.rgb(12, 13, 16);
    private static final int CARD = Color.rgb(32, 35, 42);
    private static final int MUTED = Color.rgb(150, 156, 168);

    private final Row[] modes = new Row[Mode.values().length];
    private Row volume, level;
    private TextView state, helpTitle, helpText, helpKeys;

    private static final class Row {
        LinearLayout view;
        TextView name, value;
    }

    @Override
    protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        LinearLayout screen = column();
        screen.setBackgroundColor(DARK);
        screen.setPadding(dp(48), dp(28), dp(48), dp(24));

        screen.addView(text("Ровный звук", 28, Color.WHITE), wrap(0));
        state = text("", 15, MUTED);
        screen.addView(state, wrap(2));

        LinearLayout body = new LinearLayout(this);
        screen.addView(body, wrap(8));
        LinearLayout list = column();
        body.addView(list, new LinearLayout.LayoutParams(dp(470), -2));
        LinearLayout help = column();
        help.setBackground(rounded(Color.rgb(22, 24, 29), 28));
        help.setPadding(dp(28), dp(26), dp(28), dp(26));
        LinearLayout.LayoutParams hp = new LinearLayout.LayoutParams(0, dp(372), 1);
        hp.leftMargin = dp(28);
        hp.topMargin = dp(34);
        body.addView(help, hp);

        helpTitle = text("", 22, Color.WHITE);
        help.addView(helpTitle, wrap(0));
        helpText = text("", 16, Color.rgb(205, 209, 218));
        helpText.setLineSpacing(dp(4), 1);
        help.addView(helpText, wrap(14));
        helpKeys = text("", 14, MUTED);
        help.addView(helpKeys, wrap(18));

        list.addView(text("Насколько выравнивать", 14, MUTED), wrap(10));
        for (Mode mode : Mode.values()) {
            Row r = row(list, mode.ordinal() == 0 ? 8 : 6);
            r.view.setOnClickListener(v -> choose(mode));
            explain(r, mode.title, () -> describe(mode), "Нажми ОК, чтобы выбрать");
            modes[mode.ordinal()] = r;
        }

        list.addView(text("Дополнительно", 14, MUTED), wrap(16));
        volume = row(list, 8);
        explain(volume, "Громкость после включения",
                () -> "Какую громкость телевизора ставить самому, когда ты его включаешь. "
                        + "Это те же цифры, что на пульте, от 1 до 100.\n\n"
                        + "Например, 2: включил ночью, и уже тихо. Пультом потом крути как обычно.\n\n"
                        + "«Не менять»: остаётся та, что была.",
                "Стрелки влево и вправо меняют цифру");
        adjustable(volume, step -> Settings.setStartVolume(this, Settings.startVolume(this) + step));

        level = row(list, 6);
        explain(level, "Тише или громче",
                () -> "Тонкая поправка ко всему звуку, поверх громкости пульта.\n\n"
                        + "Если даже на 1 громко, ставь «тише на 6» или больше.\n\n"
                        + "Если всё стало слишком тихим, прибавь. «Без поправки»: ничего не добавлять.",
                "Стрелки влево и вправо меняют значение");
        adjustable(level, step -> {
            Settings.setTrim(this, Settings.trim(this) + step);
            LevelerService.sync(this);
        });

        setContentView(screen);
        LevelerService.sync(this);
        show();
        modes[Mode.load(this).ordinal()].view.requestFocus();
    }

    private static String describe(Mode mode) {
        switch (mode) {
            case SOFT:
                return "Слегка сглаживает скачки. Взрывы всё ещё громче разговоров, но не так резко.\n\n"
                        + "Для фильмов, когда не все спят.";
            case NIGHT:
                return "Тихие голоса подтягиваются, крики, музыка и реклама прижимаются.\n\n"
                        + "Для видео ночью. Начни с этого.";
            case STRONG:
                return "Всё звучит почти одинаково, и в целом чуть тише.\n\n"
                        + "Если в режиме «Ночь» что-то всё равно выскакивает.";
            default:
                return "Телевизор звучит как обычно, приложение ничего не трогает.\n\n"
                        + "Настройки ниже тоже не действуют.";
        }
    }

    private Row row(LinearLayout list, int top) {
        Row r = new Row();
        r.view = new LinearLayout(this);
        r.view.setGravity(Gravity.CENTER_VERTICAL);
        r.view.setPadding(dp(22), 0, dp(22), 0);
        r.view.setFocusable(true);
        r.view.setClickable(true);
        StateListDrawable background = new StateListDrawable();
        background.addState(new int[]{android.R.attr.state_focused}, rounded(Color.WHITE, 24));
        background.addState(new int[]{}, rounded(CARD, 24));
        r.view.setBackground(background);
        r.name = inRow(Color.WHITE);
        r.view.addView(r.name, new LinearLayout.LayoutParams(0, -2, 1));
        r.value = inRow(MUTED);
        r.view.addView(r.value, new LinearLayout.LayoutParams(-2, -2));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, dp(46));
        p.topMargin = dp(top);
        list.addView(r.view, p);
        return r;
    }

    private TextView inRow(int color) {
        TextView t = text("", 16, color);
        t.setDuplicateParentStateEnabled(true);
        t.setTextColor(new ColorStateList(
                new int[][]{{android.R.attr.state_focused}, {}},
                new int[]{DARK, color}));
        return t;
    }

    private void explain(Row r, String title, Supplier<String> body, String keys) {
        r.name.setText(title);
        r.view.setOnFocusChangeListener((v, focused) -> {
            if (!focused) return;
            helpTitle.setText(title);
            helpText.setText(body.get());
            helpKeys.setText(keys);
        });
    }

    private void adjustable(Row r, IntConsumer change) {
        r.view.setOnKeyListener((View v, int key, KeyEvent event) -> {
            if (key != KeyEvent.KEYCODE_DPAD_LEFT && key != KeyEvent.KEYCODE_DPAD_RIGHT) return false;
            if (event.getAction() == KeyEvent.ACTION_DOWN) {
                change.accept(key == KeyEvent.KEYCODE_DPAD_LEFT ? -1 : 1);
                show();
            }
            return true;
        });
    }

    private void choose(Mode mode) {
        mode.save(this);
        Settings.applyStartVolume(this);
        LevelerService.sync(this);
        show();
        state.postDelayed(this::show, 600);
    }

    private void show() {
        Mode current = Mode.load(this);
        for (Mode m : Mode.values()) {
            Row r = modes[m.ordinal()];
            r.name.setTypeface(null, m == current ? Typeface.BOLD : Typeface.NORMAL);
            r.value.setText(m == current ? "✓ выбрано" : "");
        }
        int start = Settings.startVolume(this);
        volume.value.setText("‹  " + (start == Settings.KEEP ? "не менять" : start) + "  ›");
        int db = Settings.trim(this);
        String shift = db == 0 ? "без поправки" : (db < 0 ? "тише на " : "громче на ") + Math.abs(db);
        level.value.setText("‹  " + shift + "  ›");

        if (current == Mode.OFF) state.setText("Сейчас выключено");
        else if (!LevelerService.working) state.setText("Телевизор не дал подключить обработку звука");
        else state.setText("Сейчас работает: " + current.title + ". Окно можно закрыть, звук останется ровным.");
    }

    private GradientDrawable rounded(int color, int radius) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        g.setCornerRadius(dp(radius));
        return g;
    }

    private LinearLayout column() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }

    private TextView text(String value, int size, int color) {
        TextView t = new TextView(this);
        t.setText(value);
        t.setTextSize(size);
        t.setTextColor(color);
        return t;
    }

    private LinearLayout.LayoutParams wrap(int top) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.topMargin = dp(top);
        return p;
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
