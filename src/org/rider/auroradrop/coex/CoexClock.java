package org.rider.auroradrop.coex;

/** Monotonic millisecond clock shared with the supervisor heartbeat. */
public interface CoexClock {
    long elapsedRealtimeMs();
}
