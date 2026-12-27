package com.example.myapp;

import android.app.*;
import android.content.Intent;
import android.graphics.PixelFormat;
import android.media.MediaPlayer;
import android.net.Uri;
import android.os.IBinder;
import android.view.Gravity;
import android.view.WindowManager;
import android.widget.Toast;
import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import com.airbnb.lottie.LottieAnimationView;
import com.airbnb.lottie.LottieCompositionFactory;
import java.io.FileInputStream;

public class PlayService extends Service {
    private LottieAnimationView view;
    private MediaPlayer player;
    private boolean loading;
    private int request;

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        NotificationManager nm = getSystemService(NotificationManager.class);
        nm.createNotificationChannel(new NotificationChannel("fx", "Playback", NotificationManager.IMPORTANCE_LOW));
        startForeground(1, new Notification.Builder(this, "fx")
            .setSmallIcon(android.R.drawable.ic_media_play).setContentTitle("Overlay FX").build());

        Uri uri = intent == null ? null : intent.getData();
        if (uri == null || "stop".equals(uri.getHost())) {
            stopSelf();
            return START_NOT_STICKY;
        }
        boolean loop = "true".equals(uri.getQueryParameter("loop"));
        String anim = uri.getQueryParameter("anim");
        String sound = uri.getQueryParameter("sound");
        if (sound != null) playSound(sound, loop);
        if (anim != null) playAnimation(anim, uri, loop);
        stopIfIdle();
        return START_NOT_STICKY;
    }

    private void playSound(String path, boolean loop) {
        releaseSound();
        try {
            player = new MediaPlayer();
            player.setDataSource(path);
            player.setLooping(loop);
            player.setOnCompletionListener(p -> { releaseSound(); stopIfIdle(); });
            player.prepare();
            player.start();
        } catch (Exception e) {
            fail("Sound: " + e.getMessage());
            releaseSound();
        }
    }

    private void playAnimation(String path, Uri uri, boolean loop) {
        removeView();
        int mine = ++request;
        try {
            loading = true;
            LottieCompositionFactory.fromJsonInputStream(new FileInputStream(path), null)
                .addListener(composition -> {
                    if (mine != request) return;
                    loading = false;
                    show(uri, loop);
                    view.setComposition(composition);
                    view.playAnimation();
                })
                .addFailureListener(e -> {
                    if (mine != request) return;
                    loading = false;
                    fail("Animation: " + e.getMessage());
                    stopIfIdle();
                });
        } catch (Exception e) {
            loading = false;
            fail("Animation: " + e.getMessage());
        }
    }

    private void show(Uri uri, boolean loop) {
        view = new LottieAnimationView(this);
        view.setRepeatCount(loop ? -1 : 0);
        view.addAnimatorListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator a) {
                view.post(() -> { removeView(); stopIfIdle(); });
            }
        });
        int size = number(uri, "size", 100);
        int width = getResources().getDisplayMetrics().widthPixels * size / 100;
        WindowManager.LayoutParams p = new WindowManager.LayoutParams(width, width,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
                | WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED,
            PixelFormat.TRANSLUCENT);
        p.gravity = Gravity.CENTER;
        p.x = number(uri, "x", 0);
        p.y = number(uri, "y", 0);
        p.alpha = 0.8f; // Android 12+ blocks touches under more opaque overlays
        getSystemService(WindowManager.class).addView(view, p);
    }

    private int number(Uri uri, String key, int fallback) {
        try { return Integer.parseInt(uri.getQueryParameter(key)); }
        catch (Exception e) { return fallback; }
    }

    private void fail(String text) {
        Toast.makeText(this, text, Toast.LENGTH_LONG).show();
    }

    private void removeView() {
        if (view == null) return;
        LottieAnimationView old = view;
        view = null;
        old.removeAllAnimatorListeners();
        old.cancelAnimation();
        getSystemService(WindowManager.class).removeView(old);
    }

    private void releaseSound() {
        if (player != null) player.release();
        player = null;
    }

    private void stopIfIdle() {
        if (!loading && view == null && player == null) stopSelf();
    }

    @Override
    public void onDestroy() {
        request++;
        removeView();
        releaseSound();
    }

    @Override
    public IBinder onBind(Intent intent) { return null; }
}
