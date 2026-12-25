package dev.coloros17.gboard.extension.dictation;

import android.graphics.drawable.Drawable;

/**
 * Recognizes the colored light bar that Gboard's Rambler voice typing shows while you dictate.
 *
 * <p>Gboard draws the light bar as a view's background, so code that clears backgrounds has to
 * leave it alone. Its class name is obfuscated and changes with every Gboard version, so the patch
 * looks it up in the APK and writes it into {@link #drawableClassName()}.
 */
public final class RamblerLightBar {
    private static final String DRAWABLE_CLASS_NAME = drawableClassName();

    private RamblerLightBar() {
    }

    /** Replaced when patching. Stays empty if this Gboard version has no Rambler light bar. */
    private static String drawableClassName() {
        return "";
    }

    public static boolean isLightBar(Drawable drawable) {
        return drawable != null && drawable.getClass().getName().equals(DRAWABLE_CLASS_NAME);
    }
}
