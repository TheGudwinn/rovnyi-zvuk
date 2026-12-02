package ru.guddion.rovno;

import android.media.audiofx.DynamicsProcessing;
import android.util.Log;

/**
 * Компрессор и лимитер на общем выходе (сессия 0). Громкость на этом ТВ аппаратная:
 * эффект получает запись в полном уровне, и пороги от регулятора не зависят.
 */
final class Leveler {
    static final String TAG = "Rovno";
    private static final int CHANNELS = 2;

    private final int session;
    private DynamicsProcessing effect;

    Leveler() {
        this(0);
    }

    Leveler(int session) {
        this.session = session;
    }

    /** @return false, если телевизор не дал подключить эффект */
    boolean apply(Mode mode, int trim) {
        if (mode == Mode.OFF) {
            release();
            return true;
        }
        try {
            if (effect != null && !effect.hasControl()) release();
            if (effect == null) effect = create();
            effect.setMbcBandAllChannelsTo(0, band(mode));
            effect.setLimiterAllChannelsTo(limiter(trim));
            effect.setEnabled(true);
            Log.i(TAG, "режим " + mode.name() + ", подстройка " + trim + " дБ");
            return true;
        } catch (RuntimeException e) {
            Log.e(TAG, "эффект не подключился", e);
            release();
            return false;
        }
    }

    /** Переподключает обработку, если она слетела. */
    void ensure(Mode mode, int trim) {
        if (mode == Mode.OFF || healthy()) return;
        Log.w(TAG, "обработка слетела, подключаю заново");
        release();
        apply(mode, trim);
    }

    boolean healthy() {
        if (effect == null) return false;
        try {
            // запрос параметра идёт в звуковую службу: после её перезапуска он падает
            return effect.hasControl() && effect.getEnabled()
                    && effect.getMbcBandByChannelIndex(0, 0).isEnabled();
        } catch (RuntimeException e) {
            return false;
        }
    }

    void release() {
        if (effect != null) {
            effect.release();
            effect = null;
        }
    }

    private DynamicsProcessing create() {
        DynamicsProcessing.Config config = new DynamicsProcessing.Config.Builder(
                DynamicsProcessing.VARIANT_FAVOR_FREQUENCY_RESOLUTION,
                CHANNELS, false, 0, true, 1, false, 0, true)
                .setPreferredFrameDuration(10)
                .build();
        return new DynamicsProcessing(Integer.MAX_VALUE, session, config);
    }

    private static DynamicsProcessing.MbcBand band(Mode m) {
        return new DynamicsProcessing.MbcBand(true, 20000,
                8, 500,                      // атака и восстановление, мс
                m.ratio, m.threshold, 8,
                -66, 1.5f,                   // тише этого шум не вытягиваем
                0, m.makeup);
    }

    private static DynamicsProcessing.Limiter limiter(int trim) {
        return new DynamicsProcessing.Limiter(true, true, 0,
                1, 120, 20, -14, trim);      // подстройка сдвигает весь выход
    }
}
