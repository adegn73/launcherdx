/*
 * LauncherDX: a small persistent journal of everything the launcher removes from the home
 * screen and why, so an unexplained disappearance (e.g. a widget after an app update) can be
 * diagnosed after the fact instead of depending on the short-lived system log.
 */
package com.android.launcher3.util;

import android.content.Context;
import android.util.Log;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public final class RemovalJournal {

    private static final String TAG = "RemovalJournal";
    private static final String FILE_NAME = "removal_journal.txt";
    private static final long MAX_BYTES = 64 * 1024;
    private static final long KEEP_BYTES = 32 * 1024;

    private static Context sAppContext;

    private RemovalJournal() { }

    /**
     * For call sites that have no Context at hand (static helpers in the database layer): uses
     * the context remembered from an earlier call, or only logs if there has been none yet.
     */
    public static void record(String message) {
        record(null, message);
    }

    /**
     * Appends one line. Readable with
     * {@code adb pull /sdcard/Android/data/<package>/files/removal_journal.txt}.
     * Never throws; a failing journal must not break the launcher.
     */
    public static synchronized void record(Context context, String message) {
        Log.w(TAG, message);
        if (context != null) {
            sAppContext = context.getApplicationContext() != null
                    ? context.getApplicationContext() : context;
        }
        context = sAppContext;
        if (context == null) {
            return;
        }
        try {
            File dir = context.getExternalFilesDir(null);
            if (dir == null) {
                dir = context.getFilesDir();
            }
            File file = new File(dir, FILE_NAME);
            trimIfTooLarge(file);
            try (FileWriter writer = new FileWriter(file, true)) {
                String time = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.US)
                        .format(new Date());
                writer.write(time + " " + message + "\n");
            }
        } catch (Exception e) {
            Log.e(TAG, "Could not write removal journal", e);
        }
    }

    /** The journal's contents, or an empty string if there is none yet. */
    public static synchronized String readAll(Context context) {
        try {
            File dir = context.getExternalFilesDir(null);
            if (dir == null) {
                dir = context.getFilesDir();
            }
            File file = new File(dir, FILE_NAME);
            if (!file.exists()) {
                return "";
            }
            return new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8);
        } catch (Exception e) {
            return "(could not read the journal: " + e + ")";
        }
    }

    private static void trimIfTooLarge(File file) throws IOException {
        if (!file.exists() || file.length() <= MAX_BYTES) {
            return;
        }
        byte[] all = Files.readAllBytes(file.toPath());
        int start = (int) Math.max(0, all.length - KEEP_BYTES);
        // Start the kept part at a line boundary.
        while (start < all.length && all[start] != '\n') {
            start++;
        }
        String tail = new String(all, start, all.length - start, StandardCharsets.UTF_8);
        Files.write(file.toPath(), tail.getBytes(StandardCharsets.UTF_8));
    }
}
