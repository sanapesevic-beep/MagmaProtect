package ru.magmaworld.protect;

import net.md_5.bungee.api.ChatColor;
import org.bukkit.plugin.java.JavaPlugin;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class MagmaProtect extends JavaPlugin {

    private static MagmaProtect instance;
    private RegionManager regionManager;
    private static final Pattern HEX_PATTERN = Pattern.compile("&#([A-Fa-f0-9]{6})");

    @Override
    public void onEnable() {
        instance = this;
        saveDefaultConfig();

        this.regionManager = new RegionManager(this);
        this.regionManager.loadRegions();

        getServer().getPluginManager().registerEvents(new ProtectListener(this), this);
        ProtectCommand cmd = new ProtectCommand(this);
        getCommand("ps").setExecutor(cmd);
        getCommand("mp").setExecutor(cmd);
    }

    @Override
    public void onDisable() {
        if (regionManager != null) {
            regionManager.saveRegions();
        }
    }

    public static MagmaProtect getInstance() {
        return instance;
    }

    public RegionManager getRegionManager() {
        return regionManager;
    }

    public static String color(String message) {
        if (message == null) return "";
        Matcher matcher = HEX_PATTERN.matcher(message);
        StringBuffer buffer = new StringBuffer();
        while (matcher.find()) {
            matcher.appendReplacement(buffer, ChatColor.of("#" + matcher.group(1)).toString());
        }
        matcher.appendTail(buffer);
        return ChatColor.translateAlternateColorCodes('&', buffer.toString());
    }

    public String getMsg(String path) {
        return color(getConfig().getString("messages.prefix", "") + getConfig().getString("messages." + path, ""));
    }
}
