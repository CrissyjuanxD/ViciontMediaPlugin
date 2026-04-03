package com.viciontmedia.api;

import com.viciontmedia.util.PacketUtils;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.util.HashSet;
import java.util.Set;

public class ViciontMediaAPI {
    private static Plugin plugin;
    public static final String CHANNEL = "viciontmedia:main"; // CANAL ÚNICO

    public static final Set<String> ACTIVE_MEDIAS = new HashSet<>();
    public static final Set<String> ACTIVE_TEXTS = new HashSet<>();

    public static void init(Plugin p) {
        plugin = p;
        plugin.getServer().getMessenger().registerOutgoingPluginChannel(plugin, CHANNEL);
    }

    public static void sendMedia(Player player, String url, String soundId, long duration, int size, String pos, int opacity, boolean isOverlay) {
        try {
            ByteArrayOutputStream stream = new ByteArrayOutputStream();
            DataOutputStream out = new DataOutputStream(stream);

            out.writeByte(1);
            PacketUtils.writeString(out, url != null ? url : "");
            PacketUtils.writeString(out, soundId != null ? soundId : "");
            PacketUtils.writeVarLong(out, duration);
            PacketUtils.writeVarInt(out, size);
            PacketUtils.writeString(out, pos != null ? pos : "center");
            PacketUtils.writeVarInt(out, opacity);
            out.writeBoolean(isOverlay);

            PacketUtils.writeString(out, "");
            PacketUtils.writeString(out, "");

            out.flush();
            player.sendPluginMessage(plugin, CHANNEL, stream.toByteArray());

            if (url != null && !url.isEmpty()) {
                String[] split = url.split("/");
                ACTIVE_MEDIAS.add(split[split.length - 1]);
            }
        } catch (Exception e) { e.printStackTrace(); }
    }

    public static void sendVideoFc(Player player, String url, int opacity, boolean isOverlay) {
        sendMedia(player, url, "", -1, 0, "center", opacity, isOverlay);
    }

    public static void editMedia(Player player, String name, long duration, int size, String pos, int opacity, boolean isOverlay) {
        try {
            ByteArrayOutputStream stream = new ByteArrayOutputStream();
            DataOutputStream out = new DataOutputStream(stream);

            out.writeByte(2);
            PacketUtils.writeString(out, name != null ? name : "");
            PacketUtils.writeString(out, "");
            PacketUtils.writeVarLong(out, duration);
            PacketUtils.writeVarInt(out, size);
            PacketUtils.writeString(out, pos != null ? pos : "center");
            PacketUtils.writeVarInt(out, opacity);
            out.writeBoolean(isOverlay);

            PacketUtils.writeString(out, "");
            PacketUtils.writeString(out, "");

            out.flush();
            player.sendPluginMessage(plugin, CHANNEL, stream.toByteArray());
        } catch (Exception e) { e.printStackTrace(); }
    }

    public static void stopAll(Player player) {
        try {
            ByteArrayOutputStream stream = new ByteArrayOutputStream();
            DataOutputStream out = new DataOutputStream(stream);
            out.writeByte(0);
            PacketUtils.writeString(out, "");
            PacketUtils.writeString(out, "");
            PacketUtils.writeVarLong(out, 0L);
            PacketUtils.writeVarInt(out, 0);
            PacketUtils.writeString(out, "center");
            PacketUtils.writeVarInt(out, 100);
            out.writeBoolean(false);

            PacketUtils.writeString(out, "");
            PacketUtils.writeString(out, "");

            out.flush();
            player.sendPluginMessage(plugin, CHANNEL, stream.toByteArray());
            ACTIVE_MEDIAS.clear();
        } catch (Exception e) { e.printStackTrace(); }
    }

    public static void stopSpecific(Player player, String name) {
        try {
            ByteArrayOutputStream stream = new ByteArrayOutputStream();
            DataOutputStream out = new DataOutputStream(stream);
            out.writeByte(3);
            PacketUtils.writeString(out, name != null ? name : "");
            PacketUtils.writeString(out, "");
            PacketUtils.writeVarLong(out, 0L);
            PacketUtils.writeVarInt(out, 0);
            PacketUtils.writeString(out, "center");
            PacketUtils.writeVarInt(out, 100);
            out.writeBoolean(false);

            PacketUtils.writeString(out, "");
            PacketUtils.writeString(out, "");

            out.flush();
            player.sendPluginMessage(plugin, CHANNEL, stream.toByteArray());
            ACTIVE_MEDIAS.remove(name);
        } catch (Exception e) { e.printStackTrace(); }
    }


