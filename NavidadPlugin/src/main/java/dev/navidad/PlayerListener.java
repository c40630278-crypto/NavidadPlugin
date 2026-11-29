package dev.navidad;

import net.kyori.adventure.title.Title;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import java.time.Duration;
import java.util.UUID;

public final class PlayerListener implements Listener {
    private final NavidadPlugin plugin;

    public PlayerListener(NavidadPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent e) {
        final Player p = e.getPlayer();
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (!p.isOnline() || !plugin.season().isSeason()) return;
            var cfg = plugin.getConfig();

            plugin.effects().showTo(p);

            if (cfg.getBoolean("welcome.enabled", true)) {
                plugin.send(p, "welcome-chat");
                p.showTitle(Title.title(
                        Msg.parse(cfg.getString("welcome.title", "<red>¡Felices Fiestas!")),
                        Msg.parse(cfg.getString("welcome.subtitle", "")),
                        Title.Times.times(Duration.ofMillis(500), Duration.ofSeconds(3), Duration.ofMillis(800))));
            }
            if (plugin.season().isChristmasPeak() && cfg.getBoolean("welcome.fireworks-on-eve-and-day", true)) {
                Util.firework(p.getLocation());
            }
            if (cfg.getBoolean("hat.give-on-join", false)
                    && (p.getInventory().getHelmet() == null || p.getInventory().getHelmet().getType() == Material.AIR)) {
                p.getInventory().setHelmet(Util.santaHat());
            }
            if (plugin.data().musicOn(p.getUniqueId())) plugin.music().start(p);
        }, 40L);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent e) {
        UUID id = e.getPlayer().getUniqueId();
        plugin.music().stop(id);
    }
}
