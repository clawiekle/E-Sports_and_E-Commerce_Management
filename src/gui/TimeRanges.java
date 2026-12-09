package gui;

import java.time.LocalDate;
import java.time.LocalDateTime;

/** The one list of time range / timeframe choices used in both portals. */
public final class TimeRanges {

    private TimeRanges() { }

    public static final String TODAY = "Today";
    public static final String LAST_7 = "Last 7 Days";
    public static final String LAST_30 = "Last 30 Days";
    public static final String LAST_YEAR = "Last 365 Days";
    public static final String ALL = "All Time";

    public static final String[] OPTIONS = {TODAY, LAST_7, LAST_30, LAST_YEAR, ALL};

    /** True when the moment falls inside the chosen range (counting today as day 1). */
    public static boolean contains(String range, LocalDateTime at) {
        if (at == null || range == null || ALL.equals(range)) return true;
        LocalDate today = LocalDate.now();
        LocalDate day = at.toLocalDate();
        switch (range) {
            case TODAY:     return day.equals(today);
            case LAST_7:    return !day.isBefore(today.minusDays(6));
            case LAST_30:   return !day.isBefore(today.minusDays(29));
            case LAST_YEAR: return !day.isBefore(today.minusYears(1));
            default:        return true;
        }
    }
}