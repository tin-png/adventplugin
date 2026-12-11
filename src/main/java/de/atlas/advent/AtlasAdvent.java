package de.atlas.advent;

import org.bukkit.command.CommandExecutor;
import org.bukkit.command.PluginCommand;
import org.bukkit.command.TabCompleter;
import org.bukkit.plugin.PluginManager;
import org.bukkit.plugin.java.JavaPlugin;

/** Atlas-Weihnachtsevent: Adventskalender, Grinch-Boss, Custom-Items, Schnee. */
public final class AtlasAdvent extends JavaPlugin {

    private EventClock clock;
    private PlayerData data;
    private CustomItems items;
    private BuffService buffs;
    private AdventMenu menu;
    private GrinchManager grinch;
    private AtmosphereManager atmosphere;

    @Override
    public void onEnable() {
        saveDefaultConfig();

        clock = new EventClock(this);
        data = new PlayerData(this);
        items = new CustomItems(this);
        buffs = new BuffService(this);
        menu = new AdventMenu(this);
        grinch = new GrinchManager(this);
        atmosphere = new AtmosphereManager(this);

        PluginManager pm = getServer().getPluginManager();
        pm.registerEvents(menu, this);
        pm.registerEvents(new ItemListener(this), this);
        pm.registerEvents(grinch, this);
        pm.registerEvents(atmosphere, this);

        AdventCommand adventCommand = new AdventCommand(this);
        bind("advent", adventCommand, adventCommand);
        GrinchCommand grinchCommand = new GrinchCommand(this);
        bind("grinch", grinchCommand, grinchCommand);

        buffs.start();
        grinch.startScheduler();
        atmosphere.start();

        getLogger().info("AtlasAdvent aktiv - frohe Weihnachten!");
    }

    @Override
    public void onDisable() {
        if (grinch != null) {
            grinch.shutdown();
        }
        if (data != null) {
            data.save();
        }
    }

    private void bind(String name, CommandExecutor executor, TabCompleter completer) {
        PluginCommand command = getCommand(name);
        if (command == null) {
            getLogger().severe("Befehl fehlt in plugin.yml: " + name);
            return;
        }
        command.setExecutor(executor);
        command.setTabCompleter(completer);
    }

    public EventClock clock() {
        return clock;
    }

    public PlayerData data() {
        return data;
    }

    public CustomItems items() {
        return items;
    }

    public BuffService buffs() {
        return buffs;
    }

    public AdventMenu menu() {
        return menu;
    }

    public GrinchManager grinch() {
        return grinch;
    }
}
