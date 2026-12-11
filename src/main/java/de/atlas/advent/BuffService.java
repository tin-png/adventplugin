package de.atlas.advent;

import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import java.util.Locale;
import java.util.UUID;

/** Hält die Türchen-Buffs über die gesamte Laufzeit (auch nach Tod, Milch oder Relog) aktiv. */
public final class BuffService {

    private final AtlasAdvent plugin;

    public BuffService(AtlasAdvent plugin) {
        this.plugin = plugin;
    }

    /** "speed" -> PotionEffectType, oder null. */
    public static PotionEffectType type(String name) {
        if (name == null || name.isBlank()) {
            return null;
        }
        try {
            return PotionEffectType.getByKey(NamespacedKey.minecraft(name.trim().toLowerCase(Locale.ROOT)));
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }

    public void start() {
        Bukkit.getScheduler().runTaskTimer(plugin, this::tick, 40L, 100L);
    }

    public void tick() {
        PlayerData data = plugin.data();
        long now = System.currentTimeMillis();
        for (Player player : Bukkit.getOnlinePlayers()) {
            UUID id = player.getUniqueId();
            long until = data.buffUntil(id);
            if (until <= now) {
                continue;
            }
            PotionEffectType type = type(data.buffEffect(id));
            if (type == null) {
                continue;
            }
            int amplifier = data.buffAmplifier(id);
            PotionEffect current = player.getPotionEffect(type);
            if (current != null) {
                if (current.getAmplifier() > amplifier) {
                    continue;
                }
                if (current.getAmplifier() == amplifier
                        && (current.getDuration() == -1 || current.getDuration() > 200)) {
                    continue;
                }
            }
            int ticks = (int) Math.min((until - now) / 50L, 20L * 60L * 10L);
            if (ticks <= 0) {
                continue;
            }
            player.addPotionEffect(new PotionEffect(type, ticks, amplifier, false, false, true));
        }
    }
}
