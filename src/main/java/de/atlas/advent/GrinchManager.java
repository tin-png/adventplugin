package de.atlas.advent;

import net.kyori.adventure.bossbar.BossBar;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.title.Title;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.entity.Zombie;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.inventory.EntityEquipment;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.LeatherArmorMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitTask;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.UUID;

/**
 * Der Grinch-Boss: taucht am Spawn auf und "stiehlt" nach und nach Geschenke (Zähler in der Bossbar).
 * Besiegt man ihn rechtzeitig, gibt es Belohnungen - sonst haut er mit allen Geschenken ab.
 */
public final class GrinchManager implements Listener {

    private final AtlasAdvent plugin;
    private final NamespacedKey bossKey;
    private final Random random = new Random();
    private final Set<UUID> participants = new HashSet<>();

    private Zombie boss;
    private BossBar bar;
    private BukkitTask task;
    private int stolen;
    private int total;
    private int seconds;
    private String lastAutoKey = "";

    public GrinchManager(AtlasAdvent plugin) {
        this.plugin = plugin;
        this.bossKey = new NamespacedKey(plugin, "grinch");
    }

    public boolean isRunning() {
        return boss != null;
    }

    /** Prüft alle 20 Sekunden, ob der Grinch automatisch auftauchen soll. */
    public void startScheduler() {
        Bukkit.getScheduler().runTaskTimer(plugin, this::autoCheck, 200L, 400L);
    }

    public Location spawnLocation() {
        Location saved = plugin.data().grinchSpawn();
        if (saved != null) {
            return saved;
        }
        World world = Bukkit.getWorlds().get(0);
        return world.getSpawnLocation().add(0.5, 0, 0.5);
    }

    // ---- Start / Ende ----

    public boolean start(Location location) {
        if (isRunning() || location == null || location.getWorld() == null) {
            return false;
        }
        FileConfiguration cfg = plugin.getConfig();
        total = Math.max(1, cfg.getInt("grinch.presents", 10));
        stolen = 0;
        seconds = 0;
        participants.clear();

        boss = location.getWorld().spawn(location, Zombie.class, this::prepare);

        bar = BossBar.bossBar(title(), 1f, BossBar.Color.GREEN, BossBar.Overlay.NOTCHED_10);
        for (Player player : Bukkit.getOnlinePlayers()) {
            player.showBossBar(bar);
            player.playSound(player.getLocation(), Sound.ENTITY_ENDER_DRAGON_GROWL, 0.6f, 1.4f);
            player.showTitle(Title.title(
                    Util.mm("<green><bold>Der Grinch!"),
                    Util.mm("<gray>Er will euch die Weihnachtsgeschenke klauen!"),
                    Title.Times.times(Duration.ofMillis(300), Duration.ofSeconds(4), Duration.ofMillis(800))));
        }
        Bukkit.broadcast(Util.msg("<green><bold>Der Grinch</bold> <gray>ist am Spawn aufgetaucht und will die "
                + "Weihnachtsgeschenke stehlen! <yellow>Haltet ihn auf!"));

        task = Bukkit.getScheduler().runTaskTimer(plugin, this::tick, 20L, 20L);
        return true;
    }

    /** Vom Admin abgebrochen. */
    public boolean stop() {
        if (!isRunning()) {
            return false;
        }
        Bukkit.broadcast(Util.msg("<gray>Der Grinch wurde vertrieben."));
        cleanup(true);
        return true;
    }

    /** Beim Abschalten des Plugins aufräumen. */
    public void shutdown() {
        cleanup(true);
    }

