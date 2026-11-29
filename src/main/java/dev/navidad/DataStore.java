package dev.navidad;

import org.bukkit.Bukkit;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/** Datos por jugador: regalo diario, calendario de adviento y preferencias. */
public final class DataStore {
    private final NavidadPlugin plugin;
    private final File file;
    private final YamlConfiguration yaml;

    public DataStore(NavidadPlugin plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "jugadores.yml");
        this.yaml = YamlConfiguration.loadConfiguration(file);
    }

    public synchronized String lastDaily(UUID id) {
        return yaml.getString("daily." + id, "");
    }

    public synchronized void setDaily(UUID id, String date) {
        yaml.set("daily." + id, date);
        saveAsync();
    }

    public synchronized Set<Integer> advent(UUID id, int year) {
        return new HashSet<>(yaml.getIntegerList("advent." + id + "." + year));
    }

    public synchronized void addAdvent(UUID id, int year, int day) {
        String path = "advent." + id + "." + year;
        List<Integer> l = yaml.getIntegerList(path);
        if (!l.contains(day)) {
            l.add(day);
            yaml.set(path, l);
            saveAsync();
        }
    }

    public synchronized boolean snowOn(UUID id) {
        return yaml.getBoolean("prefs." + id + ".snow", true);
    }

    public synchronized void setSnow(UUID id, boolean on) {
        yaml.set("prefs." + id + ".snow", on);
        saveAsync();
    }

    public synchronized boolean musicOn(UUID id) {
        return yaml.getBoolean("prefs." + id + ".music", false);
    }

    public synchronized void setMusic(UUID id, boolean on) {
        yaml.set("prefs." + id + ".music", on);
        saveAsync();
    }

    private void saveAsync() {
        final String text = yaml.saveToString();
        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> write(text));
    }

    public synchronized void saveNow() {
        write(yaml.saveToString());
    }

    private static final Object IO = new Object();

    private void write(String text) {
        synchronized (IO) {
            try {
                java.nio.file.Files.writeString(file.toPath(), text, java.nio.charset.StandardCharsets.UTF_8);
            } catch (IOException e) {
                plugin.getLogger().warning("No se pudo guardar jugadores.yml: " + e.getMessage());
            }
        }
    }
}
