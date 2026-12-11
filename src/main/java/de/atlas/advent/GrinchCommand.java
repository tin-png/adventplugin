package de.atlas.advent;

import org.bukkit.Location;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** /grinch - Boss verwalten (nur Admins). */
public final class GrinchCommand implements CommandExecutor, TabCompleter {

    private final AtlasAdvent plugin;

    public GrinchCommand(AtlasAdvent plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission("atlasadvent.admin")) {
            sender.sendMessage(Util.msg("<red>Dafür hast du keine Berechtigung."));
            return true;
        }
        GrinchManager grinch = plugin.grinch();
        String sub = args.length == 0 ? "status" : args[0].toLowerCase(Locale.ROOT);

        switch (sub) {
            case "start" -> {
                Location where = null;
                if (args.length > 1 && args[1].equalsIgnoreCase("here") && sender instanceof Player player) {
                    where = player.getLocation();
                }
                if (where == null) {
                    where = grinch.spawnLocation();
                }
                if (grinch.start(where)) {
                    sender.sendMessage(Util.msg("<green>Der Grinch ist los!"));
                } else {
                    sender.sendMessage(Util.msg("<red>Der Grinch läuft bereits."));
                }
            }
            case "stop" -> {
                if (grinch.stop()) {
                    sender.sendMessage(Util.msg("<green>Grinch beendet."));
                } else {
                    sender.sendMessage(Util.msg("<gray>Gerade ist kein Grinch aktiv."));
                }
            }
            case "setspawn" -> {
                if (sender instanceof Player player) {
                    plugin.data().setGrinchSpawn(player.getLocation());
                    sender.sendMessage(Util.msg("<green>Grinch-Spawnpunkt gesetzt."));
                } else {
                    sender.sendMessage("Nur Spieler können den Spawnpunkt setzen.");
                }
            }
            case "status" -> sender.sendMessage(Util.msg(grinch.isRunning()
                    ? "<green>Der Grinch ist gerade aktiv."
                    : "<gray>Kein Grinch aktiv. <yellow>/grinch start <gray>startet ihn."));
            default -> sender.sendMessage(Util.msg("<yellow>/grinch <start [here]|stop|setspawn|status>"));
        }
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        List<String> out = new ArrayList<>();
        if (!sender.hasPermission("atlasadvent.admin")) {
            return out;
        }
        if (args.length == 1) {
            out.addAll(List.of("start", "stop", "setspawn", "status"));
        } else if (args.length == 2 && args[0].equalsIgnoreCase("start")) {
            out.add("here");
        }
        String typed = args[args.length - 1].toLowerCase(Locale.ROOT);
        out.removeIf(s -> !s.startsWith(typed));
        return out;
    }
}
