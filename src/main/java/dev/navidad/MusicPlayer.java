package dev.navidad;

import org.bukkit.Bukkit;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Toca una melodía navideña con campanas de bloque de notas, solo para quien la activa. */
public final class MusicPlayer {
    // Semitonos sobre F#3 (0). C4=6, D4=8, E4=10, F4=11, G4=13. -1 = silencio.
    private static final int C = 6, D = 8, E = 10, F = 11, G = 13;

    // {nota, duración en negras}
    private static final double[][] MELODY = {
            {E, 1}, {E, 1}, {E, 2},
            {E, 1}, {E, 1}, {E, 2},
            {E, 1}, {G, 1}, {C, 1.5}, {D, 0.5},
            {E, 4},
            {F, 1}, {F, 1}, {F, 1.5}, {F, 0.5},
            {F, 1}, {E, 1}, {E, 1}, {E, 0.5}, {E, 0.5},
            {E, 1}, {D, 1}, {D, 1}, {E, 1},
            {D, 2}, {G, 2},
            {E, 1}, {E, 1}, {E, 2},
            {E, 1}, {E, 1}, {E, 2},
            {E, 1}, {G, 1}, {C, 1.5}, {D, 0.5},
            {E, 4},
            {F, 1}, {F, 1}, {F, 1.5}, {F, 0.5},
            {F, 1}, {E, 1}, {E, 1}, {E, 0.5}, {E, 0.5},
            {G, 1}, {G, 1}, {F, 1}, {D, 1},
            {C, 4},
    };

    private final NavidadPlugin plugin;
    private final Map<UUID, BukkitTask> running = new HashMap<>();

    public MusicPlayer(NavidadPlugin plugin) {
        this.plugin = plugin;
    }

    public boolean isPlaying(UUID id) {
        return running.containsKey(id);
    }

    public void start(Player p) {
        stop(p.getUniqueId());
        final UUID id = p.getUniqueId();
        BukkitTask t = new BukkitRunnable() {
            int idx = 0;
            int wait = 0;

            @Override
            public void run() {
                Player pl = Bukkit.getPlayer(id);
                if (pl == null || !pl.isOnline()) {
                    cancel();
                    running.remove(id);
                    return;
                }
                if (--wait > 0) return;
                if (idx >= MELODY.length) {
                    idx = 0;
                    wait = Math.max(1, plugin.getConfig().getInt("music.pause-ticks", 100));
                    return;
                }
                double note = MELODY[idx][0];
                double beats = MELODY[idx][1];
                if (note >= 0) {
                    float pitch = (float) Math.pow(2.0, (note - 12.0) / 12.0);
                    pl.playSound(pl.getLocation(), Sound.BLOCK_NOTE_BLOCK_BELL, SoundCategory.RECORDS, 0.6f, pitch);
                }
                int quarter = Math.max(2, plugin.getConfig().getInt("music.quarter-ticks", 8));
                wait = (int) Math.max(1, Math.round(beats * quarter));
                idx++;
            }
        }.runTaskTimer(plugin, 1L, 1L);
        running.put(id, t);
    }

    public void stop(UUID id) {
        BukkitTask t = running.remove(id);
        if (t != null) t.cancel();
    }

    public void stopAll() {
        for (BukkitTask t : new ArrayList<>(running.values())) t.cancel();
        running.clear();
    }
}