    private void prepare(Zombie zombie) {
        FileConfiguration cfg = plugin.getConfig();
        zombie.customName(Util.mm("<green><bold>Der Grinch"));
        zombie.setCustomNameVisible(true);
        zombie.setBaby(false);
        zombie.setCanPickupItems(false);
        zombie.setRemoveWhenFarAway(false);
        zombie.setPersistent(false);
        zombie.setShouldBurnInDay(false);
        zombie.getPersistentDataContainer().set(bossKey, PersistentDataType.BYTE, (byte) 1);
        zombie.addPotionEffect(new PotionEffect(PotionEffectType.FIRE_RESISTANCE,
                PotionEffect.INFINITE_DURATION, 0, false, false));

        double health = cfg.getDouble("grinch.health", 600);
        setAttribute(zombie, Attribute.MAX_HEALTH, health);
        zombie.setHealth(health);
        setAttribute(zombie, Attribute.ATTACK_DAMAGE, cfg.getDouble("grinch.damage", 8));
        setAttribute(zombie, Attribute.MOVEMENT_SPEED, cfg.getDouble("grinch.speed", 0.28));
        setAttribute(zombie, Attribute.KNOCKBACK_RESISTANCE, 0.7);
        setAttribute(zombie, Attribute.FOLLOW_RANGE, 48);
        setAttribute(zombie, Attribute.SCALE, cfg.getDouble("grinch.scale", 1.7));

        EntityEquipment equipment = zombie.getEquipment();
        equipment.setHelmet(dyed(Material.LEATHER_HELMET, Color.RED));
        equipment.setChestplate(dyed(Material.LEATHER_CHESTPLATE, Color.RED));
        equipment.setLeggings(dyed(Material.LEATHER_LEGGINGS, Color.RED));
        equipment.setBoots(dyed(Material.LEATHER_BOOTS, Color.BLACK));
        equipment.setHelmetDropChance(0f);
        equipment.setChestplateDropChance(0f);
        equipment.setLeggingsDropChance(0f);
        equipment.setBootsDropChance(0f);
    }

    private static void setAttribute(LivingEntity entity, Attribute attribute, double value) {
        AttributeInstance instance = entity.getAttribute(attribute);
        if (instance != null) {
            instance.setBaseValue(value);
        }
    }

    private static ItemStack dyed(Material material, Color color) {
        ItemStack stack = new ItemStack(material);
        LeatherArmorMeta meta = (LeatherArmorMeta) stack.getItemMeta();
        meta.setColor(color);
        stack.setItemMeta(meta);
        return stack;
    }

    private Component title() {
        return Util.mm("<green><bold>Der Grinch</bold> <gray>- Geschenke gestohlen: <red>" + stolen
                + "<gray>/<white>" + total);
    }

    // ---- Ablauf ----

    private void tick() {
        if (boss == null) {
            return;
        }
        if (!boss.isValid()) {
            escape();
            return;
        }
        seconds++;
        FileConfiguration cfg = plugin.getConfig();

        AttributeInstance max = boss.getAttribute(Attribute.MAX_HEALTH);
        double maxHealth = max != null ? max.getValue() : 1;
        bar.progress((float) Math.max(0, Math.min(1, boss.getHealth() / maxHealth)));
        bar.name(title());
        if (stolen * 10 >= total * 7) {
            bar.color(BossBar.Color.RED);
        }

        int interval = Math.max(5, cfg.getInt("grinch.steal-interval-seconds", 25));
        if (seconds % interval == 0) {
            stolen++;
            Location where = boss.getLocation().add(0, 1.5, 0);
            boss.getWorld().spawnParticle(Particle.CLOUD, where, 25, 0.5, 0.6, 0.5, 0.05);
            boss.getWorld().playSound(where, Sound.ENTITY_WITCH_CELEBRATE, 1f, 0.8f);
            List<String> quotes = cfg.getStringList("grinch.quotes");
            if (!quotes.isEmpty()) {
                Bukkit.broadcast(Util.mm(quotes.get(random.nextInt(quotes.size()))));
            }
            Bukkit.broadcast(Util.msg("<red>Ein Geschenk wurde gestohlen! <gray>(" + stolen + "/" + total + ")"));
            bar.name(title());
            if (stolen >= total) {
                finishFail();
                return;
            }
        }

        if (seconds % 15 == 0) {
            aura();
        }
        if (seconds >= cfg.getInt("grinch.max-seconds", 600)) {
            finishFail();
        }
    }

