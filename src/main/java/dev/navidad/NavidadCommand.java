package dev.navidad;

import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

public final class NavidadCommand implements TabExecutor {
    private final NavidadPlugin plugin;

    public NavidadCommand(NavidadPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender s, Command cmd, String label, String[] a) {
        String sub = a.length == 0 ? "ayuda" : a[0].toLowerCase(Locale.ROOT);
        switch (sub) {
            case "decorar" -> decorate(s, a);
            case "quitar" -> remove(s, a);
            case "recargar" -> {
                if (!s.hasPermission("navidad.admin")) {
                    plugin.send(s, "no-permission");
                    return true;
                }
                plugin.reloadAll();
                plugin.send(s, "reloaded");
            }
            case "regalo" -> player(s, this::gift);
            case "calendario" -> player(s, p -> plugin.advent().open(p));
            case "gorro" -> player(s, this::hat);
            case "musica" -> player(s, this::music);
            case "nieve" -> player(s, this::snow);
            case "cuenta" -> countdown(s);
            default -> plugin.send(s, "help");
        }
        return true;
    }

    private void player(CommandSender s, java.util.function.Consumer<Player> action) {
        if (!(s instanceof Player p)) {
            plugin.send(s, "players-only");
            return;
        }
        if (!p.hasPermission("navidad.use")) {
            plugin.send(s, "no-permission");
            return;
        }
        action.accept(p);
    }

    private void decorate(CommandSender s, String[] a) {
        if (!s.hasPermission("navidad.admin")) {
            plugin.send(s, "no-permission");
            return;
        }
        if (!(s instanceof Player p)) {
            plugin.send(s, "players-only");
            return;
        }
        FileConfiguration cfg = plugin.getConfig();
        int r = cfg.getInt("decorate.default-radius", 30);
        int max = cfg.getInt("decorate.max-radius", 100);
        if (a.length > 1) {
            try {
                r = Integer.parseInt(a[1]);
            } catch (NumberFormatException e) {
                plugin.send(s, "invalid-number");
                return;
            }
        }
        r = Math.max(4, Math.min(r, max));
        plugin.send(s, "decor-start", "radio", String.valueOf(r));
        plugin.engine().decorateRadius(p.getLocation(), r, st -> plugin.send(s, "decor-done",
                "bloques", String.valueOf(st.blocks),
                "estrellas", String.valueOf(st.stars),
                "regalos", String.valueOf(st.presents)));
    }

    private void remove(CommandSender s, String[] a) {
        if (!s.hasPermission("navidad.admin")) {
            plugin.send(s, "no-permission");
            return;
        }
        boolean all = a.length > 1 && a[1].equalsIgnoreCase("todo");
        String world = null;
        int x = 0;
        int z = 0;
        int radius = -1;
        if (!all) {
            if (!(s instanceof Player p)) {
                plugin.send(s, "players-only");
                return;
            }
            radius = plugin.getConfig().getInt("decorate.default-radius", 30);
            if (a.length > 1) {
                try {
                    radius = Math.max(1, Integer.parseInt(a[1]));
                } catch (NumberFormatException e) {
                    plugin.send(s, "invalid-number");
                    return;
                }
            }
            world = p.getWorld().getName();
            x = p.getLocation().getBlockX();
            z = p.getLocation().getBlockZ();
        } else {
            plugin.tracker().clearChunks();
        }
        plugin.send(s, "restore-start");
        plugin.engine().restore(world, x, z, radius, n -> plugin.send(s, "restore-done", "bloques", String.valueOf(n)));
    }

    private void gift(Player p) {
        FileConfiguration cfg = plugin.getConfig();
        if (!cfg.getBoolean("daily-gift.enabled", true)) return;
        if (!plugin.season().isSeason() && !cfg.getBoolean("daily-gift.outside-season", false)) {
            plugin.send(p, "season-off");
            return;
        }
        UUID id = p.getUniqueId();
        String today = plugin.season().today().toString();
        if (today.equals(plugin.data().lastDaily(id))) {
            plugin.send(p, "daily-already");
            return;
        }
        int extra = plugin.season().isChristmasPeak() ? cfg.getInt("daily-gift.bonus-picks", 2) : 0;
        List<ItemStack> items = plugin.rewards().roll(cfg.getConfigurationSection("daily-gift"), extra);
        plugin.rewards().give(p, items);
        plugin.data().setDaily(id, today);
        p.playSound(p.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1f, 1f);
        Util.firework(p.getLocation());
        plugin.send(p, "daily-got");
    }

    private void hat(Player p) {
        ItemStack hat = Util.santaHat();
        ItemStack helmet = p.getInventory().getHelmet();
        if (helmet == null || helmet.getType() == Material.AIR) {
            p.getInventory().setHelmet(hat);
        } else {
            plugin.rewards().give(p, List.of(hat));
        }
        plugin.send(p, "hat-given");
    }

    private void music(Player p) {
        UUID id = p.getUniqueId();
        if (plugin.music().isPlaying(id)) {
            plugin.music().stop(id);
            plugin.data().setMusic(id, false);
            plugin.send(p, "music-off");
        } else {
            plugin.music().start(p);
            plugin.data().setMusic(id, true);
            plugin.send(p, "music-on");
        }
    }

    private void snow(Player p) {
        UUID id = p.getUniqueId();
        boolean now = !plugin.data().snowOn(id);
        plugin.data().setSnow(id, now);
        plugin.send(p, now ? "snow-on" : "snow-off");
    }

    private void countdown(CommandSender s) {
        long d = plugin.season().daysUntilChristmas();
        if (d == 0) plugin.send(s, "countdown-today");
        else plugin.send(s, "countdown", "dias", String.valueOf(d));
    }

    @Override
    public List<String> onTabComplete(CommandSender s, Command cmd, String alias, String[] a) {
        List<String> out = new ArrayList<>();
        if (a.length == 1) {
            List<String> subs = new ArrayList<>(List.of("ayuda", "regalo", "calendario", "gorro", "musica", "nieve", "cuenta"));
            if (s.hasPermission("navidad.admin")) subs.addAll(List.of("decorar", "quitar", "recargar"));
            for (String x : subs) if (x.startsWith(a[0].toLowerCase(Locale.ROOT))) out.add(x);
        } else if (a.length == 2 && s.hasPermission("navidad.admin")) {
            if (a[0].equalsIgnoreCase("decorar")) out.addAll(List.of("20", "30", "50"));
            if (a[0].equalsIgnoreCase("quitar")) out.addAll(List.of("20", "30", "50", "todo"));
        }
        return out;
    }
}
