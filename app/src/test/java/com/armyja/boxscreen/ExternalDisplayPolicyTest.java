package com.armyja.boxscreen;

import android.view.Display;

import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class ExternalDisplayPolicyTest {
    private static final int PRESENTATION = Display.FLAG_PRESENTATION;
    private static final int EXTERNAL = 2;
    private static final int VIRTUAL = 5;

    @Test public void acceptsPublicMonitorAfterIdChanges() {
        assertTrue(ExternalDisplayPolicy.allows(7, PRESENTATION, -1, EXTERNAL));
        assertTrue(ExternalDisplayPolicy.allows(23, PRESENTATION | Display.FLAG_SECURE, 16, EXTERNAL));
    }

    @Test public void presentationFlagAloneCannotAuthorizeVirtualScreens() {
        assertFalse(ExternalDisplayPolicy.allows(2, 0, -1, VIRTUAL));
        assertTrue(ExternalDisplayPolicy.isCandidate(18, PRESENTATION, 16));
        assertFalse(ExternalDisplayPolicy.allows(18, PRESENTATION, 16, VIRTUAL));
        assertFalse(ExternalDisplayPolicy.allows(18, PRESENTATION, -1, VIRTUAL));
    }

    @Test public void rejectsReusedMonitorIdWhenItNowBelongsToAVirtualDisplay() {
        assertTrue(ExternalDisplayPolicy.allows(7, PRESENTATION, 16, EXTERNAL));
        assertFalse(ExternalDisplayPolicy.allows(7, PRESENTATION, 16, VIRTUAL));
    }

    @Test public void rejectsInvalidPrimaryOwnAndPrivateDisplaysEvenWithExternalType() {
        for (int id : new int[]{-1, Display.DEFAULT_DISPLAY, 16}) {
            assertFalse(ExternalDisplayPolicy.allows(id, PRESENTATION, 16, EXTERNAL));
        }
        assertFalse(ExternalDisplayPolicy.allows(7, PRESENTATION | Display.FLAG_PRIVATE, 16, EXTERNAL));
        assertFalse(ExternalDisplayPolicy.allows(7, 0, 16, EXTERNAL));
    }

    @Test public void refusesUnverifiedInternalWirelessAndOverlayDisplays() {
        for (int type : new int[]{-1, 0, 1, 3, 4, 99}) {
            assertFalse(ExternalDisplayPolicy.allows(7, PRESENTATION, 16, type));
        }
    }
}
