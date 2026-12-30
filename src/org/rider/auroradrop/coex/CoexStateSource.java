package org.rider.auroradrop.coex;

/** Read-only source of the driver-side state snapshot published by the module. */
public interface CoexStateSource {
    /** @return the raw snapshot string, or null/empty when unavailable. Must not write anything. */
    String readState();
}
