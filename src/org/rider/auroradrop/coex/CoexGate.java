package org.rider.auroradrop.coex;

import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/**
 * Fail-closed parser and policy gate for the experimental 5 GHz coexistence patch.
 *
 * The app never talks to the kernel driver directly. It consumes one atomic,
 * versioned snapshot string (see REPORT.md for the driver/supervisor contract).
 * Anything missing, unknown, stale, malformed or not explicitly supported and
 * explicitly enabled means "keep stock Xiaomi Share behaviour".
 */
public final class CoexGate {
    /** Android system property published by the module supervisor (single atomic value). */
    public static final String STATE_PROPERTY = "sys.xos.coex5g.state";

    public static final String CONTRACT = "aurora-coex5g/1";
    public static final int MASK_FREQUENCY_MHZ = 2412;

    /** Heartbeat TTL bounds accepted from the supervisor; shorter/longer is treated as malformed. */
    public static final int MIN_TTL_MS = 500;
    public static final int MAX_TTL_MS = 5000;
    /** Tolerated clock jitter when the supervisor timestamp is slightly ahead. */
    public static final long MAX_FUTURE_SKEW_MS = 500L;
    /** 5 GHz band range handled by this experiment (6 GHz starts at 5925 MHz and is not touched). */
    public static final int MIN_5G_MHZ = 5000;
    public static final int MAX_5G_EXCLUSIVE_MHZ = 5925;
    public static final int MAX_PLAUSIBLE_FREQUENCY_MHZ = 10000;

    private static final Set<String> REQUIRED_FIELDS =
            new HashSet<String>(Arrays.asList("en", "cap", "rdy", "hb", "ttl", "gen"));
    private static final Set<String> REQUIRED_CAPABILITIES =
            new HashSet<String>(Arrays.asList("keep5g", "send", "recv"));

    private final CoexStateSource source;
    private final CoexClock clock;

    public CoexGate(CoexStateSource source, CoexClock clock) {
        if (source == null || clock == null) {
            throw new NullPointerException("source/clock");
        }
        this.source = source;
        this.clock = clock;
    }

    /** Reads the current snapshot and evaluates it for the live STA frequency. Never throws. */
    public CoexDecision evaluate(int frequencyMhz) {
        try {
            return evaluate(source.readState(), clock.elapsedRealtimeMs(), frequencyMhz);
        } catch (Throwable t) {
            return CoexDecision.reject(CoexDecision.Reason.READ_ERROR, frequencyMhz);
        }
    }

    /** Pure parser/evaluator, exposed for deterministic tests. Never throws. */
    public static CoexDecision evaluate(String rawState, long nowMs, int frequencyMhz) {
        try {
            if (rawState == null) {
                return CoexDecision.reject(CoexDecision.Reason.DEFAULT_OFF, frequencyMhz);
            }
            String raw = rawState.trim();
            if (raw.isEmpty()) {
                return CoexDecision.reject(CoexDecision.Reason.DEFAULT_OFF, frequencyMhz);
            }
            if (raw.length() > 256) {
                return CoexDecision.reject(CoexDecision.Reason.MALFORMED, frequencyMhz);
            }
            String[] tokens = raw.split(";", -1);
            if (!CONTRACT.equals(tokens[0])) {
                return CoexDecision.reject(CoexDecision.Reason.BAD_CONTRACT, frequencyMhz);
            }
            Map<String, String> fields = new LinkedHashMap<String, String>();
            for (int i = 1; i < tokens.length; i++) {
                String token = tokens[i];
                int eq = token.indexOf('=');
                if (eq <= 0 || eq != token.lastIndexOf('=') || eq == token.length() - 1) {
                    return CoexDecision.reject(CoexDecision.Reason.MALFORMED, frequencyMhz);
                }
                String key = token.substring(0, eq);
                String value = token.substring(eq + 1);
                if (!REQUIRED_FIELDS.contains(key) || fields.containsKey(key)) {
                    return CoexDecision.reject(CoexDecision.Reason.MALFORMED, frequencyMhz);
                }
                fields.put(key, value);
            }
            if (!fields.keySet().containsAll(REQUIRED_FIELDS)) {
                return CoexDecision.reject(CoexDecision.Reason.MALFORMED, frequencyMhz);
            }

            String en = fields.get("en");
            if ("0".equals(en)) {
                return CoexDecision.reject(CoexDecision.Reason.EXPLICIT_OFF, frequencyMhz);
            }
            if (!"1".equals(en)) {
                return CoexDecision.reject(CoexDecision.Reason.MALFORMED, frequencyMhz);
            }

            String rdy = fields.get("rdy");
            if ("0".equals(rdy)) {
                return CoexDecision.reject(CoexDecision.Reason.NOT_READY, frequencyMhz);
            }
            if (!"1".equals(rdy)) {
                return CoexDecision.reject(CoexDecision.Reason.MALFORMED, frequencyMhz);
            }

            if (!capabilitiesExplicit(fields.get("cap"))) {
                return CoexDecision.reject(CoexDecision.Reason.CAPABILITY_MISMATCH, frequencyMhz);
            }

            Long ttlLong = parseUnsignedLong(fields.get("ttl"));
            if (ttlLong == null || ttlLong.intValue() < MIN_TTL_MS || ttlLong.intValue() > MAX_TTL_MS
                    || ttlLong.longValue() != (long) ttlLong.intValue()) {
                return CoexDecision.reject(CoexDecision.Reason.MALFORMED, frequencyMhz);
            }
            Long hb = parseUnsignedLong(fields.get("hb"));
            if (hb == null) {
                return CoexDecision.reject(CoexDecision.Reason.MALFORMED, frequencyMhz);
            }
            if (parseUnsignedLong(fields.get("gen")) == null) {
                return CoexDecision.reject(CoexDecision.Reason.MALFORMED, frequencyMhz);
            }

            if (frequencyMhz <= 0 || frequencyMhz > MAX_PLAUSIBLE_FREQUENCY_MHZ) {
                return CoexDecision.reject(CoexDecision.Reason.UNKNOWN_FREQUENCY, frequencyMhz);
            }
            if (frequencyMhz < MIN_5G_MHZ || frequencyMhz >= MAX_5G_EXCLUSIVE_MHZ) {
                return CoexDecision.reject(CoexDecision.Reason.NOT_5GHZ, frequencyMhz);
            }

            long age = nowMs - hb.longValue();
            if (age < -MAX_FUTURE_SKEW_MS || age > ttlLong.longValue()) {
                return CoexDecision.reject(CoexDecision.Reason.STALE_HEARTBEAT, frequencyMhz);
            }
            return CoexDecision.allow(frequencyMhz);
        } catch (Throwable t) {
            return CoexDecision.reject(CoexDecision.Reason.MALFORMED, frequencyMhz);
        }
    }

    private static boolean capabilitiesExplicit(String cap) {
        if (cap == null || cap.isEmpty()) {
            return false;
        }
        String[] parts = cap.split("\\+", -1);
        Set<String> seen = new HashSet<String>();
        for (String part : parts) {
            if (part.isEmpty() || !REQUIRED_CAPABILITIES.contains(part) || !seen.add(part)) {
                return false;
            }
        }
        return seen.equals(REQUIRED_CAPABILITIES);
    }

    private static Long parseUnsignedLong(String value) {
        if (value == null || value.isEmpty()) {
            return null;
        }
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            if (c < '0' || c > '9') {
                return null;
            }
        }
        try {
            return Long.valueOf(Long.parseLong(value));
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
