package pl.gencash.core.managers;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import pl.gencash.core.GenCashPlugin;
import pl.gencash.core.data.IslandData;
import pl.gencash.core.data.PlayerData;

import java.util.ArrayList;
import java.util.List;

public class GuiManager {
    private final GenCashPlugin plugin;

    public GuiManager(GenCashPlugin plugin) {
        this.plugin = plugin;
    }

    public void openPortfelGui(Player p) {
        PlayerData data = plugin.getDataManager().getData(p);
        Inventory inv = Bukkit.createInventory(null, 45, "§6§lPORTFEL & RANGI GENCASH");
        fillGlass(inv);

        // Info o stanie konta
        inv.setItem(4, makeItem(Material.GOLD_INGOT, 3001, "§6§lTWÓJ PORTFEL", List.of(
                "§7Saldo PLN: §a§l" + String.format("%.2f", data.getPln()) + " PLN",
                "§7Gotówka ($): §e" + String.format("%.2f", data.getCash()) + "$",
                "§7Aktualna ranga: " + plugin.getRankManager().getRank(data.getRank()).prefix()
        )));

        // Rangi do kupienia za PLN
        int[] slots = {19, 20, 21, 22, 23};
        String[] order = {"vip", "svip", "mvip", "sponsor"};
        Material[] mats = {Material.GOLD_BLOCK, Material.DIAMOND_BLOCK, Material.EMERALD_BLOCK, Material.NETHERITE_BLOCK};

        for (int i = 0; i < order.length; i++) {
            RankManager.RankInfo r = plugin.getRankManager().getRank(order[i]);
            if (r == null) continue;
            boolean owned = data.getRank().equalsIgnoreCase(r.id());
            List<String> lore = new ArrayList<>();
            lore.add("§7Cena: §a" + String.format("%.2f", r.pricePln()) + " PLN");
            lore.add("§7Limit generatorów: §f" + r.maxGens());
            lore.add("§7Mnożnik zarobku: §6x" + r.multiplier());
            lore.add("§7Maks. motyka: §b" + r.hoeSize() + "x" + r.hoeSize());
            lore.add("");
            lore.add(owned ? "§a✔ POSIADASZ TĘ RANGĘ" : "§eKliknij LPM, aby kupić za PLN!");
            inv.setItem(slots[i], makeItem(mats[i], 3100 + i, r.prefix(), lore));
        }

        // Wymiana 10 PLN -> 25 000$
        inv.setItem(25, makeItem(Material.EMERALD, 3002, "§a§lWYMIANA: 10 PLN -> 25,000$", List.of(
                "§7Zamień środki z portfela PLN",
                "§7na gotówkę serwerową ($).",
                "§eKliknij, aby wymienić!"
        )));

        // Sklep z motykami za PLN
        inv.setItem(40, makeItem(Material.NETHERITE_HOE, 2007, "§d§lBOSKA MOTYKA 7x7 (15 PLN)", List.of(
                "§7Kopie obszar 7x7 naraz!",
                "§7Mnożnik: §6x2.5",
                "§eKliknij, aby kupić za 15.00 PLN"
        )));

        p.openInventory(inv);
    }

    public void openGeneratoryGui(Player p) {
        PlayerData data = plugin.getDataManager().getData(p);
        RankManager.RankInfo rank = plugin.getRankManager().getRank(data.getRank());
        int current = plugin.getGeneratorManager().countPlayerGens(p.getUniqueId());

        Inventory inv = Bukkit.createInventory(null, 45, "§2§lSKLEP GENERATORÓW & MOTYK");
        fillGlass(inv);

        inv.setItem(4, makeItem(Material.BEACON, 3003, "§e§lTWOJE LIMITY", List.of(
                "§7Postawione generatory: §f" + current + " / " + rank.maxGens(),
                "§7Twoja gotówka: §a" + String.format("%.2f", data.getCash()) + "$"
        )));

        int slot = 10;
        for (int lvl = 1; lvl <= 7; lvl++) {
            GeneratorManager.GenTier t = plugin.getGeneratorManager().getGenTiers().get(lvl);
            if (t == null) continue;
            inv.setItem(slot++, makeItem(t.block(), t.customModelData(), t.name(), List.of(
                    "§7Koszt zakupu: §a" + String.format("%.2f", t.price()) + "$",
                    "§7Wartość 1 wykopania: §e" + String.format("%.2f", t.sellValue()) + "$",
                    "§7Czas regeneracji: §f" + (t.regenTicks() / 20.0) + "s",
                    "§eKliknij LPM, aby kupić!"
            )));
        }

        int hSlot = 29;
        for (int size : new int[]{1, 3, 5, 7}) {
            GeneratorManager.HoeTier h = plugin.getGeneratorManager().getHoeTiers().get(size);
            if (h == null) continue;
            inv.setItem(hSlot++, makeItem(Material.NETHERITE_HOE, h.customModelData(), h.name(), List.of(
                    "§7Koszt zakupu: §a" + String.format("%.2f", h.price()) + "$",
                    "§7Obszar: §b" + h.size() + "x" + h.size(),
                    "§7Mnożnik: §6x" + h.multiplier(),
                    "§eKliknij LPM, aby kupić!"
            )));
        }

        inv.setItem(40, makeItem(Material.CHEST, 3004, "§a§lSPRZEDAJ SUROWCE (/sellall)", List.of(
                "§7Kliknij, aby sprzedać wszystkie",
                "§7wykopane surowce z ekwipunku!"
        )));

        p.openInventory(inv);
    }

