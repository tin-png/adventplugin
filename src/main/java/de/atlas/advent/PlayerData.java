package de.atlas.advent;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.util.List;
import java.util.UUID;

/** Speichert geöffnete Türchen, Buffs und Einstellungen in data.yml. */
public final class PlayerData {

    private final AtlasAdvent plugin;
    private final File file;
    private YamlConfiguration yaml;

    public PlayerData(AtlasAdvent plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "data.yml");
        load();
    }

    public void load() {
        yaml = YamlConfiguration.loadConfiguration(file);
    }

    public void save() {
        try {
            plugin.getDataFolder().mkdirs();
            yaml.save(file);
        } catch (IOException ex) {
            plugin.getLogger().warning("data.yml konnte nicht gespeichert werden: " + ex.getMessage());
        }
    }

    private String base(UUID id) {
        return "players." + id;
    }

    // ---- Türchen ----

    public boolean hasOpened(UUID id, int day) {
        return yaml.getIntegerList(base(id) + ".opened").contains(day);
    }

    public void markOpened(UUID id, int day) {
        List<Integer> list = yaml.getIntegerList(base(id) + ".opened");
        if (!list.contains(day)) {
            list.add(day);
        }
        yaml.set(base(id) + ".opened", list);
        save();
    }

    public void clear(UUID id) {
        yaml.set(base(id), null);
        save();
    }

    // ---- Buff ----

    public void setBuff(UUID id, String effect, int amplifier, long until, String displayName) {
        yaml.set(base(id) + ".buff.effect", effect);
        yaml.set(base(id) + ".buff.amplifier", amplifier);
        yaml.set(base(id) + ".buff.until", until);
        yaml.set(base(id) + ".buff.name", displayName);
        save();
    }

    public long buffUntil(UUID id) {
        return yaml.getLong(base(id) + ".buff.until", 0L);
    }

    public String buffEffect(UUID id) {
        return yaml.getString(base(id) + ".buff.effect");
    }

    public int buffAmplifier(UUID id) {
        return yaml.getInt(base(id) + ".buff.amplifier", 0);
    }

    public String buffName(UUID id) {
        return yaml.getString(base(id) + ".buff.name", "");
    }

    // ---- Schnee-Anzeige pro Spieler ----

    public boolean snowEnabled(UUID id) {
        return yaml.getBoolean(base(id) + ".snow", true);
    }

    public void setSnowEnabled(UUID id, boolean enabled) {
        yaml.set(base(id) + ".snow", enabled);
        save();
    }

    // ---- Grinch-Spawnpunkt ----

    public void setGrinchSpawn(Location loc) {
        yaml.set("grinch-spawn.world", loc.getWorld().getName());
        yaml.set("grinch-spawn.x", loc.getX());
        yaml.set("grinch-spawn.y", loc.getY());
        yaml.set("grinch-spawn.z", loc.getZ());
        yaml.set("grinch-spawn.yaw", (double) loc.getYaw());
        save();
    }

    public Location grinchSpawn() {
        String worldName = yaml.getString("grinch-spawn.world");
        if (worldName == null) {
            return null;
        }
        World world = Bukkit.getWorld(worldName);
        if (world == null) {
            return null;
        }
        return new Location(world,
                yaml.getDouble("grinch-spawn.x"),
                yaml.getDouble("grinch-spawn.y"),
                yaml.getDouble("grinch-spawn.z"),
                (float) yaml.getDouble("grinch-spawn.yaw"),
                0f);
    }
}
