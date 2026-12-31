package com.viciontmedia.commands;

import com.viciontmedia.ViciontMediaPlugin;
import com.viciontmedia.api.ViciontMediaAPI;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.OfflinePlayer;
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

    private static final List<String> ACTIONS = List.of("media", "videofc", "edit", "stop", "ssapply", "ssremove", "help");
    private static final List<String> BOOLEANS = List.of("true", "false"), FADES = List.of("fadeon", "fadeoff");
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

    private static String joinFrom(String[] args, int from) {
        return String.join(" ", Arrays.copyOfRange(args, Math.min(from, args.length), args.length));
    }

    private void sendHelp(CommandSender sender) {
        String key = ChatColor.GRAY + " ", note = ChatColor.DARK_GRAY + "  ";
        sender.sendMessage(ChatColor.DARK_PURPLE + "" + ChatColor.BOLD + "Viciont" + ChatColor.DARK_AQUA + ChatColor.BOLD + "Media " + ChatColor.GRAY + "- ayuda");
        sender.sendMessage(ChatColor.GRAY + "Uso: " + ChatColor.WHITE + "/viciontmedia <jugador|@a> <accion> [...]");
        sender.sendMessage("");
        sender.sendMessage(ChatColor.AQUA + "IMAGENES, GIFS Y VIDEOS");
        sender.sendMessage(key + "media <duracion_ms> <size_px> <pos|x y> <opacity> <overlay> <fadeon|fadeoff> [sonido] <url>");
        sender.sendMessage(key + "videofc <opacity> <overlay> <fadeon|fadeoff> <url>");
        sender.sendMessage(key + "edit <nombre> <duracion_ms> <size_px> <pos|x y> <opacity> <overlay>");
        sender.sendMessage(key + "stop <all|nombre>");
        sender.sendMessage(note + "size 0 = pantalla completa. Extensiones de imagen: " + String.join(" ", ViciontMediaAPI.IMAGE_EXTENSIONS));
        sender.sendMessage("");
        sender.sendMessage(ChatColor.AQUA + "SHADERS");
        sender.sendMessage(key + "ssapply <shader>   " + ChatColor.DARK_GRAY + "(@a = global)");
        sender.sendMessage(key + "ssremove <shader>");
        sender.sendMessage(note + String.join(", ", ViciontMediaAPI.SHADERS));
        sender.sendMessage("");
        sender.sendMessage(ChatColor.GRAY + "Los textos en pantalla ahora son de ViciontGuis: " + ChatColor.WHITE + "/viciontguis texto");
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission("viciontmedia.admin")) {
            sender.sendMessage(ChatColor.RED + "No tienes permiso para usar este comando.");
            return true;
        }

        if (args.length == 0) {
            sendHelp(sender);
            return true;
        }

        if (args[0].equalsIgnoreCase("reload")) {
            plugin.reloadConfig();
            loadSounds();
            sender.sendMessage(ChatColor.GREEN + "[ViciontMedia] La configuración (config.yml) ha sido recargada correctamente.");
            return true;
        }

        if (args[0].equalsIgnoreCase("help")) {
            sendHelp(sender);
            return true;
        }

        if (args.length < 2) {
            sender.sendMessage(ChatColor.RED + "Uso incorrecto. Faltan argumentos. Escribe /viciontmedia help.");
            return true;
        }

        String targetStr = args[0];
        String action = args[1].toLowerCase();
        if (action.equals("help")) {
            sendHelp(sender);
            return true;
        }

        List<Player> targets = new ArrayList<>();
        if (targetStr.equals("@a")) targets.addAll(Bukkit.getOnlinePlayers());
        else {
            Player p = Bukkit.getPlayer(targetStr);
            if (p != null) targets.add(p);
        }

        // Los shaders se guardan por jugador, así que valen también para quien no está conectado
        boolean shader = action.equals("ssapply") || action.equals("ssremove");
        if (targets.isEmpty() && !shader && ACTIONS.contains(action)) {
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
                    if (args.length < 6) {
                        sender.sendMessage(ChatColor.RED + "Faltan argumentos. Uso: videofc <opacity> <overlay> <fadeon/fadeoff> <url>");
                        return true;
                    }
                    int vOpacity = Integer.parseInt(args[2]);
                    boolean vOverlay = Boolean.parseBoolean(args[3]);
                    boolean vFade = args[4].equalsIgnoreCase("fadeon");
                    String vUrl = joinFrom(args, 5);

                    for (Player p : targets) ViciontMediaAPI.sendVideoFc(p, vUrl, vOpacity, vOverlay, vFade);
                    sender.sendMessage(ChatColor.GREEN + "[ViciontMedia] Video a pantalla completa enviado exitosamente.");
                    break;

                case "edit":
                    if (args.length < 8) {
                        sender.sendMessage(ChatColor.RED + "Faltan argumentos. Uso: edit <nombre> <duracion_ms> <size_px> <pos|x y> <opacity> <overlay>");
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
                    if (args.length < 9) {
                        sender.sendMessage(ChatColor.RED + "Faltan argumentos. Uso: media <duracion_ms> <size_px> <pos|x y> <opacity> <overlay> <fadeon|fadeoff> [sonido] <url>");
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

                    String rawArgs = joinFrom(args, opacityIdx + 3);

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

                case "ssapply":
                    if (args.length < 3) {
                        sender.sendMessage(ChatColor.RED + "Falta el nombre del shader. Uso: /viciontmedia <jugador> ssapply <shader>");
                        return true;
                    }
                    String shaderToApply = args[2].toLowerCase();
                    if (targetStr.equals("@a")) {
                        ViciontMediaAPI.sendGlobalShaderApply(shaderToApply);
                        sender.sendMessage(ChatColor.GREEN + "[ViciontMedia] Shader global '" + shaderToApply + "' aplicado y registrado.");
                    } else {
                        OfflinePlayer op = Bukkit.getOfflinePlayer(targetStr);
                        ViciontMediaAPI.sendPlayerShaderApply(op.getUniqueId(), shaderToApply);
                        sender.sendMessage(ChatColor.GREEN + "[ViciontMedia] Shader '" + shaderToApply + "' aplicado a " + op.getName() + ".");
                    }
                    break;

                case "ssremove":
                    if (args.length < 3) {
                        sender.sendMessage(ChatColor.RED + "Falta el nombre del shader. Uso: /viciontmedia <jugador> ssremove <shader>");
                        return true;
                    }
                    String shaderToRemove = args[2].toLowerCase();
                    if (targetStr.equals("@a")) {
                        ViciontMediaAPI.sendGlobalShaderRemove(shaderToRemove);
                        sender.sendMessage(ChatColor.GREEN + "[ViciontMedia] Shader global '" + shaderToRemove + "' removido para todos.");
                    } else {
                        OfflinePlayer op = Bukkit.getOfflinePlayer(targetStr);
                        ViciontMediaAPI.sendPlayerShaderRemove(op.getUniqueId(), shaderToRemove);
                        sender.sendMessage(ChatColor.GREEN + "[ViciontMedia] Se ordenó quitar el shader '" + shaderToRemove + "' a " + op.getName() + ".");
                    }
                    break;

                default:
                    sender.sendMessage(ChatColor.RED + "La acción '" + action + "' no existe. Opciones: " + String.join(", ", ACTIONS) + ".");
                    break;
            }
        } catch (NumberFormatException ex) {
            sender.sendMessage(ChatColor.RED + "[Error ViciontMedia] Has puesto una palabra donde debería ir un número.");
        } catch (ArrayIndexOutOfBoundsException ex) {
            sender.sendMessage(ChatColor.RED + "[Error ViciontMedia] Faltan argumentos. Escribe /viciontmedia help.");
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
            completions.add("help");
            for (Player p : Bukkit.getOnlinePlayers()) completions.add(p.getName());
        }
        else if (args.length == 2 && !args[0].equalsIgnoreCase("reload") && !args[0].equalsIgnoreCase("help")) {
            completions.addAll(ACTIONS);
        }
        else if (args.length >= 3 && !args[0].equalsIgnoreCase("reload") && !args[0].equalsIgnoreCase("help")) {
            String action = args[1].toLowerCase();

            if (action.equals("stop") && args.length == 3) {
                completions.add("all");
                completions.addAll(ViciontMediaAPI.ACTIVE_MEDIAS);
            }
            else if (action.equals("videofc")) {
                if (args.length == 3) completions.add("<opacity_0-100>");
                else if (args.length == 4) completions.addAll(BOOLEANS);
                else if (args.length == 5) completions.addAll(FADES);
                else if (args.length == 6) completions.add("<url>");
            }
            else if (action.equals("media")) {
                if (args.length == 3) completions.add("<duracion_ms|-1>");
                else if (args.length == 4) completions.add("<size_px|0=pantalla_completa>");
                else if (args.length == 5) {
                    completions.addAll(ViciontMediaAPI.POSITIONS);
                    completions.add("<x_%>");
                }
                else {
                    boolean isX = isNumeric(args[4]);
                    int offset = isX ? 1 : 0;
                    if (isX && args.length == 6) completions.add("<y_%>");
                    else if (args.length == 6 + offset) completions.add("<opacity_0-100>");
                    else if (args.length == 7 + offset) completions.addAll(BOOLEANS);
                    else if (args.length == 8 + offset) completions.addAll(FADES);
                    else if (args.length == 9 + offset) {
                        completions.add("<url>");
                        completions.addAll(ALL_SOUNDS);
                    } else if (args.length == 10 + offset) completions.add("<url>");
                }
            }
            else if (action.equals("edit")) {
                if (args.length == 3) {
                    completions.add("<nombre>");
                    completions.addAll(ViciontMediaAPI.ACTIVE_MEDIAS);
                }
                else if (args.length == 4) completions.add("<duracion_ms|-1>");
                else if (args.length == 5) completions.add("<size_px|0=pantalla_completa>");
                else if (args.length == 6) {
                    completions.addAll(ViciontMediaAPI.POSITIONS);
                    completions.add("<x_%>");
                }
                else {
                    boolean isX = isNumeric(args[5]);
                    int offset = isX ? 1 : 0;
                    if (isX && args.length == 7) completions.add("<y_%>");
                    else if (args.length == 7 + offset) completions.add("<opacity_0-100>");
                    else if (args.length == 8 + offset) completions.addAll(BOOLEANS);
                }
            }
            else if (action.equals("ssapply") || action.equals("ssremove")) {
                if (args.length == 3) completions.addAll(ViciontMediaAPI.SHADERS);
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