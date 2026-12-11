package de.atlas.advent;

import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** /advent - Kalender öffnen, Schnee umschalten und Admin-Werkzeuge. */
public final class AdventCommand implements CommandExecutor, TabCompleter {

    private static final String ADMIN = "atlasadvent.admin";
    private final AtlasAdvent plugin;

    public AdventCommand(AtlasAdvent plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 0) {
            if (sender instanceof Player player) {
                if (!plugin.clock().isActive()) {
                    player.sendMessage(Util.msg("<gray>Der Adventskalender ist gerade nicht aktiv."));
                    return true;
                }
                plugin.menu().open(player);
            } else {
                sender.sendMessage("Nur Spieler können den Kalender öffnen.");
            }
            return true;
        }

        String sub = args[0].toLowerCase(Locale.ROOT);
        switch (sub) {
            case "schnee" -> toggleSnow(sender);
            case "reload", "give", "fakedate", "reset" -> admin(sender, sub, args);
            default -> sender.sendMessage(Util.msg("Unbekannter Befehl. Öffne den Kalender mit <yellow>/advent<gray>."));
        }
        return true;
    }

    private void toggleSnow(CommandSender sender) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("Nur Spieler können das umschalten.");
            return;
        }
        boolean now = !plugin.data().snowEnabled(player.getUniqueId());
        plugin.data().setSnowEnabled(player.getUniqueId(), now);
        player.sendMessage(Util.msg(now ? "<green>Schnee-Anzeige an." : "<yellow>Schnee-Anzeige aus."));
    }

    private void admin(CommandSender sender, String sub, String[] args) {
        if (!sender.hasPermission(ADMIN)) {
            sender.sendMessage(Util.msg("<red>Dafür hast du keine Berechtigung."));
            return;
        }
        switch (sub) {
            case "reload" -> {
                plugin.reloadConfig();
                plugin.data().load();
                sender.sendMessage(Util.msg("<green>Konfiguration neu geladen."));
            }
            case "give" -> {
                if (args.length < 2) {
                    sender.sendMessage(Util.msg("<yellow>/advent give <item> [Spieler] <gray>- Items: "
                            + String.join(", ", CustomItems.IDS)));
                    return;
                }
                ItemStack stack = plugin.items().create(args[1].toLowerCase(Locale.ROOT), 1);
                if (stack == null) {
                    sender.sendMessage(Util.msg("<red>Unbekanntes Item. <gray>Verfügbar: "
                            + String.join(", ", CustomItems.IDS)));
                    return;
                }
                Player target = args.length > 2 ? Bukkit.getPlayerExact(args[2])
                        : (sender instanceof Player self ? self : null);
                if (target == null) {
                    sender.sendMessage(Util.msg("<red>Spieler nicht gefunden."));
                    return;
                }
                Util.give(target, stack);
                sender.sendMessage(Util.msg("<green>Item an " + target.getName() + " gegeben."));
            }
            case "fakedate" -> {
                if (args.length < 2) {
                    sender.sendMessage(Util.msg("<yellow>/advent fakedate <1-31|off> <gray>- Testdatum im Dezember"));
                    return;
                }
                if (args[1].equalsIgnoreCase("off")) {
                    plugin.clock().setFake(null);
                    sender.sendMessage(Util.msg("<green>Testdatum aus - echtes Datum aktiv."));
                    return;
                }
                try {
                    int day = Integer.parseInt(args[1]);
                    plugin.clock().setFake(LocalDate.of(plugin.clock().year(), 12, day));
                    sender.sendMessage(Util.msg("<green>Testdatum: <white>" + day + ". Dezember. <gray>"
                            + "Gilt bis zum Neustart oder <yellow>/advent fakedate off<gray>."));
                } catch (Exception ex) {
                    sender.sendMessage(Util.msg("<red>Bitte eine Zahl von 1 bis 31 angeben."));
                }
            }
            case "reset" -> {
                Player target = args.length > 1 ? Bukkit.getPlayerExact(args[1])
                        : (sender instanceof Player self ? self : null);
                if (target == null) {
                    sender.sendMessage(Util.msg("<red>Spieler nicht gefunden."));
                    return;
                }
                plugin.data().clear(target.getUniqueId());
                sender.sendMessage(Util.msg("<green>Türchen von " + target.getName() + " zurückgesetzt."));
            }
            default -> {
            }
        }
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        List<String> out = new ArrayList<>();
        boolean admin = sender.hasPermission(ADMIN);
        if (args.length == 1) {
            out.add("schnee");
            if (admin) {
                out.addAll(List.of("reload", "give", "fakedate", "reset"));
            }
        } else if (args.length == 2 && admin) {
            switch (args[0].toLowerCase(Locale.ROOT)) {
                case "give" -> out.addAll(CustomItems.IDS);
                case "fakedate" -> out.addAll(List.of("off", "24"));
                case "reset" -> Bukkit.getOnlinePlayers().forEach(p -> out.add(p.getName()));
                default -> {
                }
            }
        } else if (args.length == 3 && admin && args[0].equalsIgnoreCase("give")) {
            Bukkit.getOnlinePlayers().forEach(p -> out.add(p.getName()));
        }
        String typed = args[args.length - 1].toLowerCase(Locale.ROOT);
        out.removeIf(s -> !s.toLowerCase(Locale.ROOT).startsWith(typed));
        return out;
    }
}
