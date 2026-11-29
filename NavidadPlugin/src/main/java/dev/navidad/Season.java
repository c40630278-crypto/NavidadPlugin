package dev.navidad;

import org.bukkit.configuration.file.FileConfiguration;

import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;

public final class Season {
    private final NavidadPlugin plugin;

    public Season(NavidadPlugin plugin) {
        this.plugin = plugin;
    }

    public ZoneId zone() {
        try {
            return ZoneId.of(plugin.getConfig().getString("timezone", "America/Mexico_City"));
        } catch (Exception e) {
            return ZoneId.systemDefault();
        }
    }

    public LocalDate today() {
        return LocalDate.now(zone());
    }

    public boolean isSeason() {
        FileConfiguration c = plugin.getConfig();
        if (c.getBoolean("season.always", false)) return true;
        LocalDate t = today();
        String md = String.format("%02d-%02d", t.getMonthValue(), t.getDayOfMonth());
        String start = c.getString("season.start", "12-01");
        String end = c.getString("season.end", "01-06");
        if (start.compareTo(end) <= 0) {
            return md.compareTo(start) >= 0 && md.compareTo(end) <= 0;
        }
        return md.compareTo(start) >= 0 || md.compareTo(end) <= 0;
    }

    /** 24 y 25 de diciembre. */
    public boolean isChristmasPeak() {
        LocalDate t = today();
        return t.getMonthValue() == 12 && (t.getDayOfMonth() == 24 || t.getDayOfMonth() == 25);
    }

    /** Días hasta la próxima Navidad (0 = hoy). */
    public long daysUntilChristmas() {
        LocalDate t = today();
        LocalDate xmas = LocalDate.of(t.getYear(), 12, 25);
        if (t.isAfter(xmas)) xmas = xmas.plusYears(1);
        return ChronoUnit.DAYS.between(t, xmas);
    }
}
