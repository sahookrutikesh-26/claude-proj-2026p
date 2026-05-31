package com.example.timewallpaper;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.Shader;

import java.util.Calendar;
import java.util.Random;

/**
 * Handles all canvas drawing for the time-based wallpaper scenes.
 */
public class SceneRenderer {

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path mountainPath = new Path();
    private final Path mountainPath2 = new Path();
    private final Path cloudPath = new Path();

    // Stars: pre-computed positions for performance
    private final float[] starX = new float[120];
    private final float[] starY = new float[120];
    private final float[] starRadius = new float[120];
    private boolean starsInit = false;

    // Animated state
    private float cloudOffset = 0f;
    private float animTick = 0f;

    public SceneRenderer() {
        textPaint.setTextAlign(Paint.Align.CENTER);
        textPaint.setColor(Color.WHITE);
    }

    public void advance(float deltaSeconds) {
        cloudOffset += deltaSeconds * 8f;      // clouds drift ~8px/sec
        animTick += deltaSeconds;
    }

    public void draw(Canvas canvas, int width, int height) {
        if (!starsInit) initStars(width, height);

        Calendar now = Calendar.getInstance();
        int hour = now.get(Calendar.HOUR_OF_DAY);
        int minute = now.get(Calendar.MINUTE);
        int second = now.get(Calendar.SECOND);

        TimeOfDay phase = TimeOfDay.forHour(hour);
        float progress = phase.progress(hour, minute);

        drawSky(canvas, width, height, phase);
        drawCelestialBody(canvas, width, height, phase, hour, minute, second);
        drawStars(canvas, width, height, phase);
        drawClouds(canvas, width, height, phase);
        drawMountains(canvas, width, height, phase);
        drawGround(canvas, width, height, phase);
        drawTimeLabel(canvas, width, height, phase, hour, minute);
    }

    // -------------------------------------------------------------------------
    // Sky gradient
    // -------------------------------------------------------------------------
    private void drawSky(Canvas canvas, int width, int height, TimeOfDay phase) {
        int[] colors = phase.skyColors;
        float[] positions;
        if (colors.length == 3) {
            positions = new float[]{0f, 0.5f, 1f};
        } else {
            positions = new float[]{0f, 1f};
        }
        paint.setShader(new LinearGradient(0, 0, 0, height * 0.75f,
                colors, positions, Shader.TileMode.CLAMP));
        canvas.drawRect(0, 0, width, height, paint);
        paint.setShader(null);
    }

