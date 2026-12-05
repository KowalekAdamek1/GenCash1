package pl.gencash.core.commands;

import org.bukkit.Bukkit;
import org.bukkit.block.Block;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import pl.gencash.core.GenCashPlugin;
import pl.gencash.core.data.BanEntry;
import pl.gencash.core.data.HiddenReward;
import pl.gencash.core.data.IslandData;
import pl.gencash.core.data.PlayerData;
import pl.gencash.core.managers.GeneratorManager;
import pl.gencash.core.managers.RankManager;

import java.util.UUID;

public class MainCommands implements CommandExecutor {
    private final GenCashPlugin plugin;

    public MainCommands(GenCashPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        String name = cmd.getName().toLowerCase();

        switch (name) {
            case "portfel" -> {
                if (!(sender instanceof Player p)) return true;
                plugin.getGuiManager().openPortfelGui(p);
                return true;
            }
            case "generatory" -> {
                if (!(sender instanceof Player p)) return true;
                plugin.getGuiManager().openGeneratoryGui(p);
                return true;
            }
            case "kasa" -> {
                if (!(sender instanceof Player p)) return true;
                PlayerData d = plugin.getDataManager().getData(p);
                p.sendMessage("§6§l[PORTFEL] §7Gotówka: §a" + String.format("%.2f", d.getCash()) + "$ §8| §7PLN: §e" + String.format("%.2f", d.getPln()) + " zł");
                return true;
            }
            case "pay" -> {
                if (!(sender instanceof Player p)) return true;
                if (args.length < 2) {
                    p.sendMessage("§eUżycie: /pay <gracz> <kwota>");
                    return true;
                }
                Player target = Bukkit.getPlayerExact(args[0]);
                if (target == null || target.equals(p)) {
                    p.sendMessage("§cNieprawidłowy gracz.");
                    return true;
                }
                double amount;
                try {
                    amount = Double.parseDouble(args[1]);
                } catch (NumberFormatException e) {
                    p.sendMessage("§cPodaj poprawną kwotę.");
                    return true;
                }
                if (amount <= 0) return true;
                PlayerData from = plugin.getDataManager().getData(p);
                if (!from.takeCash(amount)) {
                    p.sendMessage("§cNie masz tyle gotówki!");
                    return true;
                }
                plugin.getDataManager().getData(target).addCash(amount);
                p.sendMessage("§aPrzelałeś §f" + String.format("%.2f", amount) + "$ §adla §e" + target.getName() + "§a.");
                target.sendMessage("§aOtrzymałeś §f" + String.format("%.2f", amount) + "$ §aod §e" + p.getName() + "§a.");
                return true;
            }
            case "sellall" -> {
                if (!(sender instanceof Player p)) return true;
                PlayerData data = plugin.getDataManager().getData(p);
                RankManager.RankInfo rank = plugin.getRankManager().getRank(data.getRank());
                double total = 0.0;
                int itemsSold = 0;

                for (int i = 0; i < p.getInventory().getSize(); i++) {
                    ItemStack item = p.getInventory().getItem(i);
                    if (item == null) continue;
                    for (GeneratorManager.GenTier t : plugin.getGeneratorManager().getGenTiers().values()) {
                        if (item.getType() == t.drop()) {
                            total += item.getAmount() * t.sellValue() * rank.multiplier();
                            itemsSold += item.getAmount();
                            p.getInventory().setItem(i, null);
                            break;
                        }
                    }
                }
                if (itemsSold == 0) {
                    p.sendMessage("§cNie masz żadnych surowców z generatorów do sprzedania!");
                } else {
                    data.addCash(total);
                    p.sendMessage("§aSprzedano §f" + itemsSold + " §asZT. surowców za §6§l" + String.format("%.2f", total) + "$ §7(mnożnik x" + rank.multiplier() + ")!");
                }
                return true;
            }
            case "is" -> {
                if (!(sender instanceof Player p)) return true;
                if (args.length == 0) {
                    plugin.getGuiManager().openIslandGui(p);
                    return true;
                }
                IslandData is = plugin.getIslandManager().getIslandOf(p.getUniqueId());
                switch (args[0].toLowerCase()) {
                    case "stworz", "create" -> {
                        IslandData created = plugin.getIslandManager().createIsland(p);
                        p.teleport(created.getSpawnLocation());
                        p.sendMessage("§aTwoja wyspa jest gotowa!");
                    }
                    case "dom", "home", "tp" -> {
                        if (is == null) {
                            p.sendMessage("§cNie masz wyspy! Wpisz /is stworz");
                            return true;
                        }
                        p.teleport(is.getSpawnLocation());
                        p.sendMessage("§aPrzeteleportowano na wyspę.");
                    }
                    case "zapros", "invite" -> {
                        if (is == null || !is.getOwner().equals(p.getUniqueId()) || args.length < 2) {
                            p.sendMessage("§eUżycie: /is zapros <gracz>");
                            return true;
                        }
                        Player target = Bukkit.getPlayerExact(args[1]);
                        if (target == null) {
                            p.sendMessage("§cGracz offline.");
                            return true;
                        }
                        plugin.getIslandManager().getPendingInvites().put(target.getUniqueId(), p.getUniqueId());
                        p.sendMessage("§aWysłano zaproszenie na wyspę do §f" + target.getName() + "§a.");
                        target.sendMessage("§eGracz §f" + p.getName() + " §ezaprasza Cię na wyspę! Wpisz §a/is dolacz");
                    }
                    case "dolacz", "join" -> {
                        UUID inviter = plugin.getIslandManager().getPendingInvites().remove(p.getUniqueId());
                        if (inviter == null) {
                            p.sendMessage("§cNie masz żadnych zaproszeń.");
                            return true;
                        }
                        IslandData targetIs = plugin.getIslandManager().getIslandOf(inviter);
                        if (targetIs != null) {
                            targetIs.getMembers().add(p.getUniqueId());
                            plugin.getIslandManager().save();
                            p.teleport(targetIs.getSpawnLocation());
                            p.sendMessage("§aDołączyłeś do wyspy!");
                        }
                    }
                    case "usun", "delete" -> {
                        if (is == null || !is.getOwner().equals(p.getUniqueId())) {
                            p.sendMessage("§cTylko właściciel może usunąć wyspę.");
                            return true;
                        }
                        plugin.getIslandManager().deleteIsland(p.getUniqueId());
                        p.teleport(Bukkit.getWorlds().get(0).getSpawnLocation());
                        p.sendMessage("§cUsunięto wyspę.");
                    }
                    default -> plugin.getGuiManager().openIslandGui(p);
                }
                return true;
            }
            case "podloz" -> {
                if (!(sender instanceof Player p)) return true;
                if (args.length < 2) {
                    p.sendMessage("§eUżycie: /podloz <pln|kasa> <kwota> (patrz na blok!)");
                    return true;
                }
                Block targetBlock = p.getTargetBlockExact(6);
                if (targetBlock == null || targetBlock.getType().isAir()) {
                    p.sendMessage("§cMusisz patrzeć na blok w odległości do 6 kratek!");
                    return true;
                }
                String type = args[0].equalsIgnoreCase("pln") ? "PLN" : "CASH";
                double amount;
                try {
                    amount = Double.parseDouble(args[1]);
                } catch (NumberFormatException e) {
                    p.sendMessage("§cPodaj poprawną kwotę.");
                    return true;
                }
                String key = plugin.getDataManager().locKey(targetBlock.getWorld().getName(), targetBlock.getX(), targetBlock.getY(), targetBlock.getZ());
                plugin.getDataManager().getHiddenRewards().put(key, new HiddenReward(
                        targetBlock.getWorld().getName(),
                        targetBlock.getX(),
                        targetBlock.getY(),
                        targetBlock.getZ(),
                        type,
                        amount,
                        p.getName()
                ));
                p.sendMessage("§aPodłożono §e" + amount + " " + type + " §apod blokiem §f" + targetBlock.getType().name() + " §7(" + targetBlock.getX() + ", " + targetBlock.getY() + ", " + targetBlock.getZ() + ")!");
                return true;
            }
            case "ban" -> {
                if (args.length < 1) {
                    sender.sendMessage("§eUżycie: /ban <gracz> [powód]");
                    return true;
                }
                String targetName = args[0];
                String reason = args.length > 1 ? String.join(" ", java.util.Arrays.copyOfRange(args, 1, args.length)) : "Złamanie regulaminu GenCash";
                plugin.getDataManager().getBans().put(targetName.toLowerCase(), new BanEntry(targetName, reason, sender.getName(), -1L));
                Player online = Bukkit.getPlayerExact(targetName);
                if (online != null) {
                    online.kick(net.kyori.adventure.text.Component.text("§c§lZOSTAŁEŚ ZBANOWANY!
§7Powód: §f" + reason));
                }
                Bukkit.broadcast(net.kyori.adventure.text.Component.text("§c§l[BAN] §f" + targetName + " §7został zbanowany przez §e" + sender.getName() + " §7(" + reason + ")"));
                return true;
            }
            case "unban" -> {
                if (args.length < 1) {
                    sender.sendMessage("§eUżycie: /unban <gracz>");
                    return true;
                }
                if (plugin.getDataManager().getBans().remove(args[0].toLowerCase()) != null) {
                    sender.sendMessage("§aOdbanowano gracza §f" + args[0] + "§a.");
                } else {
                    sender.sendMessage("§cTen gracz nie ma bana.");
                }
                return true;
            }
            case "rangiadm" -> {
                if (!(sender instanceof Player p)) return true;
                if (args.length < 1) {
                    p.sendMessage("§eUżycie: /rangiadm <gracz> [ranga]");
                    return true;
                }
                Player target = Bukkit.getPlayerExact(args[0]);
                if (target == null) {
                    p.sendMessage("§cGracz musi być online.");
                    return true;
                }
                if (args.length >= 2) {
                    if (plugin.getRankManager().getAllRanks().containsKey(args[1].toLowerCase())) {
                        plugin.getRankManager().setPlayerRank(target.getUniqueId(), args[1].toLowerCase());
                        p.sendMessage("§aUstawiono rangę §e" + args[1].toUpperCase() + " §adla §f" + target.getName());
                    } else {
                        p.sendMessage("§cDostępne rangi: gracz, vip, svip, mvip, sponsor, admin");
                    }
                    return true;
                }
                plugin.getGuiManager().openAdminRanksGui(p, target);
                return true;
            }
            case "gencash" -> {
                if (args.length == 0) {
                    sender.sendMessage("§6§lGenCashCore Admin:");
                    sender.sendMessage("§e/gencash addpln <gracz> <kwota>");
                    sender.sendMessage("§e/gencash addkasa <gracz> <kwota>");
                    sender.sendMessage("§e/gencash givegen <gracz> <1-7>");
                    sender.sendMessage("§e/gencash givehoe <gracz> <1|3|5|7>");
                    sender.sendMessage("§e/gencash reload");
                    return true;
                }
                if (args[0].equalsIgnoreCase("reload")) {
                    plugin.reloadConfig();
                    plugin.getRankManager().reload();
                    plugin.getGeneratorManager().reload();
                    sender.sendMessage("§aPrzeładowano konfigurację GenCashCore!");
                    return true;
                }
                if (args.length >= 3) {
                    Player target = Bukkit.getPlayerExact(args[1]);
                    if (target == null) {
                        sender.sendMessage("§cGracz offline.");
                        return true;
                    }
                    double val = Double.parseDouble(args[2]);
                    PlayerData d = plugin.getDataManager().getData(target);
                    switch (args[0].toLowerCase()) {
                        case "addpln" -> {
                            d.addPln(val);
                            sender.sendMessage("§aDodano §e" + val + " PLN §adla " + target.getName());
                        }
                        case "addkasa" -> {
                            d.addCash(val);
                            sender.sendMessage("§aDodano §6" + val + "$ §adla " + target.getName());
                        }
                        case "givegen" -> {
                            ItemStack item = plugin.getGeneratorManager().createGeneratorItem((int) val);
                            if (item != null) target.getInventory().addItem(item);
                            sender.sendMessage("§aDano generator Lv." + (int) val + " dla " + target.getName());
                        }
                        case "givehoe" -> {
                            ItemStack item = plugin.getGeneratorManager().createHoeItem((int) val);
                            if (item != null) target.getInventory().addItem(item);
                            sender.sendMessage("§aDano motykę " + (int) val + "x" + (int) val + " dla " + target.getName());
                        }
                    }
                }
                return true;
            }
        }
        return true;
    }
}
