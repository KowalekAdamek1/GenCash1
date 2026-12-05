package pl.gencash.core.managers;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import pl.gencash.core.GenCashPlugin;
import pl.gencash.core.data.BanEntry;
import pl.gencash.core.data.HiddenReward;
import pl.gencash.core.data.PlayerData;

import java.io.File;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class DataManager {
    private final GenCashPlugin plugin;
    private final Map<UUID, PlayerData> players = new HashMap<>();
    private final Map<String, HiddenReward> hiddenRewards = new HashMap<>();
    private final Map<String, BanEntry> bans = new HashMap<>();

    private File playersFile, rewardsFile, bansFile;
    private FileConfiguration playersCfg, rewardsCfg, bansCfg;

    public DataManager(GenCashPlugin plugin) {
        this.plugin = plugin;
        loadAll();
    }

    public void loadAll() {
        playersFile = initFile("players.yml");
        playersCfg = YamlConfiguration.loadConfiguration(playersFile);
        players.clear();
        ConfigurationSection pSec = playersCfg.getConfigurationSection("players");
        if (pSec != null) {
            for (String key : pSec.getKeys(false)) {
                try {
                    UUID uuid = UUID.fromString(key);
                    ConfigurationSection s = pSec.getConfigurationSection(key);
                    players.put(uuid, new PlayerData(
                            uuid,
                            s.getString("name", "Gracz"),
                            s.getDouble("cash", 0.0),
                            s.getDouble("pln", 0.0),
                            s.getString("rank", "gracz"),
                            s.getInt("blocks", 0)
                    ));
                } catch (Exception ignored) {}
            }
        }

        rewardsFile = initFile("podloz.yml");
        rewardsCfg = YamlConfiguration.loadConfiguration(rewardsFile);
        hiddenRewards.clear();
        ConfigurationSection rSec = rewardsCfg.getConfigurationSection("rewards");
        if (rSec != null) {
            for (String key : rSec.getKeys(false)) {
                ConfigurationSection s = rSec.getConfigurationSection(key);
                HiddenReward hr = new HiddenReward(
                        s.getString("world"),
                        s.getInt("x"),
                        s.getInt("y"),
                        s.getInt("z"),
                        s.getString("type", "PLN"),
                        s.getDouble("amount", 1.0),
                        s.getString("by", "Admin")
                );
                hiddenRewards.put(locKey(hr.world(), hr.x(), hr.y(), hr.z()), hr);
            }
        }

        bansFile = initFile("bans.yml");
        bansCfg = YamlConfiguration.loadConfiguration(bansFile);
        bans.clear();
        ConfigurationSection bSec = bansCfg.getConfigurationSection("bans");
        if (bSec != null) {
            for (String key : bSec.getKeys(false)) {
                ConfigurationSection s = bSec.getConfigurationSection(key);
                BanEntry entry = new BanEntry(
                        s.getString("name", key),
                        s.getString("reason", "Brak powodu"),
                        s.getString("admin", "Konsola"),
                        s.getLong("expires", -1L)
                );
                if (!entry.isExpired()) {
                    bans.put(key.toLowerCase(), entry);
                }
            }
        }
    }

    public void saveAll() {
        playersCfg.set("players", null);
        for (PlayerData d : players.values()) {
            String p = "players." + d.getUuid();
            playersCfg.set(p + ".name", d.getName());
            playersCfg.set(p + ".cash", d.getCash());
            playersCfg.set(p + ".pln", d.getPln());
            playersCfg.set(p + ".rank", d.getRank());
            playersCfg.set(p + ".blocks", d.getBlocksMined());
        }
        saveFile(playersCfg, playersFile);

        rewardsCfg.set("rewards", null);
        int i = 0;
        for (HiddenReward hr : hiddenRewards.values()) {
            String p = "rewards.r" + (i++);
            rewardsCfg.set(p + ".world", hr.world());
            rewardsCfg.set(p + ".x", hr.x());
            rewardsCfg.set(p + ".y", hr.y());
            rewardsCfg.set(p + ".z", hr.z());
            rewardsCfg.set(p + ".type", hr.type());
            rewardsCfg.set(p + ".amount", hr.amount());
            rewardsCfg.set(p + ".by", hr.placedBy());
        }
        saveFile(rewardsCfg, rewardsFile);

        bansCfg.set("bans", null);
        for (Map.Entry<String, BanEntry> e : bans.entrySet()) {
            if (e.getValue().isExpired()) continue;
            String p = "bans." + e.getKey();
            bansCfg.set(p + ".name", e.getValue().targetName());
            bansCfg.set(p + ".reason", e.getValue().reason());
            bansCfg.set(p + ".admin", e.getValue().adminName());
            bansCfg.set(p + ".expires", e.getValue().expiresAt());
        }
        saveFile(bansCfg, bansFile);
    }

    public PlayerData getData(Player player) {
        PlayerData data = getData(player.getUniqueId(), player.getName());
        data.setName(player.getName());
        return data;
    }

    public PlayerData getData(UUID uuid, String fallbackName) {
        return players.computeIfAbsent(uuid, id -> new PlayerData(
                id,
                fallbackName,
                plugin.getConfig().getDouble("settings.starting-cash", 100.0),
                plugin.getConfig().getDouble("settings.starting-pln", 0.0),
                "gracz",
                0
        ));
    }

    public PlayerData findByName(String name) {
        for (PlayerData d : players.values()) {
            if (d.getName().equalsIgnoreCase(name)) return d;
        }
        return null;
    }

    public Map<String, HiddenReward> getHiddenRewards() { return hiddenRewards; }
    public Map<String, BanEntry> getBans() { return bans; }

    public String locKey(String world, int x, int y, int z) {
        return world + ":" + x + ":" + y + ":" + z;
    }

    private File initFile(String name) {
        File f = new File(plugin.getDataFolder(), name);
        if (!f.exists()) {
            try {
                f.getParentFile().mkdirs();
                f.createNewFile();
            } catch (IOException ignored) {}
        }
        return f;
    }

    private void saveFile(FileConfiguration cfg, File f) {
        try {
            cfg.save(f);
        } catch (IOException ignored) {}
    }
}