    // -------------------------------------------------------------------------
    // Sun / Moon
    // -------------------------------------------------------------------------
    private void drawCelestialBody(Canvas canvas, int width, int height,
                                   TimeOfDay phase, int hour, int minute, int second) {
        // Arc position: body moves from left horizon (7am) to right horizon (7pm)
        // Outside those hours it's below horizon (or moon rises)
        float cx, cy, radius;

        boolean isSun = phase == TimeOfDay.DAWN || phase == TimeOfDay.MORNING
                || phase == TimeOfDay.AFTERNOON || phase == TimeOfDay.GOLDEN_HOUR;

        if (isSun) {
            // total arc: 7h to 19h = 12 hours
            float totalMinutes = 12 * 60f;
            float elapsedMinutes = (hour - 7) * 60f + minute + second / 60f;
            float t = Math.max(0f, Math.min(1f, elapsedMinutes / totalMinutes));
            // Parabolic arc: x from 0..width, y peaks at centre top
            cx = width * t;
            cy = (float) (height * 0.55f - height * 0.45f * Math.sin(Math.PI * t));
            radius = 42f;
            // Glow
            paint.setShader(new RadialGradient(cx, cy, radius * 3,
                    new int[]{Color.parseColor("#FFFDE7"), Color.parseColor("#FFF9C4"), Color.TRANSPARENT},
                    new float[]{0f, 0.4f, 1f}, Shader.TileMode.CLAMP));
            canvas.drawCircle(cx, cy, radius * 3, paint);
            paint.setShader(null);
            // Sun disk
            paint.setColor(phase == TimeOfDay.DAWN || phase == TimeOfDay.GOLDEN_HOUR
                    ? Color.parseColor("#FF8C00") : Color.parseColor("#FFF176"));
            canvas.drawCircle(cx, cy, radius, paint);
        } else {
            // Moon: rises from east (right) at dusk, sets at dawn
            float totalMinutes = 8 * 60f; // 21h to 5h simplified
            float elapsedMinutes;
            if (hour >= 21) {
                elapsedMinutes = (hour - 21) * 60f + minute;
            } else {
                elapsedMinutes = (hour + 3) * 60f + minute; // 0-5h offset
            }
            float t = Math.max(0f, Math.min(1f, elapsedMinutes / totalMinutes));
            cx = (float) (width * (1f - t));
            cy = (float) (height * 0.5f - height * 0.35f * Math.sin(Math.PI * t));
            radius = 32f;
            // Moon glow
            paint.setShader(new RadialGradient(cx, cy, radius * 2.5f,
                    new int[]{Color.parseColor("#E8EAF6"), Color.parseColor("#7986CB"), Color.TRANSPARENT},
                    new float[]{0f, 0.4f, 1f}, Shader.TileMode.CLAMP));
            canvas.drawCircle(cx, cy, radius * 2.5f, paint);
            paint.setShader(null);
            // Moon disk
            paint.setColor(Color.parseColor("#E8EAF6"));
            canvas.drawCircle(cx, cy, radius, paint);
            // Crescent shadow
            paint.setColor(phase == TimeOfDay.NIGHT
                    ? Color.parseColor("#1a1a3e") : Color.parseColor("#2d1b69"));
            canvas.drawCircle(cx + radius * 0.35f, cy, radius * 0.9f, paint);
        }
    }

    // -------------------------------------------------------------------------
    // Stars
    // -------------------------------------------------------------------------
    private void initStars(int width, int height) {
        Random rng = new Random(42);
        for (int i = 0; i < starX.length; i++) {
            starX[i] = rng.nextFloat() * width;
            starY[i] = rng.nextFloat() * height * 0.65f;
            starRadius[i] = 0.8f + rng.nextFloat() * 2f;
        }
        starsInit = true;
    }

    private void drawStars(Canvas canvas, int width, int height, TimeOfDay phase) {
        float alpha = starAlpha(phase);
        if (alpha <= 0f) return;

        // Twinkle: subtle pulse using animTick
        for (int i = 0; i < starX.length; i++) {
            float twinkle = 0.7f + 0.3f * (float) Math.sin(animTick * 1.5f + i * 0.7f);
            paint.setColor(Color.WHITE);
            paint.setAlpha((int) (alpha * twinkle * 255));
            canvas.drawCircle(starX[i], starY[i], starRadius[i], paint);
        }
        paint.setAlpha(255);
    }

    private float starAlpha(TimeOfDay phase) {
        switch (phase) {
            case MIDNIGHT: return 1f;
            case NIGHT:    return 0.95f;
            case DUSK:     return 0.5f;
            case DAWN:     return 0.3f;
            default:       return 0f;
        }
    }

    // -------------------------------------------------------------------------
    // Clouds
    // -------------------------------------------------------------------------
    private void drawClouds(Canvas canvas, int width, int height, TimeOfDay phase) {
        float alpha = cloudAlpha(phase);
        if (alpha <= 0f) return;

        int cloudColor = cloudColor(phase);
        paint.setColor(cloudColor);
        paint.setAlpha((int) (alpha * 255));

        // Three clouds at different heights and speeds
        drawCloud(canvas, (cloudOffset * 0.4f) % (width + 300) - 150, height * 0.18f, 1.1f);
        drawCloud(canvas, (cloudOffset * 0.25f + width * 0.4f) % (width + 300) - 150, height * 0.26f, 0.8f);
        drawCloud(canvas, (cloudOffset * 0.55f + width * 0.7f) % (width + 300) - 150, height * 0.14f, 1.4f);

        paint.setAlpha(255);
    }

