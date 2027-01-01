package com.krik.punish;

import cn.nukkit.Player;
import cn.nukkit.Server;
import cn.nukkit.command.Command;
import cn.nukkit.command.CommandMap;
import cn.nukkit.command.CommandSender;
import cn.nukkit.command.PluginCommand;
import cn.nukkit.command.SimpleCommandMap;
import cn.nukkit.event.EventHandler;
import cn.nukkit.event.EventPriority;
import cn.nukkit.event.Listener;
import cn.nukkit.event.player.PlayerChatEvent;
import cn.nukkit.event.player.PlayerFormRespondedEvent;
import cn.nukkit.event.player.PlayerPreLoginEvent;
import cn.nukkit.form.element.ElementButton;
import cn.nukkit.form.element.ElementButtonImageData;
import cn.nukkit.form.element.ElementInput;
import cn.nukkit.form.response.FormResponseCustom;
import cn.nukkit.form.response.FormResponseSimple;
import cn.nukkit.form.window.FormWindowCustom;
import cn.nukkit.form.window.FormWindowSimple;
import cn.nukkit.plugin.Plugin;
import cn.nukkit.plugin.PluginBase;
import cn.nukkit.utils.Config;
import cn.nukkit.utils.ConfigSection;
import cn.nukkit.utils.TextFormat;

