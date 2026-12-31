package com.krik.punish;

import cn.nukkit.Player;
import cn.nukkit.command.Command;
import cn.nukkit.command.CommandSender;
import cn.nukkit.command.PluginCommand;
import cn.nukkit.command.SimpleCommandMap;
import cn.nukkit.event.EventHandler;
import cn.nukkit.event.EventPriority;
import cn.nukkit.event.Listener;
import cn.nukkit.event.entity.EntityDamageEvent;
import cn.nukkit.event.player.PlayerChatEvent;
import cn.nukkit.event.player.PlayerCommandPreprocessEvent;
import cn.nukkit.event.player.PlayerLoginEvent;
import cn.nukkit.event.server.ServerCommandEvent;
import cn.nukkit.plugin.PluginBase;
import cn.nukkit.utils.Config;

import java.io.File;
import java.util.*;

public class Main extends PluginBase implements Listener {

    private static final long MAX_DURATION_MILLIS = 10L * 30L * 86_400_000L; // Max 10 months (300 days)
    private Config punishments;
    private Config rulesConfig;
    private final Set<String> blockedCmds = Set.of("ban", "unban", "pardon", "mute", "unmute", "kick", "kill");

    @Override
    public void onEnable() {
        getDataFolder().mkdirs();
        punishments = new Config(new File(getDataFolder(), "punishments.yml"), Config.YAML);
        rulesConfig = new Config(new File(getDataFolder(), "rules.yml"), Config.YAML);
        setupDefaultRules();

        getServer().getPluginManager().registerEvents(this, this);
        overrideCommands();
        getServer().getScheduler().scheduleDelayedTask(this, this::overrideCommands, 1);

        getLogger().info("§aKrikPunish v2.0 (Java 21 GamePE System - Max 10mo) enabled!");
    }

    @Override
    public void onDisable() {
        if (punishments != null) {
            punishments.save();
        }
    }

    private void setupDefaultRules() {
        if (!rulesConfig.exists("rules")) {
            Map<String, Object> rules = new LinkedHashMap<>();
            rules.put("1.1", Map.of("title", "Spamming / Flooding Chat", "type", "MUTE", "time", "15m"));
            rules.put("1.2", Map.of("title", "Swearing / Toxic Behavior", "type", "MUTE", "time", "30m"));
            rules.put("1.3", Map.of("title", "Advertising Servers / Links", "type", "MUTE", "time", "1d"));
            rules.put("1.4", Map.of("title", "Disrespecting Staff or Players", "type", "MUTE", "time", "1h"));
            rules.put("2.1", Map.of("title", "Hacking / Cheats (KillAura, Fly, Reach, X-Ray)", "type", "BAN", "time", "1mo"));
            rules.put("2.2", Map.of("title", "Bug Abuse / Duplication Glitch", "type", "BAN", "time", "7d"));
            rules.put("2.3", Map.of("title", "TPA Killing / Scamming Players", "type", "BAN", "time", "3d"));
            rules.put("2.4", Map.of("title", "Ban or Mute Evading (Alt Accounts)", "type", "BAN", "time", "10mo"));
            rules.put("3.1", Map.of("title", "Griefing Protected Builds / Spawn", "type", "BAN", "time", "7d"));
            rules.put("3.2", Map.of("title", "Inappropriate Skin or Username", "type", "KICK", "time", "0"));
            rulesConfig.set("rules", rules);
            rulesConfig.save();
        }
    }

    private void overrideCommands() {
        if (!(getServer().getCommandMap() instanceof SimpleCommandMap map)) {
            return;
        }
        Map<String, Command> known = map.getCommands();
        Iterator<Map.Entry<String, Command>> it = known.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<String, Command> entry = it.next();
            String key = entry.getKey().toLowerCase(Locale.ROOT);
            Command cmd = entry.getValue();
            String cleanName = key.contains(":") ? key.substring(key.indexOf(':') + 1) : key;
            if (blockedCmds.contains(cleanName)) {
                if (!(cmd instanceof PluginCommand<?> pc) || pc.getPlugin() != this) {
                    cmd.unregister(map);
                    it.remove();
                }
            }
        }

