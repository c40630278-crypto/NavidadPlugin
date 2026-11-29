package dev.navidad;

import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.configuration.file.FileConfiguration;

import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.logging.Logger;

/** Copia "compilada" de la configuración de árboles para no parsear en cada bloque. */
public final class Settings {
    public final Set<Material> leafTypes = EnumSet.noneOf(Material.class);
    public final List<Material> ornaments = new ArrayList<>();
    public final List<Material> lights = new ArrayList<>();
    public final Set<Material> starLogs = EnumSet.noneOf(Material.class);
    public final Set<Material> decor = EnumSet.noneOf(Material.class);
    public final List<Material> presentBoxes = new ArrayList<>();
    public final List<String> presentLoot;
    public final Material starCenter;
    public final Material starArms;
    public final double ornamentChance;
    public final double lightChance;
    public final double snowChance;
    public final double presentChance;
    public final boolean onlyNatural;
    public final boolean autoChunks;
    public final boolean autoGrowth;
    public final boolean presentsEnabled;
    public final boolean starEnabled;
    public final int scanDepth;
    public final int presentPicks;
    private final Set<String> worlds;

    public Settings(NavidadPlugin plugin) {
        FileConfiguration c = plugin.getConfig();
        Logger log = plugin.getLogger();

        fill(leafTypes, c.getStringList("trees.leaves"), log);
        fill(ornaments, c.getStringList("trees.ornaments"), log);
        fill(lights, c.getStringList("trees.lights"), log);
        fill(starLogs, c.getStringList("trees.star.logs"), log);
        fill(presentBoxes, c.getStringList("presents.boxes"), log);

        starCenter = material(c.getString("trees.star.center", "GOLD_BLOCK"), Material.GOLD_BLOCK, log);
        starArms = material(c.getString("trees.star.arms", "GLOWSTONE"), Material.GLOWSTONE, log);

        ornamentChance = c.getDouble("trees.ornament-chance", 0.07);
        lightChance = c.getDouble("trees.light-chance", 0.04);
        snowChance = c.getDouble("trees.snow-chance", 0.35);
        presentChance = c.getDouble("presents.chance", 0.35);
        onlyNatural = c.getBoolean("trees.only-natural-leaves", true);
        autoChunks = c.getBoolean("trees.auto-decorate-chunks", true);
        autoGrowth = c.getBoolean("trees.auto-decorate-growth", true);
        presentsEnabled = c.getBoolean("presents.enabled", true);
        starEnabled = c.getBoolean("trees.star.enabled", true);
        scanDepth = Math.max(8, c.getInt("trees.scan-depth", 40));
        presentPicks = Math.max(1, c.getInt("presents.picks", 3));
        presentLoot = new ArrayList<>(c.getStringList("presents.loot"));
        worlds = new HashSet<>(c.getStringList("worlds"));

        decor.addAll(ornaments);
        decor.addAll(lights);
        decor.addAll(presentBoxes);
        decor.add(starCenter);
        decor.add(starArms);
        decor.add(Material.SNOW);
    }

    public boolean worldAllowed(World w) {
        if (worlds.isEmpty()) return w.getEnvironment() == World.Environment.NORMAL;
        return worlds.contains(w.getName());
    }

    private static void fill(Collection<Material> target, List<String> names, Logger log) {
        for (String n : names) {
            Material m = Material.matchMaterial(n);
            if (m == null || !m.isBlock()) {
                log.warning("Material no válido en config.yml (se ignora): " + n);
                continue;
            }
            target.add(m);
        }
    }

    private static Material material(String name, Material fallback, Logger log) {
        Material m = name == null ? null : Material.matchMaterial(name);
        if (m == null || !m.isBlock()) {
            log.warning("Material no válido en config.yml: " + name + " (uso " + fallback + ")");
            return fallback;
        }
        return m;
    }
}
