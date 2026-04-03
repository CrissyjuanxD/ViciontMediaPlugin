package com.viciontmedia;

import com.viciontmedia.api.ViciontMediaAPI;
import com.viciontmedia.commands.VctMediaCommand;
import net.md_5.bungee.api.ChatColor;
import org.bukkit.Bukkit;
import org.bukkit.plugin.java.JavaPlugin;

public class ViciontMediaPlugin extends JavaPlugin {
    public String Prefix = "§5§lViciont§3§lMedia &7➤ &f";
    public String Version;
    public static boolean shuttingDown = false;
    private static ViciontMediaPlugin instance;

    @Override
    public void onEnable() {
        instance = this;
        this.Version = getDescription().getVersion();

        Bukkit.getConsoleSender().sendMessage(
                ChatColor.translateAlternateColorCodes('&',
                        Prefix + "&aha sido habilitado!, &eVersion: " + Version));

        saveDefaultConfig();

        ViciontMediaAPI.init(this);

        VctMediaCommand commandExecutor = new VctMediaCommand(this);
        getCommand("viciontmedia").setExecutor(commandExecutor);
        getCommand("viciontmedia").setTabCompleter(commandExecutor);

        getLogger().info("ViciontMediaPlugin ha sido activado correctamente.");
    }

    @Override
    public void onDisable() {
        Bukkit.getConsoleSender().sendMessage(
                ChatColor.translateAlternateColorCodes('&',
                        Prefix + "&aha sido deshabilitado!, &eVersion: " + Version));
        getLogger().info("ViciontMediaPlugin desactivado.");
        shuttingDown = true;
    }

    public static ViciontMediaPlugin getInstance() {
        return instance;
    }
}