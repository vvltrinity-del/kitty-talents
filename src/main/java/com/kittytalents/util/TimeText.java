package com.kittytalents.util;

/** Waiting times as the player reads them. */
public final class TimeText {
    private TimeText() {}

    /** 272 seconds: "4:32". From an hour on: "1:04:32". */
    public static String clock(int seconds) {
        int s = Math.max(0, seconds);
        return s < 3600 ? String.format(java.util.Locale.ROOT, "%d:%02d", s / 60, s % 60)
                : String.format(java.util.Locale.ROOT, "%d:%02d:%02d", s / 3600, s / 60 % 60, s % 60);
    }
}
