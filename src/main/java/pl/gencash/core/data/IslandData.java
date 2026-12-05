package pl.gencash.core.data;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public class IslandData {
    private final UUID owner;
    private final String worldName;
    private final int centerX;
    private final int centerZ;
    private int radius;
    private final Set<UUID> members = new HashSet<>();

    public IslandData(UUID owner, String worldName, int centerX, int centerZ, int radius) {
        this.owner = owner;
        this.worldName = worldName;
        this.centerX = centerX;
        this.centerZ = centerZ;
        this.radius = radius;
    }

    public UUID getOwner() { return owner; }
    public String getWorldName() { return worldName; }
    public int getCenterX() { return centerX; }
    public int getCenterZ() { return centerZ; }
    public int getRadius() { return radius; }
    public void setRadius(int radius) { this.radius = radius; }
    public Set<UUID> getMembers() { return members; }

    public boolean isMember(UUID uuid) {
        return owner.equals(uuid) || members.contains(uuid);
    }

    public boolean isInside(Location loc) {
        if (loc.getWorld() == null || !loc.getWorld().getName().equals(worldName)) return false;
        return Math.abs(loc.getBlockX() - centerX) <= radius && Math.abs(loc.getBlockZ() - centerZ) <= radius;
    }

    public Location getSpawnLocation() {
        World w = Bukkit.getWorld(worldName);
        if (w == null) return null;
        return new Location(w, centerX + 0.5, 101.0, centerZ + 0.5);
    }
}
