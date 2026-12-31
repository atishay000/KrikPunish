package com.krik.punish;

import cn.nukkit.command.SimpleCommandMap;
import cn.nukkit.Player;
import cn.nukkit.command.Command;
import cn.nukkit.command.CommandMap;
import cn.nukkit.command.CommandSender;
import cn.nukkit.command.PluginCommand;
import cn.nukkit.event.EventHandler;
import cn.nukkit.event.EventPriority;
import cn.nukkit.event.Listener;
import cn.nukkit.event.entity.EntityDamageEvent;
import cn.nukkit.event.player.PlayerChatEvent;
import cn.nukkit.event.player.PlayerLoginEvent;
import cn.nukkit.plugin.PluginBase;
import cn.nukkit.utils.Config;
import cn.nukkit.utils.TextFormat;

import java.io.File;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class Main extends PluginBase implements Listener {

    private Config messages;
    private Config data;
    private static final Pattern TIME_PATTERN = Pattern.compile("^(\\d+)([smhdw])$", Pattern.CASE_INSENSITIVE);

    @Override
    public void onEnable() {
        getDataFolder().mkdirs();
        saveDefaultConfig();
        if (!new File(getDataFolder(), "messages.yml").exists()) {
            saveResource("messages.yml", false);
        }
        loadFiles();
        overrideVanillaCommands();
        getServer().getPluginManager().registerEvents(this, this);
        getLogger().info(TextFormat.GREEN + "KrikPunish v2.0 (Rule-Code System) enabled!");
    }

    @Override
    public void onDisable() {
        if (data != null) data.save();
    }

    private void loadFiles() {
        reloadConfig();
        messages = new Config(new File(getDataFolder(), "messages.yml"), Config.YAML);
        data = new Config(new File(getDataFolder(), "punishments.yml"), Config.YAML);
    }

    private void overrideVanillaCommands() {
        CommandMap map = getServer().getCommandMap();
        String[] oldCmds = {"ban", "ban-ip", "pardon", "unban", "mute", "unmute", "kick", "kill", "rules"};
        for (String name : oldCmds) {
            Command ex = map.getCommand(name);
            if (ex != null && !(ex instanceof PluginCommand && ((PluginCommand<?>) ex).((SimpleCommandMap) map).getCommands() == this)) {
                map.getCommands().remove(name);
            }
        }
        for (String myCmd : new String[]{"rules", "ban", "unban", "mute", "unmute", "kick", "kill", "kp"}) {
            PluginCommand<?> pc = (PluginCommand<?>) getCommand(myCmd);
            if (pc != null) map.register("krikpunish", pc);
        }
    }

    private String msg(String key) {
        return TextFormat.colorize('&', messages.getString(key, key));
    }

    private String pMsg(String key) {
        return msg("prefix") + msg(key);
    }

    private void broadcast(String text) {
        if (getConfig().getBoolean("settings.broadcast-punishments", true)) {
            getServer().broadcastMessage(text);
        }
    }

    private long parseDurationMillis(String input) {
        if (input == null || input.equalsIgnoreCase("perm") || input.equalsIgnoreCase("permanent")) {
            return -1L;
        }
        Matcher m = TIME_PATTERN.matcher(input);
        if (!m.matches()) return -2L;
        long val = Long.parseLong(m.group(1));
        switch (m.group(2).toLowerCase()) {
            case "s": return val * 1000L;
            case "m": return val * 60_000L;
            case "h": return val * 3_600_000L;
            case "d": return val * 86_400_000L;
            case "w": return val * 604_800_000L;
            default: return -2L;
        }
    }

    private String formatRemaining(long expiry) {
        if (expiry <= 0) return "Permanent";
        long diff = expiry - System.currentTimeMillis();
        if (diff <= 0) return "Expired";
        long sec = diff / 1000;
        long days = sec / 86400; sec %= 86400;
        long hrs = sec / 3600; sec %= 3600;
        long mins = sec / 60; sec %= 60;
        StringBuilder sb = new StringBuilder();
        if (days > 0) sb.append(days).append("d ");
        if (hrs > 0) sb.append(hrs).append("h ");
        if (mins > 0) sb.append(mins).append("m ");
        if (days == 0 && hrs == 0 && mins == 0) sb.append(sec).append("s");
        return sb.toString().trim();
    }

    private boolean isValidRule(String ruleCode) {
        return ruleCode != null && getConfig().isSection("rules." + ruleCode);
    }

    private String getRuleReason(String ruleCode) {
        return getConfig().getString("rules." + ruleCode + ".reason", "Rule Violation");
    }

    private String getRuleDefaultDuration(String ruleCode) {
        return getConfig().getString("rules." + ruleCode + ".default-duration", "perm");
    }

    private boolean hasBypass(String targetName) {
        Player p = getServer().getPlayerExact(targetName);
        return p != null && p.hasPermission("krikpunish.bypass");
    }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        String name = cmd.getName().toLowerCase();
        String staff = sender.getName();

        if (name.equals("rules")) {
            if (!sender.hasPermission("krikpunish.rules")) {
                sender.sendMessage(pMsg("no-permission"));
                return true;
            }
            sender.sendMessage(msg("rules-header"));
            if (getConfig().isSection("rules")) {
                for (String code : getConfig().getSection("rules").getKeys(false)) {
                    sender.sendMessage(msg("rules-line")
                        .replace("%rule%", code)
                        .replace("%reason%", getRuleReason(code))
                        .replace("%duration%", getRuleDefaultDuration(code)));
                }
            }
            sender.sendMessage(msg("rules-footer"));
            return true;
        }

        if (name.equals("kp")) {
            if (!sender.hasPermission("krikpunish.admin")) {
                sender.sendMessage(pMsg("no-permission"));
                return true;
            }
            loadFiles();
            sender.sendMessage(pMsg("reloaded"));
            return true;
        }

        if (!sender.hasPermission("krikpunish." + name)) {
            sender.sendMessage(pMsg("no-permission"));
            return true;
        }

        if (name.equals("ban") || name.equals("mute")) {
            if (args.length < 2) {
                sender.sendMessage(msg("prefix") + "§cUsage: /" + name + " <player> [time] <ruleNumber> (e.g., /" + name + " Steve 2.1)");
                return true;
            }
            Player online = getServer().getPlayer(args[0]);
            String target = (online != null) ? online.getName() : args[0];
            String key = target.toLowerCase();

            if (hasBypass(target) && !sender.isOp()) {
                sender.sendMessage(pMsg("cannot-punish-bypass"));
                return true;
            }

            String ruleCode;
            long durMillis;
            if (args.length == 2) {
                ruleCode = args[1];
                if (!isValidRule(ruleCode)) {
                    sender.sendMessage(pMsg("invalid-rule"));
                    return true;
                }
                durMillis = parseDurationMillis(getRuleDefaultDuration(ruleCode));
            } else {
                durMillis = parseDurationMillis(args[1]);
                ruleCode = args[2];
                if (durMillis == -2L || !isValidRule(ruleCode)) {
                    sender.sendMessage(pMsg("invalid-rule"));
                    return true;
                }
            }

            long expiry = (durMillis > 0) ? System.currentTimeMillis() + durMillis : -1L;
            String reason = getRuleReason(ruleCode);
            String durText = formatRemaining(expiry);

            String sec = name.equals("ban") ? "bans." + key : "mutes." + key;
            data.set(sec + ".name", target);
            data.set(sec + ".rule", ruleCode);
            data.set(sec + ".reason", reason);
            data.set(sec + ".staff", staff);
            data.set(sec + ".expiry", expiry);
            data.save();

            if (name.equals("ban")) {
                broadcast(msg("broadcast-ban")
                    .replace("%player%", target).replace("%staff%", staff)
                    .replace("%duration%", durText).replace("%rule%", ruleCode).replace("%reason%", reason));
                if (online != null) {
                    online.kick(msg("ban-screen")
                        .replace("%rule%", ruleCode).replace("%reason%", reason)
                        .replace("%duration%", durText).replace("%staff%", staff), false);
                }
            } else {
                broadcast(msg("broadcast-mute")
                    .replace("%player%", target).replace("%staff%", staff)
                    .replace("%duration%", durText).replace("%rule%", ruleCode).replace("%reason%", reason));
                if (online != null) {
                    online.sendMessage(pMsg("muted-chat")
                        .replace("%rule%", ruleCode).replace("%reason%", reason).replace("%duration%", durText));
                }
            }
            return true;
        }

        if (name.equals("unban") || name.equals("unmute")) {
            if (args.length < 1) {
                sender.sendMessage(msg("prefix") + "§cUsage: /" + name + " <player>");
                return true;
            }
            String key = args[0].toLowerCase();
            String sec = name.equals("unban") ? "bans." + key : "mutes." + key;
            if (!data.exists(sec)) {
                sender.sendMessage(pMsg(name.equals("unban") ? "not-banned" : "not-muted").replace("%player%", args[0]));
                return true;
            }
            String realName = data.getString(sec + ".name", args[0]);
            data.remove(sec);
            data.save();
            broadcast(msg(name.equals("unban") ? "broadcast-unban" : "broadcast-unmute")
                .replace("%player%", realName).replace("%staff%", staff));
            return true;
        }

        if (name.equals("kick") || name.equals("kill")) {
            if (args.length < 2) {
                sender.sendMessage(msg("prefix") + "§cUsage: /" + name + " <player> <ruleNumber> (e.g., /" + name + " Steve 3.1)");
                return true;
            }
            Player target = getServer().getPlayer(args[0]);
            if (target == null) {
                sender.sendMessage(pMsg("player-offline").replace("%player%", args[0]));
                return true;
            }
            if (target.hasPermission("krikpunish.bypass") && !sender.isOp()) {
                sender.sendMessage(pMsg("cannot-punish-bypass"));
                return true;
            }
            String ruleCode = args[1];
            if (!isValidRule(ruleCode)) {
                sender.sendMessage(pMsg("invalid-rule"));
                return true;
            }
            String reason = getRuleReason(ruleCode);

            if (name.equals("kick")) {
                broadcast(msg("broadcast-kick")
                    .replace("%player%", target.getName()).replace("%staff%", staff)
                    .replace("%rule%", ruleCode).replace("%reason%", reason));
                target.kick(msg("kick-screen")
                    .replace("%rule%", ruleCode).replace("%reason%", reason).replace("%staff%", staff), false);
            } else {
                target.attack(new EntityDamageEvent(target, EntityDamageEvent.DamageCause.SUICIDE, 10000f));
                target.setHealth(0);
                target.sendMessage(pMsg("killed-target")
                    .replace("%staff%", staff).replace("%rule%", ruleCode).replace("%reason%", reason));
                broadcast(msg("broadcast-kill")
                    .replace("%player%", target.getName()).replace("%staff%", staff)
                    .replace("%rule%", ruleCode).replace("%reason%", reason));
            }
            return true;
        }
        return false;
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onLogin(PlayerLoginEvent e) {
        String key = e.getPlayer().getName().toLowerCase();
        String sec = "bans." + key;
        if (!data.exists(sec)) return;

        long expiry = data.getLong(sec + ".expiry", -1L);
        if (expiry > 0 && System.currentTimeMillis() >= expiry) {
            data.remove(sec);
            data.save();
            return;
        }
        e.setKickMessage(msg("ban-screen")
            .replace("%rule%", data.getString(sec + ".rule", "2.1"))
            .replace("%reason%", data.getString(sec + ".reason", "Rule Violation"))
            .replace("%duration%", formatRemaining(expiry))
            .replace("%staff%", data.getString(sec + ".staff", "Console")));
        e.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onChat(PlayerChatEvent e) {
        String key = e.getPlayer().getName().toLowerCase();
        String sec = "mutes." + key;
        if (!data.exists(sec)) return;

        long expiry = data.getLong(sec + ".expiry", -1L);
        if (expiry > 0 && System.currentTimeMillis() >= expiry) {
            data.remove(sec);
            data.save();
            return;
        }
        e.setCancelled(true);
        e.getPlayer().sendMessage(pMsg("muted-chat")
            .replace("%rule%", data.getString(sec + ".rule", "1.1"))
            .replace("%reason%", data.getString(sec + ".reason", "Rule Violation"))
            .replace("%duration%", formatRemaining(expiry)));
    }
}
