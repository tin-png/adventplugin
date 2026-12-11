package de.atlas.advent;

import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;

/** Alles rund um Datum und Event-Zeitraum. */
public final class EventClock {

    private final AtlasAdvent plugin;
    private LocalDate fake;

    public EventClock(AtlasAdvent plugin) {
        this.plugin = plugin;
    }

    public ZoneId zone() {
        try {
            return ZoneId.of(plugin.getConfig().getString("event.timezone", "Europe/Berlin"));
        } catch (Exception ex) {
            return ZoneId.of("Europe/Berlin");
        }
    }

    /** Testdatum für Admins (/advent fakedate). */
    public void setFake(LocalDate date) {
        this.fake = date;
    }

    public LocalDate today() {
        return fake != null ? fake : LocalDate.now(zone());
    }

    public int year() {
        return plugin.getConfig().getInt("event.year", 2026);
    }

    private LocalDate date(String path, LocalDate fallback) {
        try {
            return LocalDate.parse(plugin.getConfig().getString(path, ""));
        } catch (Exception ex) {
            return fallback;
        }
    }

    public LocalDate start() {
        return date("event.start", LocalDate.of(year(), 12, 1));
    }

    public LocalDate end() {
        return date("event.end", LocalDate.of(year(), 12, 26));
    }

    public boolean isActive() {
        LocalDate t = today();
        return !t.isBefore(start()) && !t.isAfter(end());
    }

    /** Heutiges Türchen (1-24) oder -1, wenn heute keins offen sein kann. */
    public int doorDay() {
        LocalDate t = today();
        if (!isActive() || t.getYear() != year() || t.getMonthValue() != 12 || t.getDayOfMonth() > 24) {
            return -1;
        }
        return t.getDayOfMonth();
    }

    /** Schnee überall: ab snow.start bis zum Event-Ende. */
    public boolean isSnowDay() {
        LocalDate snowStart = date("snow.start", LocalDate.of(year(), 12, 24));
        return isActive() && !today().isBefore(snowStart);
    }

    public long daysUntilChristmasEve() {
        return ChronoUnit.DAYS.between(today(), LocalDate.of(year(), 12, 24));
    }
}
