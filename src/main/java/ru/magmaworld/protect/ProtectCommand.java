package ru.magmaworld.protect;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.ArrayList;
import java.util.List;

public class ProtectCommand implements CommandExecutor, TabCompleter {

    private final MagmaProtect plugin;

    public ProtectCommand(MagmaProtect plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (command.getName().equalsIgnoreCase("mp")) {
            if (!sender.hasPermission("magmaprotect.admin")) {
                sender.sendMessage(plugin.getMsg("no-perm"));
                return true;
            }
            if (args.length == 1 && args[0].equalsIgnoreCase("reload")) {
                plugin.reloadConfig();
                plugin.getRegionManager().loadRegions();
                sender.sendMessage(plugin.getMsg("reloaded"));
                return true;
            }
            if (args.length == 3 && args[0].equalsIgnoreCase("give")) {
                Player target = Bukkit.getPlayer(args[1]);
                if (target == null) {
                    sender.sendMessage("§cИгрок не в сети.");
                    return true;
                }
                Material mat = Material.matchMaterial(args[2]);
                if (mat == null || plugin.getConfig().getConfigurationSection("blocks." + mat.name()) == null) {
                    sender.sendMessage("§cЭтот блок не настроен в config.yml!");
                    return true;
                }
                ItemStack item = createProtectBlock(plugin, mat);
                target.getInventory().addItem(item);
                sender.sendMessage(MagmaProtect.color(plugin.getMsg("give").replace("%player%", target.getName())));
                return true;
            }
            sender.sendMessage("§eИспользование: /mp give <игрок> <COAL_ORE|DIAMOND_ORE> или /mp reload");
            return true;
        }

        if (!(sender instanceof Player player)) return true;

        if (args.length < 2) {
            player.sendMessage("§eИспользование: /ps add <ник> или /ps remove <ник>");
            return true;
        }

        Region rg = plugin.getRegionManager().getRegionAt(player.getLocation());
        if (rg == null) {
            player.sendMessage(plugin.getMsg("not-in-rg"));
            return true;
        }

        if (!rg.getOwner().equals(player.getUniqueId())) {
            player.sendMessage(plugin.getMsg("not-owner"));
            return true;
        }

        OfflinePlayer target = Bukkit.getOfflinePlayer(args[1]);
        if (args[0].equalsIgnoreCase("add")) {
            rg.getMembers().add(target.getUniqueId());
            plugin.getRegionManager().saveRegions();
            player.sendMessage(MagmaProtect.color(plugin.getMsg("added").replace("%player%", args[1])));
        } else if (args[0].equalsIgnoreCase("remove") || args[0].equalsIgnoreCase("kick")) {
            rg.getMembers().remove(target.getUniqueId());
            plugin.getRegionManager().saveRegions();
            player.sendMessage(MagmaProtect.color(plugin.getMsg("kicked").replace("%player%", args[1])));
        } else {
            player.sendMessage("§eИспользование: /ps add <ник> или /ps remove <ник>");
        }

        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        List<String> list = new ArrayList<>();
        if (command.getName().equalsIgnoreCase("ps")) {
            if (args.length == 1) {
                list.add("add");
                list.add("remove");
            } else if (args.length == 2) {
                for (Player p : Bukkit.getOnlinePlayers()) {
                    list.add(p.getName());
                }
            }
        } else if (command.getName().equalsIgnoreCase("mp")) {
            if (args.length == 1) {
                list.add("give");
                list.add("reload");
            } else if (args.length == 2 && args[0].equalsIgnoreCase("give")) {
                for (Player p : Bukkit.getOnlinePlayers()) {
                    list.add(p.getName());
                }
            } else if (args.length == 3 && args[0].equalsIgnoreCase("give")) {
                ConfigurationSection sec = plugin.getConfig().getConfigurationSection("blocks");
                if (sec != null) list.addAll(sec.getKeys(false));
            }
        }
        return list;
    }

    public static ItemStack createProtectBlock(MagmaProtect plugin, Material mat) {
        ConfigurationSection sec = plugin.getConfig().getConfigurationSection("blocks." + mat.name());
        if (sec == null) return null;

        ItemStack item = new ItemStack(mat);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            String name = sec.getString("name", mat.name());
            int radius = sec.getInt("radius", 5);
            int hp = sec.getInt("durability", 3);
            int size = radius * 2 + 1;

            meta.setDisplayName(MagmaProtect.color(name));
            meta.setLore(List.of(
                    MagmaProtect.color("&7Поставьте блок, чтобы заприватить территорию."),
                    MagmaProtect.color("&fРазмер привата: &#9D00FF" + size + "x" + size + "x" + size),
                    MagmaProtect.color("&fПрочность от ТНТ: &c" + hp + " ❤")
            ));
            meta.getPersistentDataContainer().set(ProtectListener.PROTECT_KEY, PersistentDataType.STRING, mat.name());
            item.setItemMeta(meta);
        }
        return item;
    }
                                       }
