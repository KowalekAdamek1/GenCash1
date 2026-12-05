package pl.gencash.core.managers;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.WorldCreator;
import org.bukkit.WorldType;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.generator.ChunkGenerator;
import pl.gencash.core.GenCashPlugin;
import pl.gencash.core.data.IslandData;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class IslandManager {
    private final GenCashPlugin plugin;
    private final Map<UUID, IslandData> islands = new HashMap<>();
    private final Map<UUID, UUID> pendingInvites = new HashMap<>();
    private int nextIndex = 1;
    private File file;
    private FileConfiguration cfg;
    private static final String WORLD_NAME = "gencash_wyspy";

    public IslandManager(GenCashPlugin plugin) {
        this.plugin = plugin;
        ensureWorld();
        load();
    }

    public World ensureWorld() {
        World w = Bukkit.getWorld(WORLD_NAME);
        if (w == null) {
            WorldCreator wc = new WorldCreator(WORLD_NAME);
            wc.type(WorldType.FLAT);
            wc.generator(new ChunkGenerator() {});
            w = wc.createWorld();
        }
        return w;
    }

    public void load() {
        file = new File(plugin.getDataFolder(), "islands.yml");
        if (!file.exists()) {
            try {
                file.getParentFile().mkdirs();
                file.createNewFile();
            } catch (IOException ignored) {}
        }
        cfg = YamlConfiguration.loadConfiguration(file);
        islands.clear();
        nextIndex = cfg.getInt("next-index", 1);

        ConfigurationSection sec = cfg.getConfigurationSection("islands");
        if (sec == null) return;
        for (String key : sec.getKeys(false)) {
            try {
                UUID owner = UUID.fromString(key);
                ConfigurationSection s = sec.getConfigurationSection(key);
                IslandData is = new IslandData(
                        owner,
                        s.getString("world", WORLD_NAME),
                        s.getInt("x"),
                        s.getInt("z"),
                        s.getInt("radius", 25)
                );
                for (String m : s.getStringList("members")) {
                    is.getMembers().add(UUID.fromString(m));
                }
                islands.put(owner, is);
            } catch (Exception ignored) {}
        }
    }

    public void save() {
        cfg.set("next-index", nextIndex);
        cfg.set("islands", null);
        for (IslandData is : islands.values()) {
            String p = "islands." + is.getOwner();
            cfg.set(p + ".world", is.getWorldName());
            cfg.set(p + ".x", is.getCenterX());
            cfg.set(p + ".z", is.getCenterZ());
            cfg.set(p + ".radius", is.getRadius());
            List<String> mems = new ArrayList<>();
            for (UUID u : is.getMembers()) mems.add(u.toString());
            cfg.set(p + ".members", mems);
        }
        try {
            cfg.save(file);
        } catch (IOException ignored) {}
    }

    public IslandData getIslandOf(UUID playerUuid) {
        if (islands.containsKey(playerUuid)) return islands.get(playerUuid);
        for (IslandData is : islands.values()) {
            if (is.getMembers().contains(playerUuid)) return is;
        }
        return null;
    }

    public IslandData getIslandAt(Location loc) {
        for (IslandData is : islands.values()) {
            if (is.isInside(loc)) return is;
        }
        return null;
    }

    public IslandData createIsland(Player player) {
        IslandData existing = getIslandOf(player.getUniqueId());
        if (existing != null) return existing;

        World w = ensureWorld();
        int spacing = plugin.getConfig().getInt("settings.island-spacing", 500);
        int baseRadius = plugin.getConfig().getInt("settings.island-base-radius", 25);

        int idx = nextIndex++;
        int grid = (int) Math.ceil(Math.sqrt(idx));
        int cx = (idx % 20) * spacing;
        int cz = (idx / 20) * spacing;

        // Budowa ładnej platformy startowej GenCash 9x9
        for (int dx = -4; dx <= 4; dx++) {
            for (int dz = -4; dz <= 4; dz++) {
                w.getBlockAt(cx + dx, 99, cz + dz).setType(Material.SMOOTH_STONE, false);
                if (Math.abs(dx) == 4 || Math.abs(dz) == 4) {
                    w.getBlockAt(cx + dx, 100, cz + dz).setType(Material.POLISHED_ANDESITE_SLAB, false);
                } else {
                    w.getBlockAt(cx + dx, 100, cz + dz).setType(Material.GRASS_BLOCK, false);
                }
            }
        }
        // Miejsce pod pierwsze generatory
        w.getBlockAt(cx, 100, cz - 2).setType(Material.GOLD_BLOCK, false);

        IslandData island = new IslandData(player.getUniqueId(), WORLD_NAME, cx, cz, baseRadius);
        islands.put(player.getUniqueId(), island);
        save();
        return island;
    }

    public void deleteIsland(UUID owner) {
        IslandData is = islands.remove(owner);
        if (is != null) {
            World w = Bukkit.getWorld(is.getWorldName());
            if (w != null) {
                for (int dx = -15; dx <= 15; dx++) {
                    for (int dy = 95; dy <= 115; dy++) {
                        for (int dz = -15; dz <= 15; dz++) {
                            w.getBlockAt(is.getCenterX() + dx, dy, is.getCenterZ() + dz).setType(Material.AIR, false);
                        }
                    }
                }
            }
            save();
        }
    }

    public Map<UUID, UUID> getPendingInvites() { return pendingInvites; }
}