    /** Grinch-Aura: Spieler in der Nähe werden kurz verlangsamt. */
    private void aura() {
        Location location = boss.getLocation();
        World world = boss.getWorld();
        world.spawnParticle(Particle.ANGRY_VILLAGER, location.clone().add(0, 2.5, 0), 12, 1.5, 0.5, 1.5, 0);
        world.playSound(location, Sound.ENTITY_EVOKER_CAST_SPELL, 1f, 0.7f);
        for (Entity entity : boss.getNearbyEntities(8, 4, 8)) {
            if (entity instanceof Player player) {
                player.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 20 * 4, 1));
                player.sendActionBar(Util.mm("<green>Bah, Humbug! <gray>Der Grinch verdirbt dir die Laune."));
            }
        }
    }

    private void finishFail() {
        Location location = boss.getLocation();
        boss.getWorld().spawnParticle(Particle.CLOUD, location.clone().add(0, 1, 0), 60, 0.6, 1, 0.6, 0.1);
        Bukkit.broadcast(Util.msg("<red><bold>Der Grinch hat alle Geschenke gestohlen!</bold> "
                + "<gray>\"Hahaha!\" - und weg ist er. Beim nächsten Mal seid ihr schneller!"));
        cleanup(true);
    }

    private void escape() {
        Bukkit.broadcast(Util.msg("<gray>Der Grinch ist auf und davon ..."));
        cleanup(false);
    }

    private void victory(Location where) {
        FileConfiguration cfg = plugin.getConfig();
        int saved = Math.max(0, total - stolen);
        List<String> names = new ArrayList<>();

        for (UUID id : participants) {
            Player player = Bukkit.getPlayer(id);
            if (player == null) {
                continue;
            }
            names.add(player.getName());
            for (String spec : cfg.getStringList("grinch.rewards")) {
                ItemStack stack = Util.parseStack(spec);
                if (stack != null) {
                    Util.give(player, stack);
                }
            }
            ItemStack perPresent = Util.parseStack(cfg.getString("grinch.reward-per-saved-present", ""));
            if (perPresent != null && saved > 0) {
                perPresent.setAmount(Math.min(64, perPresent.getAmount() * saved));
                Util.give(player, perPresent);
            }
            player.giveExp(cfg.getInt("grinch.reward-xp", 300));
            player.sendMessage(Util.msg("<green>Danke für deine Hilfe! <gray>Hier ist deine Belohnung."));
        }

        World world = where.getWorld();
        world.spawnParticle(Particle.FIREWORK, where.clone().add(0, 1.5, 0), 120, 1.2, 1.2, 1.2, 0.15);
        world.playSound(where, Sound.ENTITY_FIREWORK_ROCKET_BLAST, 1f, 1f);
        Bukkit.broadcast(Util.msg("<green><bold>Der Grinch wurde besiegt!</bold> <gray>" + saved + " von " + total
                + " Geschenken gerettet. Helden: <yellow>" + (names.isEmpty() ? "-" : String.join(", ", names))));
        cleanup(false);
    }

    private void cleanup(boolean removeEntity) {
        if (task != null) {
            task.cancel();
            task = null;
        }
        if (bar != null) {
            for (Player player : Bukkit.getOnlinePlayers()) {
                player.hideBossBar(bar);
            }
            bar = null;
        }
        if (boss != null && removeEntity && boss.isValid()) {
            boss.remove();
        }
        boss = null;
        participants.clear();
    }

    // ---- Automatischer Start ----

    private void autoCheck() {
        EventClock clock = plugin.clock();
        if (isRunning() || !clock.isActive()) {
            return;
        }
        FileConfiguration cfg = plugin.getConfig();
        LocalDate today = clock.today();
        if (today.getYear() != clock.year() || today.getMonthValue() != 12) {
            return;
        }
        int day = today.getDayOfMonth();
        if (day < cfg.getInt("grinch.first-day", 12) || day > cfg.getInt("grinch.last-day", 24)) {
            return;
        }
        LocalTime now = LocalTime.now(clock.zone());
        for (String time : cfg.getStringList("grinch.auto-times")) {
            LocalTime planned;
            try {
                planned = LocalTime.parse(time);
            } catch (Exception ex) {
                continue;
            }
            String key = today + " " + time;
            if (key.equals(lastAutoKey)) {
                continue;
            }
            long minutesSince = ChronoUnit.MINUTES.between(planned, now);
            if (minutesSince >= 0 && minutesSince < 2) {
                lastAutoKey = key;
                if (Bukkit.getOnlinePlayers().size() >= cfg.getInt("grinch.min-players", 1)) {
                    start(spawnLocation());
                }
                return;
            }
        }
    }

    // ---- Events ----

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onDamage(EntityDamageByEntityEvent event) {
        if (boss == null || !event.getEntity().getUniqueId().equals(boss.getUniqueId())) {
            return;
        }
        Entity damager = event.getDamager();
        if (damager instanceof Projectile projectile && projectile.getShooter() instanceof Player shooter) {
            participants.add(shooter.getUniqueId());
        } else if (damager instanceof Player player) {
            participants.add(player.getUniqueId());
        }
    }

    @EventHandler
    public void onDeath(EntityDeathEvent event) {
        if (boss == null || !event.getEntity().getUniqueId().equals(boss.getUniqueId())) {
            return;
        }
        event.getDrops().clear();
        event.setDroppedExp(0);
        victory(event.getEntity().getLocation());
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        if (bar != null) {
            event.getPlayer().showBossBar(bar);
        }
    }
}
