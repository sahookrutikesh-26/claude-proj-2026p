package com.example.timewallpaper;

import android.os.Handler;
import android.os.Looper;
import android.service.wallpaper.WallpaperService;
import android.view.SurfaceHolder;

public class TimeWallpaperService extends WallpaperService {

    @Override
    public Engine onCreateEngine() {
        return new TimeEngine();
    }

    private class TimeEngine extends Engine {

        private static final int FRAME_INTERVAL_MS = 50; // ~20 fps

        private final Handler handler = new Handler(Looper.getMainLooper());
        private final SceneRenderer renderer = new SceneRenderer();
        private boolean visible = false;
        private long lastFrameTime = 0;

        private final Runnable drawRunnable = new Runnable() {
            @Override
            public void run() {
                drawFrame();
                if (visible) {
                    handler.postDelayed(this, FRAME_INTERVAL_MS);
                }
            }
        };

        @Override
        public void onVisibilityChanged(boolean visible) {
            this.visible = visible;
            if (visible) {
                lastFrameTime = System.currentTimeMillis();
                handler.post(drawRunnable);
            } else {
                handler.removeCallbacks(drawRunnable);
            }
        }

        @Override
        public void onSurfaceCreated(SurfaceHolder holder) {
            super.onSurfaceCreated(holder);
        }

        @Override
        public void onSurfaceDestroyed(SurfaceHolder holder) {
            super.onSurfaceDestroyed(holder);
            visible = false;
            handler.removeCallbacks(drawRunnable);
        }

        @Override
        public void onSurfaceChanged(SurfaceHolder holder, int format, int width, int height) {
            super.onSurfaceChanged(holder, format, width, height);
            drawFrame();
        }

        @Override
        public void onDestroy() {
            super.onDestroy();
            handler.removeCallbacks(drawRunnable);
        }

        private void drawFrame() {
            SurfaceHolder holder = getSurfaceHolder();
            android.graphics.Canvas canvas = null;
            try {
                canvas = holder.lockCanvas();
                if (canvas != null) {
                    long now = System.currentTimeMillis();
                    float delta = (lastFrameTime > 0) ? (now - lastFrameTime) / 1000f : 0f;
                    lastFrameTime = now;
                    delta = Math.min(delta, 0.1f); // clamp to avoid jumps after resume

                    renderer.advance(delta);
                    renderer.draw(canvas,
                            canvas.getWidth(),
                            canvas.getHeight());
                }
            } finally {
                if (canvas != null) {
                    holder.unlockCanvasAndPost(canvas);
                }
            }
        }
    }
}
