package com.viciontmedia.commands;

import com.viciontmedia.ViciontMediaPlugin;
import com.viciontmedia.api.ViciontMediaAPI;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Sound;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class VctMediaCommand implements CommandExecutor, TabCompleter {

    private final List<String> ALL_SOUNDS = new ArrayList<>();
    private final ViciontMediaPlugin plugin;

    public VctMediaCommand(ViciontMediaPlugin plugin) {
        this.plugin = plugin;
        loadSounds();
    }

    private void loadSounds() {
        ALL_SOUNDS.clear();
        List<String> customSounds = plugin.getConfig().getStringList("custom_music");
        if (customSounds != null) {
            ALL_SOUNDS.addAll(customSounds);
        }
        for (Sound sound : Sound.values()) {
            ALL_SOUNDS.add("minecraft:" + sound.name().toLowerCase().replace("_", "."));
        }
    }

    private boolean isNumeric(String str) {
        try {
            Integer.parseInt(str);
            return true;
        } catch (NumberFormatException e) { return false; }
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission("viciontmedia.admin")) {
            sender.sendMessage(ChatColor.RED + "No tienes permiso para usar este comando.");
            return true;
        }

        if (args.length == 0) {
            sender.sendMessage(ChatColor.RED + "Uso incorrecto. Escribe /viciontmedia <jugador> o /viciontmedia reload.");
            return true;
        }

        if (args[0].equalsIgnoreCase("reload")) {
            plugin.reloadConfig();
            loadSounds();
            sender.sendMessage(ChatColor.GREEN + "[ViciontMedia] La configuración (config.yml) ha sido recargada correctamente.");
            return true;
        }

        if (args.length < 2) {
            sender.sendMessage(ChatColor.RED + "Uso incorrecto. Faltan argumentos. Usa el tabulador.");
            return true;
        }

        String targetStr = args[0];
        String action = args[1].toLowerCase();

        List<Player> targets = new ArrayList<>();
        if (targetStr.equals("@a")) targets.addAll(Bukkit.getOnlinePlayers());
        else {
            Player p = Bukkit.getPlayer(targetStr);
            if (p != null) targets.add(p);
        }

        if (targets.isEmpty()) {
            sender.sendMessage(ChatColor.RED + "No se ha encontrado al jugador '" + targetStr + "' o no hay nadie conectado.");
            return true;
        }

        try {
            switch (action) {
                case "stop":
                    if (args.length < 3) {
                        sender.sendMessage(ChatColor.RED + "Falta el nombre a detener. Uso: /viciontmedia <jugador> stop <all|nombre>");
                        return true;
                    }
                    String stopTarget = args[2].toLowerCase();
                    if (stopTarget.equals("all")) {
                        for (Player p : targets) ViciontMediaAPI.stopAll(p);
                        sender.sendMessage(ChatColor.GREEN + "[ViciontMedia] Se ha detenido TODO para " + targets.size() + " jugador(es).");
                    } else {
                        for (Player p : targets) ViciontMediaAPI.stopSpecific(p, args[2]);
                        sender.sendMessage(ChatColor.GREEN + "[ViciontMedia] Se ha detenido '" + args[2] + "' para " + targets.size() + " jugador(es).");
                    }
                    break;

                case "videofc":
                    if (args.length < 5) {
                        sender.sendMessage(ChatColor.RED + "Faltan argumentos. Uso: videofc <opacity> <overlay> <fadeon/fadeoff> <url>");
                        return true;
                    }
                    int vOpacity = Integer.parseInt(args[2]);
                    boolean vOverlay = Boolean.parseBoolean(args[3]);
                    boolean vFade = args[4].equalsIgnoreCase("fadeon");
                    StringBuilder vUrl = new StringBuilder();
                    for (int i = 5; i < args.length; i++) vUrl.append(args[i]).append(" ");

                    for (Player p : targets) ViciontMediaAPI.sendVideoFc(p, vUrl.toString().trim(), vOpacity, vOverlay, vFade);
                    sender.sendMessage(ChatColor.GREEN + "[ViciontMedia] Video a pantalla completa enviado exitosamente.");
                    break;

                case "edit":
                    if (args.length < 7) {
                        sender.sendMessage(ChatColor.RED + "Faltan argumentos para editar. Usa el tabulador.");
                        return true;
                    }
                    String editName = args[2];
                    long editDuration = Long.parseLong(args[3]);
                    int editSize = Integer.parseInt(args[4]);
                    boolean eIsX = isNumeric(args[5]);
                    int eOpacityIdx = eIsX ? 7 : 6;
                    String editPos = eIsX ? args[5] + "," + args[6] : args[5];
                    int editOpacity = Integer.parseInt(args[eOpacityIdx]);
                    boolean editOverlay = Boolean.parseBoolean(args[eOpacityIdx + 1]);

                    for (Player p : targets) ViciontMediaAPI.editMedia(p, editName, editDuration, editSize, editPos, editOpacity, editOverlay);
                    sender.sendMessage(ChatColor.GREEN + "[ViciontMedia] Se ha ordenado editar '" + editName + "'.");
                    break;

                case "media":
                    if (args.length < 7) {
                        sender.sendMessage(ChatColor.RED + "Faltan argumentos para media. Usa el tabulador.");
                        return true;
                    }
                    long duration = Long.parseLong(args[2]);
                    int size = Integer.parseInt(args[3]);
                    boolean isX = isNumeric(args[4]);
                    int opacityIdx = isX ? 6 : 5;
                    String pos = isX ? args[4] + "," + args[5] : args[4];

                    int opacity = Integer.parseInt(args[opacityIdx]);
                    boolean overlay = Boolean.parseBoolean(args[opacityIdx + 1]);
                    boolean useFade = args[opacityIdx + 2].equalsIgnoreCase("fadeon");

                    StringBuilder rest = new StringBuilder();
                    for (int i = opacityIdx + 3; i < args.length; i++) rest.append(args[i]).append(" ");
                    String rawArgs = rest.toString().trim();

                    String soundId = null;
                    String url = rawArgs;
                    if (rawArgs.contains(" ")) {
                        String[] parts = rawArgs.split(" ", 2);
                        String firstPart = parts[0];
                        boolean looksLikeUrlOrFile = firstPart.startsWith("http") || firstPart.endsWith(".png") || firstPart.endsWith(".jpg") || firstPart.endsWith(".jpeg") || firstPart.endsWith(".gif") || firstPart.endsWith(".mp4");
                        if (!looksLikeUrlOrFile) {
                            soundId = firstPart;
                            url = parts[1].trim();
                        }
                    }

                    for (Player p : targets) ViciontMediaAPI.sendMedia(p, url, soundId, duration, size, pos, opacity, overlay, useFade);
                    sender.sendMessage(ChatColor.GREEN + "[ViciontMedia] Archivo '" + url + "' enviado exitosamente a " + targets.size() + " jugador(es).");
                    break;

                case "text":
                    // Verificamos que tenga los 9 argumentos mínimos
                    if (args.length < 9) {
                        sender.sendMessage(ChatColor.RED + "Faltan argumentos. Uso: /viciontmedia <jugador> text <size> <animacion> <bgColor> <duracion> <pos> <sync> <texto...>");
                        return true;
                    }
                    int textSize = Integer.parseInt(args[2]);
                    String textAnim = args[3];
                    String bgColor = args[4];
                    int textDurationSec = Integer.parseInt(args[5]);
                    String textPos = args[6];
                    boolean textSync = Boolean.parseBoolean(args[7]);

                    StringBuilder textBuilder = new StringBuilder();
                    for (int i = 8; i < args.length; i++) {
                        textBuilder.append(args[i]);
                        if (i < args.length - 1) textBuilder.append(" ");
                    }
                    String textMsg = textBuilder.toString();

                    for (Player p : targets) ViciontMediaAPI.sendText(p, textSize, textAnim, bgColor, textDurationSec, textPos, textSync, textMsg);
                    sender.sendMessage(ChatColor.GREEN + "[ViciontMedia] Texto enviado exitosamente.");
                    break;

                case "textdel":
                    if (args.length < 3) {
                        sender.sendMessage(ChatColor.RED + "Falta el texto a eliminar. Uso: /viciontmedia <jugador> textdel <texto...>");
                        return true;
                    }
                    StringBuilder delTextBuilder = new StringBuilder();
                    for (int i = 2; i < args.length; i++) {
                        delTextBuilder.append(args[i]);
                        if (i < args.length - 1) delTextBuilder.append(" ");
                    }
                    String exactText = delTextBuilder.toString();

                    for (Player p : targets) ViciontMediaAPI.removeText(p, exactText);
                    sender.sendMessage(ChatColor.GREEN + "[ViciontMedia] Orden de eliminar texto enviada.");
                    break;

                case "ssapply":
                    if (args.length < 3) {
                        sender.sendMessage(ChatColor.RED + "Falta el nombre del shader. Uso: /viciontmedia <jugador> ssapply <shader>");
                        return true;
                    }
                    String shaderToApply = args[2].toLowerCase();
                    for (Player p : targets) ViciontMediaAPI.sendShaderApply(p, shaderToApply);
                    sender.sendMessage(ChatColor.GREEN + "[ViciontMedia] Shader '" + shaderToApply + "' aplicado.");
                    break;

                case "ssremove":
                    if (args.length < 3) {
                        sender.sendMessage(ChatColor.RED + "Falta el nombre del shader. Uso: /viciontmedia <jugador> ssremove <shader>");
                        return true;
                    }
                    String shaderToRemove = args[2].toLowerCase();
                    for (Player p : targets) ViciontMediaAPI.sendShaderRemove(p, shaderToRemove);
                    sender.sendMessage(ChatColor.GREEN + "[ViciontMedia] Se ordenó quitar el shader '" + shaderToRemove + "'.");
                    break;

                default:
                    sender.sendMessage(ChatColor.RED + "La acción '" + action + "' no existe. Opciones: media, videofc, edit, stop, text, textdel, ssapply, ssremove.");
                    break;
            }
        } catch (NumberFormatException ex) {
            sender.sendMessage(ChatColor.RED + "[Error ViciontMedia] Has puesto una palabra donde debería ir un número.");
        } catch (Exception e) {
            sender.sendMessage(ChatColor.RED + "[Error ViciontMedia] Ha ocurrido un error inesperado al procesar tu comando.");
            e.printStackTrace();
        }
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        List<String> completions = new ArrayList<>();

        if (args.length == 1) {
            completions.add("@a");
            completions.add("reload");
            for (Player p : Bukkit.getOnlinePlayers()) completions.add(p.getName());
        }
        else if (args.length == 2 && !args[0].equalsIgnoreCase("reload")) {
            completions.addAll(Arrays.asList("media", "videofc", "edit", "stop", "text", "textdel", "ssapply", "ssremove"));
        }
        else if (args.length >= 3 && !args[0].equalsIgnoreCase("reload")) {
            String action = args[1].toLowerCase();

            if (action.equals("stop") && args.length == 3) {
                completions.add("all");
                completions.addAll(ViciontMediaAPI.ACTIVE_MEDIAS);
            }
            else if (action.equals("videofc")) {
                if (args.length == 3) completions.add("<opacity_0-100>");
                else if (args.length == 4) completions.addAll(Arrays.asList("true", "false"));
                else if (args.length == 5) completions.addAll(Arrays.asList("fadeon", "fadeoff"));
                else if (args.length == 6) completions.add("<url>");
            }
            else if (action.equals("media")) {
                if (args.length == 3) completions.add("<duracion_ms>");
                else if (args.length == 4) completions.add("<size_px>");
                else if (args.length == 5) completions.addAll(Arrays.asList("center", "topleft", "topright", "bottomleft", "bottomright", "top", "bottom", "left", "right", "<x_coord>"));
                else {
                    boolean isX = isNumeric(args[4]);
                    int offset = isX ? 1 : 0;
                    if (args.length == 6 + offset) completions.add("<opacity_0-100>");
                    else if (args.length == 7 + offset) completions.addAll(Arrays.asList("true", "false"));
                    else if (args.length == 8 + offset) completions.addAll(Arrays.asList("fadeon", "fadeoff"));
                    else if (args.length == 9 + offset) {
                        completions.add("<url>");
                        completions.addAll(ALL_SOUNDS);
                    } else if (args.length == 10 + offset) completions.add("<url>");
                }
            }
            else if (action.equals("edit")) {
                if (args.length == 3) completions.add("<nombre>");
                else if (args.length == 4) completions.add("<duracion_ms>");
                else if (args.length == 5) completions.add("<size_px>");
                else if (args.length == 6) completions.addAll(Arrays.asList("center", "topleft", "topright", "bottomleft", "bottomright", "top", "bottom", "left", "right", "<x_coord>"));
                else {
                    boolean isX = isNumeric(args[5]);
                    int offset = isX ? 1 : 0;
                    if (args.length == 7 + offset) completions.add("<opacity_0-100>");
                    else if (args.length == 8 + offset) completions.addAll(Arrays.asList("true", "false"));
                }
            }
            else if (action.equals("text")) {
                if (args.length == 3) completions.add("<size>");
                else if (args.length == 4) completions.addAll(Arrays.asList("default", "fade", "izquierda", "derecha", "arriba", "abajo"));
                else if (args.length == 5) completions.add("<bgColor_HEX_o_NONE>");
                else if (args.length == 6) completions.add("<duracion_sec>");
                else if (args.length == 7) completions.addAll(Arrays.asList("topleft", "topright", "bottomleft", "bottomright", "center"));
                else if (args.length == 8) completions.addAll(Arrays.asList("true", "false")); // <-- Añadido el booleano para autocompletar
                else if (args.length == 9) completions.add("<texto...>");
            }
            else if (action.equals("textdel")) {
                if (args.length == 3) completions.addAll(ViciontMediaAPI.ACTIVE_TEXTS);
            }
            else if (action.equals("ssapply") || action.equals("ssremove")) {
                if (args.length == 3) {
                    completions.addAll(Arrays.asList(
                            "none", "antialias", "art", "bits", "blobs", "blobs2", "blur", "bumpy",
                            "color_convolve", "creeper", "deconverge", "desaturate", "flip",
                            "green", "invert", "notch", "ntsc", "outline", "pencil", "phosphor",
                            "scan_pincushion", "sobel", "spider", "wobble", "wobbleslow", "blood", "nightv", "wobblelava"
                    ));
                }
            }
        }

        List<String> finalCompletions = new ArrayList<>();
        String currentArg = args[args.length - 1].toLowerCase();
        for (String s : completions) {
            if (s.toLowerCase().startsWith(currentArg)) finalCompletions.add(s);
        }
        return finalCompletions.isEmpty() ? completions : finalCompletions;
    }
}