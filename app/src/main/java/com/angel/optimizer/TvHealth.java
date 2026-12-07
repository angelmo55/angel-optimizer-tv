package com.angel.optimizer;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Only parses the output of the television's read-only diagnostics. */
final class TvHealth {
    enum Level { OK, REVIEW, UNKNOWN }
    final long memoryAvailable, memoryTotal, dataAvailable, dataTotal;
    private TvHealth(long m, long mt, long d, long dt) {
        memoryAvailable = m; memoryTotal = mt; dataAvailable = d; dataTotal = dt;
    }
    static TvHealth from(String mem, String disk) {
        long mt = memoryField(mem, "MemTotal");
        long ma = memoryField(mem, "MemAvailable");
        long dt = -1, da = -1;
        for (String line : disk.split("\\R")) {
            String[] cols = line.trim().split("\\s+");
            if (cols.length < 6 || !cols[0].startsWith("/dev/")) continue;
            long candidateTotal = number(cols[1]), candidateAvailable = number(cols[3]);
            if (candidateTotal > 0 && candidateAvailable >= 0 && candidateAvailable <= candidateTotal) {
                dt = candidateTotal; da = candidateAvailable; break;
            }
        }
        return new TvHealth(mt > 0 && ma <= mt ? ma : -1, mt, da, dt);
    }
    private static long number(String v) {
        try { long n = Long.parseLong(v); return n < 0 ? -1 : n; }
        catch (RuntimeException ignored) { return -1; }
    }
    private static long memoryField(String line, String field) {
        Matcher m = Pattern.compile("(?m)^" + field + ":\\s*([0-9]+)\\s*kB\\s*$").matcher(line);
        return m.find() ? number(m.group(1)) : -1;
    }
    Level diskLevel() {
        if (dataAvailable < 0 || dataTotal <= 0) return Level.UNKNOWN;
        return dataAvailable < Math.min(1024L * 1024, dataTotal / 10) ? Level.REVIEW : Level.OK;
    }
    static String readable(long kib) {
        return kib < 0 ? "—" : (kib >= 1024L * 1024
            ? String.format(Locale.ROOT,"%.1f GB",kib / (1024.0 * 1024))
            : String.format(Locale.ROOT,"%.0f MB",kib / 1024.0));
    }
}

