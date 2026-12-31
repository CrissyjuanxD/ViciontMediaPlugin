package com.viciontmedia.api;

import com.viciontmedia.util.PacketUtils;
import org.bukkit.Bukkit;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Imágenes, gifs, videos y shaders del mod ViciontMedia. Los textos en pantalla están en ViciontGuis (GuiText y ViciontGuiAPI.sendText). */
public class ViciontMediaAPI {
    private static Plugin plugin;
    public static final String CHANNEL = "viciontmedia:main";

    // El primer byte de cada paquete. Del 4, 5, 8 y 9 se encargaban los textos: no reutilizarlos.
    private static final byte STOP_ALL = 0, SEND = 1, EDIT = 2, STOP = 3, SHADER_ADD = 6;

    public static final List<String> POSITIONS = List.of("topleft", "topcenter", "topright", "left", "center", "right", "bottomleft", "bottomcenter", "bottomright");
    public static final List<String> POSITION_ALIASES = List.of("top", "bottom", "middle", "centerleft", "centerright", "middleleft", "middleright", "centercenter", "topmiddle", "bottommiddle");
    public static final List<String> IMAGE_EXTENSIONS = List.of(".png", ".jpg", ".jpeg", ".gif");
    public static final List<String> SHADERS = List.of("none", "antialias", "art", "bits", "blobs", "blobs2", "blur", "bumpy", "color_convolve", "creeper", "deconverge", "desaturate", "flip", "green", "invert", "notch", "ntsc", "outline", "pencil", "phosphor", "scan_pincushion", "sobel", "spider", "wobble", "wobbleslow", "blood", "nightv", "wobblelava", "confusion", "anim_sobel");

    public static final Set<String> ACTIVE_MEDIAS = new HashSet<>();

    public static final LinkedHashSet<String> GLOBAL_SHADERS = new LinkedHashSet<>();
    public static final Map<UUID, LinkedHashSet<String>> PLAYER_SHADERS = new HashMap<>();
    public static final Map<String, List<String>> WORLD_SHADERS = new HashMap<>();
    public static final Map<String, Map<String, List<String>>> BIOME_SHADERS = new HashMap<>();
    /** Lo último que se le mandó a cada uno, para no repetirlo. */
    private static final Map<UUID, List<String>> LAST_VISUALS = new HashMap<>();

    private static File dataFile;
    private static FileConfiguration dataConfig;

    public static void init(Plugin p) {
        plugin = p;
        plugin.getServer().getMessenger().registerOutgoingPluginChannel(plugin, CHANNEL);
        loadData();
    }