    public void openIslandGui(Player p) {
        IslandData is = plugin.getIslandManager().getIslandOf(p.getUniqueId());
        Inventory inv = Bukkit.createInventory(null, 27, "§b§lPANEL WYSPY GENCASH");
        fillGlass(inv);

        if (is == null) {
            inv.setItem(13, makeItem(Material.GRASS_BLOCK, 3005, "§a§lSTWÓRZ SWOJĄ WYSPĘ", List.of(
                    "§7Nie masz jeszcze wyspy!",
                    "§eKliknij, aby założyć wyspę GenCash."
            )));
        } else {
            inv.setItem(11, makeItem(Material.ENDER_PEARL, 3006, "§a§lTELEPORT NA WYSPĘ", List.of(
                    "§7Przenieś się na swoją wyspę."
            )));
            inv.setItem(13, makeItem(Material.EXPERIENCE_BOTTLE, 3007, "§6§lPOWIĘKSZ GRANICĘ WYSPY", List.of(
                    "§7Aktualny promień: §f" + is.getRadius() + " kratek",
                    "§7Koszt (+5 kratek): §a10,000$",
                    "§eKliknij, aby ulepszyć!"
            )));
            inv.setItem(15, makeItem(Material.FEATHER, 3008, "§b§lLATANIE NA WYSPIE (VIP+)", List.of(
                    "§7Przełącz tryb latania na swojej wyspie."
            )));
        }
        p.openInventory(inv);
    }

    public void openAdminRanksGui(Player admin, Player target) {
        PlayerData data = plugin.getDataManager().getData(target);
        Inventory inv = Bukkit.createInventory(null, 27, "§c§lRANGI ADM: " + target.getName());
        fillGlass(inv);

        String[] all = {"gracz", "vip", "svip", "mvip", "sponsor", "admin"};
        Material[] mats = {Material.STONE, Material.GOLD_INGOT, Material.DIAMOND, Material.EMERALD, Material.NETHERITE_INGOT, Material.REDSTONE_BLOCK};

        for (int i = 0; i < all.length; i++) {
            RankManager.RankInfo r = plugin.getRankManager().getRank(all[i]);
            boolean active = data.getRank().equalsIgnoreCase(all[i]);
            inv.setItem(10 + i, makeItem(mats[i], 3200 + i, r.prefix(), List.of(
                    "§7Kliknij, aby nadać rangę graczowi §f" + target.getName(),
                    active ? "§a✔ AKTUALNIE AKTYWNA" : "§eKliknij LPM"
            )));
        }
        admin.openInventory(inv);
    }

    private void fillGlass(Inventory inv) {
        ItemStack glass = makeItem(Material.GRAY_STAINED_GLASS_PANE, 0, " ", List.of());
        for (int i = 0; i < inv.getSize(); i++) inv.setItem(i, glass);
    }

    private ItemStack makeItem(Material mat, int cmd, String name, List<String> lore) {
        ItemStack item = new ItemStack(mat);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName(name);
        if (cmd > 0) meta.setCustomModelData(cmd);
        if (!lore.isEmpty()) meta.setLore(lore);
        item.setItemMeta(meta);
        return item;
    }
}
