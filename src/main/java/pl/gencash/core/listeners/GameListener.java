package pl.gencash.core.listeners;

import io.papermc.paper.event.player.AsyncChatEvent;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.player.AsyncPlayerPreLoginEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import pl.gencash.core.GenCashPlugin;
import pl.gencash.core.data.BanEntry;
import pl.gencash.core.data.HiddenReward;
import pl.gencash.core.data.IslandData;
import pl.gencash.core.data.PlayerData;
import pl.gencash.core.managers.GeneratorManager;
import pl.gencash.core.managers.RankManager;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public class GameListener implements Listener {
    private final GenCashPlugin plugin;
    private final Set<UUID> busy = new HashSet<>();

    public GameListener(GenCashPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onPreLogin(AsyncPlayerPreLoginEvent e) {
        BanEntry ban = plugin.getDataManager().getBans().get(e.getName().toLowerCase());
        if (ban != null && !ban.isExpired()) {
            e.disallow(AsyncPlayerPreLoginEvent.Result.KICK_BANNED,
                    net.kyori.adventure.text.Component.text(
                            "§c§lZOSTAŁEŚ ZBANOWANY NA SERWERZE GENCASH!

" +
                            "§7Powód: §f" + ban.reason() + "
" +
                            "§7Admin: §e" + ban.adminName()
                    ));
        }
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent e) {
        Player p = e.getPlayer();
        plugin.getDataManager().getData(p);
        plugin.getRankManager().applyPermissions(p);
        plugin.getScoreboardManager().update(p);

        String url = plugin.getConfig().getString("settings.resource-pack-url", "");
        String sha = plugin.getConfig().getString("settings.resource-pack-sha1", "");
        if (url != null && !url.isEmpty()) {
            p.setResourcePack(url, sha);
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent e) {
        plugin.getRankManager().removeAttachment(e.getPlayer());
    }

    @EventHandler
    public void onChat(AsyncChatEvent e) {
        Player p = e.getPlayer();
        PlayerData data = plugin.getDataManager().getData(p);
        RankManager.RankInfo rank = plugin.getRankManager().getRank(data.getRank());
        String msg = PlainTextComponentSerializer.plainText().serialize(e.message());
        e.renderer((source, displayName, message, viewer) ->
                net.kyori.adventure.text.Component.text(rank.prefix() + p.getName() + " §8» §f" + msg));
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onPlace(BlockPlaceEvent e) {
        Player p = e.getPlayer();
        Block block = e.getBlockPlaced();

        // Ochrona wysp
        IslandData is = plugin.getIslandManager().getIslandAt(block.getLocation());
        if (is != null && !is.isMember(p.getUniqueId()) && !p.hasPermission("gencash.admin")) {
            e.setCancelled(true);
            p.sendMessage("§cNie możesz budować na cudzej wyspie!");
            return;
        }

        ItemStack hand = e.getItemInHand();
        if (!hand.hasItemMeta()) return;
        Integer lvl = hand.getItemMeta().getPersistentDataContainer().get(plugin.getGeneratorManager().getGenKey(), PersistentDataType.INTEGER);
        if (lvl == null) return;

        PlayerData data = plugin.getDataManager().getData(p);
        RankManager.RankInfo rank = plugin.getRankManager().getRank(data.getRank());
        int current = plugin.getGeneratorManager().countPlayerGens(p.getUniqueId());
        if (current >= rank.maxGens() && !p.hasPermission("gencash.admin")) {
            e.setCancelled(true);
            p.sendMessage("§cOsiągnąłeś limit generatorów dla swojej rangi (" + rank.maxGens() + ")!");
            return;
        }

        String key = plugin.getGeneratorManager().keyOf(block.getLocation());
        plugin.getGeneratorManager().getPlacedGens().put(key, new GeneratorManager.PlacedGen(block.getLocation(), p.getUniqueId(), lvl));
        p.sendMessage("§aPostawiono generator Lv." + lvl + " (" + (current + 1) + "/" + rank.maxGens() + ")!");
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onBreak(BlockBreakEvent e) {
        Player p = e.getPlayer();
        Block block = e.getBlock();

        // 1. Sprawdź ukrytą nagrodę z /podloz
        String rKey = plugin.getDataManager().locKey(block.getWorld().getName(), block.getX(), block.getY(), block.getZ());
        HiddenReward reward = plugin.getDataManager().getHiddenRewards().remove(rKey);
        if (reward != null) {
            PlayerData data = plugin.getDataManager().getData(p);
            if (reward.type().equalsIgnoreCase("PLN")) {
                data.addPln(reward.amount());
                Bukkit.broadcast(net.kyori.adventure.text.Component.text(
                        "§6§l[GENCASH] §eGracz §f" + p.getName() + " §ewykopał podłożone §a§l" + String.format("%.2f", reward.amount()) + " PLN§e!"));
            } else {
                data.addCash(reward.amount());
                p.sendMessage("§aZnalazłeś ukrytą nagrodę: §6" + String.format("%.2f", reward.amount()) + "$§a!");
            }
            p.playSound(p.getLocation(), Sound.UI_TOAST_CHALLENGE_COMPLETE, 1f, 1.2f);
        }

        // 2. Ochrona wyspy
        IslandData is = plugin.getIslandManager().getIslandAt(block.getLocation());
        if (is != null && !is.isMember(p.getUniqueId()) && !p.hasPermission("gencash.admin")) {
            e.setCancelled(true);
            p.sendMessage("§cNie możesz kopać na cudzej wyspie!");
            return;
        }

        // 3. Obsługa generatorów + motyk obszarowych
        String gKey = plugin.getGeneratorManager().keyOf(block.getLocation());
        GeneratorManager.PlacedGen placed = plugin.getGeneratorManager().getPlacedGens().get(gKey);
        if (placed == null) return;

        // Kucanie + pustą ręką lub kilofem = zabranie generatora do EQ
        if (p.isSneaking() && (placed.owner().equals(p.getUniqueId()) || p.hasPermission("gencash.admin"))) {
            e.setDropItems(false);
            plugin.getGeneratorManager().getPlacedGens().remove(gKey);
            ItemStack genItem = plugin.getGeneratorManager().createGeneratorItem(placed.level());
            if (genItem != null) p.getInventory().addItem(genItem);
            p.sendMessage("§ePodniesiono generator Lv." + placed.level() + ".");
            return;
        }

        e.setCancelled(true);
        ItemStack tool = p.getInventory().getItemInMainHand();
        int hoeSize = 1;
        double hoeMult = 1.0;

        if (tool.hasItemMeta()) {
            Integer s = tool.getItemMeta().getPersistentDataContainer().get(plugin.getGeneratorManager().getHoeKey(), PersistentDataType.INTEGER);
            if (s != null) {
                hoeSize = s;
                GeneratorManager.HoeTier ht = plugin.getGeneratorManager().getHoeTiers().get(s);
                if (ht != null) hoeMult = ht.multiplier();
            }
        }

        harvestGen(p, block, placed, hoeMult);

        if (hoeSize > 1 && !busy.contains(p.getUniqueId())) {
            BlockFace face = p.getTargetBlockFace(6);
            if (face == null) face = BlockFace.UP;
            int r = hoeSize / 2;
            busy.add(p.getUniqueId());
            try {
                for (int a = -r; a <= r; a++) {
                    for (int b = -r; b <= r; b++) {
                        if (a == 0 && b == 0) continue;
                        Block rel = switch (face) {
                            case UP, DOWN -> block.getRelative(a, 0, b);
                            case NORTH, SOUTH -> block.getRelative(a, b, 0);
                            default -> block.getRelative(0, b, a);
                        };
                        GeneratorManager.PlacedGen relGen = plugin.getGeneratorManager().getPlacedGens().get(plugin.getGeneratorManager().keyOf(rel.getLocation()));
                        if (relGen != null && rel.getType() != Material.BEDROCK) {
                            harvestGen(p, rel, relGen, hoeMult);
                        }
                    }
                }
            } finally {
                busy.remove(p.getUniqueId());
            }
        }
    }

    private void harvestGen(Player p, Block block, GeneratorManager.PlacedGen placed, double hoeMult) {
        if (block.getType() == Material.BEDROCK) return;
        GeneratorManager.GenTier tier = plugin.getGeneratorManager().getGenTiers().get(placed.level());
        if (tier == null) return;

        PlayerData data = plugin.getDataManager().getData(p);
        RankManager.RankInfo rank = plugin.getRankManager().getRank(data.getRank());
        data.addBlocksMined(1);

        if (p.hasPermission("gencash.autosell")) {
            double earned = tier.sellValue() * rank.multiplier() * hoeMult;
            data.addCash(earned);
            p.sendActionBar(net.kyori.adventure.text.Component.text("§a+ " + String.format("%.2f", earned) + "$ §7(AutoSell x" + String.format("%.2f", rank.multiplier() * hoeMult) + ")"));
        } else {
            p.getInventory().addItem(new ItemStack(tier.drop(), 1));
        }

        plugin.getGeneratorManager().scheduleRegen(block, tier);
    }
}
