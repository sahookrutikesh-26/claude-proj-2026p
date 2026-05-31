package com.example.timewallpaper;

import android.app.WallpaperManager;
import android.content.ComponentName;
import android.content.Intent;
import android.graphics.Canvas;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.SurfaceHolder;
import android.view.SurfaceView;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import java.util.Calendar;

public class WallpaperPreviewActivity extends AppCompatActivity {

    private static final int FRAME_INTERVAL_MS = 50;

    private SurfaceView surfaceView;
    private TextView phaseLabel;
    private final SceneRenderer renderer = new SceneRenderer();
    private final Handler handler = new Handler(Looper.getMainLooper());
    private boolean surfaceReady = false;
    private long lastFrameTime = 0;

    private final Runnable drawRunnable = new Runnable() {
        @Override
        public void run() {
            drawPreviewFrame();
            handler.postDelayed(this, FRAME_INTERVAL_MS);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_preview);

        surfaceView = findViewById(R.id.surfaceView);
        phaseLabel = findViewById(R.id.phaseLabel);
        Button setBtn = findViewById(R.id.btnSetWallpaper);

        surfaceView.getHolder().addCallback(new SurfaceHolder.Callback() {
            @Override public void surfaceCreated(SurfaceHolder holder) {
                surfaceReady = true;
            }
            @Override public void surfaceChanged(SurfaceHolder h, int f, int w, int hi) {}
            @Override public void surfaceDestroyed(SurfaceHolder holder) {
                surfaceReady = false;
            }
        });

        setBtn.setOnClickListener(v -> launchWallpaperPicker());
    }

    @Override
    protected void onResume() {
        super.onResume();
        lastFrameTime = System.currentTimeMillis();
        handler.post(drawRunnable);
    }

    @Override
    protected void onPause() {
        super.onPause();
        handler.removeCallbacks(drawRunnable);
    }

    private void drawPreviewFrame() {
        if (!surfaceReady) return;
        SurfaceHolder holder = surfaceView.getHolder();
        Canvas canvas = null;
        try {
            canvas = holder.lockCanvas();
            if (canvas != null) {
                long now = System.currentTimeMillis();
                float delta = (lastFrameTime > 0) ? (now - lastFrameTime) / 1000f : 0f;
                lastFrameTime = now;
                delta = Math.min(delta, 0.1f);

                renderer.advance(delta);
                renderer.draw(canvas, canvas.getWidth(), canvas.getHeight());

                // Update label
                Calendar cal = Calendar.getInstance();
                TimeOfDay phase = TimeOfDay.forHour(cal.get(Calendar.HOUR_OF_DAY));
                phaseLabel.post(() -> phaseLabel.setText(
                        getString(R.string.current_time_phase) + " " + phase.label));
            }
        } finally {
            if (canvas != null) holder.unlockCanvasAndPost(canvas);
        }
    }

    private void launchWallpaperPicker() {
        Intent intent = new Intent(WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER);
        intent.putExtra(WallpaperManager.EXTRA_LIVE_WALLPAPER_COMPONENT,
                new ComponentName(this, TimeWallpaperService.class));
        startActivity(intent);
    }
}
