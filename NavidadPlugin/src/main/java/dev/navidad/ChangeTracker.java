package dev.navidad;

import org.bukkit.Bukkit;
import org.bukkit.block.Block;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Guarda el bloque ORIGINAL de cada bloque que el plugin modifica (para poder quitar la decoración)
 * y los chunks que ya fueron decorados (para no repetir).
 */
public final class ChangeTracker {
    private final NavidadPlugin plugin;
    private final Map<String, String> originals = new HashMap<>();
    private final Set<String> chunks = new HashSet<>();
    private final File changesFile;
    private final File chunksFile;
    private volatile boolean dirty;

    public ChangeTracker(NavidadPlugin plugin) {
        this.plugin = plugin;
        this.changesFile = new File(plugin.getDataFolder(), "cambios.dat");
        this.chunksFile = new File(plugin.getDataFolder(), "chunks.dat");
        load();
    }

    private void load() {
        try {
            if (changesFile.exists()) {
                for (String line : Files.readAllLines(changesFile.toPath(), StandardCharsets.UTF_8)) {
                    String[] p = line.split("\\|", 5);
                    if (p.length == 5) originals.put(p[0] + "|" + p[1] + "|" + p[2] + "|" + p[3], p[4]);
                }
            }
            if (chunksFile.exists()) {
                chunks.addAll(Files.readAllLines(chunksFile.toPath(), StandardCharsets.UTF_8));
            }
        } catch (IOException e) {
            plugin.getLogger().warning("No se pudo leer los datos de decoración: " + e.getMessage());
        }
    }

    public synchronized void record(Block b) {
        String key = b.getWorld().getName() + "|" + b.getX() + "|" + b.getY() + "|" + b.getZ();
        if (!originals.containsKey(key)) {
            originals.put(key, b.getBlockData().getAsString());
            dirty = true;
        }
    }

    public synchronized boolean isChunkDone(String world, int cx, int cz) {
        return chunks.contains(world + "|" + cx + "|" + cz);
    }

    public synchronized void markChunk(String world, int cx, int cz) {
        if (chunks.add(world + "|" + cx + "|" + cz)) dirty = true;
    }

    public synchronized void clearChunks() {
        chunks.clear();
        dirty = true;
    }

    public synchronized void remove(String key) {
        if (originals.remove(key) != null) dirty = true;
    }

    public synchronized int size() {
        return originals.size();
    }

    /**
     * Devuelve pares {clave, blockdata} a restaurar.
     * @param world null = todos los mundos
     * @param radius negativo = todo
     */
    public synchronized List<String[]> collect(String world, int x, int z, int radius) {
        List<String[]> out = new ArrayList<>();
        long r2 = (long) radius * radius;
        for (Map.Entry<String, String> e : originals.entrySet()) {
            String[] k = e.getKey().split("\\|");
            if (k.length != 4) continue;
            if (world != null && !k[0].equals(world)) continue;
            if (radius >= 0) {
                try {
                    long dx = Integer.parseInt(k[1]) - x;
                    long dz = Integer.parseInt(k[3]) - z;
                    if (dx * dx + dz * dz > r2) continue;
                } catch (NumberFormatException ex) {
                    continue;
                }
            }
            out.add(new String[]{e.getKey(), e.getValue()});
        }
        return out;
    }

    public void saveIfDirty() {
        if (!dirty) return;
        final List<String> a;
        final List<String> b;
        synchronized (this) {
            a = snapshotChanges();
            b = new ArrayList<>(chunks);
            dirty = false;
        }
        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
            write(changesFile, a);
            write(chunksFile, b);
        });
    }

    public void saveNow() {
        final List<String> a;
        final List<String> b;
        synchronized (this) {
            a = snapshotChanges();
            b = new ArrayList<>(chunks);
            dirty = false;
        }
        write(changesFile, a);
        write(chunksFile, b);
    }

    private List<String> snapshotChanges() {
        List<String> lines = new ArrayList<>(originals.size());
        for (Map.Entry<String, String> e : originals.entrySet()) {
            lines.add(e.getKey() + "|" + e.getValue());
        }
        return lines;
    }

    private static synchronized void write(File f, List<String> lines) {
        try {
            Files.write(f.toPath(), lines, StandardCharsets.UTF_8);
        } catch (IOException e) {
            Bukkit.getLogger().warning("[Navidad] No se pudo guardar " + f.getName() + ": " + e.getMessage());
        }
    }
}
