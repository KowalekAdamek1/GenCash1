package pl.gencash.core.managers;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import pl.gencash.core.GenCashPlugin;

import java.io.File;
import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class GeneratorManager {

    public record GenTier(
            int level,
            String name,
            Material block,
            Material drop,
            double price,
            double sellValue,
            int regenTicks,
            int customModelData
    ) {}

    public record HoeTier(
            int size,
            String name,
            double multiplier,
            double price,
            int customModelData
    ) {}

    public record PlacedGen(
            Location location,
            UUID owner,
            int level
    ) {}

    private final GenCashPlugin plugin;
    private final NamespacedKey genKey;
    private final NamespacedKey hoeKey;
    private final Map<Integer, GenTier> genTiers = new HashMap<>();
    private final Map<Integer, HoeTier> hoeTiers = new HashMap<>();
    private final Map<String, PlacedGen> placedGens = new HashMap<>();
    private File file;
    private FileConfiguration cfg;

    public GeneratorManager(GenCashPlugin plugin) {
        this.plugin = plugin;
        this.genKey = new NamespacedKey(plugin, "gencash_gen_lvl");
        this.hoeKey = new NamespacedKey(plugin, "gencash_hoe_size");
        reload();
        loadPlaced();
    }

    public void reload() {
        genTiers.clear();
        ConfigurationSection gSec = plugin.getConfig().getConfigurationSection("generators");
        if (gSec != null) {
            for (String k : gSec.getKeys(false)) {
                int lvl = Integer.parseInt(k);
                ConfigurationSection s = gSec.getConfigurationSection(k);
                genTiers.put(lvl, new GenTier(
                        lvl,
                        s.getString("name", "&aGenerator " + lvl).replace('&', '§'),
                        Material.matchMaterial(s.getString("block", "STONE")),
                        Material.matchMaterial(s.getString("drop", "COBBLESTONE")),
                        s.getDouble("price", 100.0),
                        s.getDouble("sell-value", 5.0),
                        s.getInt("regen-ticks", 40),
                        s.getInt("custom-model-data", 1000 + lvl)
                ));
            }
        }

        hoeTiers.clear();
        ConfigurationSection hSec = plugin.getConfig().getConfigurationSection("hoes");
        if (hSec != null) {
            for (String k : hSec.getKeys(false)) {
                int size = Integer.parseInt(k);
                ConfigurationSection s = hSec.getConfigurationSection(k);
                hoeTiers.put(size, new HoeTier(
                        size,
                        s.getString("name", "&aMotyka " + size + "x" + size).replace('&', '§'),
                        s.getDouble("multiplier", 1.0),
                        s.getDouble("price", 500.0),
                        s.getInt("custom-model-data", 2000 + size)
                ));
            }
        }
    }

    public void loadPlaced() {
        file = new File(plugin.getDataFolder(), "placed_gens.yml");
        if (!file.exists()) {
            try {
                file.getParentFile().mkdirs();
                file.createNewFile();
            } catch (IOException ignored) {}
        }
        cfg = YamlConfiguration.loadConfiguration(file);
        placedGens.clear();
        ConfigurationSection sec = cfg.getConfigurationSection("gens");
        if (sec == null) return;
        for (String id : sec.getKeys(false)) {
            ConfigurationSection s = sec.getConfigurationSection(id);
            World w = Bukkit.getWorld(s.getString("world", ""));
            if (w == null) continue;
            Location loc = new Location(w, s.getInt("x"), s.getInt("y"), s.getInt("z"));
            int lvl = s.getInt("level", 1);
            UUID owner = UUID.fromString(s.getString("owner"));
            GenTier tier = genTiers.get(lvl);
            if (tier != null) loc.getBlock().setType(tier.block(), false);
            placedGens.put(keyOf(loc), new PlacedGen(loc, owner, lvl));
        }
    }

    public void savePlaced() {
        cfg.set("gens", null);
        int i = 0;
        for (PlacedGen g : placedGens.values()) {
            String p = "gens.g" + (i++);
            cfg.set(p + ".world", g.location().getWorld().getName());
            cfg.set(p + ".x", g.location().getBlockX());
            cfg.set(p + ".y", g.location().getBlockY());
            cfg.set(p + ".z", g.location().getBlockZ());
            cfg.set(p + ".level", g.level());
            cfg.set(p + ".owner", g.owner().toString());
        }
        try {
            cfg.save(file);
        } catch (IOException ignored) {}
    }

    public ItemStack createGeneratorItem(int level) {
        GenTier t = genTiers.get(level);
        if (t == null) return null;
        ItemStack item = new ItemStack(t.block());
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName(t.name());
        meta.setCustomModelData(t.customModelData());
        meta.setLore(List.of(
                "§7Poziom: §f" + t.level(),
                "§7Wartość dropu: §a" + String.format("%.2f", t.sellValue()) + "$",
                "§7Odradzanie: §e" + (t.regenTicks() / 20.0) + "s",
                "§8Postaw na wyspie i ścinaj motyką!"
        ));
        meta.getPersistentDataContainer().set(genKey, PersistentDataType.INTEGER, level);
        item.setItemMeta(meta);
        return item;
    }

    public ItemStack createHoeItem(int size) {
        HoeTier h = hoeTiers.get(size);
        if (h == null) return null;
        ItemStack item = new ItemStack(Material.NETHERITE_HOE);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName(h.name());
        meta.setUnbreakable(true);
        meta.setCustomModelData(h.customModelData());
        meta.setLore(List.of(
                "§7Obszar kopania: §b" + h.size() + "x" + h.size(),
                "§7Mnożnik zarobku: §6x" + h.multiplier(),
                "§8Automatycznie zbiera i sprzedaje lub dropi!"
        ));
        meta.getPersistentDataContainer().set(hoeKey, PersistentDataType.INTEGER, size);
        item.setItemMeta(meta);
        return item;
    }

    public int countPlayerGens(UUID owner) {
        int c = 0;
        for (PlacedGen g : placedGens.values()) {
            if (g.owner().equals(owner)) c++;
        }
        return c;
    }

    public NamespacedKey getGenKey() { return genKey; }
    public NamespacedKey getHoeKey() { return hoeKey; }
    public Map<Integer, GenTier> getGenTiers() { return genTiers; }
    public Map<Integer, HoeTier> getHoeTiers() { return hoeTiers; }
    public Map<String, PlacedGen> getPlacedGens() { return placedGens; }

    public String keyOf(Location loc) {
        return loc.getWorld().getName() + ":" + loc.getBlockX() + ":" + loc.getBlockY() + ":" + loc.getBlockZ();
    }

    public void scheduleRegen(Block block, GenTier tier) {
        block.setType(Material.BEDROCK, false);
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (placedGens.containsKey(keyOf(block.getLocation()))) {
                block.setType(tier.block(), false);
            }
        }, tier.regenTicks());
    }
}
