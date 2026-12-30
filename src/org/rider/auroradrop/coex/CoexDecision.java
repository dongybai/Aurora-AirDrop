package org.rider.auroradrop.coex;

/** Immutable result of one fail-closed gate evaluation. */
public final class CoexDecision {
    public enum Reason {
        OK,
        DEFAULT_OFF,
        EXPLICIT_OFF,
        NOT_READY,
        BAD_CONTRACT,
        MALFORMED,
        CAPABILITY_MISMATCH,
        STALE_HEARTBEAT,
        UNKNOWN_FREQUENCY,
        NOT_5GHZ,
        READ_ERROR
    }

    public final boolean allowed;
    public final Reason reason;
    public final int frequencyMhz;

    private CoexDecision(boolean allowed, Reason reason, int frequencyMhz) {
        this.allowed = allowed;
        this.reason = reason;
        this.frequencyMhz = frequencyMhz;
    }

    public static CoexDecision allow(int frequencyMhz) {
        return new CoexDecision(true, Reason.OK, frequencyMhz);
    }

    public static CoexDecision reject(Reason reason, int frequencyMhz) {
        return new CoexDecision(false, reason, frequencyMhz);
    }

    @Override
    public String toString() {
        return "CoexDecision{allowed=" + allowed + ", reason=" + reason
                + ", frequencyMhz=" + frequencyMhz + '}';
    }
}
