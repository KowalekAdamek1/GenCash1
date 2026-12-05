package pl.gencash.core.managers;

import org.bukkit.Bukkit;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.permissions.PermissionAttachment;
import pl.gencash.core.GenCashPlugin;
import pl.gencash.core.data.PlayerData;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class RankManager {

    public record RankInfo(
            String id,
            String prefix,
            double pricePln,
            int maxGens,
            double multiplier,
            int hoeSize,
            List<String> permissions
    ) {}

    private final GenCashPlugin plugin;
    private final Map<String, RankInfo> ranks = new HashMap<>();
    private final Map<UUID, PermissionAttachment> attachments = new HashMap<>();

    public RankManager(GenCashPlugin plugin) {
        this.plugin = plugin;
        reload();
    }

    public void reload() {
        ranks.clear();
        ConfigurationSection sec = plugin.getConfig().getConfigurationSection("ranks");
        if (sec == null) return;
        for (String id : sec.getKeys(false)) {
            ConfigurationSection r = sec.getConfigurationSection(id);
            if (r == null) continue;
            ranks.put(id.toLowerCase(), new RankInfo(
                    id.toLowerCase(),
                    r.getString("prefix", "&7").replace('&', '§'),
                    r.getDouble("price-pln", 0.0),
                    r.getInt("max-gens", 10),
                    r.getDouble("multiplier", 1.0),
                    r.getInt("hoe-size", 1),
                    r.getStringList("permissions")
            ));
        }
    }

    public RankInfo getRank(String id) {
        return ranks.getOrDefault(id.toLowerCase(), ranks.get("gracz"));
    }

    public Map<String, RankInfo> getAllRanks() {
        return ranks;
    }

    public void applyPermissions(Player player) {
        removeAttachment(player);
        PlayerData data = plugin.getDataManager().getData(player);
        RankInfo info = getRank(data.getRank());
        if (info == null) return;

        PermissionAttachment att = player.addAttachment(plugin);
        for (String perm : info.permissions()) {
            att.setPermission(perm, true);
        }
        attachments.put(player.getUniqueId(), att);

        player.displayName(net.kyori.adventure.text.Component.text(info.prefix() + player.getName()));
        player.playerListName(net.kyori.adventure.text.Component.text(info.prefix() + player.getName()));
    }

    public void removeAttachment(Player player) {
        PermissionAttachment old = attachments.remove(player.getUniqueId());
        if (old != null) {
            try {
                player.removeAttachment(old);
            } catch (IllegalArgumentException ignored) {}
        }
    }

    public void setPlayerRank(UUID uuid, String rankId) {
        PlayerData data = plugin.getDataManager().getData(uuid, "Gracz");
        data.setRank(rankId.toLowerCase());
        Player online = Bukkit.getPlayer(uuid);
        if (online != null) {
            applyPermissions(online);
        }
    }
}
