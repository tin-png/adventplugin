package de.atlas.advent;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.Map;

/** Kleine Helfer für Texte (MiniMessage) und Items. */
public final class Util {

    private static final MiniMessage MM = MiniMessage.miniMessage();
    public static final String PREFIX = "<dark_red>[<green>Advent<dark_red>] <gray>";

    private Util() {
    }

    public static Component mm(String text) {
        return MM.deserialize(text);
    }

    public static Component msg(String text) {
        return MM.deserialize(PREFIX + text);
    }

    /** Text für Itemnamen/Lore ohne die Standard-Kursivschrift. */
    public static Component itemText(String text) {
        return MM.deserialize(text).decoration(TextDecoration.ITALIC, false);
    }

    /** "COOKIE:6" -> ItemStack, oder null bei Fehlern. */
    public static ItemStack parseStack(String spec) {
        if (spec == null || spec.isBlank()) {
            return null;
        }
        String[] parts = spec.split(":");
        Material material = Material.matchMaterial(parts[0].trim());
        if (material == null || !material.isItem()) {
            return null;
        }
        int amount = 1;
        if (parts.length > 1) {
            try {
                amount = Integer.parseInt(parts[1].trim());
            } catch (NumberFormatException ignored) {
                // bleibt bei 1
            }
        }
        return new ItemStack(material, Math.max(1, amount));
    }

    /** Gibt das Item ins Inventar, Reste landen vor den Füßen. */
    public static void give(Player player, ItemStack stack) {
        Map<Integer, ItemStack> leftover = player.getInventory().addItem(stack);
        for (ItemStack rest : leftover.values()) {
            player.getWorld().dropItemNaturally(player.getLocation(), rest);
        }
    }
}
