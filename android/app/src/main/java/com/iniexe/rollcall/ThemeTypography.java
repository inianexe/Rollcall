package com.iniexe.rollcall;

import android.content.Context;
import android.graphics.Typeface;

final class ThemeTypography {
    final Typeface body;
    final Typeface bodyBold;
    final Typeface display;
    final Typeface compact;
    final Typeface mono;
    final Typeface editorial;

    private ThemeTypography(Typeface body, Typeface bodyBold, Typeface display,
                            Typeface compact, Typeface mono, Typeface editorial) {
        this.body = body;
        this.bodyBold = bodyBold;
        this.display = display;
        this.compact = compact;
        this.mono = mono;
        this.editorial = editorial;
    }

    static ThemeTypography load(Context context, int requestedTheme) {
        int theme = AppPalette.normalizeIndex(requestedTheme);
        Typeface body;
        Typeface bodyBold;
        Typeface display;
        switch (theme) {
            case AppPalette.CUPERTINO: {
                body = asset(context, "fonts/Manrope.ttf", Typeface.create("sans-serif", Typeface.NORMAL));
                bodyBold = weight(body, 600);
                display = bodyBold;
                break;
            }
            case AppPalette.GRAPHITE: {
                body = asset(context, "fonts/IBM-Plex-Sans.ttf", Typeface.create("sans-serif", Typeface.NORMAL));
                bodyBold = weight(body, 600);
                display = bodyBold;
                break;
            }
            case AppPalette.ATELIER: {
                body = asset(context, "fonts/Instrument-Sans.ttf", Typeface.create("sans-serif", Typeface.NORMAL));
                display = asset(context, "fonts/Newsreader.ttf", body);
                bodyBold = weight(body, 600);
                display = weight(display, 600);
                break;
            }
            case AppPalette.VEYL: {
                body = asset(context, "fonts/InterVariable.ttf", Typeface.create("sans-serif", Typeface.NORMAL));
                bodyBold = weight(body, 600);
                display = bodyBold;
                break;
            }
            case AppPalette.SIGNAL:
            default: {
                body = asset(context, "fonts/InterVariable.ttf", Typeface.create("sans-serif", Typeface.NORMAL));
                bodyBold = weight(body, 700);
                display = weight(body, 650);
                break;
            }
        }
        if (theme == AppPalette.VEYL) {
            Typeface mono = asset(context, "fonts/JetBrainsMono-Regular.ttf", Typeface.MONOSPACE);
            return new ThemeTypography(body, bodyBold, display, bodyBold, mono, display);
        }
        Typeface compact = asset(context, "fonts/Manrope.ttf", body);
        Typeface mono = asset(context, "fonts/JetBrainsMono-Regular.ttf", Typeface.MONOSPACE);
        Typeface editorial = asset(context, "fonts/Newsreader.ttf", display);
        return new ThemeTypography(body, bodyBold, display, weight(compact, 600), mono,
                weight(editorial, 600));
    }

    private static Typeface asset(Context context, String path, Typeface fallback) {
        try { return Typeface.createFromAsset(context.getAssets(), path); }
        catch (RuntimeException ignored) { return fallback; }
    }

    private static Typeface weight(Typeface typeface, int weight) {
        if (android.os.Build.VERSION.SDK_INT >= 28) return Typeface.create(typeface, weight, false);
        return Typeface.create(typeface, weight >= 600 ? Typeface.BOLD : Typeface.NORMAL);
    }
}
