package com.android.launcher3.util;

import android.content.Intent;

import java.net.URISyntaxException;
import java.util.regex.Pattern;

/**
 * LauncherDX: parses intent URIs stored in the workspace database, tolerating fields written by a
 * newer Android release than the one now reading them.
 *
 * Android 16 writes {@code extendedLaunchFlags=...;} into the URIs of launcher intents, and older
 * releases' {@link Intent#parseUri} reject the whole URI as an "unknown EXTRA type". Restoring a
 * backup made on a newer phone onto an older one would then delete every app icon with such an
 * intent. The older release has no use for the field, so it is dropped and parsing is retried.
 */
public final class TolerantIntentParser {

    private static final Pattern EXTENDED_LAUNCH_FLAGS = Pattern.compile("extendedLaunchFlags=[^;]*;");

    private TolerantIntentParser() {}

    /** Same as {@link Intent#parseUri}, but retries without fields this release can't read. */
    public static Intent parseUri(String uri, int flags) throws URISyntaxException {
        try {
            return Intent.parseUri(uri, flags);
        } catch (URISyntaxException e) {
            String stripped = EXTENDED_LAUNCH_FLAGS.matcher(uri).replaceAll("");
            if (stripped.equals(uri)) {
                throw e;
            }
            return Intent.parseUri(stripped, flags);
        }
    }
}
