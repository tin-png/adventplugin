package de.atlas.advent;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.JoinConfiguration;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.potion.PotionEffectType;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Das /advent-Menü mit den 24 Türchen. */
public final class AdventMenu implements Listener {

    private static final int SIZE = 54;

    /** Erkennungsmerkmal für unser Menü. */
    static final class Holder implements InventoryHolder {
        private Inventory inventory;

        @Override
        public Inventory getInventory() {
            return inventory;
        }
    }

    private final AtlasAdvent plugin;

    public AdventMenu(AtlasAdvent plugin) {
        this.plugin = plugin;
    }

    public void open(Player player) {
        Holder holder = new Holder();
        Inventory inventory = Bukkit.createInventory(holder, SIZE, Util.mm("<dark_green>Atlas-Adventskalender"));
        holder.inventory = inventory;
        render(inventory, player);
        player.openInventory(inventory);
        player.playSound(player.getLocation(), Sound.BLOCK_AMETHYST_BLOCK_CHIME, 0.7f, 1.4f);
    }

    /** Slot eines Türchens: 4 Reihen mit je 6 Türchen, Spalten 1-6. */
    static int slot(int day) {
        int i = day - 1;
        return 10 + (i / 6) * 9 + (i % 6);
    }

    private static int dayOfSlot(int slot) {
        for (int day = 1; day <= 24; day++) {
            if (slot(day) == slot) {
                return day;
            }
        }
        return -1;
    }

    private void render(Inventory inventory, Player player) {
        ItemStack pane = new ItemStack(Material.BLACK_STAINED_GLASS_PANE);
        ItemMeta paneMeta = pane.getItemMeta();
        paneMeta.displayName(Component.text(" "));
        pane.setItemMeta(paneMeta);
        for (int i = 0; i < inventory.getSize(); i++) {
            inventory.setItem(i, pane);
        }
        inventory.setItem(4, info(player));
        for (int day = 1; day <= 24; day++) {
            inventory.setItem(slot(day), door(player, day));
        }
    }

    private ItemStack info(Player player) {
        ItemStack stack = new ItemStack(Material.NETHER_STAR);
        ItemMeta meta = stack.getItemMeta();
        meta.displayName(Util.itemText("<gold><bold>Atlas-Adventskalender"));
        List<Component> lore = new ArrayList<>();
        lore.add(Util.itemText("<gray>Öffne jeden Tag das Türchen des Tages."));
        lore.add(Util.itemText("<gray>Verpasste Türchen verfallen."));
        UUID id = player.getUniqueId();
        long remaining = plugin.data().buffUntil(id) - System.currentTimeMillis();
        if (remaining > 0) {
            long hours = remaining / 3_600_000L;
            long minutes = (remaining / 60_000L) % 60L;
            lore.add(Component.empty());
            lore.add(Util.itemText("<aqua>Aktiver Buff: <white>" + plugin.data().buffName(id)));
            lore.add(Util.itemText("<gray>Noch " + hours + " h " + minutes + " min"));
        }
        meta.lore(lore);
        meta.setEnchantmentGlintOverride(true);
        stack.setItemMeta(meta);
        return stack;
    }

