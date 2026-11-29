package dev.navidad;

import net.kyori.adventure.bossbar.BossBar;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/** Nieve ambiental y barra de cuenta regresiva. */
public final class EffectsTask {
    private final NavidadPlugin plugin;
    private BukkitTask snowTask;
    private BukkitTask barTask;
    private BossBar bar;

    public EffectsTask(NavidadPlugin plugin) {
        this.plugin = plugin;
    }

    public void start() {
        long interval = Math.max(2L, plugin.getConfig().getLong("snow.interval-ticks", 10L));
        snowTask = Bukkit.getScheduler().runTaskTimer(plugin, this::snow, 40L, interval);
        barTask = Bukkit.getScheduler().runTaskTimer(plugin, this::updateBar, 40L, 1200L);
    }

    public void stop() {
        if (snowTask != null) snowTask.cancel();
        if (barTask != null) barTask.cancel();
        hideAll();
    }

    private void snow() {
        FileConfiguration c = plugin.getConfig();
        if (!c.getBoolean("snow.enabled", true) || !plugin.season().isSeason()) return;
        int normal = c.getInt("snow.count", 30);
        int bedrock = c.getInt("snow.bedrock-count", 15);
        double radius = c.getDouble("snow.radius", 7.0);
        for (Player p : Bukkit.getOnlinePlayers()) {
            if (!plugin.settings().worldAllowed(p.getWorld())) continue;
            if (!plugin.data().snowOn(p.getUniqueId())) continue;
            Location l = p.getLocation();
            if (l.getBlock().getLightFromSky() < 10) continue; // bajo techo / cueva
            int count = Util.isBedrock(p.getUniqueId()) ? bedrock : normal;
            p.spawnParticle(Particle.SNOWFLAKE, l.getX(), l.getY() + 4.0, l.getZ(), count, radius, 2.0, radius, 0.0);
        }
    }

    public void updateBar() {
        FileConfiguration c = plugin.getConfig();
        if (!c.getBoolean("bossbar.enabled", true) || !plugin.season().isSeason()) {
            hideAll();
            return;
        }
        LocalDate t = plugin.season().today();
        int y = t.getYear();
        String text;
        float prog;
        if (t.getMonthValue() == 12 && t.getDayOfMonth() < 25) {
            long d = ChronoUnit.DAYS.between(t, LocalDate.of(y, 12, 25));
            text = c.getString("bossbar.text-countdown", "Navidad en {dias} día(s)").replace("{dias}", String.valueOf(d));
            prog = clamp(1f - d / 24f);
        } else if (t.getMonthValue() == 12 && t.getDayOfMonth() == 25) {
            text = c.getString("bossbar.text-christmas", "¡Feliz Navidad!");
            prog = 1f;
        } else if (t.getMonthValue() == 12) {
            long d = ChronoUnit.DAYS.between(t, LocalDate.of(y + 1, 1, 1));
            text = c.getString("bossbar.text-newyear", "Año Nuevo en {dias} día(s)").replace("{dias}", String.valueOf(d));
            prog = clamp(1f - d / 7f);
        } else if (t.getMonthValue() == 1 && t.getDayOfMonth() == 1) {
            text = c.getString("bossbar.text-newyear-day", "¡Feliz Año Nuevo!");
            prog = 1f;
        } else {
            text = c.getString("bossbar.text-festive", "¡Felices fiestas!");
            prog = 1f;
        }
        Component name = Msg.parse(text);
        if (bar == null) {
            bar = BossBar.bossBar(name, prog, BossBar.Color.RED, BossBar.Overlay.PROGRESS);
        } else {
            bar.name(name);
            bar.progress(prog);
        }
        for (Player p : Bukkit.getOnlinePlayers()) p.showBossBar(bar);
    }

    public void showTo(Player p) {
        if (bar != null && plugin.season().isSeason() && plugin.getConfig().getBoolean("bossbar.enabled", true)) {
            p.showBossBar(bar);
        }
    }

    private void hideAll() {
        if (bar == null) return;
        for (Player p : Bukkit.getOnlinePlayers()) p.hideBossBar(bar);
    }

    private static float clamp(float f) {
        return Math.max(0f, Math.min(1f, f));
    }
}
