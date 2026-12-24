package com.iniexe.rollcall;

import org.junit.Test;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/** Protects optional palettes and the Signal default without changing saved theme IDs. */
public class TorchGenesisDesignTokensTest {
    @Test public void signalKeepsItsBrandPalette() {
        AppPalette palette = AppPalette.get(true, 0);
        assertEquals("Signal", palette.name);
        assertEquals(0xFF080908, palette.canvas);
        assertEquals(0xFF8BD51F, palette.hero);
        assertEquals(0xFF8BD51F, palette.button);
        assertEquals(0xFF8BD51F, palette.highlight);
        assertEquals(0xFF171A17, palette.surface);
        assertEquals(0xFF222622, palette.raisedSurface);
        assertEquals(0xFF30352B, palette.border);
        assertEquals("Inter", AppPalette.fontNameFor(AppPalette.SIGNAL));
        assertEquals(AppPalette.SIGNAL_SYNC_SUCCESS, palette.syncSuccess);
        assertEquals(0xFFFF4400, AppPalette.SIGNAL_COURSE_ATTEND_FILL);
    }

    @Test public void nativeThemesKeepStableIdsAndNames() {
        assertEquals("Signal", AppPalette.get(true, AppPalette.SIGNAL).name);
        assertEquals("Cupertino", AppPalette.get(true, AppPalette.CUPERTINO).name);
        assertEquals("Graphite", AppPalette.get(true, AppPalette.GRAPHITE).name);
        assertEquals("Atelier", AppPalette.get(true, AppPalette.ATELIER).name);
        assertEquals("Signal", AppPalette.get(true, -1).name);
        assertEquals("Signal", AppPalette.get(true, AppPalette.THEME_COUNT).name);
        assertEquals("Signal", AppPalette.get(true, 999).name);
    }

    @Test public void veylUsesItsOwnIdAndNeutralReadableSurfaces() {
        AppPalette veyl = AppPalette.get(true, AppPalette.VEYL);
        assertEquals(4, AppPalette.VEYL);
        assertEquals("Veyl", veyl.name);
        assertEquals(0xFF000000, veyl.canvas);
        assertEquals(0xFF141414, veyl.surface);
        assertEquals(0xFF262626, veyl.button);
        assertEquals(0xFFF2F2F2, veyl.buttonText);
        assertEquals(0xFF999999, veyl.muted);
        assertEquals(AppPalette.SIGNAL, AppPalette.normalizeIndex(-1));
        assertEquals(0, AppPalette.SIGNAL);
        assertEquals(1, AppPalette.CUPERTINO);
        assertEquals(2, AppPalette.GRAPHITE);
        assertEquals(3, AppPalette.ATELIER);
    }

    @Test public void addedThemesHaveIndependentDarkSurfacesAndAccents() {
        AppPalette signal = AppPalette.get(true, AppPalette.SIGNAL);
        for (int index = AppPalette.CUPERTINO; index < AppPalette.THEME_COUNT; index++) {
            AppPalette theme = AppPalette.get(true, index);
            assertTrue(theme.name + " gets a distinct accent", theme.button != signal.button);
            if (index != AppPalette.CUPERTINO)
                assertTrue(theme.name + " gets a distinct card surface", theme.surface != signal.surface);
        }
    }

    @Test public void themesUseTheirDocumentedCornerHierarchy() {
        AppPalette signal = AppPalette.get(true, AppPalette.SIGNAL);
        AppPalette cupertino = AppPalette.get(true, AppPalette.CUPERTINO);
        AppPalette graphite = AppPalette.get(true, AppPalette.GRAPHITE);
        AppPalette atelier = AppPalette.get(true, AppPalette.ATELIER);
        assertEquals(18, signal.cardRadius);
        assertEquals(22, signal.featureRadius);
        assertEquals(11, signal.controlRadius);
        assertEquals(24, cupertino.cardRadius);
        assertEquals(28, cupertino.featureRadius);
        assertEquals(12, cupertino.controlRadius);
        assertEquals(16, graphite.cardRadius);
        assertEquals(20, graphite.featureRadius);
        assertEquals(8, graphite.controlRadius);
        assertEquals(22, atelier.cardRadius);
        assertEquals(26, atelier.featureRadius);
        assertEquals(10, atelier.controlRadius);
        assertEquals(28, signal.navRadius);
        assertEquals(32, cupertino.navRadius);
        assertEquals(32, graphite.navRadius);
        assertEquals(32, atelier.navRadius);
    }
}