    private ItemStack door(Player player, int day) {
        EventClock clock = plugin.clock();
        LocalDate date = LocalDate.of(clock.year(), 12, day);
        LocalDate today = clock.today();
        boolean opened = plugin.data().hasOpened(player.getUniqueId(), day);
        boolean isToday = clock.isActive() && date.equals(today);
        boolean special = !plugin.getConfig().getStringList("doors." + day + ".custom").isEmpty();

        Material material;
        String name;
        List<String> lore = new ArrayList<>();
        boolean glint = false;

        if (opened) {
            material = Material.LIME_STAINED_GLASS_PANE;
            name = "<green>Türchen " + day;
            lore.add("<gray>Bereits geöffnet.");
        } else if (isToday) {
            material = Material.CHEST;
            name = "<gold>Türchen " + day + " <yellow>- HEUTE";
            lore.add("<gray>Klicke, um es zu öffnen!");
            glint = true;
        } else if (date.isBefore(today)) {
            material = Material.RED_STAINED_GLASS_PANE;
            name = "<red>Türchen " + day;
            lore.add("<gray>Verpasst - dieses Türchen ist verfallen.");
        } else {
            material = Material.IRON_DOOR;
            name = "<gray>Türchen " + day;
            lore.add("<dark_gray>Öffnet am " + day + ". Dezember.");
        }
        if (!opened && special && !date.isBefore(today)) {
            lore.add("<light_purple>Hier wartet etwas Besonderes ...");
        }

        ItemStack stack = new ItemStack(material, day);
        ItemMeta meta = stack.getItemMeta();
        meta.displayName(Util.itemText(name));
        List<Component> lines = new ArrayList<>();
        for (String line : lore) {
            lines.add(Util.itemText(line));
        }
        meta.lore(lines);
        if (glint) {
            meta.setEnchantmentGlintOverride(true);
        }
        stack.setItemMeta(meta);
        return stack;
    }

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        Inventory top = event.getView().getTopInventory();
        if (!(top.getHolder() instanceof Holder)) {
            return;
        }
        event.setCancelled(true);
        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }
        if (event.getClickedInventory() == null || event.getClickedInventory() != top) {
            return;
        }
        int day = dayOfSlot(event.getSlot());
        if (day < 1) {
            return;
        }
        claim(player, day, top);
    }

    @EventHandler
    public void onDrag(InventoryDragEvent event) {
        if (event.getView().getTopInventory().getHolder() instanceof Holder) {
            event.setCancelled(true);
        }
    }

    private void deny(Player player, String text) {
        player.sendMessage(Util.msg("<red>" + text));
        player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 0.8f, 1f);
    }

    private void claim(Player player, int day, Inventory inventory) {
        EventClock clock = plugin.clock();
        if (!clock.isActive()) {
            deny(player, "Der Adventskalender ist gerade nicht aktiv.");
            return;
        }
        if (plugin.data().hasOpened(player.getUniqueId(), day)) {
            deny(player, "Dieses Türchen hast du schon geöffnet.");
            return;
        }
        LocalDate date = LocalDate.of(clock.year(), 12, day);
        if (date.isAfter(clock.today())) {
            deny(player, "Geduld! Dieses Türchen öffnet erst am " + day + ". Dezember.");
            return;
        }
        if (date.isBefore(clock.today())) {
            deny(player, "Schade - dieses Türchen ist leider verfallen.");
            return;
        }
        reward(player, day);
        render(inventory, player);
    }

    private void reward(Player player, int day) {
        FileConfiguration cfg = plugin.getConfig();
        UUID id = player.getUniqueId();
        plugin.data().markOpened(id, day);

        List<Component> parts = new ArrayList<>();
        String buffText = null;

        ConfigurationSection section = cfg.getConfigurationSection("doors." + day);
        if (section != null) {
            for (String spec : section.getStringList("items")) {
                ItemStack stack = Util.parseStack(spec);
                if (stack == null) {
                    plugin.getLogger().warning("Türchen " + day + ": unbekanntes Item '" + spec + "'");
                    continue;
                }
                Util.give(player, stack);
                parts.add(Component.text(stack.getAmount() + "x ", NamedTextColor.WHITE)
                        .append(Component.translatable(stack.getType().translationKey(), NamedTextColor.YELLOW)));
            }
            for (String spec : section.getStringList("custom")) {
                String[] split = spec.split(":");
                int amount = 1;
                if (split.length > 1) {
                    try {
                        amount = Integer.parseInt(split[1].trim());
                    } catch (NumberFormatException ignored) {
                        // bleibt bei 1
                    }
                }
                ItemStack stack = plugin.items().create(split[0].trim(), amount);
                if (stack == null) {
                    plugin.getLogger().warning("Türchen " + day + ": unbekanntes Custom-Item '" + spec + "'");
                    continue;
                }
                Util.give(player, stack);
                Component name = stack.getItemMeta().displayName();
                parts.add(Component.text(stack.getAmount() + "x ", NamedTextColor.WHITE)
                        .append(name != null ? name : Component.text(split[0])));
            }

            String buff = section.getString("buff");
            if (buff != null) {
                PotionEffectType type = BuffService.type(buff);
                if (type == null) {
                    plugin.getLogger().warning("Türchen " + day + ": unbekannter Buff '" + buff + "'");
                } else {
                    double hours = cfg.getDouble("buff-hours", 12);
                    long until = System.currentTimeMillis() + (long) (hours * 3_600_000L);
                    String buffName = section.getString("buff-name", buff);
                    plugin.data().setBuff(id, buff, section.getInt("amplifier", 0), until, buffName);
                    plugin.buffs().tick();
                    buffText = buffName + " für " + (hours == Math.floor(hours) ? String.valueOf((long) hours) : String.valueOf(hours)) + " Stunden";
                }
            }
        }

        player.sendMessage(Util.msg("<gold><bold>Türchen " + day + " geöffnet!"));
        if (!parts.isEmpty()) {
            player.sendMessage(Util.msg("<gray>Belohnung: ")
                    .append(Component.join(JoinConfiguration.separator(Util.mm("<gray>, ")), parts)));
        }
        if (buffText != null) {
            player.sendMessage(Util.msg("<gray>Buff: <aqua>" + buffText + "<gray>."));
        }

        player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 0.8f, 1.2f);
        player.playSound(player.getLocation(), Sound.BLOCK_BELL_USE, 0.6f, 1.5f);
        player.getWorld().spawnParticle(Particle.FIREWORK, player.getLocation().add(0, 1, 0), 40, 0.5, 0.8, 0.5, 0.1);
    }
}
