
package ru.magmaworld.protect;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Sound;
import org.bukkit.block.Block;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockExplodeEvent;
import org.bukkit.event.block.BlockPistonExtendEvent;
import org.bukkit.event.block.BlockPistonRetractEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.*;

public class ProtectListener implements Listener {

    private final MagmaProtect plugin;

    public static final NamespacedKey PROTECT_KEY =
            new NamespacedKey("magmaprotect", "protect_block");

    private static final int[] LIMITS = {
            25, 15, 10, 7, 5, 4, 3, 2
    };

    public ProtectListener(MagmaProtect plugin) {
        this.plugin = plugin;
    }

    // Получение максимального лимита из LuckPerms
    private int getPlayerLimit(Player player) {
        for (int limit : LIMITS) {
            if (player.hasPermission("magmaprotect.limit." + limit)) {
                return limit;
            }
        }

        // Базовый лимит для игроков без доната
        return 1;
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onPlace(BlockPlaceEvent event) {

        Player player = event.getPlayer();
        Block block = event.getBlock();
        ItemStack item = event.getItemInHand();

        Region existing =
                plugin.getRegionManager().getRegionAt(block.getLocation());

        if (existing != null &&
                !existing.isMember(player.getUniqueId()) &&
                !player.hasPermission("magmaprotect.bypass")) {

            event.setCancelled(true);
            player.sendMessage(plugin.getMsg("no-perm"));
            return;
        }

        String matName = block.getType().name();

        ConfigurationSection sec =
                plugin.getConfig().getConfigurationSection(
                        "blocks." + matName
                );

        if (sec == null) return;

        boolean allowVanilla =
                plugin.getConfig().getBoolean(
                        "allow-vanilla-blocks", true
                );

        ItemMeta meta = item.getItemMeta();

        boolean hasTag = meta != null &&
                meta.getPersistentDataContainer().has(
                        PROTECT_KEY,
                        PersistentDataType.STRING
                );

        if (!allowVanilla && !hasTag) return;

        // Проверяем лимит приватов
        if (!player.hasPermission("magmaprotect.bypass")) {

            int limit = getPlayerLimit(player);

            int current =
                    plugin.getRegionManager().getRegionCount(
                            player.getUniqueId()
                    );

            if (current >= limit) {
                event.setCancelled(true);

                player.sendMessage(
                        MagmaProtect.color(
                                plugin.getMsg("limit-reached")
                                        .replace("%limit%",
                                                String.valueOf(limit))
                        )
                );

                return;
            }
        }

        int radius = sec.getInt("radius", 5);

        if (!plugin.getRegionManager().canPlace(
                block.getLocation(), radius)) {

            event.setCancelled(true);
            player.sendMessage(plugin.getMsg("overlap"));
            return;
        }

        String name = sec.getString("name", matName);

        String id = UUID.randomUUID()
                .toString()
                .substring(0, 8);

        Region rg = new Region(
                id,
                player.getUniqueId(),
                player.getName(),
                block.getLocation(),
                radius,
                block.getType(),
                1,
                1,
                new HashSet<>(),
                null
        );

        plugin.getRegionManager().addRegion(rg);

        player.playSound(
                block.getLocation(),
                Sound.BLOCK_BEACON_ACTIVATE,
                1f,
                1.2f
        );

        player.sendMessage(
                MagmaProtect.color(
                        plugin.getMsg("created")
                                .replace("%type%", name)
                )
        );
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onBreak(BlockBreakEvent event) {

        Player player = event.getPlayer();
        Block block = event.getBlock();

        Region centerRg =
                plugin.getRegionManager().getRegionByCenter(
                        block.getLocation()
                );

        if (centerRg != null) {

            if (!centerRg.getOwner().equals(player.getUniqueId()) &&
                    !player.hasPermission("magmaprotect.bypass")) {

                event.setCancelled(true);
                player.sendMessage(plugin.getMsg("no-perm"));
                return;
            }

            event.setDropItems(false);

            plugin.getRegionManager().removeRegion(centerRg);

            player.playSound(
                    block.getLocation(),
                    Sound.BLOCK_BEACON_DEACTIVATE,
                    1f,
                    1f
            );

            player.sendMessage(plugin.getMsg("removed"));

            if (player.getGameMode() != org.bukkit.GameMode.CREATIVE) {

                boolean allowVanilla =
                        plugin.getConfig().getBoolean(
                                "allow-vanilla-blocks", true
                        );

                ItemStack drop = allowVanilla
                        ? new ItemStack(centerRg.getMaterial())
                        : ProtectCommand.createProtectBlock(
                                plugin, centerRg.getMaterial()
                        );

                if (drop != null) {
                    block.getWorld().dropItemNaturally(
                            block.getLocation(), drop
                    );
                }
            }

            return;
        }

        Region rg =
                plugin.getRegionManager().getRegionAt(
                        block.getLocation()
                );

        if (rg != null &&
                !rg.isMember(player.getUniqueId()) &&
                !player.hasPermission("magmaprotect.bypass")) {

            event.setCancelled(true);
            player.sendMessage(plugin.getMsg("no-perm"));
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onInteract(PlayerInteractEvent event) {

        if (event.getClickedBlock() == null) return;

        Player player = event.getPlayer();
        Block block = event.getClickedBlock();

        Region rg =
                plugin.getRegionManager().getRegionAt(
                        block.getLocation()
                );

        if (rg != null &&
                !rg.isMember(player.getUniqueId()) &&
                !player.hasPermission("magmaprotect.bypass")) {

            if (block.getType().isInteractable()) {
                event.setCancelled(true);
                player.sendMessage(plugin.getMsg("no-perm"));
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onEntityExplode(EntityExplodeEvent event) {
        handleExplosion(event.getLocation(), event.blockList());
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onBlockExplode(BlockExplodeEvent event) {
        handleExplosion(
                event.getBlock().getLocation(),
                event.blockList()
        );
    }

    private void handleExplosion(
            Location explosionLoc,
            List<Block> blockList) {

        Set<Region> destroyedRegions = new HashSet<>();

        double destroyRadius =
                plugin.getConfig().getDouble(
                        "tnt-destroy-radius", 3.0
                );

        Region directRg =
                plugin.getRegionManager().getRegionAt(explosionLoc);

        if (directRg != null) {
            Location center = directRg.getCenter();

            if (center != null) {
                center.add(0.5, 0.5, 0.5);

                if (center.distance(explosionLoc) <=
                        destroyRadius + 0.8) {
                    destroyedRegions.add(directRg);
                }
            }
        }

        Iterator<Block> it = blockList.iterator();

        while (it.hasNext()) {

            Block b = it.next();

            Region rg =
                    plugin.getRegionManager().getRegionAt(
                            b.getLocation()
                    );

            if (rg != null) {

                Location center = rg.getCenter();

                if (center != null) {
                    center.add(0.5, 0.5, 0.5);

                    if (center.distance(explosionLoc) <=
                            destroyRadius + 0.8) {
                        destroyedRegions.add(rg);
                    }
                }

                if (b.getX() == rg.getX() &&
                        b.getY() == rg.getY() &&
                        b.getZ() == rg.getZ()) {
                    it.remove();
                }
            }
        }

        for (Region rg : destroyedRegions) {

            Player owner = Bukkit.getPlayer(rg.getOwner());

            Location center = rg.getCenter();

            if (center != null) {
                Block centerBlock = center.getBlock();

                centerBlock.setType(Material.AIR);

                centerBlock.getWorld().playSound(
                        centerBlock.getLocation(),
                        Sound.ENTITY_GENERIC_EXPLODE,
                        1.5f,
                        0.8f
                );
            }

            plugin.getRegionManager().removeRegion(rg);

            if (owner != null) {
                owner.sendMessage(plugin.getMsg("destroyed"));
            }
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onPistonExtend(BlockPistonExtendEvent event) {

        for (Block b : event.getBlocks()) {
            if (plugin.getRegionManager().getRegionByCenter(
                    b.getLocation()) != null) {

                event.setCancelled(true);
                return;
            }
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onPistonRetract(BlockPistonRetractEvent event) {

        for (Block b : event.getBlocks()) {
            if (plugin.getRegionManager().getRegionByCenter(
                    b.getLocation()) != null) {

                event.setCancelled(true);
                return;
            }
        }
    }
}
