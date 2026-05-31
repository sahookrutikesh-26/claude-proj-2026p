package com.example.timewallpaper;

import android.graphics.Color;

/**
 * Represents a time-of-day phase with associated colors and visual parameters.
 */
public enum TimeOfDay {

    DAWN(5, 7,
            new int[]{Color.parseColor("#1a0533"), Color.parseColor("#ff6b35"), Color.parseColor("#ffd166")},
            "Dawn"),

    MORNING(7, 12,
            new int[]{Color.parseColor("#87ceeb"), Color.parseColor("#b8e4f7"), Color.parseColor("#ffffff")},
            "Morning"),

    AFTERNOON(12, 17,
            new int[]{Color.parseColor("#1e90ff"), Color.parseColor("#63b3ed"), Color.parseColor("#f0f8ff")},
            "Afternoon"),

    GOLDEN_HOUR(17, 19,
            new int[]{Color.parseColor("#ff8c00"), Color.parseColor("#ff4500"), Color.parseColor("#ffd700")},
            "Golden Hour"),

    DUSK(19, 21,
            new int[]{Color.parseColor("#2d1b69"), Color.parseColor("#e05c5c"), Color.parseColor("#ff9a56")},
            "Dusk"),

    NIGHT(21, 24,
            new int[]{Color.parseColor("#0a0a1a"), Color.parseColor("#1a1a3e"), Color.parseColor("#0d0d2b")},
            "Night"),

    MIDNIGHT(0, 5,
            new int[]{Color.parseColor("#050510"), Color.parseColor("#0a0a1a"), Color.parseColor("#111128")},
            "Midnight");

    public final int startHour;
    public final int endHour;
    public final int[] skyColors;
    public final String label;

    TimeOfDay(int startHour, int endHour, int[] skyColors, String label) {
        this.startHour = startHour;
        this.endHour = endHour;
        this.skyColors = skyColors;
        this.label = label;
    }

    public static TimeOfDay forHour(int hour) {
        for (TimeOfDay tod : values()) {
            if (tod.startHour <= tod.endHour) {
                if (hour >= tod.startHour && hour < tod.endHour) return tod;
            } else {
                if (hour >= tod.startHour || hour < tod.endHour) return tod;
            }
        }
        return MIDNIGHT;
    }

    /** Returns a 0..1 fraction of how far we are through this phase. */
    public float progress(int hour, int minute) {
        int totalMinutes = (endHour - startHour) * 60;
        if (totalMinutes <= 0) totalMinutes = 60;
        int elapsedMinutes = (hour - startHour) * 60 + minute;
        return Math.max(0f, Math.min(1f, (float) elapsedMinutes / totalMinutes));
    }
}
