package ru.guddion.rovno;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.media.AudioDeviceCallback;
import android.media.AudioDeviceInfo;
import android.media.AudioManager;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;

/** Держит эффект живым, пока выбран режим. */
public class LevelerService extends Service {
    static boolean working = true;

    private static final long CHECK_EVERY_MS = 15_000;

    private Leveler leveler;
    private AudioManager audio;
    private final Handler handler = new Handler(Looper.getMainLooper());

    private final Runnable check = new Runnable() {
        @Override
        public void run() {
            leveler.ensure(Mode.load(LevelerService.this), Settings.trim(LevelerService.this));
            working = leveler.healthy();
            handler.postDelayed(this, CHECK_EVERY_MS);
        }
    };

    private final BroadcastReceiver screenOn = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            Settings.applyStartVolume(context);
            refresh();
        }
    };

    private final AudioDeviceCallback devicesChanged = new AudioDeviceCallback() {
        @Override
        public void onAudioDevicesAdded(AudioDeviceInfo[] added) {
            leveler.release();
            refresh();
        }

        @Override
        public void onAudioDevicesRemoved(AudioDeviceInfo[] removed) {
            leveler.release();
            refresh();
        }
    };

    static void sync(Context c) {
        Intent intent = new Intent(c, LevelerService.class);
        if (Mode.load(c) == Mode.OFF) c.stopService(intent);
        else c.startForegroundService(intent);
    }

    @Override
    public void onCreate() {
        super.onCreate();
        getSystemService(NotificationManager.class).createNotificationChannel(
                new NotificationChannel("work", "Работа", NotificationManager.IMPORTANCE_MIN));
        startForeground(1, new Notification.Builder(this, "work")
                .setSmallIcon(R.drawable.icon)
                .setContentTitle("Ровный звук включён")
                .build());
        audio = getSystemService(AudioManager.class);
        leveler = new Leveler();
        audio.registerAudioDeviceCallback(devicesChanged, null);
        registerReceiver(screenOn, new IntentFilter(Intent.ACTION_SCREEN_ON));
        handler.postDelayed(check, CHECK_EVERY_MS);
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        refresh();
        return START_STICKY;
    }

    private void refresh() {
        working = leveler.apply(Mode.load(this), Settings.trim(this));
    }

    @Override
    public void onDestroy() {
        handler.removeCallbacks(check);
        unregisterReceiver(screenOn);
        audio.unregisterAudioDeviceCallback(devicesChanged);
        leveler.release();
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