    public static void sendText(Player player, String bgColor, int duration, String pos, String text) {
        try {
            ByteArrayOutputStream stream = new ByteArrayOutputStream();
            DataOutputStream out = new DataOutputStream(stream);

            out.writeByte(4); // Acción 4 = Mostrar Texto

            PacketUtils.writeString(out, "");
            PacketUtils.writeString(out, "");
            PacketUtils.writeVarLong(out, duration);
            PacketUtils.writeVarInt(out, 0);
            PacketUtils.writeString(out, pos != null ? pos : "center");
            PacketUtils.writeVarInt(out, 0);
            out.writeBoolean(false);

            PacketUtils.writeString(out, bgColor != null ? bgColor : "");
            PacketUtils.writeString(out, text != null ? text : "");

            out.flush();
            player.sendPluginMessage(plugin, CHANNEL, stream.toByteArray());

            if (text != null && !text.isEmpty()) {
                ACTIVE_TEXTS.add(text);
            }
        } catch (Exception e) { e.printStackTrace(); }
    }

    public static void removeText(Player player, String exactText) {
        try {
            ByteArrayOutputStream stream = new ByteArrayOutputStream();
            DataOutputStream out = new DataOutputStream(stream);

            out.writeByte(5); // Acción 5 = Borrar Texto Específico

            PacketUtils.writeString(out, "");
            PacketUtils.writeString(out, "");
            PacketUtils.writeVarLong(out, 0L);
            PacketUtils.writeVarInt(out, 0);
            PacketUtils.writeString(out, "center");
            PacketUtils.writeVarInt(out, 0);
            out.writeBoolean(false);

            PacketUtils.writeString(out, "");
            PacketUtils.writeString(out, exactText != null ? exactText : "");

            out.flush();
            player.sendPluginMessage(plugin, CHANNEL, stream.toByteArray());

            ACTIVE_TEXTS.remove(exactText);
        } catch (Exception e) { e.printStackTrace(); }
    }

    public static void sendShaderApply(Player player, String shaderName) {
        try {
            ByteArrayOutputStream stream = new ByteArrayOutputStream();
            DataOutputStream out = new DataOutputStream(stream);

            out.writeByte(6); // Acción 6 = Aplicar/Añadir Shader
            PacketUtils.writeString(out, shaderName != null ? shaderName : "none");
            PacketUtils.writeString(out, "");
            PacketUtils.writeVarLong(out, 0L);
            PacketUtils.writeVarInt(out, 0);
            PacketUtils.writeString(out, "center");
            PacketUtils.writeVarInt(out, 100);
            out.writeBoolean(false);
            PacketUtils.writeString(out, "");
            PacketUtils.writeString(out, "");

            out.flush();
            player.sendPluginMessage(plugin, CHANNEL, stream.toByteArray());
        } catch (Exception e) { e.printStackTrace(); }
    }

    public static void sendShaderRemove(Player player, String shaderName) {
        try {
            ByteArrayOutputStream stream = new ByteArrayOutputStream();
            DataOutputStream out = new DataOutputStream(stream);

            out.writeByte(7); // Acción 7 = Remover Shader
            PacketUtils.writeString(out, shaderName != null ? shaderName : "none");
            PacketUtils.writeString(out, "");
            PacketUtils.writeVarLong(out, 0L);
            PacketUtils.writeVarInt(out, 0);
            PacketUtils.writeString(out, "center");
            PacketUtils.writeVarInt(out, 100);
            out.writeBoolean(false);
            PacketUtils.writeString(out, "");
            PacketUtils.writeString(out, "");

            out.flush();
            player.sendPluginMessage(plugin, CHANNEL, stream.toByteArray());
        } catch (Exception e) { e.printStackTrace(); }
    }
}