package pl.gencash.core.listeners;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;
import pl.gencash.core.GenCashPlugin;
import pl.gencash.core.data.IslandData;
import pl.gencash.core.data.PlayerData;
import pl.gencash.core.managers.GeneratorManager;
import pl.gencash.core.managers.RankManager;

public class GuiListener implements Listener {
    private final GenCashPlugin plugin;

    public GuiListener(GenCashPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onClick(InventoryClickEvent e) {
        if (!(e.getWhoClicked() instanceof Player p)) return;
        String title = e.getView().getTitle();
        if (!title.startsWith("§6§lPORTFEL") &&
            !title.startsWith("§2§lSKLEP GENERATORÓW") &&
            !title.startsWith("§b§lPANEL WYSPY") &&
            !title.startsWith("§c§lRANGI ADM:")) {
            return;
        }

        e.setCancelled(true);
        ItemStack clicked = e.getCurrentItem();
        if (clicked == null || clicked.getType() == Material.AIR || clicked.getType() == Material.GRAY_STAINED_GLASS_PANE) return;

        PlayerData data = plugin.getDataManager().getData(p);
        int slot = e.getRawSlot();

        // 1. PORTFEL GUI
        if (title.startsWith("§6§lPORTFEL")) {
            String rankToBuy = switch (slot) {
                case 19 -> "vip";
                case 20 -> "svip";
                case 21 -> "mvip";
                case 22 -> "sponsor";
                default -> null;
            };
            if (rankToBuy != null) {
                RankManager.RankInfo r = plugin.getRankManager().getRank(rankToBuy);
                if (data.getRank().equalsIgnoreCase(rankToBuy)) {
                    p.sendMessage("§cPosiadasz już tę rangę!");
                    return;
                }
                if (!data.takePln(r.pricePln())) {
                    p.sendMessage("§cNie masz wystarczająco PLN w portfelu! Brakuje: §e" + String.format("%.2f", r.pricePln() - data.getPln()) + " PLN");
                    return;
                }
                plugin.getRankManager().setPlayerRank(p.getUniqueId(), rankToBuy);
                p.playSound(p.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1f, 1f);
                Bukkit.broadcast(net.kyori.adventure.text.Component.text("§6§l[SKLEP] §f" + p.getName() + " §ezakupił rangę " + r.prefix() + "§ew /portfel!"));
                plugin.getGuiManager().openPortfelGui(p);
                return;
            }
            if (slot == 25) {
                if (!data.takePln(10.0)) {
                    p.sendMessage("§cPotrzebujesz minimum 10.00 PLN!");
                    return;
                }
                data.addCash(25000.0);
                p.sendMessage("§aWymieniono §f10.00 PLN §ana §625,000$§a!");
                plugin.getGuiManager().openPortfelGui(p);
                return;
            }
            if (slot == 40) {
                if (!data.takePln(15.0)) {
                    p.sendMessage("§cPotrzebujesz 15.00 PLN na Boską Motykę 7x7!");
                    return;
                }
                p.getInventory().addItem(plugin.getGeneratorManager().createHoeItem(7));
                p.sendMessage("§aZakupiono §d§lBOSKĄ MOTYKĘ 7x7§a!");
                plugin.getGuiManager().openPortfelGui(p);
            }
        }

        // 2. GENERATORY GUI
        if (title.startsWith("§2§lSKLEP GENERATORÓW")) {
            if (slot >= 10 && slot <= 16) {
                int lvl = slot - 9;
                GeneratorManager.GenTier t = plugin.getGeneratorManager().getGenTiers().get(lvl);
                if (t == null) return;
                if (!data.takeCash(t.price())) {
                    p.sendMessage("§cNie stać Cię na ten generator! Koszt: §e" + String.format("%.2f", t.price()) + "$");
                    return;
                }
                p.getInventory().addItem(plugin.getGeneratorManager().createGeneratorItem(lvl));
                p.sendMessage("§aZakupiono " + t.name() + "§a!");
                plugin.getGuiManager().openGeneratoryGui(p);
                return;
            }
            int hoeSize = switch (slot) {
                case 29 -> 1;
                case 30 -> 3;
                case 31 -> 5;
                case 32 -> 7;
                default -> -1;
            };
            if (hoeSize != -1) {
                GeneratorManager.HoeTier h = plugin.getGeneratorManager().getHoeTiers().get(hoeSize);
                if (!data.takeCash(h.price())) {
                    p.sendMessage("§cZa mało gotówki ($)! Koszt: §e" + String.format("%.2f", h.price()) + "$");
                    return;
                }
                p.getInventory().addItem(plugin.getGeneratorManager().createHoeItem(hoeSize));
                p.sendMessage("§aZakupiono " + h.name() + "§a!");
                plugin.getGuiManager().openGeneratoryGui(p);
                return;
            }
            if (slot == 40) {
                p.closeInventory();
                p.performCommand("sellall");
            }
        }

        // 3. WYSPA GUI
        if (title.startsWith("§b§lPANEL WYSPY")) {
            IslandData is = plugin.getIslandManager().getIslandOf(p.getUniqueId());
            if (is == null && slot == 13) {
                IslandData created = plugin.getIslandManager().createIsland(p);
                p.teleport(created.getSpawnLocation());
                p.sendMessage("§aStworzono Twoją wyspę GenCash!");
                p.closeInventory();
                return;
            }
            if (is != null) {
                if (slot == 11) {
                    p.teleport(is.getSpawnLocation());
                    p.sendMessage("§aPrzeteleportowano na wyspę.");
                    p.closeInventory();
                } else if (slot == 13) {
                    int max = plugin.getConfig().getInt("settings.island-max-radius", 75);
                    if (is.getRadius() >= max) {
                        p.sendMessage("§cOsiągnięto maksymalny rozmiar wyspy!");
                        return;
                    }
                    if (!data.takeCash(10000.0)) {
                        p.sendMessage("§cPotrzebujesz 10,000$, aby powiększyć wyspę!");
                        return;
                    }
                    is.setRadius(is.getRadius() + 5);
                    plugin.getIslandManager().save();
                    p.sendMessage("§aPowiększono promień wyspy do §f" + is.getRadius() + " kratek§a!");
                    plugin.getGuiManager().openIslandGui(p);
                } else if (slot == 15) {
                    if (!p.hasPermission("gencash.fly.island")) {
                        p.sendMessage("§cLatanie na wyspie wymaga rangi VIP lub wyższej!");
                        return;
                    }
                    boolean next = !p.getAllowFlight();
                    p.setAllowFlight(next);
                    p.setFlying(next);
                    p.sendMessage("§bLatanie na wyspie: " + (next ? "§aWŁĄCZONE" : "§cWYŁĄCZONE"));
                }
            }
        }

        // 4. RANGI ADM GUI
        if (title.startsWith("§c§lRANGI ADM:")) {
            String targetName = title.replace("§c§lRANGI ADM: ", "");
            Player target = Bukkit.getPlayerExact(targetName);
            if (target == null) {
                p.sendMessage("§cGracz wyszedł z serwera.");
                p.closeInventory();
                return;
            }
            String[] all = {"gracz", "vip", "svip", "mvip", "sponsor", "admin"};
            int idx = slot - 10;
            if (idx >= 0 && idx < all.length) {
                plugin.getRankManager().setPlayerRank(target.getUniqueId(), all[idx]);
                p.sendMessage("§aNadano rangę §e" + all[idx].toUpperCase() + " §agraczowi §f" + target.getName() + "§a!");
                target.sendMessage("§aTwoja ranga została zmieniona na: " + plugin.getRankManager().getRank(all[idx]).prefix());
                plugin.getGuiManager().openAdminRanksGui(p, target);
            }
        }
    }
}
