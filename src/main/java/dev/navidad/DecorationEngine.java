package dev.navidad;

import org.bukkit.Axis;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Tag;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.ShulkerBox;
import org.bukkit.block.data.Orientable;
import org.bukkit.block.data.type.Leaves;
import org.bukkit.inventory.ItemStack;
import org.bukkit.scheduler.BukkitTask;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Consumer;

/**
 * Motor de decoración. Trabaja por columnas con un presupuesto de milisegundos por tick,
 * así que no provoca lag aunque se decore una zona grande.
 */
public final class DecorationEngine {

    public static final class Stats {
        public int blocks;
        public int stars;
        public int presents;
    }

    private interface Job {
        /** @return true cuando terminó */
        boolean step(long deadlineNanos);
    }

    private record ChunkRef(String world, int cx, int cz) {}

    private static final int[][] DIRS = {{1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}, {0, 0, 1}, {0, 0, -1}};
    private static final int[][] HORIZ = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};

    private final NavidadPlugin plugin;
    private final ArrayDeque<Job> jobs = new ArrayDeque<>();
    private final ArrayDeque<ChunkRef> chunkQueue = new ArrayDeque<>();
    private final Set<ChunkRef> queued = new HashSet<>();
    private BukkitTask task;

    public DecorationEngine(NavidadPlugin plugin) {
        this.plugin = plugin;
    }

    public void start() {
        task = Bukkit.getScheduler().runTaskTimer(plugin, this::tick, 20L, 1L);
    }

    public void stop() {
        if (task != null) task.cancel();
        jobs.clear();
        chunkQueue.clear();
        queued.clear();
    }

    // ------------------------------------------------------------------ API

    public void queueChunk(World w, int cx, int cz) {
        if (plugin.tracker().isChunkDone(w.getName(), cx, cz)) return;
        if (chunkQueue.size() > 5000) return;
        ChunkRef ref = new ChunkRef(w.getName(), cx, cz);
        if (queued.add(ref)) chunkQueue.add(ref);
    }

    public void decorateBox(World w, int minX, int maxX, int minZ, int maxZ, Consumer<Stats> done) {
        jobs.add(new ColumnJob(w, minX, maxX, minZ, maxZ, 0, 0, -1L, done));
    }

    public void decorateRadius(Location center, int radius, Consumer<Stats> done) {
        World w = center.getWorld();
        if (w == null) return;
        int cx = center.getBlockX();
        int cz = center.getBlockZ();
        jobs.add(new ColumnJob(w, cx - radius, cx + radius, cz - radius, cz + radius, cx, cz, (long) radius * radius, done));
    }

    /** @param world null = todos los mundos; @param radius negativo = todo */
    public void restore(String world, int x, int z, int radius, Consumer<Integer> done) {
        List<String[]> items = plugin.tracker().collect(world, x, z, radius);
        jobs.add(new RestoreJob(items, done));
    }

    // ------------------------------------------------------------------ tick

    private void tick() {
        long budget = plugin.getConfig().getLong("performance.ms-per-tick", 4L) * 1_000_000L;
        long deadline = System.nanoTime() + budget;

        if (jobs.isEmpty() && !chunkQueue.isEmpty()) {
            int n = Math.min(chunkQueue.size(), Math.max(1, plugin.getConfig().getInt("performance.chunks-per-tick", 2)));
            for (int i = 0; i < n; i++) {
                ChunkRef r = chunkQueue.poll();
                if (r == null) break;
                queued.remove(r);
                startChunkJob(r);
            }
        }

        while (!jobs.isEmpty() && System.nanoTime() < deadline) {
            Job j = jobs.peek();
            if (j.step(deadline)) jobs.poll();
        }
    }

    private void startChunkJob(ChunkRef r) {
        World w = Bukkit.getWorld(r.world());
        if (w == null || !w.isChunkLoaded(r.cx(), r.cz())) return;
        if (plugin.tracker().isChunkDone(r.world(), r.cx(), r.cz())) return;
        if (!plugin.settings().worldAllowed(w)) return;
        int minX = r.cx() << 4;
        int minZ = r.cz() << 4;
        jobs.add(new ColumnJob(w, minX, minX + 15, minZ, minZ + 15, 0, 0, -1L, st -> {
            if (w.isChunkLoaded(r.cx(), r.cz())) plugin.tracker().markChunk(r.world(), r.cx(), r.cz());
        }));
    }

    // ------------------------------------------------------------------ jobs

    private final class ColumnJob implements Job {
        private final World w;
        private final int minZ;
        private final int maxX;
        private final int maxZ;
        private final int cx;
        private final int cz;
        private final long r2;
        private final Consumer<Stats> done;
        private final Stats st = new Stats();
        private int x;
        private int z;

        ColumnJob(World w, int minX, int maxX, int minZ, int maxZ, int cx, int cz, long r2, Consumer<Stats> done) {
            this.w = w;
            this.minZ = minZ;
            this.maxX = maxX;
            this.maxZ = maxZ;
            this.cx = cx;
            this.cz = cz;
            this.r2 = r2;
            this.done = done;
            this.x = minX;
            this.z = minZ;
        }

        @Override
        public boolean step(long deadline) {
            while (x <= maxX) {
                if (System.nanoTime() >= deadline) return false;
                boolean inside = r2 < 0 || ((long) (x - cx) * (x - cx) + (long) (z - cz) * (z - cz) <= r2);
                if (inside) decorateColumn(w, x, z, st);
                z++;
                if (z > maxZ) {
                    z = minZ;
                    x++;
                }
            }
            if (done != null) done.accept(st);
            return true;
        }
    }

    private final class RestoreJob implements Job {
        private final List<String[]> items;
        private final Consumer<Integer> done;
        private int i = 0;
        private int restored = 0;

        RestoreJob(List<String[]> items, Consumer<Integer> done) {
            this.items = items;
            this.done = done;
        }

        @Override
        public boolean step(long deadline) {
            while (i < items.size()) {
                if (System.nanoTime() >= deadline) return false;
                String[] it = items.get(i++);
                String[] k = it[0].split("\\|");
                try {
                    World w = Bukkit.getWorld(k[0]);
                    if (w != null) {
                        Block b = w.getBlockAt(Integer.parseInt(k[1]), Integer.parseInt(k[2]), Integer.parseInt(k[3]));
                        b.setBlockData(Bukkit.createBlockData(it[1]), false);
                        restored++;
                    }
                } catch (IllegalArgumentException | ArrayIndexOutOfBoundsException ignored) {
                    // dato corrupto: se descarta
                }
                plugin.tracker().remove(it[0]);
            }
            if (done != null) done.accept(restored);
            return true;
        }
    }

    // ------------------------------------------------------------------ lógica de decoración

    private void decorateColumn(World w, int x, int z, Stats st) {
        Settings s = plugin.settings();
        if (!w.isChunkLoaded(x >> 4, z >> 4)) return;
        int top = w.getHighestBlockYAt(x, z);
        int min = Math.max(w.getMinHeight(), top - s.scanDepth);
        for (int y = top; y >= min; y--) {
            Block b = w.getBlockAt(x, y, z);
            Material t = b.getType();
            if (s.leafTypes.contains(t)) {
                leaf(w, b, s, st);
            } else if (s.starEnabled && s.starLogs.contains(t)) {
                logTop(w, b, s, st);
            } else if (t.isSolid() && !s.decor.contains(t) && !Tag.LOGS.isTagged(t)
                    && t != Material.BEE_NEST && t != Material.BEEHIVE) {
                break; // llegamos al suelo
            }
        }
    }

    private void leaf(World w, Block b, Settings s, Stats st) {
        if (s.onlyNatural && b.getBlockData() instanceof Leaves lv && lv.isPersistent()) return;
        ThreadLocalRandom r = ThreadLocalRandom.current();
        int x = b.getX();
        int y = b.getY();
        int z = b.getZ();

        double roll = r.nextDouble();
        if (roll < s.lightChance + s.ornamentChance && exposed(w, x, y, z)) {
            List<Material> pool = roll < s.lightChance ? s.lights : s.ornaments;
            if (!pool.isEmpty()) {
                plugin.tracker().record(b);
                b.setType(pool.get(r.nextInt(pool.size())), false);
                st.blocks++;
            }
        }

        if (s.snowChance > 0 && r.nextDouble() < s.snowChance) {
            Block up = safe(w, x, y + 1, z);
            if (up != null && up.getType().isAir()) {
                plugin.tracker().record(up);
                up.setType(Material.SNOW, false);
                st.blocks++;
            }
        }
    }

    private void logTop(World w, Block b, Settings s, Stats st) {
        if (!(b.getBlockData() instanceof Orientable o) || o.getAxis() != Axis.Y) return;
        int x = b.getX();
        int y = b.getY();
        int z = b.getZ();

        // No debe haber más tronco por encima (es la punta del árbol)
        for (int i = 1; i <= 3; i++) {
            Block u = safe(w, x, y + i, z);
            if (u == null || Tag.LOGS.isTagged(u.getType())) return;
        }
        Block above = safe(w, x, y + 1, z);
        if (above == null) return;
        Material at = above.getType();
        if (at == s.starCenter) return; // ya tiene estrella
        if (!(at.isAir() || s.leafTypes.contains(at) || at == Material.SNOW)) return;

        // Tiene que haber hojas pegadas al tronco (si no, es un poste, no un árbol)
        boolean leaves = false;
        for (int dy = 0; dy >= -1 && !leaves; dy--) {
            for (int[] h : HORIZ) {
                Block n = safe(w, x + h[0], y + dy, z + h[1]);
                if (n != null && s.leafTypes.contains(n.getType())) {
                    leaves = true;
                    break;
                }
            }
        }
        if (!leaves) return;

        starBlock(w, x, y + 1, z, s.starCenter, s, st);
        starBlock(w, x, y + 2, z, s.starArms, s, st);
        for (int[] h : HORIZ) starBlock(w, x + h[0], y + 1, z + h[1], s.starArms, s, st);
        st.stars++;

        if (s.presentsEnabled && ThreadLocalRandom.current().nextDouble() < s.presentChance) {
            placePresent(w, x, y, z, s, st);
        }
    }

    private void starBlock(World w, int x, int y, int z, Material m, Settings s, Stats st) {
        Block b = safe(w, x, y, z);
        if (b == null) return;
        Material t = b.getType();
        if (t.isAir() || s.leafTypes.contains(t) || t == Material.SNOW) {
            plugin.tracker().record(b);
            b.setType(m, false);
            st.blocks++;
        }
    }

    private void placePresent(World w, int x, int y, int z, Settings s, Stats st) {
        if (s.presentBoxes.isEmpty()) return;
        // bajar hasta la base del tronco
        int by = y;
        while (true) {
            Block d = safe(w, x, by - 1, z);
            if (d == null) return;
            if (Tag.LOGS.isTagged(d.getType())) by--;
            else break;
            if (y - by > 64) return;
        }
        Block ground = safe(w, x, by - 1, z);
        if (ground == null || !ground.getType().isSolid()) return;

        List<int[]> opts = new ArrayList<>(List.of(HORIZ));
        Collections.shuffle(opts);
        for (int[] o : opts) {
            Block c = safe(w, x + o[0], by, z + o[1]);
            Block below = safe(w, x + o[0], by - 1, z + o[1]);
            if (c == null || below == null) continue;
            Material ct = c.getType();
            if (!(ct.isAir() || ct == Material.SNOW)) continue;
            if (!below.getType().isSolid()) continue;

            Material box = s.presentBoxes.get(ThreadLocalRandom.current().nextInt(s.presentBoxes.size()));
            plugin.tracker().record(c);
            c.setType(box, false);
            if (c.getState() instanceof ShulkerBox sb) {
                for (ItemStack it : plugin.rewards().pick(s.presentLoot, s.presentPicks)) {
                    sb.getInventory().addItem(it);
                }
                sb.update(true, false);
            }
            st.blocks++;
            st.presents++;
            return;
        }
    }

    private boolean exposed(World w, int x, int y, int z) {
        for (int[] d : DIRS) {
            Block n = safe(w, x + d[0], y + d[1], z + d[2]);
            if (n != null) {
                Material m = n.getType();
                if (m.isAir() || m == Material.SNOW) return true;
            }
        }
        return false;
    }

    /** Devuelve el bloque solo si su chunk ya está cargado (nunca fuerza carga de chunks). */
    private static Block safe(World w, int x, int y, int z) {
        if (y < w.getMinHeight() || y >= w.getMaxHeight()) return null;
        if (!w.isChunkLoaded(x >> 4, z >> 4)) return null;
        return w.getBlockAt(x, y, z);
    }
}
