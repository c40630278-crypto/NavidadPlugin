package dev.navidad;

import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

public final class Rewards {
    private final NavidadPlugin plugin;

    public Rewards(NavidadPlugin plugin) {
        this.plugin = plugin;
    }

    /** Sección con "picks" (0 = todos) e "items". */
    public List<ItemStack> roll(ConfigurationSection sec, int extraPicks) {
        if (sec == null) return new ArrayList<>();
        List<String> items = sec.getStringList("items");
        int picks = sec.getInt("picks", 0);
        if (picks <= 0) return all(items);
        return pick(items, picks + extraPicks);
    }

    public List<ItemStack> pick(List<String> entries, int picks) {
        List<String> pool = new ArrayList<>(entries);
        Collections.shuffle(pool);
        List<ItemStack> out = new ArrayList<>();
        for (int i = 0; i < Math.min(picks, pool.size()); i++) {
            ItemStack it = parse(pool.get(i));
            if (it != null) out.add(it);
        }
        return out;
    }

    public List<ItemStack> all(List<String> entries) {
        List<ItemStack> out = new ArrayList<>();
        for (String e : entries) {
            ItemStack it = parse(e);
            if (it != null) out.add(it);
        }
        return out;
    }

    /** Formato: MATERIAL[:cantidad | :min-max][:Nombre MiniMessage] */
    public ItemStack parse(String entry) {
        String[] p = entry.split(":", 3);
        Material m = Material.matchMaterial(p[0].trim());
        if (m == null || !m.isItem() || m.isAir()) {
            plugin.getLogger().warning("Objeto no válido en config.yml (se ignora): " + entry);
            return null;
        }
        int min = 1;
        int max = 1;
        if (p.length > 1 && !p[1].isBlank()) {
            try {
                String q = p[1].trim();
                if (q.contains("-")) {
                    String[] r = q.split("-");
                    min = Integer.parseInt(r[0].trim());
                    max = Integer.parseInt(r[1].trim());
                } else {
                    min = Integer.parseInt(q);
                    max = min;
                }
            } catch (NumberFormatException e) {
                min = 1;
                max = 1;
            }
        }
        if (max < min) max = min;
        int amount = min == max ? min : ThreadLocalRandom.current().nextInt(min, max + 1);
        amount = Math.max(1, Math.min(amount, m.getMaxStackSize()));
        ItemStack it = new ItemStack(m, amount);
        if (p.length > 2 && !p[2].isBlank()) {
            ItemMeta meta = it.getItemMeta();
            meta.displayName(Msg.item(p[2].trim()));
            it.setItemMeta(meta);
        }
        return it;
    }

    public void give(Player pl, List<ItemStack> items) {
        for (ItemStack it : items) {
            Map<Integer, ItemStack> left = pl.getInventory().addItem(it);
            for (ItemStack l : left.values()) {
                pl.getWorld().dropItemNaturally(pl.getLocation(), l);
            }
        }
    }
}
