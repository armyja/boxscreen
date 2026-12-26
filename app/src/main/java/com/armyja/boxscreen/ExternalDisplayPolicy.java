package com.armyja.boxscreen;

import android.view.Display;

/** Only physical monitors can host a BoxScreen Presentation or receive its mouse. */
final class ExternalDisplayPolicy {
    // Display.TYPE_EXTERNAL is hidden in the public SDK. This is a display type, not an ID.
    static final int TYPE_EXTERNAL = 2;

    private ExternalDisplayPolicy() {}

    static boolean isCandidate(int id, int flags, int ownVirtualId) {
        return id > Display.DEFAULT_DISPLAY && id != ownVirtualId
                && (flags & Display.FLAG_PRESENTATION) != 0
                && (flags & Display.FLAG_PRIVATE) == 0;
    }

    static boolean allows(int id, int flags, int ownVirtualId, int type) {
        return type == TYPE_EXTERNAL && isCandidate(id, flags, ownVirtualId);
    }
}
