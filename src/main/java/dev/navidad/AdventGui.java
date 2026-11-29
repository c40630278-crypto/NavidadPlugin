package dev.navidad;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/** Calendario de adviento en un inventario (funciona también en Bedrock vía Geyser). */
public final class AdventGui implements Listener {
    private static final int SIZE = 45;
    private static final int[] SLOTS = new int[24];

    static {
        int i = 0;
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 8; col++) {
                SLOTS[i++] = 10 + row * 9 + col;
            }
        }
    }

    public static final class Holder implements InventoryHolder {
        private Inventory inv;

        @Override
        public Inventory getInventory() {
            return inv;
        }
    }

    private final NavidadPlugin plugin;

    public AdventGui(NavidadPlugin plugin) {
        this.plugin = plugin;
    }

    /** Día de diciembre actual, o -1 si aún no es diciembre. */
    private int currentDay() {
        int test = plugin.getConfig().getInt("advent.test-day", 0);
        if (test > 0) return test;
        LocalDate t = plugin.season().today();
        return t.getMonthValue() == 12 ? t.getDayOfMonth() : -1;
    }

    public void open(Player p) {
        if (!plugin.getConfig().getBoolean("advent.enabled", true)) return;
        int cur = currentDay();
        if (cur < 0) {
            plugin.send(p, "advent-closed");
            return;
        }
        Holder h = new Holder();
        Inventory inv = Bukkit.createInventory(h, SIZE,
                Msg.parse(plugin.getConfig().getString("advent.title", "<dark_red>Calendario de Adviento")));
        h.inv = inv;
        render(inv, p.getUniqueId(), cur);
        p.openInventory(inv);
    }

    private void render(Inventory inv, UUID id, int cur) {
        for (int i = 0; i < SIZE; i++) {
            inv.setItem(i, pane(i % 2 == 0 ? Material.RED_STAINED_GLASS_PANE : Material.GREEN_STAINED_GLASS_PANE));
        }
        Set<Integer> claimed = plugin.data().advent(id, plugin.season().today().getYear());
        boolean late = plugin.getConfig().getBoolean("advent.allow-late-claims", true);
        for (int day = 1; day <= 24; day++) {
            inv.setItem(SLOTS[day - 1], dayItem(day, cur, claimed.contains(day), late));
        }
        ItemStack info = new ItemStack(Material.CLOCK);
        ItemMeta m = info.getItemMeta();
        m.displayName(Msg.item("<gold>Calendario de Adviento"));
        m.lore(List.of(
                Msg.item("<gray>Haz clic en un cofre para abrir el día."),
                Msg.item("<gray>Hoy es el día <white>" + Math.min(cur, 31) + "</white> de diciembre.")));
        info.setItemMeta(m);
        inv.setItem(40, info);
    }

    private ItemStack pane(Material m) {
        ItemStack it = new ItemStack(m);
        ItemMeta meta = it.getItemMeta();
        meta.displayName(Msg.item(" "));
        it.setItemMeta(meta);
        return it;
    }

    private ItemStack dayItem(int day, int cur, boolean claimed, boolean late) {
        Material mat;
        String name;
        String lore;
        boolean glow = false;
        if (claimed) {
            mat = Material.LIME_CONCRETE;
            name = "<green>Día " + day;
            lore = "<gray>Ya lo abriste.";
        } else if (day > cur) {
            mat = Material.GRAY_CONCRETE;
            name = "<gray>Día " + day;
            lore = "<dark_gray>Bloqueado.";
        } else if (day < cur && !late) {
            mat = Material.GRAY_CONCRETE;
            name = "<gray>Día " + day;
            lore = "<dark_gray>Ya pasó.";
        } else {
            mat = Material.CHEST;
            name = "<gold>Día " + day;
            lore = "<yellow>¡Haz clic para abrir!";
            glow = true;
        }
        ItemStack it = new ItemStack(mat, day);
        ItemMeta m = it.getItemMeta();
        m.displayName(Msg.item(name));
        m.lore(List.of(Msg.item(lore)));
        if (glow) m.setEnchantmentGlintOverride(true);
        it.setItemMeta(m);
        return it;
    }

    @EventHandler
    public void onClick(InventoryClickEvent e) {
        Inventory top = e.getView().getTopInventory();
        if (!(top.getHolder() instanceof Holder)) return;
        e.setCancelled(true);
        if (e.getClickedInventory() != top) return;
        if (!(e.getWhoClicked() instanceof Player p)) return;
        int slot = e.getSlot();
        for (int i = 0; i < SLOTS.length; i++) {
            if (SLOTS[i] == slot) {
                claim(p, i + 1, top);
                return;
            }
        }
    }

    @EventHandler
    public void onDrag(InventoryDragEvent e) {
        if (e.getView().getTopInventory().getHolder() instanceof Holder) e.setCancelled(true);
    }

    private void claim(Player p, int day, Inventory inv) {
        int cur = currentDay();
        if (cur < 0) {
            plugin.send(p, "advent-closed");
            return;
        }
        int year = plugin.season().today().getYear();
        UUID id = p.getUniqueId();
        boolean late = plugin.getConfig().getBoolean("advent.allow-late-claims", true);

        if (plugin.data().advent(id, year).contains(day)) {
            plugin.send(p, "advent-already", "dia", String.valueOf(day));
            return;
        }
        if (day > cur) {
            plugin.send(p, "advent-locked", "dia", String.valueOf(day));
            return;
        }
        if (day < cur && !late) {
            plugin.send(p, "advent-missed", "dia", String.valueOf(day));
            return;
        }

        ConfigurationSection sec = plugin.getConfig().getConfigurationSection("advent.days." + day);
        if (sec == null) sec = plugin.getConfig().getConfigurationSection("advent.default");
        plugin.rewards().give(p, plugin.rewards().roll(sec, 0));
        plugin.data().addAdvent(id, year, day);

        p.playSound(p.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1f, 1f);
        if (day >= 24) Util.firework(p.getLocation());
        plugin.send(p, "advent-claimed", "dia", String.valueOf(day));
        render(inv, id, cur);
    }
}