        registerOwnCommand(map, "ban", "Ban a player", "krikpunish.ban");
        registerOwnCommand(map, "unban", "Unban a player", "krikpunish.unban", "pardon");
        registerOwnCommand(map, "mute", "Mute a player", "krikpunish.mute");
        registerOwnCommand(map, "unmute", "Unmute a player", "krikpunish.unmute");
        registerOwnCommand(map, "kick", "Kick a player", "krikpunish.kick");
        registerOwnCommand(map, "kill", "Kill a player", "krikpunish.kill");
        registerOwnCommand(map, "rules", "View server rules", "krikpunish.rules");
    }

    private void registerOwnCommand(SimpleCommandMap map, String name, String desc, String perm, String... aliases) {
        PluginCommand<Main> cmd = new PluginCommand<>(name, this);
        cmd.setDescription(desc);
        cmd.setPermission(perm);
        if (aliases.length > 0) {
            cmd.setAliases(aliases);
        }
        map.register("krikpunish", cmd);
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onPlayerCommand(PlayerCommandPreprocessEvent event) {
        String msg = event.getMessage().trim();
        if (!msg.startsWith("/")) return;
        String firstWord = msg.substring(1).split(" ")[0].toLowerCase(Locale.ROOT);
        if (firstWord.startsWith("essentialsnk:") || firstWord.startsWith("nukkit:")) {
            String base = firstWord.substring(firstWord.indexOf(':') + 1);
            if (blockedCmds.contains(base)) {
                event.setCancelled(true);
                event.getPlayer().sendMessage("§8[§cᴋʀɪᴋᴘᴜɴɪꜱʜ§8] §7Use §f/" + base + " §7directly!");
            }
        }
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onServerCommand(ServerCommandEvent event) {
        String msg = event.getCommand().trim();
        String firstWord = msg.split(" ")[0].toLowerCase(Locale.ROOT);
        if (firstWord.startsWith("essentialsnk:") || firstWord.startsWith("nukkit:")) {
            String base = firstWord.substring(firstWord.indexOf(':') + 1);
            if (blockedCmds.contains(base)) {
                event.setCancelled(true);
                event.getSender().sendMessage("§8[§cᴋʀɪᴋᴘᴜɴɪꜱʜ§8] §7Use §f" + base + " §7directly!");
            }
        }
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        String cmd = command.getName().toLowerCase(Locale.ROOT);

        switch (cmd) {
            case "rules" -> {
                sendRules(sender);
                return true;
            }
            case "ban" -> {
                if (!sender.hasPermission("krikpunish.ban")) {
                    sender.sendMessage("§8[§cᴋʀɪᴋᴘᴜɴɪꜱʜ§8] §cNo permission!");
                    return true;
                }
                if (args.length < 2) {
                    sender.sendMessage("§8[§cᴋʀɪᴋᴘᴜɴɪꜱʜ§8] §7Usage: §f/ban <player> <ruleCode|reason> [1s..10mo]");
                    return true;
                }
                handlePunish(sender, args, "BAN");
                return true;
            }
            case "unban" -> {
                if (!sender.hasPermission("krikpunish.unban")) {
                    sender.sendMessage("§8[§cᴋʀɪᴋᴘᴜɴɪꜱʜ§8] §cNo permission!");
                    return true;
                }
                if (args.length < 1) {
                    sender.sendMessage("§8[§cᴋʀɪᴋᴘᴜɴɪꜱʜ§8] §7Usage: §f/unban <player>");
                    return true;
                }
                String target = args[0].toLowerCase(Locale.ROOT);
                if (!punishments.exists("bans." + target)) {
                    sender.sendMessage("§8[§cᴋʀɪᴋᴘᴜɴɪꜱʜ§8] §c" + args[0] + " is not banned!");
                    return true;
                }
                punishments.remove("bans." + target);
                punishments.save();
                getServer().broadcastMessage("§8[§aᴜɴʙᴀɴ§8] §f" + args[0] + " §7was unbanned by §e" + sender.getName());
                return true;
            }
            case "mute" -> {
                if (!sender.hasPermission("krikpunish.mute")) {
                    sender.sendMessage("§8[§cᴋʀɪᴋᴘᴜɴɪꜱʜ§8] §cNo permission!");
                    return true;
                }
                if (args.length < 2) {
                    sender.sendMessage("§8[§cᴋʀɪᴋᴘᴜɴɪꜱʜ§8] §7Usage: §f/mute <player> <ruleCode|reason> [1s..10mo]");
                    return true;
                }
                handlePunish(sender, args, "MUTE");
                return true;
            }
            case "unmute" -> {
                if (!sender.hasPermission("krikpunish.unmute")) {
                    sender.sendMessage("§8[§cᴋʀɪᴋᴘᴜɴɪꜱʜ§8] §cNo permission!");
                    return true;
                }
                if (args.length < 1) {
                    sender.sendMessage("§8[§cᴋʀɪᴋᴘᴜɴɪꜱʜ§8] §7Usage: §f/unmute <player>");
                    return true;
                }
                String target = args[0].toLowerCase(Locale.ROOT);
                if (!punishments.exists("mutes." + target)) {
                    sender.sendMessage("§8[§cᴋʀɪᴋᴘᴜɴɪꜱʜ§8] §c" + args[0] + " is not muted!");
                    return true;
                }
                punishments.remove("mutes." + target);
                punishments.save();
                Player online = getServer().getPlayerExact(args[0]);
                if (online != null) {
                    online.sendMessage("§8[§aᴜɴᴍᴜᴛᴇ§8] §aYou have been unmuted!");
                }
                sender.sendMessage("§8[§aᴜɴᴍᴜᴛᴇ§8] §f" + args[0] + " §7has been unmuted.");
                return true;
            }
            case "kick" -> {
                if (!sender.hasPermission("krikpunish.kick")) {
                    sender.sendMessage("§8[§cᴋʀɪᴋᴘᴜɴɪꜱʜ§8] §cNo permission!");
                    return true;
                }
                if (args.length < 2) {
                    sender.sendMessage("§8[§cᴋʀɪᴋᴘᴜɴɪꜱʜ§8] §7Usage: §f/kick <player> <ruleCode|reason>");
                    return true;
                }
                Player target = getServer().getPlayer(args[0]);
                if (target == null) {
                    sender.sendMessage("§8[§cᴋʀɪᴋᴘᴜɴɪꜱʜ§8] §cPlayer not online!");
                    return true;
                }
                String reason = resolveReason(String.join(" ", Arrays.copyOfRange(args, 1, args.length)));
                String screen = "§8§m-------------------------\n"
                        + "§c§lᴋʀɪᴋᴄʀᴀꜰᴛ ɴᴇᴛᴡᴏʀᴋ\n\n"
                        + "§7You have been §cᴋɪᴄᴋᴇᴅ§7!\n"
                        + "§7Reason §8▸ §f" + reason + "\n"
                        + "§7Staff §8▸ §e" + sender.getName() + "\n"
                        + "§8§m-------------------------";
                target.kick(screen, false);
                getServer().broadcastMessage("§8[§cᴋɪᴄᴋ§8] §f" + target.getName() + " §7kicked by §e" + sender.getName() + " §8▸ §f" + reason);
                return true;
            }
            case "kill" -> {
                if (!sender.hasPermission("krikpunish.kill")) {
                    sender.sendMessage("§8[§cᴋʀɪᴋᴘᴜɴɪꜱʜ§8] §cNo permission!");
                    return true;
                }
                Player target;
                if (args.length == 0) {
                    if (!(sender instanceof Player p)) {
                        sender.sendMessage("§8[§cᴋʀɪᴋᴘᴜɴɪꜱʜ§8] §7Usage: §f/kill <player>");
                        return true;
                    }
                    target = p;
                } else {
                    target = getServer().getPlayer(args[0]);
                    if (target == null) {
                        sender.sendMessage("§8[§cᴋʀɪᴋᴘᴜɴɪꜱʜ§8] §cPlayer not online!");
                        return true;
                    }
                }
                EntityDamageEvent ev = new EntityDamageEvent(target, EntityDamageEvent.DamageCause.SUICIDE, 10000F);
                target.attack(ev);
                target.setHealth(0);
                sender.sendMessage("§8[§cᴋɪʟʟ§8] §7Killed §f" + target.getName() + "§7.");
                return true;
            }
        }
        return false;
    }

    private void handlePunish(CommandSender sender, String[] args, String action) {
        String rawName = args[0];
        Player online = getServer().getPlayer(rawName);
        String targetName = online != null ? online.getName() : rawName;
        String key = targetName.toLowerCase(Locale.ROOT);

        String codeOrText = args[1];
        String ruleTitle = rulesConfig.getString("rules." + codeOrText + ".title", "");
        String ruleTime = rulesConfig.getString("rules." + codeOrText + ".time", "10mo");

        String reason;
        String timeStr;

        if (!ruleTitle.isEmpty()) {
            reason = "[" + codeOrText + "] " + ruleTitle;
            timeStr = (args.length >= 3 && isDuration(args[2])) ? args[2] : ruleTime;
        } else {
            String lastArg = args[args.length - 1];
            if (args.length >= 3 && isDuration(lastArg)) {
                timeStr = lastArg;
                reason = String.join(" ", Arrays.copyOfRange(args, 1, args.length - 1));
            } else {
                timeStr = "10mo";
                reason = String.join(" ", Arrays.copyOfRange(args, 1, args.length));
            }
        }

        long rawMillis = parseRawDuration(timeStr);
        boolean capped = false;
        long durationMillis = rawMillis;

        if (rawMillis > MAX_DURATION_MILLIS) {
            durationMillis = MAX_DURATION_MILLIS;
            capped = true;
        }

        long expiresAt = durationMillis < 0 ? -1L : System.currentTimeMillis() + durationMillis;
        String formattedDuration = durationMillis < 0 ? "Permanent" : (capped ? "10mo" : timeStr.toLowerCase(Locale.ROOT));

        if (capped) {
            sender.sendMessage("§8[§eᴋʀɪᴋᴘᴜɴɪꜱʜ§8] §eMax time limit 10 months (10mo) hai — duration ko 10mo par set kiya gaya hai.");
        }

        if (action.equals("BAN")) {
            punishments.set("bans." + key + ".name", targetName);
            punishments.set("bans." + key + ".reason", reason);
            punishments.set("bans." + key + ".by", sender.getName());
            punishments.set("bans." + key + ".duration", formattedDuration);
            punishments.set("bans." + key + ".expires", expiresAt);
            punishments.save();

            if (online != null) {
                online.kick(formatBanScreen(reason, sender.getName(), formattedDuration, expiresAt), false);
            }
            getServer().broadcastMessage("§8[§cʙᴀɴ§8] §f" + targetName + " §7banned by §e" + sender.getName() + " §8(§c" + formattedDuration + "§8) §8▸ §f" + reason);
        } else {
            punishments.set("mutes." + key + ".name", targetName);
            punishments.set("mutes." + key + ".reason", reason);
            punishments.set("mutes." + key + ".by", sender.getName());
            punishments.set("mutes." + key + ".duration", formattedDuration);
            punishments.set("mutes." + key + ".expires", expiresAt);
            punishments.save();

            if (online != null) {
                online.sendMessage("§8[§cᴍᴜᴛᴇ§8] §cYou are muted! §7Duration: §e" + formattedDuration + " §8▸ §f" + reason);
            }
            getServer().broadcastMessage("§8[§6ᴍᴜᴛᴇ§8] §f" + targetName + " §7muted by §e" + sender.getName() + " §8(§e" + formattedDuration + "§8) §8▸ §f" + reason);
        }
    }

    private String resolveReason(String input) {
        String first = input.split(" ")[0];
        String ruleTitle = rulesConfig.getString("rules." + first + ".title", "");
        if (!ruleTitle.isEmpty()) {
            return "[" + first + "] " + ruleTitle;
        }
        return input;
    }

    private void sendRules(CommandSender sender) {
        sender.sendMessage("§8§m----------------------------------");
        sender.sendMessage("§c§lᴋʀɪᴋᴄʀᴀꜰᴛ ʀᴜʟᴇꜱ & ᴘᴜɴɪꜱʜᴍᴇɴᴛꜱ");
        Map<String, Object> section = rulesConfig.getSection("rules").getAllMap();
        for (String code : section.keySet()) {
            String title = rulesConfig.getString("rules." + code + ".title", "");
            String type = rulesConfig.getString("rules." + code + ".type", "BAN");
            String time = rulesConfig.getString("rules." + code + ".time", "10mo");
            String tag = type.equals("KICK") ? "§eKick" : "§c" + type + " (" + time + ")";
            sender.sendMessage("§6" + code + " §8▸ §f" + title + " §8[" + tag + "§8]");
        }
        sender.sendMessage("§8§m----------------------------------");
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onLogin(PlayerLoginEvent event) {
        Player player = event.getPlayer();
        String key = player.getName().toLowerCase(Locale.ROOT);
        if (!punishments.exists("bans." + key)) return;

        long expires = punishments.getLong("bans." + key + ".expires", -1L);
        if (expires > 0 && System.currentTimeMillis() >= expires) {
            punishments.remove("bans." + key);
            punishments.save();
            return;
        }

        String reason = punishments.getString("bans." + key + ".reason", "Rule Violation");
        String by = punishments.getString("bans." + key + ".by", "Console");
        String duration = punishments.getString("bans." + key + ".duration", "10mo");

        event.setKickMessage(formatBanScreen(reason, by, duration, expires));
        event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onChat(PlayerChatEvent event) {
        Player player = event.getPlayer();
        String key = player.getName().toLowerCase(Locale.ROOT);
        if (!punishments.exists("mutes." + key)) return;

        long expires = punishments.getLong("mutes." + key + ".expires", -1L);
        if (expires > 0 && System.currentTimeMillis() >= expires) {
            punishments.remove("mutes." + key);
            punishments.save();
            return;
        }

        String reason = punishments.getString("mutes." + key + ".reason", "Rule Violation");
        String rem = expires < 0 ? "Permanent" : formatRemaining(expires - System.currentTimeMillis());
        player.sendMessage("§8[§cᴍᴜᴛᴇ§8] §cYou are muted! §7Remaining: §e" + rem + " §8▸ §f" + reason);
        event.setCancelled(true);
    }

    private String formatBanScreen(String reason, String by, String duration, long expires) {
        String rem = expires < 0 ? "Never (Permanent)" : formatRemaining(expires - System.currentTimeMillis());
        return "§8§m-------------------------\n"
                + "§c§lᴋʀɪᴋᴄʀᴀꜰᴛ ɴᴇᴛᴡᴏʀᴋ\n\n"
                + "§7You are §c§lʙᴀɴɴᴇᴅ §7from this server!\n"
                + "§7Reason §8▸ §f" + reason + "\n"
                + "§7Duration §8▸ §e" + duration + "\n"
                + "§7Expires In §8▸ §e" + rem + "\n"
                + "§7Banned By §8▸ §f" + by + "\n"
                + "§8§m-------------------------";
    }

    private boolean isDuration(String str) {
        return str.equalsIgnoreCase("perm") || str.matches("(?i)^\\d+(s|sec|m|min|h|hr|d|day|w|wk|mo|mon|month)$");
    }

    private long parseRawDuration(String str) {
        if (str == null || str.equalsIgnoreCase("perm") || str.equals("0")) return -1L;
        try {
            String lower = str.toLowerCase(Locale.ROOT);
            int idx = 0;
            while (idx < lower.length() && Character.isDigit(lower.charAt(idx))) {
                idx++;
            }
            if (idx == 0 || idx == lower.length()) return -1L;

            long val = Long.parseLong(lower.substring(0, idx));
            if (val < 1) val = 1;
            String unit = lower.substring(idx);

            return switch (unit) {
                case "s", "sec" -> val * 1_000L;
                case "m", "min" -> val * 60_000L;
                case "h", "hr" -> val * 3_600_000L;
                case "d", "day" -> val * 86_400_000L;
                case "w", "wk" -> val * 7L * 86_400_000L;
                case "mo", "mon", "month" -> val * 30L * 86_400_000L;
                default -> -1L;
            };
        } catch (Exception e) {
            return -1L;
        }
    }

    private String formatRemaining(long millis) {
        if (millis <= 0) return "0s";
        long sec = millis / 1000;
        long months = sec / 2_592_000L;
        sec %= 2_592_000L;
        long days = sec / 86_400L;
        sec %= 86_400L;
        long hrs = sec / 3_600L;
        sec %= 3_600L;
        long mins = sec / 60L;
        sec %= 60L;

        if (months > 0) return months + "mo " + days + "d " + hrs + "h";
        if (days > 0) return days + "d " + hrs + "h " + mins + "m";
        if (hrs > 0) return hrs + "h " + mins + "m";
        if (mins > 0) return mins + "m " + sec + "s";
        return sec + "s";
    }
}
