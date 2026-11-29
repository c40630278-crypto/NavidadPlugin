package dev.navidad;

import org.bukkit.Color;
import org.bukkit.FireworkEffect;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Firework;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.FireworkMeta;
import org.bukkit.inventory.meta.LeatherArmorMeta;

import java.util.List;
import java.util.UUID;

public final class Util {
    private Util() {}

    /** Los jugadores de Bedrock (Floodgate) tienen un UUID que empieza con 00000000-0000-0000. */
    public static boolean isBedrock(UUID id) {
        return id.getMostSignificantBits() == 0L;
    }

    public static void firework(Location loc) {
        if (loc.getWorld() == null) return;
        loc.getWorld().spawn(loc, Firework.class, fw -> {
            FireworkMeta meta = fw.getFireworkMeta();
            meta.addEffect(FireworkEffect.builder()
                    .with(FireworkEffect.Type.BALL_LARGE)
                    .withColor(Color.RED, Color.GREEN)
                    .withFade(Color.WHITE)
                    .flicker(true)
                    .trail(true)
                    .build());
            meta.setPower(1);
            fw.setFireworkMeta(meta);
        });
    }

    public static ItemStack santaHat() {
        ItemStack it = new ItemStack(Material.LEATHER_HELMET);
        LeatherArmorMeta meta = (LeatherArmorMeta) it.getItemMeta();
        meta.setColor(Color.RED);
        meta.displayName(Msg.item("<red>Gorro de Papá Noel"));
        meta.lore(List.of(Msg.item("<gray>¡Felices fiestas!")));
        it.setItemMeta(meta);
        return it;
    }
}
