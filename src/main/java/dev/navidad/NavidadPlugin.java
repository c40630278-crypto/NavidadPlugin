package dev.navidad;

import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.ArrayList;
import java.util.List;

public final class NavidadPlugin extends JavaPlugin {
    private Settings settings;
    private Season season;
    private ChangeTracker tracker;
    private DataStore data;
    private Rewards rewards;
    private DecorationEngine engine;
    private AdventGui advent;
    private MusicPlayer music;
    private EffectsTask effects;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        getDataFolder().mkdirs();

        settings = new Settings(this);
        season = new Season(this);
        tracker = new ChangeTracker(this);
        data = new DataStore(this);
        rewards = new Rewards(this);
        engine = new DecorationEngine(this);
        advent = new AdventGui(this);
        music = new MusicPlayer(this);
        effects = new EffectsTask(this);

        Bukkit.getPluginManager().registerEvents(new PlayerListener(this), this);
        Bukkit.getPluginManager().registerEvents(new WorldListener(this), this);
        Bukkit.getPluginManager().registerEvents(advent, this);

        PluginCommand cmd = getCommand("navidad");
        if (cmd != null) {
            NavidadCommand nc = new NavidadCommand(this);
            cmd.setExecutor(nc);
            cmd.setTabCompleter(nc);
        }

        engine.start();
        effects.start();
        Bukkit.getScheduler().runTaskTimer(this, tracker::saveIfDirty, 1200L, 1200L);

        boolean geyser = Bukkit.getPluginManager().isPluginEnabled("Geyser-Spigot");
        boolean floodgate = Bukkit.getPluginManager().isPluginEnabled("floodgate");
        getLogger().info("Navidad activado. Geyser: " + geyser + ", Floodgate: " + floodgate
                + ". Temporada navideña activa: " + season.isSeason());
    }

    @Override
    public void onDisable() {
        if (engine != null) engine.stop();
        if (effects != null) effects.stop();
        if (music != null) music.stopAll();
        if (tracker != null) tracker.saveNow();
        if (data != null) data.saveNow();
    }

    public void reloadAll() {
        reloadConfig();
        settings = new Settings(this);
        effects.updateBar();
    }

    /** Envía un mensaje de config.yml (soporta listas y {placeholders} en pares clave, valor). */
    public void send(CommandSender to, String key, String... kv) {
        Object o = getConfig().get("messages." + key);
        List<String> lines = new ArrayList<>();
        if (o instanceof List<?> l) {
            for (Object x : l) lines.add(String.valueOf(x));
        } else if (o != null) {
            lines.add(String.valueOf(o));
        } else {
            lines.add("<red>Falta el mensaje: " + key);
        }
        String prefix = getConfig().getString("messages.prefix", "");
        for (String line : lines) {
            String t = line.replace("{prefix}", prefix);
            for (int i = 0; i + 1 < kv.length; i += 2) {
                t = t.replace("{" + kv[i] + "}", kv[i + 1]);
            }
            to.sendMessage(Msg.parse(t));
        }
    }

    public Settings settings() { return settings; }
    public Season season() { return season; }
    public ChangeTracker tracker() { return tracker; }
    public DataStore data() { return data; }
    public Rewards rewards() { return rewards; }
    public DecorationEngine engine() { return engine; }
    public AdventGui advent() { return advent; }
    public MusicPlayer music() { return music; }
    public EffectsTask effects() { return effects; }
}
