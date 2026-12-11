package de.atlas.advent;

import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.ArrayList;
import java.util.List;

/** Erstellt und erkennt die besonderen Weihnachts-Items. */
public final class CustomItems {

    public static final String LEBKUCHEN = "lebkuchen-herz";
    public static final String GLUEHWEIN = "gluehwein";
    public static final String GLOECKCHEN = "rentier-gloeckchen";
    public static final String ZUCKERSTANGE = "zuckerstange";
    public static final List<String> IDS = List.of(LEBKUCHEN, GLUEHWEIN, GLOECKCHEN, ZUCKERSTANGE);

    private final AtlasAdvent plugin;
    private final NamespacedKey key;

    public CustomItems(AtlasAdvent plugin) {
        this.plugin = plugin;
        this.key = new NamespacedKey(plugin, "item_id");
    }

    /** Liefert das Custom-Item oder null, wenn die ID unbekannt ist. */
    public ItemStack create(String id, int amount) {
        return switch (id) {
            case LEBKUCHEN -> build(id, Material.COOKIE, amount,
                    "<#c8763a><bold>Lebkuchen-Herz",
                    "<gray>Frisch aus dem Ofen der Wichtel.",
                    "<gray>Heilt dich und gibt dir <yellow>Absorption<gray>.");
            case GLUEHWEIN -> build(id, Material.HONEY_BOTTLE, amount,
                    "<#a3213f><bold>Atlas-Glühwein",
                    "<gray>Wärmt von innen - gibt <yellow>Feuerschutz<gray>.",
                    "<dark_gray>Mit Vorsicht zu genießen!");
            case GLOECKCHEN -> build(id, Material.BELL, amount,
                    "<gold><bold>Rentier-Glöckchen",
                    "<gray>Rechtsklick: <yellow>Rudolph-Tempo<gray>!",
                    "<dark_gray>Abklingzeit: " + plugin.getConfig().getInt("items.rentier-gloeckchen.cooldown-seconds", 60) + " s");
            case ZUCKERSTANGE -> build(id, Material.STICK, amount,
                    "<bold><red>Zu<white>cker<red>stan<white>ge",
                    "<gray>Eine riesige, gefrorene Zuckerstange.",
                    "<aqua>Vereist getroffene Mobs und haut sie weg.",
                    "<dark_gray>Nur am 24. Dezember erhältlich.");
            default -> null;
        };
    }

    private ItemStack build(String id, Material fallback, int amount, String name, String... lore) {
        Material material = Material.matchMaterial(
                plugin.getConfig().getString("items." + id + ".material", fallback.name()));
        if (material == null || !material.isItem()) {
            material = fallback;
        }
        ItemStack stack = new ItemStack(material, Math.max(1, amount));
        ItemMeta meta = stack.getItemMeta();
        meta.displayName(Util.itemText(name));
        List<Component> lines = new ArrayList<>();
        for (String line : lore) {
            lines.add(Util.itemText(line));
        }
        meta.lore(lines);
        meta.setEnchantmentGlintOverride(true);
        meta.getPersistentDataContainer().set(key, PersistentDataType.STRING, id);

        String model = plugin.getConfig().getString("items." + id + ".item-model", "");
        if (model != null && !model.isBlank()) {
            NamespacedKey modelKey = NamespacedKey.fromString(model.trim());
            if (modelKey != null) {
                meta.setItemModel(modelKey);
            }
        }
        stack.setItemMeta(meta);
        return stack;
    }

    /** ID des Custom-Items oder null, wenn es keins ist. */
    public String idOf(ItemStack stack) {
        if (stack == null || !stack.hasItemMeta()) {
            return null;
        }
        return stack.getItemMeta().getPersistentDataContainer().get(key, PersistentDataType.STRING);
    }
}
