package dev.navidad;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.world.ChunkLoadEvent;
import org.bukkit.event.world.StructureGrowEvent;

public final class WorldListener implements Listener {
    private final NavidadPlugin plugin;

    public WorldListener(NavidadPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onChunkLoad(ChunkLoadEvent e) {
        Settings s = plugin.settings();
        if (!s.autoChunks || !plugin.season().isSeason()) return;
        World w = e.getWorld();
        if (!s.worldAllowed(w)) return;
        plugin.engine().queueChunk(w, e.getChunk().getX(), e.getChunk().getZ());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onGrow(StructureGrowEvent e) {
        Settings s = plugin.settings();
        if (!s.autoGrowth || !plugin.season().isSeason()) return;
        Location l = e.getLocation();
        World w = l.getWorld();
        if (w == null || !s.worldAllowed(w)) return;
        final int x = l.getBlockX();
        final int z = l.getBlockZ();
        // Los bloques del árbol se colocan después del evento: esperamos unos ticks
        Bukkit.getScheduler().runTaskLater(plugin,
                () -> plugin.engine().decorateBox(w, x - 8, x + 8, z - 8, z + 8, null), 5L);
    }
}
