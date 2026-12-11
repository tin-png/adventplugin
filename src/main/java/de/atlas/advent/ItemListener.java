package de.atlas.advent;

import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerItemConsumeEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;

/** Verhalten der besonderen Weihnachts-Items. */
public final class ItemListener implements Listener {

    private final AtlasAdvent plugin;
    private final Map<UUID, Long> bellCooldown = new HashMap<>();
    private final Random random = new Random();

    public ItemListener(AtlasAdvent plugin) {
        this.plugin = plugin;
    }

    // ---- Lebkuchen-Herz & Glühwein (essen/trinken) ----

    @EventHandler(ignoreCancelled = true)
    public void onConsume(PlayerItemConsumeEvent event) {
        String id = plugin.items().idOf(event.getItem());
        if (id == null) {
            return;
        }
        Player player = event.getPlayer();

        if (CustomItems.LEBKUCHEN.equals(id)) {
            player.addPotionEffect(new PotionEffect(PotionEffectType.REGENERATION, 20 * 8, 1));
            player.addPotionEffect(new PotionEffect(PotionEffectType.ABSORPTION, 20 * 60, 1));
            player.getWorld().spawnParticle(Particle.HEART, player.getLocation().add(0, 1.8, 0), 6, 0.4, 0.3, 0.4, 0);
            player.sendActionBar(Util.mm("<#c8763a>Mmh, lecker! <gray>Frisch aus dem Wichtelofen."));
        } else if (CustomItems.GLUEHWEIN.equals(id)) {
            player.addPotionEffect(new PotionEffect(PotionEffectType.FIRE_RESISTANCE, 20 * 180, 0));
            player.addPotionEffect(new PotionEffect(PotionEffectType.REGENERATION, 20 * 10, 0));
            if (plugin.getConfig().getBoolean("items.gluehwein.nausea", true)) {
                player.addPotionEffect(new PotionEffect(PotionEffectType.NAUSEA, 20 * 5, 0));
            }
            player.getWorld().spawnParticle(Particle.HEART, player.getLocation().add(0, 1.8, 0), 4, 0.4, 0.3, 0.4, 0);
            player.sendActionBar(Util.mm("<#a3213f>Prost! <gray>Das wärmt von innen."));
        }
    }

    // ---- Rentier-Glöckchen (Rechtsklick) ----

    @EventHandler
    public void onInteract(PlayerInteractEvent event) {
        Action action = event.getAction();
        if (action != Action.RIGHT_CLICK_AIR && action != Action.RIGHT_CLICK_BLOCK) {
            return;
        }
        if (event.getHand() != EquipmentSlot.HAND) {
            return;
        }
        if (!CustomItems.GLOECKCHEN.equals(plugin.items().idOf(event.getItem()))) {
            return;
        }
        event.setCancelled(true);

        Player player = event.getPlayer();
        FileConfiguration cfg = plugin.getConfig();
        long now = System.currentTimeMillis();
        Long until = bellCooldown.get(player.getUniqueId());
        if (until != null && until > now) {
            long left = (until - now) / 1000L + 1L;
            player.sendActionBar(Util.mm("<gray>Das Glöckchen muss sich erholen: <yellow>" + left + " s"));
            return;
        }
        bellCooldown.put(player.getUniqueId(), now + cfg.getLong("items.rentier-gloeckchen.cooldown-seconds", 60L) * 1000L);

        int seconds = cfg.getInt("items.rentier-gloeckchen.speed-seconds", 20);
        player.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, 20 * seconds, 2));
        player.addPotionEffect(new PotionEffect(PotionEffectType.JUMP_BOOST, 20 * seconds, 1));
        player.getWorld().playSound(player.getLocation(), Sound.BLOCK_BELL_USE, 1f, 1.5f);
        player.getWorld().spawnParticle(Particle.NOTE, player.getLocation().add(0, 2, 0), 12, 0.5, 0.3, 0.5, 1);
        player.sendActionBar(Util.mm("<gold>Kling, Glöckchen, klingelingeling! <gray>Rudolph-Tempo!"));
    }

    /** Die Basis-Items (z. B. Glocke) sollen nicht als Block platziert werden. */
    @EventHandler(ignoreCancelled = true)
    public void onPlace(BlockPlaceEvent event) {
        if (plugin.items().idOf(event.getItemInHand()) != null) {
            event.setCancelled(true);
        }
    }

    // ---- Zuckerstange (Nahkampf) ----

    @EventHandler(ignoreCancelled = true, priority = EventPriority.HIGH)
    public void onHit(EntityDamageByEntityEvent event) {
        if (!(event.getDamager() instanceof Player player)) {
            return;
        }
        if (!(event.getEntity() instanceof LivingEntity target)) {
            return;
        }
        if (event.getCause() != EntityDamageEvent.DamageCause.ENTITY_ATTACK) {
            return;
        }
        ItemStack hand = player.getInventory().getItemInMainHand();
        if (!CustomItems.ZUCKERSTANGE.equals(plugin.items().idOf(hand))) {
            return;
        }
        FileConfiguration cfg = plugin.getConfig();
        if (target instanceof Player && !cfg.getBoolean("items.zuckerstange.pvp", false)) {
            return;
        }

        // Extra-Schaden
        event.setDamage(event.getDamage() + cfg.getDouble("items.zuckerstange.bonus-damage", 5.0));

        // Vereisung
        int freezeSeconds = cfg.getInt("items.zuckerstange.freeze-seconds", 6);
        target.setFreezeTicks(target.getMaxFreezeTicks() + freezeSeconds * 40);
        target.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, freezeSeconds * 20, 2));

        // Rückstoß
        Vector push = target.getLocation().toVector().subtract(player.getLocation().toVector());
        push.setY(0);
        if (push.lengthSquared() > 0.0001) {
            push.normalize().multiply(cfg.getDouble("items.zuckerstange.knockback", 1.1));
            push.setY(0.45);
            target.setVelocity(push);
        }

        // Effekte
        World world = target.getWorld();
        var center = target.getLocation().add(0, target.getHeight() / 2, 0);
        world.spawnParticle(Particle.SNOWFLAKE, center, 30, 0.4, 0.6, 0.4, 0.05);
        world.spawnParticle(Particle.END_ROD, center, 8, 0.3, 0.4, 0.3, 0.02);
        world.playSound(center, Sound.BLOCK_AMETHYST_BLOCK_CHIME, 1f, 1.7f);
        world.playSound(center, Sound.BLOCK_GLASS_BREAK, 0.6f, 1.6f);

        List<String> quotes = cfg.getStringList("items.zuckerstange.quotes");
        if (!quotes.isEmpty() && random.nextInt(100) < 30) {
            player.sendActionBar(Util.mm(quotes.get(random.nextInt(quotes.size()))));
        }
    }
}
