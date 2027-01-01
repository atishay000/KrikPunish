package com.krik.punish;

import cn.nukkit.Player;
import cn.nukkit.Server;
import cn.nukkit.command.Command;
import cn.nukkit.command.CommandMap;
import cn.nukkit.command.CommandSender;
import cn.nukkit.command.PluginCommand;
import cn.nukkit.event.EventHandler;
import cn.nukkit.event.EventPriority;
import cn.nukkit.event.Listener;
import cn.nukkit.event.player.PlayerChatEvent;
import cn.nukkit.event.player.PlayerFormRespondedEvent;
import cn.nukkit.event.player.PlayerPreLoginEvent;
import cn.nukkit.form.element.ElementButton;
import cn.nukkit.form.element.ElementButtonImageData;
import cn.nukkit.form.response.FormResponseSimple;
import cn.nukkit.form.window.FormWindowSimple;
import cn.nukkit.plugin.PluginBase;
import cn.nukkit.utils.Config;
import cn.nukkit.utils.TextFormat;

import java.io.File;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class Main extends PluginBase implements Listener {

    private static final int FORM_RULES_MAIN = 88401;
    private static final int FORM_RULES_SUB = 88402;
    private static final long MAX_DURATION_MS = 10L * 30L * 24L * 60L * 60L * 1000L; // 10 months

    private Config punishmentsConfig;
    private Config messagesConfig;

    @Override
    public void onEnable() {
        if (!getDataFolder().exists()) {
            getDataFolder().mkdirs();
        }
        setupMessagesYml();
        punishmentsConfig = new Config(new File(getDataFolder(), "punishments.yml"), Config.YAML);
        punishmentsConfig.save();

        overrideEssentialsCommands();
        getServer().getPluginManager().registerEvents(this, this);
        getLogger().info(TextFormat.GREEN + "KrikPunish enabled with auto-saved messages.yml!");
    }

    @Override
    public void onDisable() {
        if (punishmentsConfig != null) {
            punishmentsConfig.save();
        }
        if (messagesConfig != null) {
            messagesConfig.save();
        }
    }

    // ==================== AUTO-SAVE MESSAGES.YML ====================

    private void setupMessagesYml() {
        File msgFile = new File(getDataFolder(), "messages.yml");
        if (!msgFile.exists() && getResource("messages.yml") != null) {
            saveResource("messages.yml", false);
        }
        messagesConfig = new Config(msgFile, Config.YAML);

        // Menu defaults
        setDefaultMsg("menu.main-title", "&d✦ &5KRIKCRAFT &d✦ &fSERVER RULES");
        setDefaultMsg("menu.main-content", "&7Choose a category:");
        setDefaultMsg("menu.btn-server-rules", "&f✦ SERVER RULES");
        setDefaultMsg("menu.btn-game-rules", "&f⚔ GAME RULES");
        setDefaultMsg("menu.btn-chat-rules", "&f✎ CHAT RULES");
        setDefaultMsg("menu.btn-back", "&eBack");
        setDefaultMsg("menu.btn-close", "&cClose");
        setDefaultMsg("menu.title-server-rules", "&fSERVER RULES");
        setDefaultMsg("menu.title-game-rules", "&fGAME RULES");
        setDefaultMsg("menu.title-chat-rules", "&fCHAT RULES");

        // General & Punishment messages
        setDefaultMsg("messages.only-player", "&cYe command sirf in-game player chala sakta hai.");
        setDefaultMsg("messages.invalid-time", "&cInvalid time! Use 1s to 10mo (Example: 30m, 12h, 3d, 10mo).");
        setDefaultMsg("messages.invalid-rule", "&cInvalid rule number! Valid numbers: &e1.1-1.8&c, &e2.1-2.9&c, &e3.1-3.9");
        setDefaultMsg("messages.player-offline", "&cPlayer online nahi hai.");

        setDefaultMsg("messages.ban-usage", "&cUsage: /ban <player> <time> <rule_number> (Example: /ban Steve 3d 2.1)");
        setDefaultMsg("messages.ban-screen", "&cYou are BANNED!\n&7Reason: &f%reason%\n&7Duration: &e%time%");
        setDefaultMsg("messages.ban-login-screen", "&cYou are BANNED from this server!\n&7Rule: &f%reason%\n&7Time Left: &e%time%");
        setDefaultMsg("messages.ban-broadcast", "&c[Punish] &f%player% &7was banned for &e%time% &7| Rule: &f%reason%");

        setDefaultMsg("messages.unban-usage", "&cUsage: /unban <player>");
        setDefaultMsg("messages.not-banned", "&cPlayer &f%player% &cbanned nahi hai.");
        setDefaultMsg("messages.unban-success", "&aPlayer &f%player% &ako unban kar diya gaya hai.");

        setDefaultMsg("messages.mute-usage", "&cUsage: /mute <player> <time> <rule_number> (Example: /mute Steve 30m 3.1)");
        setDefaultMsg("messages.mute-target", "&cYou have been MUTED for &e%time% &7| Rule: &f%reason%");
        setDefaultMsg("messages.mute-chat-blocked", "&cYou are MUTED! &7Rule: &f%reason% &7| Time Left: &e%time%");
        setDefaultMsg("messages.mute-broadcast", "&e[Punish] &f%player% &7was muted for &e%time% &7| Rule: &f%reason%");

        setDefaultMsg("messages.unmute-usage", "&cUsage: /unmute <player>");
        setDefaultMsg("messages.not-muted", "&cPlayer &f%player% &cmuted nahi hai.");
        setDefaultMsg("messages.unmute-target", "&aYou have been unmuted!");
        setDefaultMsg("messages.unmute-success", "&aPlayer &f%player% &ako unmute kar diya gaya hai.");

        setDefaultMsg("messages.kick-usage", "&cUsage: /kick <player> <rule_number> (Example: /kick Steve 1.1)");
        setDefaultMsg("messages.kick-screen", "&cYou were KICKED!\n&7Rule: &f%reason%");
        setDefaultMsg("messages.kick-broadcast", "&6[Punish] &f%player% &7was kicked | Rule: &f%reason%");

        setDefaultMsg("messages.kill-usage", "&cUsage: /kill <player>");
        setDefaultMsg("messages.kill-success", "&aKilled &f%player%");

        // Rules 1.1 - 1.8
        addRuleDefault("1.1", "1.1 - Respect (Respect players and staff)", "&b1.1 - Respect &fRespect players and staff. &7(Up to 30m Mute - No Warning)");
        addRuleDefault("1.2", "1.2 - Cheating (No hacks, cheats, or unfair modifications)", "&b1.2 - Cheating &fNo hacks, cheats, or unfair modifications. &7(Up to 3 Days Ban - No Warning)");
        addRuleDefault("1.3", "1.3 - Exploits (Do not abuse bugs, glitches, or exploits)", "&b1.3 - Exploits &fDo not abuse bugs, glitches, or exploits. &7(Up to 3 Days Ban + Warning)");
        addRuleDefault("1.4", "1.4 - Advertising (No advertising other servers or services)", "&b1.4 - Advertising &fNo advertising other servers or services. &7(Up to 3 Days Ban - No Warning)");
        addRuleDefault("1.5", "1.5 - Scamming (Do not intentionally scam or deceive players)", "&b1.5 - Scamming &fDo not intentionally scam or deceive players. &7(Up to 3 Days Ban + Warning)");
        addRuleDefault("1.6", "1.6 - Trolling (Do not intentionally ruin the experience of other players)", "&b1.6 - Trolling &fDo not intentionally ruin the experience of other players. &7(Up to 3 Days Ban + Warning)");
        addRuleDefault("1.7", "1.7 - Harassment (No bullying, threats, or targeted harassment)", "&b1.7 - Harassment &fNo bullying, threats, or targeted harassment. &7(Up to 3 Days Ban + Warning)");
        addRuleDefault("1.8", "1.8 - Punishment Evasion (Do not bypass bans, mutes, or other punishments)", "&b1.8 - Punishment Evasion &fDo not bypass bans, mutes, or other punishments. &7(Up to 3 Days Ban - No Warning)");

        // Rules 2.1 - 2.9
        addRuleDefault("2.1", "2.1 - Hacking (No combat hacks, x-ray, fly, reach, kill-aura, or similar cheats)", "&c2.1 - Hacking &fNo combat hacks, x-ray, fly, reach, kill-aura, or similar cheats. &7(Up to 3 Days Ban - No Warning)");
        addRuleDefault("2.2", "2.2 - Duplication (No item, money, or resource duplication)", "&c2.2 - Duplication &fNo item, money, or resource duplication. &7(Up to 3 Days Ban - No Warning)");
        addRuleDefault("2.3", "2.3 - Bug Abuse (Do not use bugs to gain an unfair advantage)", "&c2.3 - Bug Abuse &fDo not use bugs to gain an unfair advantage. &7(Up to 3 Days Ban + Warning)");
        addRuleDefault("2.4", "2.4 - Griefing (Do not destroy protected builds or server property)", "&c2.4 - Griefing &fDo not destroy protected builds or server property. &7(Up to 3 Days Ban + Warning)");
        addRuleDefault("2.5", "2.5 - Stealing (Do not steal from protected or claimed areas)", "&c2.5 - Stealing &fDo not steal from protected or claimed areas. &7(Up to 3 Days Ban + Warning)");
        addRuleDefault("2.6", "2.6 - Protection Bypass (Do not bypass claims, regions, or protection systems)", "&c2.6 - Protection Bypass &fDo not bypass claims, regions, or protection systems. &7(Up to 3 Days Ban - No Warning)");
        addRuleDefault("2.7", "2.7 - Lag Abuse (Do not intentionally cause excessive server lag)", "&c2.7 - Lag Abuse &fDo not intentionally cause excessive server lag. &7(Up to 3 Days Ban - No Warning)");
        addRuleDefault("2.8", "2.8 - PvP Exploits (Do not abuse glitches or unfair mechanics during PvP)", "&c2.8 - PvP Exploits &fDo not abuse glitches or unfair mechanics during PvP. &7(Up to 3 Days Ban + Warning)");
        addRuleDefault("2.9", "2.9 - Punishment Abuse (Do not ban, mute, or kick any player without a valid reason)", "&c2.9 - Punishment Abuse &fDo not ban, mute, or kick any player without a valid reason. &7(Ban Time up to 3 Days + Warning)");

        // Rules 3.1 - 3.9
        addRuleDefault("3.1", "3.1 - Spam (Do not spam or flood the chat)", "&e3.1 - Spam &fDo not spam or flood the chat. &7(Up to 30m Mute - No Warning)");
        addRuleDefault("3.2", "3.2 - Caps (Do not excessively use CAPS)", "&e3.2 - Caps &fDo not excessively use CAPS. &7(Up to 30m Mute - No Warning)");
        addRuleDefault("3.3", "3.3 - Harassment (No bullying, threats, or targeted insults)", "&e3.3 - Harassment &fNo bullying, threats, or targeted insults. &7(Up to 3 Days Ban + Warning)");
        addRuleDefault("3.4", "3.4 - Inappropriate Content (No inappropriate or sexual content)", "&e3.4 - Inappropriate Content &fNo inappropriate or sexual content. &7(Up to 3 Days Ban - No Warning)");
        addRuleDefault("3.5", "3.5 - Advertising (No advertising other servers or services)", "&e3.5 - Advertising &fNo advertising other servers or services. &7(Up to 3 Days Ban - No Warning)");
        addRuleDefault("3.6", "3.6 - Filter Bypass (Do not intentionally bypass the chat filter)", "&e3.6 - Filter Bypass &fDo not intentionally bypass the chat filter. &7(Up to 30m Mute - No Warning)");
        addRuleDefault("3.7", "3.7 - Impersonation (Do not pretend to be staff or another player)", "&e3.7 - Impersonation &fDo not pretend to be staff or another player. &7(Up to 3 Days Ban + Warning)");
        addRuleDefault("3.8", "3.8 - Disruption (Do not intentionally disrupt chat or conversations)", "&e3.8 - Disruption &fDo not intentionally disrupt chat or conversations. &7(Up to 30m Mute - No Warning)");
        addRuleDefault("3.9", "3.9 - Begging for Ranks (Do not beg staff or other players for ranks)", "&e3.9 - Begging for Ranks &fDo not beg staff or other players for ranks. &7(Up to 30m Mute - No Warning)");

        messagesConfig.save();
    }

    private void setDefaultMsg(String path, String value) {
        if (!messagesConfig.exists(path)) {
            messagesConfig.set(path, value);
        }
    }

    private void addRuleDefault(String num, String reason, String menuText) {
        setDefaultMsg("rules." + num + ".reason", reason);
        setDefaultMsg("rules." + num + ".menu", menuText);
    }

    private String getMsg(String path) {
        String raw = messagesConfig.getString(path, path);
        return TextFormat.colorize('&', raw);
    }

    private String getRuleReason(String ruleNum) {
        String path = "rules." + ruleNum + ".reason";
        if (!messagesConfig.exists(path)) {
            return null;
        }
        return TextFormat.colorize('&', messagesConfig.getString(path));
    }

    // ==================== COMMAND OVERRIDE ====================

    private void overrideEssentialsCommands() {
        CommandMap map = getServer().getCommandMap();
        String[] cmds = {"rules", "ban", "unban", "pardon", "mute", "unmute", "kick", "kill",
                "erules", "eban", "eunban", "emute", "eunmute", "ekick", "ekill"};

        for (String name : cmds) {
            Command existing = map.getCommand(name);
            if (existing != null && !(existing instanceof PluginCommand && ((PluginCommand<?>) existing).getPlugin() == this)) {
                existing.unregister(map);
                map.getCommands().remove(name);
            }
        }

        registerOurCommand("rules");
        registerOurCommand("ban");
        registerOurCommand("unban");
        registerOurCommand("mute");
        registerOurCommand("unmute");
        registerOurCommand("kick");
        registerOurCommand("kill");
    }

    private void registerOurCommand(String name) {
        PluginCommand<Main> cmd = new PluginCommand<>(name, this);
        cmd.setExecutor(this);
        cmd.setPermission("krikpunish." + name);
        if (name.equals("unban")) {
            cmd.setAliases(new String[]{"pardon"});
        }
        getServer().getCommandMap().register("krikpunish", cmd);
    }

    // ==================== /RULES UI MENU ====================

    private void openMainRulesMenu(Player player) {
        FormWindowSimple form = new FormWindowSimple(getMsg("menu.main-title"), getMsg("menu.main-content"));

        form.addButton(new ElementButton(getMsg("menu.btn-server-rules"),
                new ElementButtonImageData(ElementButtonImageData.IMAGE_DATA_TYPE_PATH, "textures/items/book_normal")));
        form.addButton(new ElementButton(getMsg("menu.btn-game-rules"),
                new ElementButtonImageData(ElementButtonImageData.IMAGE_DATA_TYPE_PATH, "textures/items/diamond_sword")));
        form.addButton(new ElementButton(getMsg("menu.btn-chat-rules"),
                new ElementButtonImageData(ElementButtonImageData.IMAGE_DATA_TYPE_PATH, "textures/items/paper")));
        form.addButton(new ElementButton(getMsg("menu.btn-close")));

        player.showFormWindow(form, FORM_RULES_MAIN);
    }

    private void openCategoryRulesPage(Player player, String titleKey, List<String> ruleNumbers) {
        StringBuilder content = new StringBuilder();
        for (String num : ruleNumbers) {
            content.append(getMsg("rules." + num + ".menu")).append("\n\n");
        }

        FormWindowSimple form = new FormWindowSimple(getMsg(titleKey), content.toString());
        form.addButton(new ElementButton(getMsg("menu.btn-back")));
        form.addButton(new ElementButton(getMsg("menu.btn-close")));
        player.showFormWindow(form, FORM_RULES_SUB);
    }

    @EventHandler
    public void onFormResponse(PlayerFormRespondedEvent event) {
        Player player = event.getPlayer();
        int formId = event.getFormID();
        if (event.wasClosed() || !(event.getResponse() instanceof FormResponseSimple response)) {
            return;
        }

        int buttonId = response.getClickedButtonId();
        if (formId == FORM_RULES_MAIN) {
            switch (buttonId) {
                case 0 -> openCategoryRulesPage(player, "menu.title-server-rules",
                        List.of("1.1", "1.2", "1.3", "1.4", "1.5", "1.6", "1.7", "1.8"));
                case 1 -> openCategoryRulesPage(player, "menu.title-game-rules",
                        List.of("2.1", "2.2", "2.3", "2.4", "2.5", "2.6", "2.7", "2.8", "2.9"));
                case 2 -> openCategoryRulesPage(player, "menu.title-chat-rules",
                        List.of("3.1", "3.2", "3.3", "3.4", "3.5", "3.6", "3.7", "3.8", "3.9"));
                default -> { /* Close */ }
            }
        } else if (formId == FORM_RULES_SUB) {
            if (buttonId == 0) {
                openMainRulesMenu(player);
            }
        }
    }

    // ==================== COMMANDS ====================

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        String cmd = command.getName().toLowerCase();

        switch (cmd) {
            case "rules" -> {
                if (!(sender instanceof Player player)) {
                    sender.sendMessage(getMsg("messages.only-player"));
                    return true;
                }
                openMainRulesMenu(player);
                return true;
            }

            case "ban" -> {
                if (args.length < 3) {
                    sender.sendMessage(getMsg("messages.ban-usage"));
                    return true;
                }
                String targetName = args[0];
                long durationMs = parseDuration(args[1]);
                if (durationMs <= 0) {
                    sender.sendMessage(getMsg("messages.invalid-time"));
                    return true;
                }
                String reason = getRuleReason(args[2]);
                if (reason == null) {
                    sender.sendMessage(getMsg("messages.invalid-rule"));
                    return true;
                }

                long expireTime = System.currentTimeMillis() + durationMs;
                String key = "bans." + targetName.toLowerCase();
                punishmentsConfig.set(key + ".name", targetName);
                punishmentsConfig.set(key + ".reason", reason);
                punishmentsConfig.set(key + ".expire", expireTime);
                punishmentsConfig.set(key + ".by", sender.getName());
                punishmentsConfig.save();

                String formattedTime = formatDuration(durationMs);
                Player target = Server.getInstance().getPlayerExact(targetName);
                if (target != null) {
                    target.kick(getMsg("messages.ban-screen")
                            .replace("%reason%", reason)
                            .replace("%time%", formattedTime), false);
                }
                Server.getInstance().broadcastMessage(getMsg("messages.ban-broadcast")
                        .replace("%player%", targetName)
                        .replace("%time%", formattedTime)
                        .replace("%reason%", reason));
                return true;
            }

            case "unban", "pardon" -> {
                if (args.length < 1) {
                    sender.sendMessage(getMsg("messages.unban-usage"));
                    return true;
                }
                String targetName = args[0];
                String key = "bans." + targetName.toLowerCase();
                if (!punishmentsConfig.exists(key)) {
                    sender.sendMessage(getMsg("messages.not-banned").replace("%player%", targetName));
                    return true;
                }
                punishmentsConfig.remove(key);
                punishmentsConfig.save();
                sender.sendMessage(getMsg("messages.unban-success").replace("%player%", targetName));
                return true;
            }

            case "mute" -> {
                if (args.length < 3) {
                    sender.sendMessage(getMsg("messages.mute-usage"));
                    return true;
                }
                String targetName = args[0];
                long durationMs = parseDuration(args[1]);
                if (durationMs <= 0) {
                    sender.sendMessage(getMsg("messages.invalid-time"));
                    return true;
                }
                String reason = getRuleReason(args[2]);
                if (reason == null) {
                    sender.sendMessage(getMsg("messages.invalid-rule"));
                    return true;
                }

                long expireTime = System.currentTimeMillis() + durationMs;
                String key = "mutes." + targetName.toLowerCase();
                punishmentsConfig.set(key + ".name", targetName);
                punishmentsConfig.set(key + ".reason", reason);
                punishmentsConfig.set(key + ".expire", expireTime);
                punishmentsConfig.set(key + ".by", sender.getName());
                punishmentsConfig.save();

                String formattedTime = formatDuration(durationMs);
                Player target = Server.getInstance().getPlayerExact(targetName);
                if (target != null) {
                    target.sendMessage(getMsg("messages.mute-target")
                            .replace("%time%", formattedTime)
                            .replace("%reason%", reason));
                }
                Server.getInstance().broadcastMessage(getMsg("messages.mute-broadcast")
                        .replace("%player%", targetName)
                        .replace("%time%", formattedTime)
                        .replace("%reason%", reason));
                return true;
            }

            case "unmute" -> {
                if (args.length < 1) {
                    sender.sendMessage(getMsg("messages.unmute-usage"));
                    return true;
                }
                String targetName = args[0];
                String key = "mutes." + targetName.toLowerCase();
                if (!punishmentsConfig.exists(key)) {
                    sender.sendMessage(getMsg("messages.not-muted").replace("%player%", targetName));
                    return true;
                }
                punishmentsConfig.remove(key);
                punishmentsConfig.save();
                Player target = Server.getInstance().getPlayerExact(targetName);
                if (target != null) {
                    target.sendMessage(getMsg("messages.unmute-target"));
                }
                sender.sendMessage(getMsg("messages.unmute-success").replace("%player%", targetName));
                return true;
            }

            case "kick" -> {
                if (args.length < 2) {
                    sender.sendMessage(getMsg("messages.kick-usage"));
                    return true;
                }
                Player target = Server.getInstance().getPlayerExact(args[0]);
                if (target == null) {
                    sender.sendMessage(getMsg("messages.player-offline"));
                    return true;
                }
                String reason = getRuleReason(args[1]);
                if (reason == null) {
                    sender.sendMessage(getMsg("messages.invalid-rule"));
                    return true;
                }
                target.kick(getMsg("messages.kick-screen").replace("%reason%", reason), false);
                Server.getInstance().broadcastMessage(getMsg("messages.kick-broadcast")
                        .replace("%player%", target.getName())
                        .replace("%reason%", reason));
                return true;
            }

            case "kill" -> {
                if (args.length < 1) {
                    sender.sendMessage(getMsg("messages.kill-usage"));
                    return true;
                }
                Player target = Server.getInstance().getPlayerExact(args[0]);
                if (target == null) {
                    sender.sendMessage(getMsg("messages.player-offline"));
                    return true;
                }
                target.setHealth(0);
                sender.sendMessage(getMsg("messages.kill-success").replace("%player%", target.getName()));
                return true;
            }
        }
        return false;
    }

    // ==================== LISTENERS FOR BAN & MUTE ====================

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onPreLogin(PlayerPreLoginEvent event) {
        Player player = event.getPlayer();
        String key = "bans." + player.getName().toLowerCase();
        if (!punishmentsConfig.exists(key)) return;

        long expire = punishmentsConfig.getLong(key + ".expire", 0L);
        long now = System.currentTimeMillis();
        if (now >= expire) {
            punishmentsConfig.remove(key);
            punishmentsConfig.save();
            return;
        }

        String reason = punishmentsConfig.getString(key + ".reason", "Rule Violation");
        String remaining = formatDuration(expire - now);
        event.setKickMessage(getMsg("messages.ban-login-screen")
                .replace("%reason%", reason)
                .replace("%time%", remaining));
        event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onChat(PlayerChatEvent event) {
        Player player = event.getPlayer();
        String key = "mutes." + player.getName().toLowerCase();
        if (!punishmentsConfig.exists(key)) return;

        long expire = punishmentsConfig.getLong(key + ".expire", 0L);
        long now = System.currentTimeMillis();
        if (now >= expire) {
            punishmentsConfig.remove(key);
            punishmentsConfig.save();
            return;
        }

        String reason = punishmentsConfig.getString(key + ".reason", "Rule Violation");
        String remaining = formatDuration(expire - now);
        player.sendMessage(getMsg("messages.mute-chat-blocked")
                .replace("%reason%", reason)
                .replace("%time%", remaining));
        event.setCancelled(true);
    }

    // ==================== TIME PARSER (1s to 10mo) ====================

    private long parseDuration(String input) {
        Pattern pattern = Pattern.compile("^(\\d+)(mo|s|m|h|d|w)$", Pattern.CASE_INSENSITIVE);
        Matcher matcher = pattern.matcher(input.trim());
        if (!matcher.matches()) return -1;

        long value = Long.parseLong(matcher.group(1));
        String unit = matcher.group(2).toLowerCase();
        if (value < 1) return -1;

        long ms = switch (unit) {
            case "s" -> value * 1000L;
            case "m" -> value * 60L * 1000L;
            case "h" -> value * 60L * 60L * 1000L;
            case "d" -> value * 24L * 60L * 60L * 1000L;
            case "w" -> value * 7L * 24L * 60L * 60L * 1000L;
            case "mo" -> value * 30L * 24L * 60L * 60L * 1000L;
            default -> -1L;
        };

        if (ms < 1000L || ms > MAX_DURATION_MS) {
            return -1;
        }
        return ms;
    }

    private String formatDuration(long ms) {
        long seconds = ms / 1000L;
        long days = seconds / 86400;
        seconds %= 86400;
        long hours = seconds / 3600;
        seconds %= 3600;
        long minutes = seconds / 60;
        seconds %= 60;

        StringBuilder sb = new StringBuilder();
        if (days > 0) sb.append(days).append("d ");
        if (hours > 0) sb.append(hours).append("h ");
        if (minutes > 0) sb.append(minutes).append("m ");
        if (seconds > 0 || sb.isEmpty()) sb.append(seconds).append("s");
        return sb.toString().trim();
    }
}
