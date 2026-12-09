package ru.magmaworld.protect;

import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.TextDisplay;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public class Region {

    private final String id;
    private final UUID owner;
    private final String ownerName;
    private final String worldName;
    private final int x, y, z;
    private final int radius;
    private final Material material;
    private int hp;
    private final int maxHp;
    private final Set<UUID> members;
    private UUID hologramId;

    public Region(String id, UUID owner, String ownerName, Location center, int radius, Material material, int hp, int maxHp, Set<UUID> members, UUID hologramId) {
        this.id = id;
        this.owner = owner;
        this.ownerName = ownerName;
        this.worldName = center.getWorld().getName();
        this.x = center.getBlockX();
        this.y = center.getBlockY();
        this.z = center.getBlockZ();
        this.radius = radius;
        this.material = material;
        this.hp = hp;
        this.maxHp = maxHp;
        this.members = members != null ? members : new HashSet<>();
        this.hologramId = hologramId;
    }

    public boolean contains(Location loc) {
        if (!loc.getWorld().getName().equals(worldName)) return false;
        return Math.abs(loc.getBlockX() - x) <= radius &&
               Math.abs(loc.getBlockY() - y) <= radius &&
               Math.abs(loc.getBlockZ() - z) <= radius;
    }

    public boolean overlaps(Location otherCenter, int otherRadius) {
        if (!otherCenter.getWorld().getName().equals(worldName)) return false;
        int totalRadius = this.radius + otherRadius;
        return Math.abs(otherCenter.getBlockX() - x) <= totalRadius &&
               Math.abs(otherCenter.getBlockY() - y) <= totalRadius &&
               Math.abs(otherCenter.getBlockZ() - z) <= totalRadius;
    }

    public boolean isMember(UUID uuid) {
        return owner.equals(uuid) || members.contains(uuid);
    }

    public Location getCenter() {
        World world = Bukkit.getWorld(worldName);
        return world != null ? new Location(world, x, y, z) : null;
    }

    public void updateHologram() {
        Location center = getCenter();
        if (center == null || center.getWorld() == null) return;

        double height = MagmaProtect.getInstance().getConfig().getDouble("blocks." + material.name() + ".hologram-height", 1.35);
        List<String> lines = MagmaProtect.getInstance().getConfig().getStringList("blocks." + material.name() + ".hologram");

        List<String> formatted = new ArrayList<>();
        for (String line : lines) {
            formatted.add(MagmaProtect.color(line
                    .replace("%owner%", ownerName)
                    .replace("%hp%", String.valueOf(hp))
                    .replace("%max_hp%", String.valueOf(maxHp))));
        }
        String text = String.join("\n", formatted);

        TextDisplay display = null;
        if (hologramId != null) {
            Entity entity = Bukkit.getEntity(hologramId);
            if (entity instanceof TextDisplay td && td.isValid()) {
                display = td;
            }
        }

        if (display == null) {
            Location holoLoc = center.clone().add(0.5, height, 0.5);
            display = center.getWorld().spawn(holoLoc, TextDisplay.class, td -> {
                td.setBillboard(Display.Billboard.CENTER);
                td.setBackgroundColor(Color.fromARGB(100, 0, 0, 0));
                td.setSeeThrough(false);
                td.setPersistent(true);
            });
            this.hologramId = display.getUniqueId();
        }

        display.setText(text);
    }

    public void removeHologram() {
        if (hologramId != null) {
            Entity entity = Bukkit.getEntity(hologramId);
            if (entity != null) {
                entity.remove();
            }
        }
    }

    public String getId() { return id; }
    public UUID getOwner() { return owner; }
    public String getOwnerName() { return ownerName; }
    public String getWorldName() { return worldName; }
    public int getX() { return x; }
    public int getY() { return y; }
    public int getZ() { return z; }
    public int getRadius() { return radius; }
    public Material getMaterial() { return material; }
    public int getHp() { return hp; }
    public void setHp(int hp) { this.hp = hp; }
    public int getMaxHp() { return maxHp; }
    public Set<UUID> getMembers() { return members; }
    public UUID getHologramId() { return hologramId; }
        }