import java.io.File;
import java.lang.reflect.Method;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class Main extends PluginBase implements Listener {

    private static final int FORM_RULES_MAIN = 88401;
    private static final int FORM_RULES_SUB = 88402;
    private static final int FORM_SETHOME = 88403;
    private static final int FORM_HOME_LIST = 88404;
    private static final int FORM_SETWARP = 88405;
    private static final int FORM_DELHOME = 88406;
    private static final int FORM_DELWARP = 88407;
    private static final long MAX_DURATION_MS = 10L * 30L * 24L * 60L * 60L * 1000L;

    private Config punishmentsConfig;
    private Config messagesConfig;

    private Command essSetHomeCmd;
    private Command essHomeCmd;
    private Command essDelHomeCmd;
    private Command essSetWarpCmd;
    private Command essDelWarpCmd;

    private final Map<UUID, List<String>> playerHomeButtons = new HashMap<>();
    private final Map<UUID, List<String>> playerWarpButtons = new HashMap<>();

    @Override
    public void onEnable() {
        if (!getDataFolder().exists()) getDataFolder().mkdirs();
        setupMessagesYml();
        punishmentsConfig = new Config(new File(getDataFolder(), "punishments.yml"), Config.YAML);
        punishmentsConfig.save();

        overrideCommands();
        getServer().getPluginManager().registerEvents(this, this);
        getLogger().info(TextFormat.GREEN + "KrikPunish enabled successfully!");
    }

    @Override
    public void onDisable() {
        if (punishmentsConfig != null) punishmentsConfig.save();
        if (messagesConfig != null) messagesConfig.save();
    }

    private void setupMessagesYml() {
        File msgFile = new File(getDataFolder(), "messages.yml");
        messagesConfig = new Config(msgFile, Config.YAML);

        String[][] defaults = {
            {"menu.main-title", "&d✦ &5ᴋʀɪᴋᴄʀᴀꜰᴛ &d✦ &fꜱᴇʀᴠᴇʀ ʀᴜʟᴇꜱ"},
            {"menu.main-content", "&7» ᴄʜᴏᴏꜱᴇ ᴀ ᴄᴀᴛᴇɢᴏʀʏ:"},
            {"menu.btn-server-rules", "&f✦ ꜱᴇʀᴠᴇʀ ʀᴜʟᴇꜱ"},
            {"menu.btn-game-rules", "&f⚔ ɢᴀᴍᴇ ʀᴜʟᴇꜱ"},
            {"menu.btn-chat-rules", "&f✎ ᴄʜᴀᴛ ʀᴜʟᴇꜱ"},
            {"menu.btn-back", "&eʙᴀᴄᴋ"},
            {"menu.btn-close", "&cᴄʟᴏꜱᴇ"},
            {"menu.title-server-rules", "&b✦ ꜱᴇʀᴠᴇʀ ʀᴜʟᴇꜱ ✦"},
            {"menu.title-game-rules", "&c⚔ ɢᴀᴍᴇ ʀᴜʟᴇꜱ ⚔"},
            {"menu.title-chat-rules", "&e✎ ᴄʜᴀᴛ ʀᴜʟᴇꜱ ✎"},

            {"home-menu.sethome-title", "&b✦ ꜱᴇᴛ ʜᴏᴍᴇ ✦"},
            {"home-menu.sethome-label", "&7» ᴇɴᴛᴇʀ ʜᴏᴍᴇ ɴᴀᴍᴇ:"},
            {"home-menu.sethome-placeholder", "e.g. base, farm"},
            {"home-menu.sethome-empty", "&8[&cʜᴏᴍᴇ&8] &cᴘʟᴇᴀꜱᴇ ᴇɴᴛᴇʀ ᴀ ᴠᴀʟɪᴅ ʜᴏᴍᴇ ɴᴀᴍᴇ!"},
            {"home-menu.home-title", "&a✦ ʏᴏᴜʀ ʜᴏᴍᴇꜱ ✦"},
            {"home-menu.home-content", "&7» ᴄʟɪᴄᴋ ᴀ ʜᴏᴍᴇ ᴛᴏ ᴛᴇʟᴇᴘᴏʀᴛ:"},
            {"home-menu.home-empty-content", "&cʏᴏᴜ ʜᴀᴠᴇ ɴᴏ ʜᴏᴍᴇꜱ ꜱᴇᴛ ʏᴇᴛ!\n&7ᴄʟɪᴄᴋ ʙᴇʟᴏᴡ ᴛᴏ ᴄʀᴇᴀᴛᴇ ᴏɴᴇ."},
            {"home-menu.home-button-format", "&a⌂ %home%\n&7ᴄʟɪᴄᴋ ᴛᴏ ᴛᴇʟᴇᴘᴏʀᴛ"},
            {"home-menu.btn-add-home", "&b+ ꜱᴇᴛ ɴᴇᴡ ʜᴏᴍᴇ"},
            {"home-menu.btn-del-home", "&c- ᴅᴇʟᴇᴛᴇ ʜᴏᴍᴇ"},
            {"home-menu.delhome-title", "&c✦ ᴅᴇʟᴇᴛᴇ ʜᴏᴍᴇ ✦"},
            {"home-menu.delhome-content", "&7» ᴄʟɪᴄᴋ ᴀ ʜᴏᴍᴇ ᴛᴏ &cᴅᴇʟᴇᴛᴇ&7:"},
            {"home-menu.delhome-empty-content", "&cʏᴏᴜ ʜᴀᴠᴇ ɴᴏ ʜᴏᴍᴇꜱ ᴛᴏ ᴅᴇʟᴇᴛᴇ!"},
            {"home-menu.delhome-button-format", "&c✖ %home%\n&7ᴄʟɪᴄᴋ ᴛᴏ ᴅᴇʟᴇᴛᴇ"},

            {"warp-menu.setwarp-title", "&d✦ ꜱᴇᴛ ᴡᴀʀᴘ ✦"},
            {"warp-menu.setwarp-label", "&7» ᴇɴᴛᴇʀ ᴡᴀʀᴘ ɴᴀᴍᴇ:"},
            {"warp-menu.setwarp-placeholder", "e.g. spawn, pvp, shop"},
            {"warp-menu.setwarp-empty", "&8[&cᴡᴀʀᴘ&8] &cᴘʟᴇᴀꜱᴇ ᴇɴᴛᴇʀ ᴀ ᴠᴀʟɪᴅ ᴡᴀʀᴘ ɴᴀᴍᴇ!"},
            {"warp-menu.delwarp-title", "&c✦ ᴅᴇʟᴇᴛᴇ ᴡᴀʀᴘ ✦"},
            {"warp-menu.delwarp-content", "&7» ᴄʟɪᴄᴋ ᴀ ᴡᴀʀᴘ ᴛᴏ &cᴅᴇʟᴇᴛᴇ&7:"},
            {"warp-menu.delwarp-empty-content", "&cɴᴏ ᴡᴀʀᴘꜱ ꜰᴏᴜɴᴅ ᴏɴ ᴛʜɪꜱ ꜱᴇʀᴠᴇʀ!"},
            {"warp-menu.delwarp-button-format", "&c✖ %warp%\n&7ᴄʟɪᴄᴋ ᴛᴏ ᴅᴇʟᴇᴛᴇ"},

            {"messages.only-player", "&8[&cᴘᴜɴɪꜱʜ&8] &cᴛʜɪꜱ ᴄᴏᴍᴍᴀɴᴅ ᴄᴀɴ ᴏɴʟʏ ʙᴇ ᴜꜱᴇᴅ ɪɴ-ɢᴀᴍᴇ!"},
            {"messages.no-permission", "&8[&cᴘᴜɴɪꜱʜ&8] &cʏᴏᴜ ᴅᴏ ɴᴏᴛ ʜᴀᴠᴇ ᴘᴇʀᴍɪꜱꜱɪᴏɴ ᴛᴏ ᴜꜱᴇ ᴛʜɪꜱ!"},
            {"messages.invalid-time", "&8[&cᴘᴜɴɪꜱʜ&8] &cɪɴᴠᴀʟɪᴅ ᴅᴜʀᴀᴛɪᴏɴ! ᴜꜱᴇ &e1s &cᴛᴏ &e10mo &7(ᴇ.ɢ. 30m, 12h, 3d)."},
            {"messages.invalid-rule", "&8[&cᴘᴜɴɪꜱʜ&8] &cɪɴᴠᴀʟɪᴅ ʀᴜʟᴇ ɴᴜᴍʙᴇʀ! ᴠᴀʟɪᴅ: &e1.1-1.8&7, &e2.1-2.9&7, &e3.1-3.9"},
            {"messages.player-offline", "&8[&cᴘᴜɴɪꜱʜ&8] &cᴘʟᴀʏᴇʀ ɪꜱ ɴᴏᴛ ᴏɴʟɪɴᴇ!"},

            {"messages.ban-usage", "&8[&cᴘᴜɴɪꜱʜ&8] &7ᴜꜱᴀɢᴇ: &e/ban <player> <time> <rule_number>"},
            {"messages.ban-screen", "&8&m-------------------------\n&c&lʏᴏᴜ ʜᴀᴠᴇ ʙᴇᴇɴ ʙᴀɴɴᴇᴅ!\n\n&7» ʀᴇᴀꜱᴏɴ: &f%reason%\n&7» ᴅᴜʀᴀᴛɪᴏɴ: &e%time%\n&8&m-------------------------"},
            {"messages.ban-login-screen", "&8&m-------------------------\n&c&lʏᴏᴜ ᴀʀᴇ ʙᴀɴɴᴇᴅ ꜰʀᴏᴍ ᴋʀɪᴋᴄʀᴀꜰᴛ!\n\n&7» ʀᴜʟᴇ: &f%reason%\n&7» ᴛɪᴍᴇ ʟᴇꜰᴛ: &e%time%\n&8&m-------------------------"},
            {"messages.ban-broadcast", "&8[&cᴘᴜɴɪꜱʜ&8] &f%player% &7ᴡᴀꜱ &cʙᴀɴɴᴇᴅ &7ꜰᴏʀ &e%time% &8| &7ʀᴜʟᴇ: &f%reason%"},

            {"messages.unban-usage", "&8[&cᴘᴜɴɪꜱʜ&8] &7ᴜꜱᴀɢᴇ: &e/unban <player>"},
            {"messages.not-banned", "&8[&cᴘᴜɴɪꜱʜ&8] &f%player% &cɪꜱ ɴᴏᴛ ʙᴀɴɴᴇᴅ!"},
            {"messages.unban-success", "&8[&aᴘᴜɴɪꜱʜ&8] &f%player% &aʜᴀꜱ ʙᴇᴇɴ ᴜɴʙᴀɴɴᴇᴅ!"},

            {"messages.mute-usage", "&8[&eᴘᴜɴɪꜱʜ&8] &7ᴜꜱᴀɢᴇ: &e/mute <player> <time> <rule_number>"},
            {"messages.mute-target", "&8[&cᴘᴜɴɪꜱʜ&8] &cʏᴏᴜ ʜᴀᴠᴇ ʙᴇᴇɴ ᴍᴜᴛᴇᴅ ꜰᴏʀ &e%time% &8| &7ʀᴜʟᴇ: &f%reason%"},
            {"messages.mute-chat-blocked", "&8[&cᴘᴜɴɪꜱʜ&8] &cʏᴏᴜ ᴀʀᴇ ᴍᴜᴛᴇᴅ! &7ʀᴜʟᴇ: &f%reason% &8| &7ᴛɪᴍᴇ ʟᴇꜰᴛ: &e%time%"},
            {"messages.mute-broadcast", "&8[&eᴘᴜɴɪꜱʜ&8] &f%player% &7ᴡᴀꜱ &eᴍᴜᴛᴇᴅ &7ꜰᴏʀ &e%time% &8| &7ʀᴜʟᴇ: &f%reason%"},

            {"messages.unmute-usage", "&8[&eᴘᴜɴɪꜱʜ&8] &7ᴜꜱᴀɢᴇ: &e/unmute <player>"},
            {"messages.not-muted", "&8[&cᴘᴜɴɪꜱʜ&8] &f%player% &cɪꜱ ɴᴏᴛ ᴍᴜᴛᴇᴅ!"},
            {"messages.unmute-target", "&8[&aᴘᴜɴɪꜱʜ&8] &aʏᴏᴜ ʜᴀᴠᴇ ʙᴇᴇɴ ᴜɴᴍᴜᴛᴇᴅ!"},
            {"messages.unmute-success", "&8[&aᴘᴜɴɪꜱʜ&8] &f%player% &aʜᴀꜱ ʙᴇᴇɴ ᴜɴᴍᴜᴛᴇᴅ!"},

            {"messages.kick-usage", "&8[&6ᴘᴜɴɪꜱʜ&8] &7ᴜꜱᴀɢᴇ: &e/kick <player> <rule_number>"},
            {"messages.kick-screen", "&8&m-------------------------\n&6&lʏᴏᴜ ᴡᴇʀᴇ ᴋɪᴄᴋᴇᴅ!\n\n&7» ʀᴜʟᴇ: &f%reason%\n&8&m-------------------------"},
            {"messages.kick-broadcast", "&8[&6ᴘᴜɴɪꜱʜ&8] &f%player% &7ᴡᴀꜱ &6ᴋɪᴄᴋᴇᴅ &8| &7ʀᴜʟᴇ: &f%reason%"},

            {"messages.kill-usage", "&8[&cᴘᴜɴɪꜱʜ&8] &7ᴜꜱᴀɢᴇ: &e/kill <player>"},
            {"messages.kill-success", "&8[&aᴘᴜɴɪꜱʜ&8] &aᴋɪʟʟᴇᴅ &f%player%&a!"}
        };

        for (String[] pair : defaults) {
            if (!messagesConfig.exists(pair[0])) messagesConfig.set(pair[0], pair[1]);
        }

        String[][] rules = {
            {"1.1", "1.1 - ʀᴇꜱᴘᴇᴄᴛ (ʀᴇꜱᴘᴇᴄᴛ ᴘʟᴀʏᴇʀꜱ ᴀɴᴅ ꜱᴛᴀꜰꜰ)", "&b1.1 - ʀᴇꜱᴘᴇᴄᴛ &fʀᴇꜱᴘᴇᴄᴛ ᴘʟᴀʏᴇʀꜱ ᴀɴᴅ ꜱᴛᴀꜰꜰ. &7(ᴜᴘ ᴛᴏ 30m ᴍᴜᴛᴇ - ɴᴏ ᴡᴀʀɴɪɴɢ)"},
            {"1.2", "1.2 - ᴄʜᴇᴀᴛɪɴɢ (ɴᴏ ʜᴀᴄᴋꜱ, ᴄʜᴇᴀᴛꜱ, ᴏʀ ᴜɴꜰᴀɪʀ ᴍᴏᴅɪꜰɪᴄᴀᴛɪᴏɴꜱ)", "&b1.2 - ᴄʜᴇᴀᴛɪɴɢ &fɴᴏ ʜᴀᴄᴋꜱ, ᴄʜᴇᴀᴛꜱ, ᴏʀ ᴜɴꜰᴀɪʀ ᴍᴏᴅɪꜰɪᴄᴀᴛɪᴏɴꜱ. &7(ᴜᴘ ᴛᴏ 3 ᴅᴀʏꜱ ʙᴀɴ - ɴᴏ ᴡᴀʀɴɪɴɢ)"},
            {"1.3", "1.3 - ᴇxᴘʟᴏɪᴛꜱ (ᴅᴏ ɴᴏᴛ ᴀʙᴜꜱᴇ ʙᴜɢꜱ, ɢʟɪᴛᴄʜᴇꜱ, ᴏʀ ᴇxᴘʟᴏɪᴛꜱ)", "&b1.3 - ᴇxᴘʟᴏɪᴛꜱ &fᴅᴏ ɴᴏᴛ ᴀʙᴜꜱᴇ ʙᴜɢꜱ, ɢʟɪᴛᴄʜᴇꜱ, ᴏʀ ᴇxᴘʟᴏɪᴛꜱ. &7(ᴜᴘ ᴛᴏ 3 ᴅᴀʏꜱ ʙᴀɴ + ᴡᴀʀɴɪɴɢ)"},
            {"1.4", "1.4 - ᴀᴅᴠᴇʀᴛɪꜱɪɴɢ (ɴᴏ ᴀᴅᴠᴇʀᴛɪꜱɪɴɢ ᴏᴛʜᴇʀ ꜱᴇʀᴠᴇʀꜱ ᴏʀ ꜱᴇʀᴠɪᴄᴇꜱ)", "&b1.4 - ᴀᴅᴠᴇʀᴛɪꜱɪɴɢ &fɴᴏ ᴀᴅᴠᴇʀᴛɪꜱɪɴɢ ᴏᴛʜᴇʀ ꜱᴇʀᴠᴇʀꜱ ᴏʀ ꜱᴇʀᴠɪᴄᴇꜱ. &7(ᴜᴘ ᴛᴏ 3 ᴅᴀʏꜱ ʙᴀɴ - ɴᴏ ᴡᴀʀɴɪɴɢ)"},
            {"1.5", "1.5 - ꜱᴄᴀᴍᴍɪɴɢ (ᴅᴏ ɴᴏᴛ ɪɴᴛᴇɴᴛɪᴏɴᴀʟʟʏ ꜱᴄᴀᴍ ᴏʀ ᴅᴇᴄᴇɪᴠᴇ ᴘʟᴀʏᴇʀꜱ)", "&b1.5 - ꜱᴄᴀᴍᴍɪɴɢ &fᴅᴏ ɴᴏᴛ ɪɴᴛᴇɴᴛɪᴏɴᴀʟʟʏ ꜱᴄᴀᴍ ᴏʀ ᴅᴇᴄᴇɪᴠᴇ ᴘʟᴀʏᴇʀꜱ. &7(ᴜᴘ ᴛᴏ 3 ᴅᴀʏꜱ ʙᴀɴ + ᴡᴀʀɴɪɴɢ)"},
            {"1.6", "1.6 - ᴛʀᴏʟʟɪɴɢ (ᴅᴏ ɴᴏᴛ ɪɴᴛᴇɴᴛɪᴏɴᴀʟʟʏ ʀᴜɪɴ ᴛʜᴇ ᴇxᴘᴇʀɪᴇɴᴄᴇ ᴏꜰ ᴏᴛʜᴇʀ ᴘʟᴀʏᴇʀꜱ)", "&b1.6 - ᴛʀᴏʟʟɪɴɢ &fᴅᴏ ɴᴏᴛ ɪɴᴛᴇɴᴛɪᴏɴᴀʟʟʏ ʀᴜɪɴ ᴛʜᴇ ᴇxᴘᴇʀɪᴇɴᴄᴇ ᴏꜰ ᴏᴛʜᴇʀ ᴘʟᴀʏᴇʀꜱ. &7(ᴜᴘ ᴛᴏ 3 ᴅᴀʏꜱ ʙᴀɴ + ᴡᴀʀɴɪɴɢ)"},
            {"1.7", "1.7 - ʜᴀʀᴀꜱꜱᴍᴇɴᴛ (ɴᴏ ʙᴜʟʟʏɪɴɢ, ᴛʜʀᴇᴀᴛꜱ, ᴏʀ ᴛᴀʀɢᴇᴛᴇᴅ ʜᴀʀᴀꜱꜱᴍᴇɴᴛ)", "&b1.7 - ʜᴀʀᴀꜱꜱᴍᴇɴᴛ &fɴᴏ ʙᴜʟʟʏɪɴɢ, ᴛʜʀᴇᴀᴛꜱ, ᴏʀ ᴛᴀʀɢᴇᴛᴇᴅ ʜᴀʀᴀꜱꜱᴍᴇɴᴛ. &7(ᴜᴘ ᴛᴏ 3 ᴅᴀʏꜱ ʙᴀɴ + ᴡᴀʀɴɪɴɢ)"},
            {"1.8", "1.8 - ᴘᴜɴɪꜱʜᴍᴇɴᴛ ᴇᴠᴀꜱɪᴏɴ (ᴅᴏ ɴᴏᴛ ʙʏᴘᴀꜱꜱ ʙᴀɴꜱ, ᴍᴜᴛᴇꜱ, ᴏʀ ᴏᴛʜᴇʀ ᴘᴜɴɪꜱʜᴍᴇɴᴛꜱ)", "&b1.8 - ᴘᴜɴɪꜱʜᴍᴇɴᴛ ᴇᴠᴀꜱɪᴏɴ &fᴅᴏ ɴᴏᴛ ʙʏᴘᴀꜱꜱ ʙᴀɴꜱ, ᴍᴜᴛᴇꜱ, ᴏʀ ᴏᴛʜᴇʀ ᴘᴜɴɪꜱʜᴍᴇɴᴛꜱ. &7(ᴜᴘ ᴛᴏ 3 ᴅᴀʏꜱ ʙᴀɴ - ɴᴏ ᴡᴀʀɴɪɴɢ)"},

            {"2.1", "2.1 - ʜᴀᴄᴋɪɴɢ (ɴᴏ ᴄᴏᴍʙᴀᴛ ʜᴀᴄᴋꜱ, x-ʀᴀʏ, ꜰʟʏ, ʀᴇᴀᴄʜ, ᴋɪʟʟ-ᴀᴜʀᴀ, ᴏʀ ꜱɪᴍɪʟᴀʀ ᴄʜᴇᴀᴛꜱ)", "&c2.1 - ʜᴀᴄᴋɪɴɢ &fɴᴏ ᴄᴏᴍʙᴀᴛ ʜᴀᴄᴋꜱ, x-ʀᴀʏ, ꜰʟʏ, ʀᴇᴀᴄʜ, ᴋɪʟʟ-ᴀᴜʀᴀ, ᴏʀ ꜱɪᴍɪʟᴀʀ ᴄʜᴇᴀᴛꜱ. &7(ᴜᴘ ᴛᴏ 3 ᴅᴀʏꜱ ʙᴀɴ - ɴᴏ ᴡᴀʀɴɪɴɢ)"},
            {"2.2", "2.2 - ᴅᴜᴘʟɪᴄᴀᴛɪᴏɴ (ɴᴏ ɪᴛᴇᴍ, ᴍᴏɴᴇʏ, ᴏʀ ʀᴇꜱᴏᴜʀᴄᴇ ᴅᴜᴘʟɪᴄᴀᴛɪᴏɴ)", "&c2.2 - ᴅᴜᴘʟɪᴄᴀᴛɪᴏɴ &fɴᴏ ɪᴛᴇᴍ, ᴍᴏɴᴇʏ, ᴏʀ ʀᴇꜱᴏᴜʀᴄᴇ ᴅᴜᴘʟɪᴄᴀᴛɪᴏɴ. &7(ᴜᴘ ᴛᴏ 3 ᴅᴀʏꜱ ʙᴀɴ - ɴᴏ ᴡᴀʀɴɪɴɢ)"},
            {"2.3", "2.3 - ʙᴜɢ ᴀʙᴜꜱᴇ (ᴅᴏ ɴᴏᴛ ᴜꜱᴇ ʙᴜɢꜱ ᴛᴏ ɢᴀɪɴ ᴀɴ ᴜɴꜰᴀɪʀ ᴀᴅᴠᴀɴᴛᴀɢᴇ)", "&c2.3 - ʙᴜɢ ᴀʙᴜꜱᴇ &fᴅᴏ ɴᴏᴛ ᴜꜱᴇ ʙᴜɢꜱ ᴛᴏ ɢᴀɪɴ ᴀɴ ᴜɴꜰᴀɪʀ ᴀᴅᴠᴀɴᴛᴀɢᴇ. &7(ᴜᴘ ᴛᴏ 3 ᴅᴀʏꜱ ʙᴀɴ + ᴡᴀʀɴɪɴɢ)"},
            {"2.4", "2.4 - ɢʀɪᴇꜰɪɴɢ (ᴅᴏ ɴᴏᴛ ᴅᴇꜱᴛʀᴏʏ ᴘʀᴏᴛᴇᴄᴛᴇᴅ ʙᴜɪʟᴅꜱ ᴏʀ ꜱᴇʀᴠᴇʀ ᴘʀᴏᴘᴇʀᴛʏ)", "&c2.4 - ɢʀɪᴇꜰɪɴɢ &fᴅᴏ ɴᴏᴛ ᴅᴇꜱᴛʀᴏʏ ᴘʀᴏᴛᴇᴄᴛᴇᴅ ʙᴜɪʟᴅꜱ ᴏʀ ꜱᴇʀᴠᴇʀ ᴘʀᴏᴘᴇʀᴛʏ. &7(ᴜᴘ ᴛᴏ 3 ᴅᴀʏꜱ ʙᴀɴ + ᴡᴀʀɴɪɴɢ)"},
            {"2.5", "2.5 - ꜱᴛᴇᴀʟɪɴɢ (ᴅᴏ ɴᴏᴛ ꜱᴛᴇᴀʟ ꜰʀᴏᴍ ᴘʀᴏᴛᴇᴄᴛᴇᴅ ᴏʀ ᴄʟᴀɪᴍᴇᴅ ᴀʀᴇᴀꜱ)", "&c2.5 - ꜱᴛᴇᴀʟɪɴɢ &fᴅᴏ ɴᴏᴛ ꜱᴛᴇᴀʟ ꜰʀᴏᴍ ᴘʀᴏᴛᴇᴄᴛᴇᴅ ᴏʀ ᴄʟᴀɪᴍᴇᴅ ᴀʀᴇᴀꜱ. &7(ᴜᴘ ᴛᴏ 3 ᴅᴀʏꜱ ʙᴀɴ + ᴡᴀʀɴɪɴɢ)"},
            {"2.6", "2.6 - ᴘʀᴏᴛᴇᴄᴛɪᴏɴ ʙʏᴘᴀꜱꜱ (ᴅᴏ ɴᴏᴛ ʙʏᴘᴀꜱꜱ ᴄʟᴀɪᴍꜱ, ʀᴇɢɪᴏɴꜱ, ᴏʀ ᴘʀᴏᴛᴇᴄᴛɪᴏɴ ꜱʏꜱᴛᴇᴍꜱ)", "&c2.6 - ᴘʀᴏᴛᴇᴄᴛɪᴏɴ ʙʏᴘᴀꜱꜱ &fᴅᴏ ɴᴏᴛ ʙʏᴘᴀꜱꜱ ᴄʟᴀɪᴍꜱ, ʀᴇɢɪᴏɴꜱ, ᴏʀ ᴘʀᴏᴛᴇᴄᴛɪᴏɴ ꜱʏꜱᴛᴇᴍꜱ. &7(ᴜᴘ ᴛᴏ 3 ᴅᴀʏꜱ ʙᴀɴ - ɴᴏ ᴡᴀʀɴɪɴɢ)"},
            {"2.7", "2.7 - ʟᴀɢ ᴀʙᴜꜱᴇ (ᴅᴏ ɴᴏᴛ ɪɴᴛᴇɴᴛɪᴏɴᴀʟʟʏ ᴄᴀᴜꜱᴇ ᴇxᴄᴇꜱꜱɪᴠᴇ ꜱᴇʀᴠᴇʀ ʟᴀɢ)", "&c2.7 - ʟᴀɢ ᴀʙᴜꜱᴇ &fᴅᴏ ɴᴏᴛ ɪɴᴛᴇɴᴛɪᴏɴᴀʟʟʏ ᴄᴀᴜꜱᴇ ᴇxᴄᴇꜱꜱɪᴠᴇ ꜱᴇʀᴠᴇʀ ʟᴀɢ. &7(ᴜᴘ ᴛᴏ 3 ᴅᴀʏꜱ ʙᴀɴ - ɴᴏ ᴡᴀʀɴɪɴɢ)"},
            {"2.8", "2.8 - ᴘᴠᴘ ᴇxᴘʟᴏɪᴛꜱ (ᴅᴏ ɴᴏᴛ ᴀʙᴜꜱᴇ ɢʟɪᴛᴄʜᴇꜱ ᴏʀ ᴜɴꜰᴀɪʀ ᴍᴇᴄʜᴀɴɪᴄꜱ ᴅᴜʀɪɴɢ ᴘᴠᴘ)", "&c2.8 - ᴘᴠᴘ ᴇxᴘʟᴏɪᴛꜱ &fᴅᴏ ɴᴏᴛ ᴀʙᴜꜱᴇ ɢʟɪᴛᴄʜᴇꜱ ᴏʀ ᴜɴꜰᴀɪʀ ᴍᴇᴄʜᴀɴɪᴄꜱ ᴅᴜʀɪɴɢ ᴘᴠᴘ. &7(ᴜᴘ ᴛᴏ 3 ᴅᴀʏꜱ ʙᴀɴ + ᴡᴀʀɴɪɴɢ)"},
            {"2.9", "2.9 - ᴘᴜɴɪꜱʜᴍᴇɴᴛ ᴀʙᴜꜱᴇ (ᴅᴏ ɴᴏᴛ ʙᴀɴ, ᴍᴜᴛᴇ, ᴏʀ ᴋɪᴄᴋ ᴀɴʏ ᴘʟᴀʏᴇʀ ᴡɪᴛʜᴏᴜᴛ ᴀ ᴠᴀʟɪᴅ ʀᴇᴀꜱᴏɴ)", "&c2.9 - ᴘᴜɴɪꜱʜᴍᴇɴᴛ ᴀʙᴜꜱᴇ &fᴅᴏ ɴᴏᴛ ʙᴀɴ, ᴍᴜᴛᴇ, ᴏʀ ᴋɪᴄᴋ ᴀɴʏ ᴘʟᴀʏᴇʀ ᴡɪᴛʜᴏᴜᴛ ᴀ ᴠᴀʟɪᴅ ʀᴇᴀꜱᴏɴ. &7(ʙᴀɴ ᴛɪᴍᴇ ᴜᴘ ᴛᴏ 3 ᴅᴀʏꜱ + ᴡᴀʀɴɪɴɢ)"},

            {"3.1", "3.1 - ꜱᴘᴀᴍ (ᴅᴏ ɴᴏᴛ ꜱᴘᴀᴍ ᴏʀ ꜰʟᴏᴏᴅ ᴛʜᴇ ᴄʜᴀᴛ)", "&e3.1 - ꜱᴘᴀᴍ &fᴅᴏ ɴᴏᴛ ꜱᴘᴀᴍ ᴏʀ ꜰʟᴏᴏᴅ ᴛʜᴇ ᴄʜᴀᴛ. &7(ᴜᴘ ᴛᴏ 30m ᴍᴜᴛᴇ - ɴᴏ ᴡᴀʀɴɪɴɢ)"},
            {"3.2", "3.2 - ᴄᴀᴘꜱ (ᴅᴏ ɴᴏᴛ ᴇxᴄᴇꜱꜱɪᴠᴇʟʏ ᴜꜱᴇ ᴄᴀᴘꜱ)", "&e3.2 - ᴄᴀᴘꜱ &fᴅᴏ ɴᴏᴛ ᴇxᴄᴇꜱꜱɪᴠᴇʟʏ ᴜꜱᴇ ᴄᴀᴘꜱ. &7(ᴜᴘ ᴛᴏ 30m ᴍᴜᴛᴇ - ɴᴏ ᴡᴀʀɴɪɴɢ)"},
            {"3.3", "3.3 - ʜᴀʀᴀꜱꜱᴍᴇɴᴛ (ɴᴏ ʙᴜʟʟʏɪɴɢ, ᴛʜʀᴇᴀᴛꜱ, ᴏʀ ᴛᴀʀɢᴇᴛᴇᴅ ɪɴꜱᴜʟᴛꜱ)", "&e3.3 - ʜᴀʀᴀꜱꜱᴍᴇɴᴛ &fɴᴏ ʙᴜʟʟʏɪɴɢ, ᴛʜʀᴇᴀᴛꜱ, ᴏʀ ᴛᴀʀɢᴇᴛᴇᴅ ɪɴꜱᴜʟᴛꜱ. &7(ᴜᴘ ᴛᴏ 3 ᴅᴀʏꜱ ʙᴀɴ + ᴡᴀʀɴɪɴɢ)"},
            {"3.4", "3.4 - ɪɴᴀᴘᴘʀᴏᴘʀɪᴀᴛᴇ ᴄᴏɴᴛᴇɴᴛ (ɴᴏ ɪɴᴀᴘᴘʀᴏᴘʀɪᴀᴛᴇ ᴏʀ ꜱᴇxᴜᴀʟ ᴄᴏɴᴛᴇɴᴛ)", "&e3.4 - ɪɴᴀᴘᴘʀᴏᴘʀɪᴀᴛᴇ ᴄᴏɴᴛᴇɴᴛ &fɴᴏ ɪɴᴀᴘᴘʀᴏᴘʀɪᴀᴛᴇ ᴏʀ ꜱᴇxᴜᴀʟ ᴄᴏɴᴛᴇɴᴛ. &7(ᴜᴘ ᴛᴏ 3 ᴅᴀʏꜱ ʙᴀɴ - ɴᴏ ᴡᴀʀɴɪɴɢ)"},
            {"3.5", "3.5 - ᴀᴅᴠᴇʀᴛɪꜱɪɴɢ (ɴᴏ ᴀᴅᴠᴇʀᴛɪꜱɪɴɢ ᴏᴛʜᴇʀ ꜱᴇʀᴠᴇʀꜱ ᴏʀ ꜱᴇʀᴠɪᴄᴇꜱ)", "&e3.5 - ᴀᴅᴠᴇʀᴛɪꜱɪɴɢ &fɴᴏ ᴀᴅᴠᴇʀᴛɪꜱɪɴɢ ᴏᴛʜᴇʀ ꜱᴇʀᴠᴇʀꜱ ᴏʀ ꜱᴇʀᴠɪᴄᴇꜱ. &7(ᴜᴘ ᴛᴏ 3 ᴅᴀʏꜱ ʙᴀɴ - ɴᴏ ᴡᴀʀɴɪɴɢ)"},
            {"3.6", "3.6 - ꜰɪʟᴛᴇʀ ʙʏᴘᴀꜱꜱ (ᴅᴏ ɴᴏᴛ ɪɴᴛᴇɴᴛɪᴏɴᴀʟʟʏ ʙʏᴘᴀꜱꜱ ᴛʜᴇ ᴄʜᴀᴛ ꜰɪʟᴛᴇʀ)", "&e3.6 - ꜰɪʟᴛᴇʀ ʙʏᴘᴀꜱꜱ &fᴅᴏ ɴᴏᴛ ɪɴᴛᴇɴᴛɪᴏɴᴀʟʟʏ ʙʏᴘᴀꜱꜱ ᴛʜᴇ ᴄʜᴀᴛ ꜰɪʟᴛᴇʀ. &7(ᴜᴘ ᴛᴏ 30m ᴍᴜᴛᴇ - ɴᴏ ᴡᴀʀɴɪɴɢ)"},
            {"3.7", "3.7 - ɪᴍᴘᴇʀꜱᴏɴᴀᴛɪᴏɴ (ᴅᴏ ɴᴏᴛ ᴘʀᴇᴛᴇɴᴅ ᴛᴏ ʙᴇ ꜱᴛᴀꜰꜰ ᴏʀ ᴀɴᴏᴛʜᴇʀ ᴘʟᴀʏᴇʀ)", "&e3.7 - ɪᴍᴘᴇʀꜱᴏɴᴀᴛɪᴏɴ &fᴅᴏ ɴᴏᴛ ᴘʀᴇᴛᴇɴᴅ ᴛᴏ ʙᴇ ꜱᴛᴀꜰꜰ ᴏʀ ᴀɴᴏᴛʜᴇʀ ᴘʟᴀʏᴇʀ. &7(ᴜᴘ ᴛᴏ 3 ᴅᴀʏꜱ ʙᴀɴ + ᴡᴀʀɴɪɴɢ)"},
            {"3.8", "3.8 - ᴅɪꜱʀᴜᴘᴛɪᴏɴ (ᴅᴏ ɴᴏᴛ ɪɴᴛᴇɴᴛɪᴏɴᴀʟʟʏ ᴅɪꜱʀᴜᴘᴛ ᴄʜᴀᴛ ᴏʀ ᴄᴏɴᴠᴇʀꜱᴀᴛɪᴏɴꜱ)", "&e3.8 - ᴅɪꜱʀᴜᴘᴛɪᴏɴ &fᴅᴏ ɴᴏᴛ ɪɴᴛᴇɴᴛɪᴏɴᴀʟʟʏ ᴅɪꜱʀᴜᴘᴛ ᴄʜᴀᴛ ᴏʀ ᴄᴏɴᴠᴇʀꜱᴀᴛɪᴏɴꜱ. &7(ᴜᴘ ᴛᴏ 30m ᴍᴜᴛᴇ - ɴᴏ ᴡᴀʀɴɪɴɢ)"},
            {"3.9", "3.9 - ʙᴇɢɢɪɴɢ ꜰᴏʀ ʀᴀɴᴋꜱ (ᴅᴏ ɴᴏᴛ ʙᴇɢ ꜱᴛᴀꜰꜰ ᴏʀ ᴏᴛʜᴇʀ ᴘʟᴀʏᴇʀꜱ ꜰᴏʀ ʀᴀɴᴋꜱ)", "&e3.9 - ʙᴇɢɢɪɴɢ ꜰᴏʀ ʀᴀɴᴋꜱ &fᴅᴏ ɴᴏᴛ ʙᴇɢ ꜱᴛᴀꜰꜰ ᴏʀ ᴏᴛʜᴇʀ ᴘʟᴀʏᴇʀꜱ ꜰᴏʀ ʀᴀɴᴋꜱ. &7(ᴜᴘ ᴛᴏ 30m ᴍᴜᴛᴇ - ɴᴏ ᴡᴀʀɴɪɴɢ)"}
        };

        for (String[] r : rules) {
            if (!messagesConfig.exists("rules." + r[0] + ".reason")) messagesConfig.set("rules." + r[0] + ".reason", r[1]);
            if (!messagesConfig.exists("rules." + r[0] + ".menu")) messagesConfig.set("rules." + r[0] + ".menu", r[2]);
        }
        messagesConfig.save();
    }

    private String getMsg(String path) {
        return TextFormat.colorize('&', messagesConfig.getString(path, path));
    }

    private String getRuleReason(String num) {
        String path = "rules." + num + ".reason";
        return messagesConfig.exists(path) ? TextFormat.colorize('&', messagesConfig.getString(path)) : null;
    }

    private void overrideCommands() {
        CommandMap map = getServer().getCommandMap();
        essSetHomeCmd = map.getCommand("sethome");
        essHomeCmd = map.getCommand("home");
        essDelHomeCmd = map.getCommand("delhome");
        essSetWarpCmd = map.getCommand("setwarp");
        essDelWarpCmd = map.getCommand("delwarp");

        String[] cmds = {
            "rules", "ban", "unban", "pardon", "mute", "unmute", "kick", "kill",
            "erules", "eban", "eunban", "emute", "eunmute", "ekick", "ekill",
            "sethome", "createhome", "home", "homes", "delhome", "remhome", "rmhome",
            "setwarp", "createwarp", "delwarp", "remwarp", "rmwarp"
        };

        for (String name : cmds) {
            Command existing = map.getCommand(name);
            if (existing != null && !(existing instanceof PluginCommand && ((PluginCommand<?>) existing).getPlugin() == this)) {
                existing.unregister(map);
                if (map instanceof SimpleCommandMap simpleMap) {
                    simpleMap.getCommands().remove(name);
                }
            }
        }

        registerCmd("rules", "krikpunish.rules", new String[]{});
        registerCmd("ban", "krikpunish.ban", new String[]{});
        registerCmd("unban", "krikpunish.unban", new String[]{"pardon"});
        registerCmd("mute", "krikpunish.mute", new String[]{});
        registerCmd("unmute", "krikpunish.unmute", new String[]{});
        registerCmd("kick", "krikpunish.kick", new String[]{});
        registerCmd("kill", "krikpunish.kill", new String[]{});
        registerCmd("sethome", "essentialsnk.sethome", new String[]{"createhome"});
        registerCmd("home", "essentialsnk.home", new String[]{"homes"});
        registerCmd("delhome", "essentialsnk.delhome", new String[]{"remhome", "rmhome"});
        registerCmd("setwarp", "essentialsnk.setwarp", new String[]{"createwarp"});
        registerCmd("delwarp", "essentialsnk.delwarp", new String[]{"remwarp", "rmwarp"});
    }

    private void registerCmd(String name, String perm, String[] aliases) {
        PluginCommand<Main> cmd = new PluginCommand<>(name, this);
        cmd.setExecutor(this);
        cmd.setPermission(perm);
        if (aliases.length > 0) cmd.setAliases(aliases);
        getServer().getCommandMap().register("krikpunish", cmd);
    }

    private void openMainRulesMenu(Player player) {
        FormWindowSimple form = new FormWindowSimple(getMsg("menu.main-title"), getMsg("menu.main-content"));
        form.addButton(new ElementButton(getMsg("menu.btn-server-rules"), new ElementButtonImageData("path", "textures/items/book_normal")));
        form.addButton(new ElementButton(getMsg("menu.btn-game-rules"), new ElementButtonImageData("path", "textures/items/diamond_sword")));
        form.addButton(new ElementButton(getMsg("menu.btn-chat-rules"), new ElementButtonImageData("path", "textures/items/paper")));
        form.addButton(new ElementButton(getMsg("menu.btn-close")));
        player.showFormWindow(form, FORM_RULES_MAIN);
    }

    private void openCategoryRulesPage(Player player, String titleKey, List<String> nums) {
        StringBuilder sb = new StringBuilder();
        for (String n : nums) sb.append(getMsg("rules." + n + ".menu")).append("\n\n");
        FormWindowSimple form = new FormWindowSimple(getMsg(titleKey), sb.toString());
        form.addButton(new ElementButton(getMsg("menu.btn-back")));
        form.addButton(new ElementButton(getMsg("menu.btn-close")));
        player.showFormWindow(form, FORM_RULES_SUB);
    }

    private void openSetHomeMenu(Player player) {
        if (!player.hasPermission("essentialsnk.sethome")) {
            player.sendMessage(getMsg("messages.no-permission"));
            return;
        }
        FormWindowCustom form = new FormWindowCustom(getMsg("home-menu.sethome-title"));
        form.addElement(new ElementInput(getMsg("home-menu.sethome-label"), getMsg("home-menu.sethome-placeholder")));
        player.showFormWindow(form, FORM_SETHOME);
    }

    private void openHomeListMenu(Player player) {
        if (!player.hasPermission("essentialsnk.home")) {
            player.sendMessage(getMsg("messages.no-permission"));
            return;
        }
        List<String> homes = getEssentialsPlayerHomes(player.getName());
        playerHomeButtons.put(player.getUniqueId(), homes);
        FormWindowSimple form = new FormWindowSimple(getMsg("home-menu.home-title"),
                homes.isEmpty() ? getMsg("home-menu.home-empty-content") : getMsg("home-menu.home-content"));

        for (String h : homes) {
            form.addButton(new ElementButton(getMsg("home-menu.home-button-format").replace("%home%", h),
                    new ElementButtonImageData("path", "textures/items/bed_red")));
        }
        if (player.hasPermission("essentialsnk.sethome")) {
            form.addButton(new ElementButton(getMsg("home-menu.btn-add-home"), new ElementButtonImageData("path", "textures/items/compass_item")));
        }
        if (!homes.isEmpty() && player.hasPermission("essentialsnk.delhome")) {
            form.addButton(new ElementButton(getMsg("home-menu.btn-del-home"), new ElementButtonImageData("path", "textures/blocks/barrier")));
        }
        form.addButton(new ElementButton(getMsg("menu.btn-close")));
        player.showFormWindow(form, FORM_HOME_LIST);
    }

    private void openDelHomeMenu(Player player) {
        if (!player.hasPermission("essentialsnk.delhome")) {
            player.sendMessage(getMsg("messages.no-permission"));
            return;
        }
        List<String> homes = getEssentialsPlayerHomes(player.getName());
        playerHomeButtons.put(player.getUniqueId(), homes);
        FormWindowSimple form = new FormWindowSimple(getMsg("home-menu.delhome-title"),
                homes.isEmpty() ? getMsg("home-menu.delhome-empty-content") : getMsg("home-menu.delhome-content"));

        for (String h : homes) {
            form.addButton(new ElementButton(getMsg("home-menu.delhome-button-format").replace("%home%", h),
                    new ElementButtonImageData("path", "textures/blocks/barrier")));
        }
        form.addButton(new ElementButton(getMsg("menu.btn-back")));
        form.addButton(new ElementButton(getMsg("menu.btn-close")));
        player.showFormWindow(form, FORM_DELHOME);
    }

    private void openSetWarpMenu(Player player) {
        if (!player.hasPermission("essentialsnk.setwarp")) {
            player.sendMessage(getMsg("messages.no-permission"));
            return;
        }
        FormWindowCustom form = new FormWindowCustom(getMsg("warp-menu.setwarp-title"));
        form.addElement(new ElementInput(getMsg("warp-menu.setwarp-label"), getMsg("warp-menu.setwarp-placeholder")));
        player.showFormWindow(form, FORM_SETWARP);
    }

    private void openDelWarpMenu(Player player) {
        if (!player.hasPermission("essentialsnk.delwarp")) {
            player.sendMessage(getMsg("messages.no-permission"));
            return;
        }
        List<String> warps = getEssentialsWarps();
        playerWarpButtons.put(player.getUniqueId(), warps);
        FormWindowSimple form = new FormWindowSimple(getMsg("warp-menu.delwarp-title"),
                warps.isEmpty() ? getMsg("warp-menu.delwarp-empty-content") : getMsg("warp-menu.delwarp-content"));

        for (String w : warps) {
            form.addButton(new ElementButton(getMsg("warp-menu.delwarp-button-format").replace("%warp%", w),
                    new ElementButtonImageData("path", "textures/blocks/barrier")));
        }
        form.addButton(new ElementButton(getMsg("menu.btn-close")));
        player.showFormWindow(form, FORM_DELWARP);
    }

    private File getEssentialsFolder() {
        Plugin ess = getServer().getPluginManager().getPlugin("EssentialsNK");
        return ess != null ? ess.getDataFolder() : new File(getServer().getDataPath(), "plugins/EssentialsNK");
    }

    private List<String> getEssentialsPlayerHomes(String playerName) {
        Set<String> result = new LinkedHashSet<>();
        File essFolder = getEssentialsFolder();

        for (String fName : new String[]{"home.yml", "homes.yml"}) {
            File f = new File(essFolder, fName);
            if (f.exists()) {
                Config cfg = new Config(f, Config.YAML);
                ConfigSection sec = cfg.getSection(playerName.toLowerCase());
                if (sec == null || sec.isEmpty()) sec = cfg.getSection(playerName);
                if (sec != null && !sec.isEmpty()) result.addAll(sec.getKeys(false));
            }
        }

        for (String dName : new String[]{"Players", "players"}) {
            File dir = new File(essFolder, dName);
            for (String pFile : new String[]{playerName.toLowerCase() + ".yml", playerName + ".yml"}) {
                File f = new File(dir, pFile);
                if (f.exists()) {
                    Config cfg = new Config(f, Config.YAML);
                    ConfigSection sec = cfg.getSection("homes");
                    if (sec != null && !sec.isEmpty()) result.addAll(sec.getKeys(false));
                }
            }
        }

        try {
            Class<?> apiClass = Class.forName("cn.yescallop.essentialsnk.EssentialsAPI");
            Object api = apiClass.getMethod("getInstance").invoke(null);
            for (String mName : new String[]{"getHomes", "getHomeMap"}) {
                try {
                    Method m = apiClass.getMethod(mName, String.class);
                    Object obj = m.invoke(api, playerName.toLowerCase());
                    if (obj instanceof Map<?, ?> map) map.keySet().forEach(k -> result.add(String.valueOf(k)));
                    else if (obj instanceof Collection<?> col) col.forEach(k -> result.add(String.valueOf(k)));
                } catch (NoSuchMethodException ignored) {}
            }
        } catch (Exception ignored) {}

        return new ArrayList<>(result);
    }

    private List<String> getEssentialsWarps() {
        Set<String> result = new LinkedHashSet<>();
        File essFolder = getEssentialsFolder();

        for (String fName : new String[]{"warp.yml", "warps.yml"}) {
            File f = new File(essFolder, fName);
            if (f.exists()) {
                Config cfg = new Config(f, Config.YAML);
                result.addAll(cfg.getKeys(false));
            }
        }

        for (String dName : new String[]{"Warps", "warps"}) {
            File dir = new File(essFolder, dName);
            if (dir.exists() && dir.isDirectory()) {
                File[] files = dir.listFiles((d, name) -> name.endsWith(".yml"));
                if (files != null) {
                    for (File f : files) result.add(f.getName().substring(0, f.getName().length() - 4));
                }
            }
        }

        try {
            Class<?> apiClass = Class.forName("cn.yescallop.essentialsnk.EssentialsAPI");
            Object api = apiClass.getMethod("getInstance").invoke(null);
            for (String mName : new String[]{"getWarps", "getWarpMap"}) {
                try {
                    Method m = apiClass.getMethod(mName);
                    Object obj = m.invoke(api);
                    if (obj instanceof Map<?, ?> map) map.keySet().forEach(k -> result.add(String.valueOf(k)));
                    else if (obj instanceof Collection<?> col) col.forEach(k -> result.add(String.valueOf(k)));
                } catch (NoSuchMethodException ignored) {}
            }
        } catch (Exception ignored) {}

        return new ArrayList<>(result);
    }

    @EventHandler
    public void onFormResponse(PlayerFormRespondedEvent event) {
        Player player = event.getPlayer();
        int formId = event.getFormID();
        if (event.wasClosed() || event.getResponse() == null) return;

        if (formId == FORM_RULES_MAIN && event.getResponse() instanceof FormResponseSimple res) {
            switch (res.getClickedButtonId()) {
                case 0 -> openCategoryRulesPage(player, "menu.title-server-rules", List.of("1.1","1.2","1.3","1.4","1.5","1.6","1.7","1.8"));
                case 1 -> openCategoryRulesPage(player, "menu.title-game-rules", List.of("2.1","2.2","2.3","2.4","2.5","2.6","2.7","2.8","2.9"));
                case 2 -> openCategoryRulesPage(player, "menu.title-chat-rules", List.of("3.1","3.2","3.3","3.4","3.5","3.6","3.7","3.8","3.9"));
            }
        } else if (formId == FORM_RULES_SUB && event.getResponse() instanceof FormResponseSimple res) {
            if (res.getClickedButtonId() == 0) openMainRulesMenu(player);
        } else if (formId == FORM_SETHOME && event.getResponse() instanceof FormResponseCustom res) {
            String name = res.getInputResponse(0);
            if (name == null || name.trim().isEmpty()) {
                player.sendMessage(getMsg("home-menu.sethome-empty"));
                return;
            }
            if (essSetHomeCmd != null) essSetHomeCmd.execute(player, "sethome", new String[]{name.trim().split("\\s+")[0]});
        } else if (formId == FORM_HOME_LIST && event.getResponse() instanceof FormResponseSimple res) {
            int clicked = res.getClickedButtonId();
            List<String> homes = playerHomeButtons.getOrDefault(player.getUniqueId(), List.of());
            if (clicked >= 0 && clicked < homes.size()) {
                if (essHomeCmd != null) essHomeCmd.execute(player, "home", new String[]{homes.get(clicked)});
                return;
            }
            int idx = homes.size();
            if (player.hasPermission("essentialsnk.sethome")) {
                if (clicked == idx) { openSetHomeMenu(player); return; }
                idx++;
            }
            if (!homes.isEmpty() && player.hasPermission("essentialsnk.delhome") && clicked == idx) {
                openDelHomeMenu(player);
            }
        } else if (formId == FORM_DELHOME && event.getResponse() instanceof FormResponseSimple res) {
            int clicked = res.getClickedButtonId();
            List<String> homes = playerHomeButtons.getOrDefault(player.getUniqueId(), List.of());
            if (clicked >= 0 && clicked < homes.size()) {
                if (essDelHomeCmd != null) essDelHomeCmd.execute(player, "delhome", new String[]{homes.get(clicked)});
            } else if (clicked == homes.size()) {
                openHomeListMenu(player);
            }
        } else if (formId == FORM_SETWARP && event.getResponse() instanceof FormResponseCustom res) {
            String name = res.getInputResponse(0);
            if (name == null || name.trim().isEmpty()) {
                player.sendMessage(getMsg("warp-menu.setwarp-empty"));
                return;
            }
            if (essSetWarpCmd != null) essSetWarpCmd.execute(player, "setwarp", new String[]{name.trim().split("\\s+")[0]});
        } else if (formId == FORM_DELWARP && event.getResponse() instanceof FormResponseSimple res) {
            int clicked = res.getClickedButtonId();
            List<String> warps = playerWarpButtons.getOrDefault(player.getUniqueId(), List.of());
            if (clicked >= 0 && clicked < warps.size() && essDelWarpCmd != null) {
                essDelWarpCmd.execute(player, "delwarp", new String[]{warps.get(clicked)});
            }
        }
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        switch (command.getName().toLowerCase()) {
            case "rules" -> {
                if (!(sender instanceof Player p)) { sender.sendMessage(getMsg("messages.only-player")); return true; }
                openMainRulesMenu(p);
                return true;
            }
            case "sethome", "createhome" -> {
                if (!(sender instanceof Player p)) { sender.sendMessage(getMsg("messages.only-player")); return true; }
                if (args.length > 0 && essSetHomeCmd != null) { essSetHomeCmd.execute(p, "sethome", args); return true; }
                openSetHomeMenu(p);
                return true;
            }
            case "home", "homes" -> {
                if (!(sender instanceof Player p)) { sender.sendMessage(getMsg("messages.only-player")); return true; }
                if (args.length > 0 && essHomeCmd != null) { essHomeCmd.execute(p, "home", args); return true; }
                openHomeListMenu(p);
                return true;
            }
            case "delhome", "remhome", "rmhome" -> {
                if (!(sender instanceof Player p)) { sender.sendMessage(getMsg("messages.only-player")); return true; }
                if (args.length > 0 && essDelHomeCmd != null) { essDelHomeCmd.execute(p, "delhome", args); return true; }
                openDelHomeMenu(p);
                return true;
            }
            case "setwarp", "createwarp" -> {
                if (!(sender instanceof Player p)) { sender.sendMessage(getMsg("messages.only-player")); return true; }
                if (args.length > 0 && essSetWarpCmd != null) { essSetWarpCmd.execute(p, "setwarp", args); return true; }
                openSetWarpMenu(p);
                return true;
            }
            case "delwarp", "remwarp", "rmwarp" -> {
                if (!(sender instanceof Player p)) { sender.sendMessage(getMsg("messages.only-player")); return true; }
                if (args.length > 0 && essDelWarpCmd != null) { essDelWarpCmd.execute(p, "delwarp", args); return true; }
                openDelWarpMenu(p);
                return true;
            }
            case "ban" -> {
                if (args.length < 3) { sender.sendMessage(getMsg("messages.ban-usage")); return true; }
                long ms = parseDuration(args[1]);
                if (ms <= 0) { sender.sendMessage(getMsg("messages.invalid-time")); return true; }
                String reason = getRuleReason(args[2]);
                if (reason == null) { sender.sendMessage(getMsg("messages.invalid-rule")); return true; }

                String key = "bans." + args[0].toLowerCase();
                punishmentsConfig.set(key + ".name", args[0]);
                punishmentsConfig.set(key + ".reason", reason);
                punishmentsConfig.set(key + ".expire", System.currentTimeMillis() + ms);
                punishmentsConfig.set(key + ".by", sender.getName());
                punishmentsConfig.save();

                String time = formatDuration(ms);
                Player t = Server.getInstance().getPlayerExact(args[0]);
                if (t != null) t.kick(getMsg("messages.ban-screen").replace("%reason%", reason).replace("%time%", time), false);
                Server.getInstance().broadcastMessage(getMsg("messages.ban-broadcast").replace("%player%", args[0]).replace("%time%", time).replace("%reason%", reason));
                return true;
            }
            case "unban", "pardon" -> {
                if (args.length < 1) { sender.sendMessage(getMsg("messages.unban-usage")); return true; }
                String key = "bans." + args[0].toLowerCase();
                if (!punishmentsConfig.exists(key)) { sender.sendMessage(getMsg("messages.not-banned").replace("%player%", args[0])); return true; }
                punishmentsConfig.remove(key);
                punishmentsConfig.save();
                sender.sendMessage(getMsg("messages.unban-success").replace("%player%", args[0]));
                return true;
            }
            case "mute" -> {
                if (args.length < 3) { sender.sendMessage(getMsg("messages.mute-usage")); return true; }
                long ms = parseDuration(args[1]);
                if (ms <= 0) { sender.sendMessage(getMsg("messages.invalid-time")); return true; }
                String reason = getRuleReason(args[2]);
                if (reason == null) { sender.sendMessage(getMsg("messages.invalid-rule")); return true; }

                String key = "mutes." + args[0].toLowerCase();
                punishmentsConfig.set(key + ".name", args[0]);
                punishmentsConfig.set(key + ".reason", reason);
                punishmentsConfig.set(key + ".expire", System.currentTimeMillis() + ms);
                punishmentsConfig.set(key + ".by", sender.getName());
                punishmentsConfig.save();

                String time = formatDuration(ms);
                Player t = Server.getInstance().getPlayerExact(args[0]);
                if (t != null) t.sendMessage(getMsg("messages.mute-target").replace("%time%", time).replace("%reason%", reason));
                Server.getInstance().broadcastMessage(getMsg("messages.mute-broadcast").replace("%player%", args[0]).replace("%time%", time).replace("%reason%", reason));
                return true;
            }
            case "unmute" -> {
                if (args.length < 1) { sender.sendMessage(getMsg("messages.unmute-usage")); return true; }
                String key = "mutes." + args[0].toLowerCase();
                if (!punishmentsConfig.exists(key)) { sender.sendMessage(getMsg("messages.not-muted").replace("%player%", args[0])); return true; }
                punishmentsConfig.remove(key);
                punishmentsConfig.save();
                Player t = Server.getInstance().getPlayerExact(args[0]);
                if (t != null) t.sendMessage(getMsg("messages.unmute-target"));
                sender.sendMessage(getMsg("messages.unmute-success").replace("%player%", args[0]));
                return true;
            }
            case "kick" -> {
                if (args.length < 2) { sender.sendMessage(getMsg("messages.kick-usage")); return true; }
                Player t = Server.getInstance().getPlayerExact(args[0]);
                if (t == null) { sender.sendMessage(getMsg("messages.player-offline")); return true; }
                String reason = getRuleReason(args[1]);
                if (reason == null) { sender.sendMessage(getMsg("messages.invalid-rule")); return true; }
                t.kick(getMsg("messages.kick-screen").replace("%reason%", reason), false);
                Server.getInstance().broadcastMessage(getMsg("messages.kick-broadcast").replace("%player%", t.getName()).replace("%reason%", reason));
                return true;
            }
            case "kill" -> {
                if (args.length < 1) { sender.sendMessage(getMsg("messages.kill-usage")); return true; }
                Player t = Server.getInstance().getPlayerExact(args[0]);
                if (t == null) { sender.sendMessage(getMsg("messages.player-offline")); return true; }
                t.setHealth(0);
                sender.sendMessage(getMsg("messages.kill-success").replace("%player%", t.getName()));
                return true;
            }
        }
        return false;
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onPreLogin(PlayerPreLoginEvent event) {
        String key = "bans." + event.getPlayer().getName().toLowerCase();
        if (!punishmentsConfig.exists(key)) return;
        long expire = punishmentsConfig.getLong(key + ".expire", 0L);
        long now = System.currentTimeMillis();
        if (now >= expire) {
            punishmentsConfig.remove(key);
            punishmentsConfig.save();
            return;
        }
        event.setKickMessage(getMsg("messages.ban-login-screen")
                .replace("%reason%", punishmentsConfig.getString(key + ".reason", "Rule Violation"))
                .replace("%time%", formatDuration(expire - now)));
        event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onChat(PlayerChatEvent event) {
        Player p = event.getPlayer();
        String key = "mutes." + p.getName().toLowerCase();
        if (!punishmentsConfig.exists(key)) return;
        long expire = punishmentsConfig.getLong(key + ".expire", 0L);
        long now = System.currentTimeMillis();
        if (now >= expire) {
            punishmentsConfig.remove(key);
            punishmentsConfig.save();
            return;
        }
        p.sendMessage(getMsg("messages.mute-chat-blocked")
                .replace("%reason%", punishmentsConfig.getString(key + ".reason", "Rule Violation"))
                .replace("%time%", formatDuration(expire - now)));
        event.setCancelled(true);
    }

    private long parseDuration(String input) {
        Matcher m = Pattern.compile("^(\\d+)(mo|s|m|h|d|w)$", Pattern.CASE_INSENSITIVE).matcher(input.trim());
        if (!m.matches()) return -1;
        long val = Long.parseLong(m.group(1));
        if (val < 1) return -1;
        long ms = switch (m.group(2).toLowerCase()) {
            case "s" -> val * 1000L;
            case "m" -> val * 60_000L;
            case "h" -> val * 3_600_000L;
            case "d" -> val * 86_400_000L;
            case "w" -> val * 604_800_000L;
            case "mo" -> val * 2_592_000_000L;
            default -> -1L;
        };
        return (ms >= 1000L && ms <= MAX_DURATION_MS) ? ms : -1;
    }

    private String formatDuration(long ms) {
        long s = ms / 1000L;
        long d = s / 86400; s %= 86400;
        long h = s / 3600; s %= 3600;
        long m = s / 60; s %= 60;
        StringBuilder sb = new StringBuilder();
        if (d > 0) sb.append(d).append("d ");
        if (h > 0) sb.append(h).append("h ");
        if (m > 0) sb.append(m).append("m ");
        if (s > 0 || sb.isEmpty()) sb.append(s).append("s");
        return sb.toString().trim();
    }
}
