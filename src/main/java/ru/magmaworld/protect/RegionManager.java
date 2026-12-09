
package ru.magmaworld.protect;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.util.*;

public class RegionManager {

    private final MagmaProtect plugin;
    private final Map<String, Region> regions = new HashMap<>();
    private final File file;

    public RegionManager(MagmaProtect plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "regions.yml");
    }

    public void addRegion(Region region) {
        regions.put(region.getId(), region);
        region.updateHologram();
        saveRegions();
    }

    public void removeRegion(Region region) {
        region.removeHologram();
        regions.remove(region.getId());
        saveRegions();
    }

    // Подсчёт всех регионов конкретного владельца
    public int getRegionCount(UUID owner) {
        int count = 0;

        for (Region rg : regions.values()) {
            if (rg.getOwner().equals(owner)) {
                count++;
            }
        }

        return count;
    }

    public Region getRegionAt(Location loc) {
        if (loc.getWorld() == null) return null;

        for (Region rg : regions.values()) {
            if (rg.contains(loc)) return rg;
        }

        return null;
    }

    public Region getRegionByCenter(Location loc) {
        if (loc.getWorld() == null) return null;

        for (Region rg : regions.values()) {
            if (rg.getWorldName().equals(loc.getWorld().getName()) &&
                rg.getX() == loc.getBlockX() &&
                rg.getY() == loc.getBlockY() &&
                rg.getZ() == loc.getBlockZ()) {
                return rg;
            }
        }

        return null;
    }

    public boolean canPlace(Location center, int radius) {
        for (Region rg : regions.values()) {
            if (rg.overlaps(center, radius)) return false;
        }

        return true;
    }

    public void saveRegions() {
        YamlConfiguration config = new YamlConfiguration();

        for (Region rg : regions.values()) {
            String path = "regions." + rg.getId();

            config.set(path + ".owner", rg.getOwner().toString());
            config.set(path + ".ownerName", rg.getOwnerName());
            config.set(path + ".world", rg.getWorldName());
            config.set(path + ".x", rg.getX());
            config.set(path + ".y", rg.getY());
            config.set(path + ".z", rg.getZ());
            config.set(path + ".radius", rg.getRadius());
            config.set(path + ".material", rg.getMaterial().name());
            config.set(path + ".hp", rg.getHp());
            config.set(path + ".maxHp", rg.getMaxHp());

            if (rg.getHologramId() != null) {
                config.set(path + ".hologram", rg.getHologramId().toString());
            }

            List<String> memberStrings = new ArrayList<>();

            for (UUID uuid : rg.getMembers()) {
                memberStrings.add(uuid.toString());
            }

            config.set(path + ".members", memberStrings);
        }

        try {
            config.save(file);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public void loadRegions() {
        regions.clear();

        if (!file.exists()) return;

        YamlConfiguration config =
                YamlConfiguration.loadConfiguration(file);

        ConfigurationSection sec =
                config.getConfigurationSection("regions");

        if (sec == null) return;

        for (String id : sec.getKeys(false)) {
            try {
                String path = "regions." + id;

                World world = Bukkit.getWorld(
                        config.getString(path + ".world", "world")
                );

                if (world == null) continue;

                UUID owner = UUID.fromString(
                        config.getString(path + ".owner")
                );

                String ownerName =
                        config.getString(path + ".ownerName", "Unknown");

                int x = config.getInt(path + ".x");
                int y = config.getInt(path + ".y");
                int z = config.getInt(path + ".z");
                int radius = config.getInt(path + ".radius");

                Material mat = Material.valueOf(
                        config.getString(path + ".material")
                );

                int hp = config.getInt(path + ".hp", 1);
                int maxHp = config.getInt(path + ".maxHp", 1);

                String holoStr =
                        config.getString(path + ".hologram");

                UUID holoId = holoStr != null
                        ? UUID.fromString(holoStr)
                        : null;

                Set<UUID> members = new HashSet<>();

                for (String m :
                        config.getStringList(path + ".members")) {
                    members.add(UUID.fromString(m));
                }

                Region rg = new Region(
                        id,
                        owner,
                        ownerName,
                        new Location(world, x, y, z),
                        radius,
                        mat,
                        hp,
                        maxHp,
                        members,
                        holoId
                );

                regions.put(id, rg);
                rg.updateHologram();

            } catch (Exception e) {
                plugin.getLogger().warning(
                        "Не удалось загрузить регион " + id + ": "
                                + e.getMessage()
                );
            }
        }
    }
}
