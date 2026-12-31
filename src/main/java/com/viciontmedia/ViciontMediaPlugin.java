package com.viciontmedia;

import com.viciontmedia.api.ViciontMediaAPI;
import com.viciontmedia.commands.VctMediaCommand;
import net.md_5.bungee.api.ChatColor;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerRegisterChannelEvent;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class ViciontMediaPlugin extends JavaPlugin implements Listener {
    public String Prefix = "§5§lViciont§3§lMedia &7➤ &f";
    public String Version;
    public static boolean shuttingDown = false;
    private static ViciontMediaPlugin instance;
    private final Map<UUID, String> lastPlayerBiome = new HashMap<>();

    @Override
    public void onEnable() {
        instance = this;
        Version = getDescription().getVersion();
        Bukkit.getConsoleSender().sendMessage(ChatColor.translateAlternateColorCodes('&', Prefix + "&aha sido habilitado!, &eVersion: " + Version));
        saveDefaultConfig();
        ViciontMediaAPI.init(this);

        VctMediaCommand commandExecutor = new VctMediaCommand(this);
        getCommand("viciontmedia").setExecutor(commandExecutor);
        getCommand("viciontmedia").setTabCompleter(commandExecutor);
        getServer().getPluginManager().registerEvents(this, this);

        // Los shaders por mundo y por bioma se revisan una vez por segundo, solo si el jugador cambió de sitio
        Bukkit.getScheduler().runTaskTimer(this, () -> {
            for (Player p : Bukkit.getOnlinePlayers()) {
                String now = place(p);
                if (!now.equals(lastPlayerBiome.put(p.getUniqueId(), now))) ViciontMediaAPI.syncPlayerVisuals(p);
            }
        }, 20L, 20L);
        getLogger().info("ViciontMediaPlugin ha sido activado correctamente.");
    }

    @Override
    public void onDisable() {
        ViciontMediaAPI.saveData();
        Bukkit.getConsoleSender().sendMessage(ChatColor.translateAlternateColorCodes('&', Prefix + "&aha sido deshabilitado!, &eVersion: " + Version));
        getLogger().info("ViciontMediaPlugin desactivado.");
        shuttingDown = true;
    }

    private static String place(Player p) {
        return p.getWorld().getName() + ":" + p.getLocation().getBlock().getBiome().name();
    }

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        Player p = event.getPlayer();
        lastPlayerBiome.put(p.getUniqueId(), place(p));
        Bukkit.getScheduler().runTaskLater(this, () -> {
            if (p.isOnline()) ViciontMediaAPI.syncPlayerVisuals(p);
        }, 20L);
    }

    /** El mod avisa de su canal al terminar de entrar: antes de eso los paquetes se pierden. */
    @EventHandler
    public void onPlayerRegisterChannel(PlayerRegisterChannelEvent event) {
        if (event.getChannel().equals(ViciontMediaAPI.CHANNEL)) ViciontMediaAPI.resyncPlayerVisuals(event.getPlayer());
    }

    @EventHandler
    public void onPlayerChangeWorld(PlayerChangedWorldEvent event) {
        Player p = event.getPlayer();
        lastPlayerBiome.put(p.getUniqueId(), place(p));
        ViciontMediaAPI.syncPlayerVisuals(p);
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        lastPlayerBiome.remove(event.getPlayer().getUniqueId());
        ViciontMediaAPI.forgetPlayer(event.getPlayer().getUniqueId());
    }

    public static ViciontMediaPlugin getInstance() {
        return instance;
    }
}