    private void drawCloud(Canvas canvas, float cx, float cy, float scale) {
        float r = 45f * scale;
        canvas.drawCircle(cx, cy, r, paint);
        canvas.drawCircle(cx - r * 0.7f, cy + r * 0.2f, r * 0.75f, paint);
        canvas.drawCircle(cx + r * 0.7f, cy + r * 0.2f, r * 0.75f, paint);
        canvas.drawCircle(cx + r * 1.2f, cy + r * 0.35f, r * 0.6f, paint);
        canvas.drawCircle(cx - r * 1.2f, cy + r * 0.35f, r * 0.6f, paint);
        // Fill the bottom to make it flat
        paint.setStyle(Paint.Style.FILL);
        canvas.drawRect(cx - r * 1.8f, cy, cx + r * 1.8f, cy + r * 0.5f, paint);
    }

    private float cloudAlpha(TimeOfDay phase) {
        switch (phase) {
            case MORNING:      return 0.85f;
            case AFTERNOON:    return 0.9f;
            case GOLDEN_HOUR:  return 0.7f;
            case DAWN:         return 0.4f;
            case DUSK:         return 0.5f;
            default:           return 0f;
        }
    }

    private int cloudColor(TimeOfDay phase) {
        switch (phase) {
            case GOLDEN_HOUR:  return Color.parseColor("#FFB347");
            case DUSK:         return Color.parseColor("#CF6679");
            case DAWN:         return Color.parseColor("#FFB6C1");
            default:           return Color.parseColor("#E0F7FA");
        }
    }

    // -------------------------------------------------------------------------
    // Mountains (two layers)
    // -------------------------------------------------------------------------
    private void drawMountains(Canvas canvas, int width, int height, TimeOfDay phase) {
        float groundY = height * 0.68f;

        // Back layer — lighter/bluer
        int backColor = mountainBackColor(phase);
        drawMountainLayer(canvas, width, groundY, height * 0.25f, backColor, 0);

        // Front layer — darker
        int frontColor = mountainFrontColor(phase);
        drawMountainLayer(canvas, width, groundY + height * 0.04f, height * 0.19f, frontColor, width / 5);
    }

    private void drawMountainLayer(Canvas canvas, int width, float baseY,
                                   float peakHeight, int color, int offset) {
        mountainPath.reset();
        mountainPath.moveTo(0, baseY);
        int peaks = 6;
        float segW = (float) width / peaks;
        for (int i = 0; i <= peaks; i++) {
            float bx = offset + i * segW;
            // Alternate peak heights for natural look
            float py = (i % 2 == 0) ? baseY - peakHeight : baseY - peakHeight * 0.65f;
            if (i == 0) {
                mountainPath.lineTo(bx, py);
            } else {
                float prevX = offset + (i - 1) * segW;
                float prevY = ((i - 1) % 2 == 0) ? baseY - peakHeight : baseY - peakHeight * 0.65f;
                float midX = (prevX + bx) / 2;
                mountainPath.quadTo(midX, (prevY + py) / 2, bx, py);
            }
        }
        mountainPath.lineTo(width, baseY);
        mountainPath.close();

        paint.setColor(color);
        paint.setShader(null);
        canvas.drawPath(mountainPath, paint);
    }

    private int mountainBackColor(TimeOfDay phase) {
        switch (phase) {
            case DAWN:         return Color.parseColor("#4a3060");
            case MORNING:      return Color.parseColor("#90b8d0");
            case AFTERNOON:    return Color.parseColor("#5b9ab5");
            case GOLDEN_HOUR:  return Color.parseColor("#c0704a");
            case DUSK:         return Color.parseColor("#5c2d6e");
            case NIGHT:        return Color.parseColor("#1e1e3e");
            default:           return Color.parseColor("#0d0d25");
        }
    }

    private int mountainFrontColor(TimeOfDay phase) {
        switch (phase) {
            case DAWN:         return Color.parseColor("#2a1a40");
            case MORNING:      return Color.parseColor("#4a7a8a");
            case AFTERNOON:    return Color.parseColor("#2e6680");
            case GOLDEN_HOUR:  return Color.parseColor("#7a3520");
            case DUSK:         return Color.parseColor("#3a1540");
            case NIGHT:        return Color.parseColor("#0e0e25");
            default:           return Color.parseColor("#080815");
        }
    }