    private static void sendPacket(Player player, byte action, String name, String soundId, long duration, int size, String pos, int opacity, boolean isOverlay, boolean useFade) {
        if (player == null || plugin == null) return;
        try {
            ByteArrayOutputStream stream = new ByteArrayOutputStream();
            DataOutputStream out = new DataOutputStream(stream);
            out.writeByte(action);
            PacketUtils.writeString(out, name != null ? name : "");
            PacketUtils.writeString(out, soundId != null ? soundId : "");
            PacketUtils.writeVarLong(out, duration);
            PacketUtils.writeVarInt(out, size);
            PacketUtils.writeString(out, pos != null ? pos : "center");
            PacketUtils.writeVarInt(out, opacity);
            out.writeBoolean(isOverlay);
            PacketUtils.writeString(out, "");
            PacketUtils.writeString(out, "");
            out.writeBoolean(useFade);
            out.flush();
            player.sendPluginMessage(plugin, CHANNEL, stream.toByteArray());
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    // ---------- Imágenes, gifs y videos ----------

    public static void sendMedia(Player player, String url, String soundId, long duration, int size, String pos, int opacity, boolean isOverlay, boolean useFade) {
        sendPacket(player, SEND, url, soundId, duration, size, pos, opacity, isOverlay, useFade);
        if (url != null && !url.isEmpty()) ACTIVE_MEDIAS.add(url.substring(url.lastIndexOf('/') + 1));
    }

    public static void sendVideoFc(Player player, String url, int opacity, boolean isOverlay, boolean useFade) {
        sendMedia(player, url, "", -1, 0, "center", opacity, isOverlay, useFade);
    }

    public static void editMedia(Player player, String name, long duration, int size, String pos, int opacity, boolean isOverlay) {
        sendPacket(player, EDIT, name, "", duration, size, pos, opacity, isOverlay, false);
    }

    public static void stopAll(Player player) {
        sendPacket(player, STOP_ALL, "", "", 0, 0, "center", 100, false, false);
        ACTIVE_MEDIAS.clear();
    }

    public static void stopSpecific(Player player, String name) {
        sendPacket(player, STOP, name, "", 0, 0, "center", 100, false, false);
        ACTIVE_MEDIAS.remove(name);
    }

    // ---------- Shaders ----------

    public static void setWorldShaders(String worldName, List<String> shaders) {
        WORLD_SHADERS.put(worldName, shaders);
        syncWorld(worldName, null);
    }

    public static void removeWorldShaders(String worldName) {
        WORLD_SHADERS.remove(worldName);
        syncWorld(worldName, null);
    }

    public static void setBiomeShaders(String worldName, String biomeName, List<String> shaders) {
        BIOME_SHADERS.computeIfAbsent(worldName, k -> new HashMap<>()).put(biomeName.toUpperCase(), shaders);
        syncWorld(worldName, biomeName);
    }

    public static void removeBiomeShaders(String worldName, String biomeName) {
        Map<String, List<String>> biomes = BIOME_SHADERS.get(worldName);
        if (biomes == null) return;
        biomes.remove(biomeName.toUpperCase());
        syncWorld(worldName, biomeName);
    }

    private static void syncWorld(String worldName, String biomeName) {
        for (Player p : Bukkit.getOnlinePlayers())
            if (p.getWorld().getName().equals(worldName) && (biomeName == null || biome(p).equalsIgnoreCase(biomeName))) syncPlayerVisuals(p);
    }

    private static String biome(Player p) {
        return p.getLocation().getBlock().getBiome().name();
    }

    public static void loadData() {
        dataFile = new File(plugin.getDataFolder(), "data.yml");
        dataConfig = YamlConfiguration.loadConfiguration(dataFile);

        GLOBAL_SHADERS.clear();
        GLOBAL_SHADERS.addAll(dataConfig.getStringList("global_shaders"));

        PLAYER_SHADERS.clear();
        ConfigurationSection players = dataConfig.getConfigurationSection("player_shaders");
        if (players != null) for (String uuid : players.getKeys(false)) PLAYER_SHADERS.put(UUID.fromString(uuid), new LinkedHashSet<>(players.getStringList(uuid)));
    }

    public static void saveData() {
        if (dataConfig == null || dataFile == null) return;
        dataConfig.set("global_shaders", new ArrayList<>(GLOBAL_SHADERS));
        dataConfig.set("player_shaders", null);
        PLAYER_SHADERS.forEach((uuid, shaders) -> dataConfig.set("player_shaders." + uuid, new ArrayList<>(shaders)));
        try {
            dataConfig.save(dataFile);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    /** Lo que le toca ver: lo de su bioma, si no lo de su mundo, y si no lo global y lo suyo. */
    private static List<String> computeVisuals(Player player) {
        String world = player.getWorld().getName();
        List<String> own = BIOME_SHADERS.getOrDefault(world, Map.of()).get(biome(player));
        if (own == null) own = WORLD_SHADERS.get(world);
        if (own != null) return new ArrayList<>(own);
        List<String> list = new ArrayList<>(GLOBAL_SHADERS);
        list.addAll(PLAYER_SHADERS.getOrDefault(player.getUniqueId(), new LinkedHashSet<>()));
        return list;
    }

    private static void applyVisuals(Player player, boolean force) {
        if (player == null) return;
        List<String> desired = computeVisuals(player);
        if (!force && desired.equals(LAST_VISUALS.get(player.getUniqueId()))) return;
        LAST_VISUALS.put(player.getUniqueId(), desired);
        sendShader(player, "none");
        for (String shader : desired) sendShader(player, shader);
    }

    private static void sendShader(Player player, String shaderName) {
        sendPacket(player, SHADER_ADD, shaderName, "", 0, 0, "center", 100, false, false);
    }

    public static void syncPlayerVisuals(Player player) {
        applyVisuals(player, false);
    }

    /** Se lo manda todo otra vez aunque no haya cambiado nada. */
    public static void resyncPlayerVisuals(Player player) {
        applyVisuals(player, true);
    }

    public static void forgetPlayer(UUID uuid) {
        LAST_VISUALS.remove(uuid);
    }

    public static void sendGlobalShaderApply(String shaderName) {
        if (shaderName == null) return;
        if (shaderName.equalsIgnoreCase("none")) {
            GLOBAL_SHADERS.clear();
            PLAYER_SHADERS.clear();
        } else GLOBAL_SHADERS.add(shaderName);
        for (Player p : Bukkit.getOnlinePlayers()) syncPlayerVisuals(p);
    }

    public static void sendGlobalShaderRemove(String shaderName) {
        if (shaderName == null) return;
        if (shaderName.equalsIgnoreCase("none")) {
            sendGlobalShaderApply("none");
            return;
        }
        GLOBAL_SHADERS.remove(shaderName);
        for (Player p : Bukkit.getOnlinePlayers()) syncPlayerVisuals(p);
    }

    public static void sendPlayerShaderApply(UUID uuid, String shaderName) {
        if (shaderName == null) return;
        if (shaderName.equalsIgnoreCase("none")) PLAYER_SHADERS.remove(uuid);
        else PLAYER_SHADERS.computeIfAbsent(uuid, k -> new LinkedHashSet<>()).add(shaderName);
        syncPlayerVisuals(Bukkit.getPlayer(uuid));
    }

    public static void sendPlayerShaderRemove(UUID uuid, String shaderName) {
        if (shaderName == null) return;
        if (shaderName.equalsIgnoreCase("none")) {
            sendPlayerShaderApply(uuid, "none");
            return;
        }
        LinkedHashSet<String> own = PLAYER_SHADERS.get(uuid);
        if (own != null) {
            own.remove(shaderName);
            if (own.isEmpty()) PLAYER_SHADERS.remove(uuid);
        }
        syncPlayerVisuals(Bukkit.getPlayer(uuid));
    }

    public static void sendShaderApply(Player player, String shaderName) {
        sendPlayerShaderApply(player.getUniqueId(), shaderName);
    }

    public static void sendShaderRemove(Player player, String shaderName) {
        sendPlayerShaderRemove(player.getUniqueId(), shaderName);
    }
}
