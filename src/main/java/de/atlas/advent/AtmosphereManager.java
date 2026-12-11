package de.atlas.advent;

import net.kyori.adventure.title.Title;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;

import java.time.Duration;
import java.util.List;
import java.util.Random;

/** Stimmung: Schnee, Begrüßung, Glöckchen. Alles nur Partikel/Nachrichten - die Welt bleibt unverändert. */
public final class AtmosphereManager implements Listener {

    private final AtlasAdvent plugin;
    private final Random random = new Random();

    public AtmosphereManager(AtlasAdvent plugin) {
        this.plugin = plugin;
    }

    public void start() {
        Bukkit.getScheduler().runTaskTimer(plugin, this::snowTick, 40L, 10L);
        int minutes = plugin.getConfig().getInt("ambient.interval-minutes", 6);
        if (minutes > 0) {
            long period = 20L * 60L * minutes;
            Bukkit.getScheduler().runTaskTimer(plugin, this::ambient, period, period);
        }
    }

    // ---- Schnee ----

    private void snowTick() {
        EventClock clock = plugin.clock();
        FileConfiguration cfg = plugin.getConfig();
        boolean full = clock.isSnowDay();
        boolean spawnOnly = !full && clock.isActive() && cfg.getBoolean("spawn-snow.enabled", true);
        if (!full && !spawnOnly) {
            return;
        }
        int count = cfg.getInt("snow.particles-per-pulse", 40);
        double radius = cfg.getDouble("spawn-snow.radius", 48);

        for (Player player : Bukkit.getOnlinePlayers()) {
            World world = player.getWorld();
            if (world.getEnvironment() != World.Environment.NORMAL) {
                continue;
            }
            if (!plugin.data().snowEnabled(player.getUniqueId())) {
                continue;
            }
            Location eye = player.getEyeLocation();
            if (eye.getBlock().getLightFromSky() < 8) {
                continue; // unter Dach oder in Höhlen kein Schnee
            }
            int amount = count;
            if (spawnOnly) {
                Location spawn = world.getSpawnLocation();
                if (spawn.distanceSquared(player.getLocation()) > radius * radius) {
                    continue;
                }
                amount = Math.max(5, count / 3);
            }
            player.spawnParticle(Particle.SNOWFLAKE, eye.getX(), eye.getY() + 3.5, eye.getZ(),
                    amount, 10, 3, 10, 0.02);
        }
    }

    // ---- Stimmungs-Nachrichten ----

    private void ambient() {
        if (!plugin.clock().isActive()) {
            return;
        }
        List<String> messages = plugin.getConfig().getStringList("ambient.messages");
        if (messages.isEmpty()) {
            return;
        }
        for (Player player : Bukkit.getOnlinePlayers()) {
            player.sendActionBar(Util.mm(messages.get(random.nextInt(messages.size()))));
            player.playSound(player.getLocation(), Sound.BLOCK_BELL_USE, 0.4f, 1.6f);
        }
    }

    // ---- Begrüßung ----

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        Bukkit.getScheduler().runTaskLater(plugin, () -> greet(player), 60L);
    }

    private void greet(Player player) {
        if (!player.isOnline() || !plugin.clock().isActive()) {
            return;
        }
        long days = plugin.clock().daysUntilChristmasEve();
        String subtitle;
        if (days > 1) {
            subtitle = "Noch " + days + " Tage bis Heiligabend";
        } else if (days == 1) {
            subtitle = "Morgen ist Heiligabend!";
        } else if (days == 0) {
            subtitle = "Heute ist Heiligabend!";
        } else {
            subtitle = "Schöne Feiertage!";
        }
        player.showTitle(Title.title(
                Util.mm("<red>Frohe <green>Weihnachten<red>, <white>" + player.getName() + "<red>!"),
                Util.mm("<gray>" + subtitle),
                Title.Times.times(Duration.ofMillis(500), Duration.ofSeconds(4), Duration.ofSeconds(1))));
        player.playSound(player.getLocation(), Sound.BLOCK_BELL_USE, 0.7f, 1.3f);

        int day = plugin.clock().doorDay();
        if (day > 0 && !plugin.data().hasOpened(player.getUniqueId(), day)) {
            player.sendMessage(Util.msg("<gold>Dein Türchen für heute wartet! "
                    + "<click:run_command:/advent><yellow><u>Jetzt öffnen</u></click>"));
        }
    }
}