    // -------------------------------------------------------------------------
    // Ground / horizon
    // -------------------------------------------------------------------------
    private void drawGround(Canvas canvas, int width, int height, TimeOfDay phase) {
        float groundY = height * 0.72f;

        int topColor = groundTopColor(phase);
        int bottomColor = groundBottomColor(phase);

        paint.setShader(new LinearGradient(0, groundY, 0, height,
                topColor, bottomColor, Shader.TileMode.CLAMP));
        canvas.drawRect(0, groundY, width, height, paint);
        paint.setShader(null);

        // Animated water reflection near centre-bottom for night/dusk
        if (phase == TimeOfDay.NIGHT || phase == TimeOfDay.MIDNIGHT || phase == TimeOfDay.DUSK) {
            drawWaterReflection(canvas, width, height, phase);
        }
    }

    private void drawWaterReflection(Canvas canvas, int width, int height, TimeOfDay phase) {
        float waterY = height * 0.80f;
        float waterHeight = height * 0.20f;

        int waterColor = (phase == TimeOfDay.DUSK)
                ? Color.parseColor("#401030") : Color.parseColor("#05050f");

        paint.setColor(waterColor);
        paint.setAlpha(200);
        canvas.drawRect(0, waterY, width, height, paint);
        paint.setAlpha(255);

        // Shimmer lines
        paint.setColor(Color.parseColor("#ffffff"));
        paint.setAlpha(40);
        paint.setStrokeWidth(1.5f);
        paint.setStyle(Paint.Style.STROKE);
        for (int i = 0; i < 5; i++) {
            float y = waterY + waterHeight * (0.1f + i * 0.18f);
            float xShift = (float) Math.sin(animTick * 0.8f + i) * 12f;
            float lineW = width * (0.1f + 0.05f * i);
            canvas.drawLine(width / 2f - lineW + xShift, y,
                    width / 2f + lineW + xShift, y, paint);
        }
        paint.setStyle(Paint.Style.FILL);
        paint.setAlpha(255);
    }

    private int groundTopColor(TimeOfDay phase) {
        switch (phase) {
            case DAWN:         return Color.parseColor("#556b2f");
            case MORNING:      return Color.parseColor("#228b22");
            case AFTERNOON:    return Color.parseColor("#2e8b57");
            case GOLDEN_HOUR:  return Color.parseColor("#8b6914");
            case DUSK:         return Color.parseColor("#4b2e2e");
            case NIGHT:        return Color.parseColor("#0f1a0f");
            default:           return Color.parseColor("#080d08");
        }
    }

    private int groundBottomColor(TimeOfDay phase) {
        switch (phase) {
            case DAWN:         return Color.parseColor("#2d3d1a");
            case MORNING:      return Color.parseColor("#145214");
            case AFTERNOON:    return Color.parseColor("#1a4a2e");
            case GOLDEN_HOUR:  return Color.parseColor("#5a3c00");
            case DUSK:         return Color.parseColor("#2a1010");
            case NIGHT:        return Color.parseColor("#050d05");
            default:           return Color.parseColor("#030803");
        }
    }

    // -------------------------------------------------------------------------
    // Time label
    // -------------------------------------------------------------------------
    private void drawTimeLabel(Canvas canvas, int width, int height,
                               TimeOfDay phase, int hour, int minute) {
        textPaint.setTextSize(height * 0.032f);
        textPaint.setAlpha(180);
        String label = String.format("%s  %02d:%02d", phase.label, hour, minute);
        // Drop shadow
        textPaint.setColor(Color.BLACK);
        textPaint.setAlpha(120);
        canvas.drawText(label, width / 2f + 2, height * 0.06f + 2, textPaint);
        // Main text
        textPaint.setColor(Color.WHITE);
        textPaint.setAlpha(200);
        canvas.drawText(label, width / 2f, height * 0.06f, textPaint);
        textPaint.setAlpha(255);
    }
}
