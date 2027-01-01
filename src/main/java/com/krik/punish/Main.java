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
import cn.nukkit.plugin.PluginBase;
import cn.nukkit.utils.Config;
import cn.nukkit.utils.ConfigSection;
import cn.nukkit.utils.TextFormat;

import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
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
        if (!getDataFolder().exists()) {
            getDataFolder().mkdirs();
        }
        setupMessagesYml();
        punishmentsConfig = new Config(new File(getDataFolder(), "punishments.yml"), Config.YAML);
        punishmentsConfig.save();

        overrideEssentialsCommands();
        getServer().getPluginManager().registerEvents(this, this);
        getLogger().info(TextFormat.GREEN + "KrikPunish enabled with Rules, Punishments & Home/Warp UI Menus!");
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

    private void setupMessagesYml() {
        File msgFile = new File(getDataFolder(), "messages.yml");
        if (!msgFile.exists() && getResource("messages.yml") != null) {
            saveResource("messages.yml", false);
        }
        messagesConfig = new Config(msgFile, Config.YAML);

        setDefaultMsg("menu.main-title", "&d✦ &5ᴋʀɪᴋᴄʀᴀꜰᴛ &d✦ &fꜱᴇʀᴠᴇʀ ʀᴜʟᴇꜱ");
        setDefaultMsg("menu.main-content", "&7» ᴄʜᴏᴏꜱᴇ ᴀ ᴄᴀᴛᴇɢᴏʀʏ:");
        setDefaultMsg("menu.btn-server-rules", "&f✦ ꜱᴇʀᴠᴇʀ ʀᴜʟᴇꜱ");
        setDefaultMsg("menu.btn-game-rules", "&f⚔ ɢᴀᴍᴇ ʀᴜʟᴇꜱ");
        setDefaultMsg("menu.btn-chat-rules", "&f✎ ᴄʜᴀᴛ ʀᴜʟᴇꜱ");
        setDefaultMsg("menu.btn-back", "&eʙᴀᴄᴋ");
        setDefaultMsg("menu.btn-close", "&cᴄʟᴏꜱᴇ");
        setDefaultMsg("menu.title-server-rules", "&b✦ ꜱᴇʀᴠᴇʀ ʀᴜʟᴇꜱ ✦");
        setDefaultMsg("menu.title-game-rules", "&c⚔ ɢᴀᴍᴇ ʀᴜʟᴇꜱ ⚔");
        setDefaultMsg("menu.title-chat-rules", "&e✎ ᴄʜᴀᴛ ʀᴜʟᴇꜱ ✎");

        setDefaultMsg("home-menu.sethome-title", "&b✦ ꜱᴇᴛ ʜᴏᴍᴇ ✦");
        setDefaultMsg("home-menu.sethome-label", "&7» ᴇɴᴛᴇʀ ʜᴏᴍᴇ ɴᴀᴍᴇ:");
        setDefaultMsg("home-menu.sethome-placeholder", "e.g. base, farm");
        setDefaultMsg("home-menu.sethome-empty", "&8[&cʜᴏᴍᴇ&8] &cᴘʟᴇᴀꜱᴇ ᴇɴᴛᴇʀ ᴀ ᴠᴀʟɪᴅ ʜᴏᴍᴇ ɴᴀᴍᴇ!");

        setDefaultMsg("home-menu.home-title", "&a✦ ʏᴏᴜʀ ʜᴏᴍᴇꜱ ✦");
        setDefaultMsg("home-menu.home-content", "&7» ᴄʟɪᴄᴋ ᴀ ʜᴏᴍᴇ ᴛᴏ ᴛᴇʟᴇᴘᴏʀᴛ:");
        setDefaultMsg("home-menu.home-empty-content", "&cʏᴏᴜ ʜᴀᴠᴇ ɴᴏ ʜᴏᴍᴇꜱ ꜱᴇᴛ ʏᴇᴛ!\n&7ᴄʟɪᴄᴋ ʙᴇʟᴏᴡ ᴛᴏ ᴄʀᴇᴀᴛᴇ ᴏɴᴇ.");
        setDefaultMsg("home-menu.home-button-format", "&a⌂ %home%\n&7ᴄʟɪᴄᴋ ᴛᴏ ᴛᴇʟᴇᴘᴏʀᴛ");
        setDefaultMsg("home-menu.btn-add-home", "&b+ ꜱᴇᴛ ɴᴇᴡ ʜᴏᴍᴇ");
        setDefaultMsg("home-menu.btn-del-home", "&c- ᴅᴇʟᴇᴛᴇ ʜᴏᴍᴇ");

        setDefaultMsg("home-menu.delhome-title", "&c✦ ᴅᴇʟᴇᴛᴇ ʜᴏᴍᴇ ✦");
        setDefaultMsg("home-menu.delhome-content", "&7» ᴄʟɪᴄᴋ ᴀ ʜᴏᴍᴇ ᴛᴏ &cᴅᴇʟᴇᴛᴇ&7:");
        setDefaultMsg("home-menu.delhome-empty-content", "&cʏᴏᴜ ʜᴀᴠᴇ ɴᴏ ʜᴏᴍᴇꜱ ᴛᴏ ᴅᴇʟᴇᴛᴇ!");
        setDefaultMsg("home-menu.delhome-button-format", "&c✖ %home%\n&7ᴄʟɪᴄᴋ ᴛᴏ ᴅᴇʟᴇᴛᴇ");

        setDefaultMsg("warp-menu.setwarp-title", "&d✦ ꜱᴇᴛ ᴡᴀʀᴘ ✦");
        setDefaultMsg("warp-menu.setwarp-label", "&7» ᴇɴᴛᴇʀ ᴡᴀʀᴘ ɴᴀᴍᴇ:");
        setDefaultMsg("warp-menu.setwarp-placeholder", "e.g. spawn, pvp, shop");
        setDefaultMsg("warp-menu.setwarp-empty", "&8[&cᴡᴀʀᴘ&8] &cᴘʟᴇᴀꜱᴇ ᴇɴᴛᴇʀ ᴀ ᴠᴀʟɪᴅ ᴡᴀʀᴘ ɴᴀᴍᴇ!");

        setDefaultMsg("warp-menu.delwarp-title", "&c✦ ᴅᴇʟᴇᴛᴇ ᴡᴀʀᴘ ✦");
        setDefaultMsg("warp-menu.delwarp-content", "&7» ᴄʟɪᴄᴋ ᴀ ᴡᴀʀᴘ ᴛᴏ &cᴅᴇʟᴇᴛᴇ&7:");
        setDefaultMsg("warp-menu.delwarp-empty-content", "&cɴᴏ ᴡᴀʀᴘꜱ ꜰᴏᴜɴᴅ ᴏɴ ᴛʜɪꜱ ꜱᴇʀᴠᴇʀ!");
        setDefaultMsg("warp-menu.delwarp-button-format", "&c✖ %warp%\n&7ᴄʟɪᴄᴋ ᴛᴏ ᴅᴇʟᴇᴛᴇ");

        setDefaultMsg("messages.only-player", "&8[&cᴘᴜɴɪꜱʜ&8] &cᴛʜɪꜱ ᴄᴏᴍᴍᴀɴᴅ ᴄᴀɴ ᴏɴʟʏ ʙᴇ ᴜꜱᴇᴅ ɪɴ-ɢᴀᴍᴇ.");
        setDefaultMsg("messages.no-permission", "&8[&cᴘᴜɴɪꜱʜ&8] &cʏᴏᴜ ᴅᴏ ɴᴏᴛ ʜᴀᴠᴇ ᴘᴇʀᴍɪꜱꜱɪᴏɴ ᴛᴏ ᴜꜱᴇ ᴛʜɪꜱ!");
        setDefaultMsg("messages.invalid-time", "&8[&cᴘᴜɴɪꜱʜ&8] &cɪɴᴠᴀʟɪᴅ ᴅᴜʀᴀᴛɪᴏɴ! ᴜꜱᴇ &e1s &cᴛᴏ &e10mo &7(ᴇ.ɢ. 30m, 12h, 3d).");
        setDefaultMsg("messages.invalid-rule", "&8[&cᴘᴜɴɪꜱʜ&8] &cɪɴᴠᴀʟɪᴅ ʀᴜʟᴇ ɴᴜᴍʙᴇʀ! ᴠᴀʟɪᴅ: &e1.1-1.8&7, &e2.1-2.9&7, &e3.1-3.9");
        setDefaultMsg("messages.player-offline", "&8[&cᴘᴜɴɪꜱʜ&8] &cᴘʟᴀʏᴇʀ ɪꜱ ɴᴏᴛ ᴏɴʟɪɴᴇ!");

        setDefaultMsg("messages.ban-usage", "&8[&cᴘᴜɴɪꜱʜ&8] &7ᴜꜱᴀɢᴇ: &e/ban <player> <time> <rule_number>");
        setDefaultMsg("messages.ban-screen", "&8&m-------------------------\n&c&lʏᴏᴜ ʜᴀᴠᴇ ʙᴇᴇɴ ʙᴀɴɴᴇᴅ!\n\n&7» ʀᴇᴀꜱᴏɴ: &f%reason%\n&7» ᴅᴜʀᴀᴛɪᴏɴ: &e%time%\n&8&m-------------------------");
        setDefaultMsg("messages.ban-login-screen", "&8&m-------------------------\n&c&lʏᴏᴜ ᴀʀᴇ ʙᴀɴɴᴇᴅ ꜰʀᴏᴍ ᴋʀɪᴋᴄʀᴀꜰᴛ!\n\n&7» ʀᴜʟᴇ: &f%reason%\n&7» ᴛɪᴍᴇ ʟᴇꜰᴛ: &e%time%\n&8&m-------------------------");
        setDefaultMsg("messages.ban-broadcast", "&8[&cᴘᴜɴɪꜱʜ&8] &f%player% &7ᴡᴀꜱ &cʙᴀɴɴᴇᴅ &7ꜰᴏʀ &e%time% &8| &7ʀᴜʟᴇ: &f%reason%");

        setDefaultMsg("messages.unban-usage", "&8[&cᴘᴜɴɪꜱʜ&8] &7ᴜꜱᴀɢᴇ: &e/unban <player>");
        setDefaultMsg("messages.not-banned", "&8[&cᴘᴜɴɪꜱʜ&8] &f%player% &cɪꜱ ɴᴏᴛ ʙᴀɴɴᴇᴅ!");
        setDefaultMsg("messages.unban-success", "&8[&aᴘᴜɴɪꜱʜ&8] &f%player% &aʜᴀꜱ ʙᴇᴇɴ ᴜɴʙᴀɴɴᴇᴅ!");

        setDefaultMsg("messages.mute-usage", "&8[&eᴘᴜɴɪꜱʜ&8] &7ᴜꜱᴀɢᴇ: &e/mute <player> <time> <rule_number>");
        setDefaultMsg("messages.mute-target", "&8[&cᴘᴜɴɪꜱʜ&8] &cʏᴏᴜ ʜᴀᴠᴇ ʙᴇᴇɴ ᴍᴜᴛᴇᴅ ꜰᴏʀ &e%time% &8| &7ʀᴜʟᴇ: &f%reason%");
        setDefaultMsg("messages.mute-chat-blocked", "&8[&cᴘᴜɴɪꜱʜ&8] &cʏᴏᴜ ᴀʀᴇ ᴍᴜᴛᴇᴅ! &7ʀᴜʟᴇ: &f%reason% &8| &7ᴛɪᴍᴇ ʟᴇꜰᴛ: &e%time%");
        setDefaultMsg("messages.mute-broadcast", "&8[&eᴘᴜɴɪꜱʜ&8] &f%player% &7ᴡᴀꜱ &eᴍᴜᴛᴇᴅ &7ꜰᴏʀ &e%time% &8| &7ʀᴜʟᴇ: &f%reason%");

        setDefaultMsg("messages.unmute-usage", "&8[&eᴘᴜɴɪꜱʜ&8] &7ᴜꜱᴀɢᴇ: &e/unmute <player>");
        setDefaultMsg("messages.not-muted", "&8[&cᴘᴜɴɪꜱʜ&8] &f%player% &cɪꜱ ɴᴏᴛ ᴍᴜᴛᴇᴅ!");
        setDefaultMsg("messages.unmute-target", "&8[&aᴘᴜɴɪꜱʜ&8] &aʏᴏᴜ ʜᴀᴠᴇ ʙᴇᴇɴ ᴜɴᴍᴜᴛᴇᴅ!");
        setDefaultMsg("messages.unmute-success", "&8[&aᴘᴜɴɪꜱʜ&8] &f%player% &aʜᴀꜱ ʙᴇᴇɴ ᴜɴᴍᴜᴛᴇᴅ!");

        setDefaultMsg("messages.kick-usage", "&8[&6ᴘᴜɴɪꜱʜ&8] &7ᴜꜱᴀɢᴇ: &e/kick <player> <rule_number>");
        setDefaultMsg("messages.kick-screen", "&8&m-------------------------\n&6&lʏᴏᴜ ᴡᴇʀᴇ ᴋɪᴄᴋᴇᴅ!\n\n&7» ʀᴜʟᴇ: &f%reason%\n&8&m-------------------------");
        setDefaultMsg("messages.kick-broadcast", "&8[&6ᴘᴜɴɪꜱʜ&8] &f%player% &7ᴡᴀꜱ &6ᴋɪᴄᴋᴇᴅ &8| &7ʀᴜʟᴇ: &f%reason%");

        setDefaultMsg("messages.kill-usage", "&8[&cᴘᴜɴɪꜱʜ&8] &7ᴜꜱᴀɢᴇ: &e/kill <player>");
        setDefaultMsg("messages.kill-success", "&8[&aᴘᴜɴɪꜱʜ&8] &aᴋɪʟʟᴇᴅ &f%player%&a!");

        addRuleDefault("1.1", "1.1 - ʀᴇꜱᴘᴇᴄᴛ (ʀᴇꜱᴘᴇᴄᴛ ᴘʟᴀʏᴇʀꜱ ᴀɴᴅ ꜱᴛᴀꜰꜰ)", "&b1.1 - ʀᴇꜱᴘᴇᴄᴛ &fʀᴇꜱᴘᴇᴄᴛ ᴘʟᴀʏᴇʀꜱ ᴀɴᴅ ꜱᴛᴀꜰꜰ. &7(ᴜᴘ ᴛᴏ 30m ᴍᴜᴛᴇ - ɴᴏ ᴡᴀʀɴɪɴɢ)");
        addRuleDefault("1.2", "1.2 - ᴄʜᴇᴀᴛɪɴɢ (ɴᴏ ʜᴀᴄᴋꜱ, ᴄʜᴇᴀᴛꜱ, ᴏʀ ᴜɴꜰᴀɪʀ ᴍᴏᴅɪꜰɪᴄᴀᴛɪᴏɴꜱ)", "&b1.2 - ᴄʜᴇᴀᴛɪɴɢ &fɴᴏ ʜᴀᴄᴋꜱ, ᴄʜᴇᴀᴛꜱ, ᴏʀ ᴜɴꜰᴀɪʀ ᴍᴏᴅɪꜰɪᴄᴀᴛɪᴏɴꜱ. &7(ᴜᴘ ᴛᴏ 3 ᴅᴀʏꜱ ʙᴀɴ - ɴᴏ ᴡᴀʀɴɪɴɢ)");
        addRuleDefault("1.3", "1.3 - ᴇxᴘʟᴏɪᴛꜱ (ᴅᴏ ɴᴏᴛ ᴀʙᴜꜱᴇ ʙᴜɢꜱ, ɢʟɪᴛᴄʜᴇꜱ, ᴏʀ ᴇxᴘʟᴏɪᴛꜱ)", "&b1.3 - ᴇxᴘʟᴏɪᴛꜱ &fᴅᴏ ɴᴏᴛ ᴀʙᴜꜱᴇ ʙᴜɢꜱ, ɢʟɪᴛᴄʜᴇꜱ, ᴏʀ ᴇxᴘʟᴏɪᴛꜱ. &7(ᴜᴘ ᴛᴏ 3 ᴅᴀʏꜱ ʙᴀɴ + ᴡᴀʀɴɪɴɢ)");
        addRuleDefault("1.4", "1.4 - ᴀᴅᴠᴇʀᴛɪꜱɪɴɢ (ɴᴏ ᴀᴅᴠᴇʀᴛɪꜱɪɴɢ ᴏᴛʜᴇʀ ꜱᴇʀᴠᴇʀꜱ ᴏʀ ꜱᴇʀᴠɪᴄᴇꜱ)", "&b1.4 - ᴀᴅᴠᴇʀᴛɪꜱɪɴɢ &fɴᴏ ᴀᴅᴠᴇʀᴛɪꜱɪɴɢ ᴏᴛʜᴇʀ ꜱᴇʀᴠᴇʀꜱ ᴏʀ ꜱᴇʀᴠɪᴄᴇꜱ. &7(ᴜᴘ ᴛᴏ 3 ᴅᴀʏꜱ ʙᴀɴ - ɴᴏ ᴡᴀʀɴɪɴɢ)");
        addRuleDefault("1.5", "1.5 - ꜱᴄᴀᴍᴍɪɴɢ (ᴅᴏ ɴᴏᴛ ɪɴᴛᴇɴᴛɪᴏɴᴀʟʟʏ ꜱᴄᴀᴍ ᴏʀ ᴅᴇᴄᴇɪᴠᴇ ᴘʟᴀʏᴇʀꜱ)", "&b1.5 - ꜱᴄᴀᴍᴍɪɴɢ &fᴅᴏ ɴᴏᴛ ɪɴᴛᴇɴᴛɪᴏɴᴀʟʟʏ ꜱᴄᴀᴍ ᴏʀ ᴅᴇᴄᴇɪᴠᴇ ᴘʟᴀʏᴇʀꜱ. &7(ᴜᴘ ᴛᴏ 3 ᴅᴀʏꜱ ʙᴀɴ + ᴡᴀʀɴɪɴɢ)");
        addRuleDefault("1.6", "1.6 - ᴛʀᴏʟʟɪɴɢ (ᴅᴏ ɴᴏᴛ ɪɴᴛᴇɴᴛɪᴏɴᴀʟʟʏ ʀᴜɪɴ ᴛʜᴇ ᴇxᴘᴇʀɪᴇɴᴄᴇ ᴏꜰ ᴏᴛʜᴇʀ ᴘʟᴀʏᴇʀꜱ)", "&b1.6 - ᴛʀᴏʟʟɪɴɢ &fᴅᴏ ɴᴏᴛ ɪɴᴛᴇɴᴛɪᴏɴᴀʟʟʏ ʀᴜɪɴ ᴛʜᴇ ᴇxᴘᴇʀɪᴇɴᴄᴇ ᴏꜰ ᴏᴛʜᴇʀ ᴘʟᴀʏᴇʀꜱ. &7(ᴜᴘ ᴛᴏ 3 ᴅᴀʏꜱ ʙᴀɴ + ᴡᴀʀɴɪɴɢ)");
        addRuleDefault("1.7", "1.7 - ʜᴀʀᴀꜱꜱᴍᴇɴᴛ (ɴᴏ ʙᴜʟʟʏɪɴɢ, ᴛʜʀᴇᴀᴛꜱ, ᴏʀ ᴛᴀʀɢᴇᴛᴇᴅ ʜᴀʀᴀꜱꜱᴍᴇɴᴛ)", "&b1.7 - ʜᴀʀᴀꜱꜱᴍᴇɴᴛ &fɴᴏ ʙᴜʟʟʏɪɴɢ, ᴛʜʀᴇᴀᴛꜱ, ᴏʀ ᴛᴀʀɢᴇᴛᴇᴅ ʜᴀʀᴀꜱꜱᴍᴇɴᴛ. &7(ᴜᴘ ᴛᴏ 3 ᴅᴀʏꜱ ʙᴀɴ + ᴡᴀʀɴɪɴɢ)");
        addRuleDefault("1.8", "1.8 - ᴘᴜɴɪꜱʜᴍᴇɴᴛ ᴇᴠᴀꜱɪᴏɴ (ᴅᴏ ɴᴏᴛ ʙʏᴘᴀꜱꜱ ʙᴀɴꜱ, ᴍᴜᴛᴇꜱ, ᴏʀ ᴏᴛʜᴇʀ ᴘᴜɴɪꜱʜᴍᴇɴᴛꜱ)", "&b1.8 - ᴘᴜɴɪꜱʜᴍᴇɴᴛ ᴇᴠᴀꜱɪᴏɴ &fᴅᴏ ɴᴏᴛ ʙʏᴘᴀꜱꜱ ʙᴀɴꜱ, ᴍᴜᴛᴇꜱ, ᴏʀ ᴏᴛʜᴇʀ ᴘᴜɴɪꜱʜᴍᴇɴᴛꜱ. &7(ᴜᴘ ᴛᴏ 3 ᴅᴀʏꜱ ʙᴀɴ - ɴᴏ ᴡᴀʀɴɪɴɢ)");

        addRuleDefault("2.1", "2.1 - ʜᴀᴄᴋɪɴɢ (ɴᴏ ᴄᴏᴍʙᴀᴛ ʜᴀᴄᴋꜱ, x-ʀᴀʏ, ꜰʟʏ, ʀᴇᴀᴄʜ, ᴋɪʟʟ-ᴀᴜʀᴀ, ᴏʀ ꜱɪᴍɪʟᴀʀ ᴄʜᴇᴀᴛꜱ)", "&c2.1 - ʜᴀᴄᴋɪɴɢ &fɴᴏ ᴄᴏᴍʙᴀᴛ ʜᴀᴄᴋꜱ, x-ʀᴀʏ, ꜰʟʏ, ʀᴇᴀᴄʜ, ᴋɪʟʟ-ᴀᴜʀᴀ, ᴏʀ ꜱɪᴍɪʟᴀʀ ᴄʜᴇᴀᴛꜱ. &7(ᴜᴘ ᴛᴏ 3 ᴅᴀʏꜱ ʙᴀɴ - ɴᴏ ᴡᴀʀɴɪɴɢ)");
        addRuleDefault("2.2", "2.2 - ᴅᴜᴘʟɪᴄᴀᴛɪᴏɴ (ɴᴏ ɪᴛᴇᴍ, ᴍᴏɴᴇʏ, ᴏʀ ʀᴇꜱᴏᴜʀᴄᴇ ᴅᴜᴘʟɪᴄᴀᴛɪᴏɴ)", "&c2.2 - ᴅᴜᴘʟɪᴄᴀᴛɪᴏɴ &fɴᴏ ɪᴛᴇᴍ, ᴍᴏɴᴇʏ, ᴏʀ ʀᴇꜱᴏᴜʀᴄᴇ ᴅᴜᴘʟɪᴄᴀᴛɪᴏɴ. &7(ᴜᴘ ᴛᴏ 3 ᴅᴀʏꜱ ʙᴀɴ - ɴᴏ ᴡᴀʀɴɪɴɢ)");
        addRuleDefault("2.3", "2.3 - ʙᴜɢ ᴀʙᴜꜱᴇ (ᴅᴏ ɴᴏᴛ ᴜꜱᴇ ʙᴜɢꜱ ᴛᴏ ɢᴀɪɴ ᴀɴ ᴜɴꜰᴀɪʀ ᴀᴅᴠᴀɴᴛᴀɢᴇ)", "&c2.3 - ʙᴜɢ ᴀʙᴜꜱᴇ &fᴅᴏ ɴᴏᴛ ᴜꜱᴇ ʙᴜɢꜱ ᴛᴏ ɢᴀɪɴ ᴀɴ ᴜɴꜰᴀɪʀ ᴀᴅᴠᴀɴᴛᴀɢᴇ. &7(ᴜᴘ ᴛᴏ 3 ᴅᴀʏꜱ ʙᴀɴ + ᴡᴀʀɴɪɴɢ)");
        addRuleDefault("2.4", "2.4 - ɢʀɪᴇꜰɪɴɢ (ᴅᴏ ɴᴏᴛ ᴅᴇꜱᴛʀᴏʏ ᴘʀᴏᴛᴇᴄᴛᴇᴅ ʙᴜɪʟᴅꜱ ᴏʀ ꜱᴇʀᴠᴇʀ ᴘʀᴏᴘᴇʀᴛʏ)", "&c2.4 - ɢʀɪᴇꜰɪɴɢ &fᴅᴏ ɴᴏᴛ ᴅᴇꜱᴛʀᴏʏ ᴘʀᴏᴛᴇᴄᴛᴇᴅ ʙᴜɪʟᴅꜱ ᴏʀ ꜱᴇʀᴠᴇʀ ᴘʀᴏᴘᴇʀᴛʏ. &7(ᴜᴘ ᴛᴏ 3 ᴅᴀʏꜱ ʙᴀɴ + ᴡᴀʀɴɪɴɢ)");
        addRuleDefault("2.5", "2.5 - ꜱᴛᴇᴀʟɪɴɢ (ᴅᴏ ɴᴏᴛ ꜱᴛᴇᴀʟ ꜰʀᴏᴍ ᴘʀᴏᴛᴇᴄᴛᴇᴅ ᴏʀ ᴄʟᴀɪᴍᴇᴅ ᴀʀᴇᴀꜱ)", "&c2.5 - ꜱᴛᴇᴀʟɪɴɢ &fᴅᴏ ɴᴏᴛ ꜱᴛᴇᴀʟ ꜰʀᴏᴍ ᴘʀᴏᴛᴇᴄᴛᴇᴅ ᴏʀ ᴄʟᴀɪᴍᴇᴅ ᴀʀᴇᴀꜱ. &7(ᴜᴘ ᴛᴏ 3 ᴅᴀʏꜱ ʙᴀɴ + ᴡᴀʀɴɪɴɢ)");
        addRuleDefault("2.6", "2.6 - ᴘʀᴏᴛᴇᴄᴛɪᴏɴ ʙʏᴘᴀꜱꜱ (ᴅᴏ ɴᴏᴛ ʙʏᴘᴀꜱꜱ ᴄʟᴀɪᴍꜱ, ʀᴇɢɪᴏɴꜱ, ᴏʀ ᴘʀᴏᴛᴇᴄᴛɪᴏɴ ꜱʏꜱᴛᴇᴍꜱ)", "&c2.6 - ᴘʀᴏᴛᴇᴄᴛɪᴏɴ ʙʏᴘᴀꜱꜱ &fᴅᴏ ɴᴏᴛ ʙʏᴘᴀꜱꜱ ᴄʟᴀɪᴍꜱ, ʀᴇɢɪᴏɴꜱ, ᴏʀ ᴘʀᴏᴛᴇᴄᴛɪᴏɴ ꜱʏꜱᴛᴇᴍꜱ. &7(ᴜᴘ ᴛᴏ 3 ᴅᴀʏꜱ ʙᴀɴ - ɴᴏ ᴡᴀʀɴɪɴɢ)");
        addRuleDefault("2.7", "2.7 - ʟᴀɢ ᴀʙᴜꜱᴇ (ᴅᴏ ɴᴏᴛ ɪɴᴛᴇɴᴛɪᴏɴᴀʟʟʏ ᴄᴀᴜꜱᴇ ᴇxᴄᴇꜱꜱɪᴠᴇ ꜱᴇʀᴠᴇʀ ʟᴀɢ)", "&c2.7 - ʟᴀɢ ᴀʙᴜꜱᴇ &fᴅᴏ ɴᴏᴛ ɪɴᴛᴇɴᴛɪᴏɴᴀʟʟʏ ᴄᴀᴜꜱᴇ ᴇxᴄᴇꜱꜱɪᴠᴇ ꜱᴇʀᴠᴇʀ ʟᴀɢ. &7(ᴜᴘ ᴛᴏ 3 ᴅᴀʏꜱ ʙᴀɴ - ɴᴏ ᴡᴀʀɴɪɴɢ)");
        addRuleDefault("2.8", "2.8 - ᴘᴠᴘ ᴇxᴘʟᴏɪᴛꜱ (ᴅᴏ ɴᴏᴛ ᴀʙᴜꜱᴇ ɢʟɪᴛᴄʜᴇꜱ ᴏʀ ᴜɴꜰᴀɪʀ ᴍᴇᴄʜᴀɴɪᴄꜱ ᴅᴜʀɪɴɢ ᴘᴠᴘ)", "&c2.8 - ᴘᴠᴘ ᴇxᴘʟᴏɪᴛꜱ &fᴅᴏ ɴᴏᴛ ᴀʙᴜꜱᴇ ɢʟɪᴛᴄʜᴇꜱ ᴏʀ ᴜɴꜰᴀɪʀ ᴍᴇᴄʜᴀɴɪᴄꜱ ᴅᴜʀɪɴɢ ᴘᴠᴘ. &7(ᴜᴘ ᴛᴏ 3 ᴅᴀʏꜱ ʙᴀɴ + ᴡᴀʀɴɪɴɢ)");
        addRuleDefault("2.9", "2.9 - ᴘᴜɴɪꜱʜᴍᴇɴᴛ ᴀʙᴜꜱᴇ (ᴅᴏ ɴᴏᴛ ʙᴀɴ, ᴍᴜᴛᴇ, ᴏʀ ᴋɪᴄᴋ ᴀɴʏ ᴘʟᴀʏᴇʀ ᴡɪᴛʜᴏᴜᴛ ᴀ ᴠᴀʟɪᴅ ʀᴇᴀꜱᴏɴ)", "&c2.9 - ᴘᴜɴɪꜱʜᴍᴇɴᴛ ᴀʙᴜꜱᴇ &fᴅᴏ ɴᴏᴛ ʙᴀɴ, ᴍᴜᴛᴇ, ᴏʀ ᴋɪᴄᴋ ᴀɴʏ ᴘʟᴀʏᴇʀ ᴡɪᴛʜᴏᴜᴛ ᴀ ᴠᴀʟɪᴅ ʀᴇᴀꜱᴏɴ. &7(ʙᴀɴ ᴛɪᴍᴇ ᴜᴘ ᴛᴏ 3 ᴅᴀʏꜱ + ᴡᴀʀɴɪɴɢ)");

        addRuleDefault("3.1", "3.1 - ꜱᴘᴀᴍ (ᴅᴏ ɴᴏᴛ ꜱᴘᴀᴍ ᴏʀ ꜰʟᴏᴏᴅ ᴛʜᴇ ᴄʜᴀᴛ)", "&e3.1 - ꜱᴘᴀᴍ &fᴅᴏ ɴᴏᴛ ꜱᴘᴀᴍ ᴏʀ ꜰʟᴏᴏᴅ ᴛʜᴇ ᴄʜᴀᴛ. &7(ᴜᴘ ᴛᴏ 30m ᴍᴜᴛᴇ - ɴᴏ ᴡᴀʀɴɪɴɢ)");
        addRuleDefault("3.2", "3.2 - ᴄᴀᴘꜱ (ᴅᴏ ɴᴏᴛ ᴇxᴄᴇꜱꜱɪᴠᴇʟʏ ᴜꜱᴇ ᴄᴀᴘꜱ)", "&e3.2 - ᴄᴀᴘꜱ &fᴅᴏ ɴᴏᴛ ᴇxᴄᴇꜱꜱɪᴠᴇʟʏ ᴜꜱᴇ ᴄᴀᴘꜱ. &7(ᴜᴘ ᴛᴏ 30m ᴍᴜᴛᴇ - ɴᴏ ᴡᴀʀɴɪɴɢ)");
        addRuleDefault("3.3", "3.3 - ʜᴀʀᴀꜱꜱᴍᴇɴᴛ (ɴᴏ ʙᴜʟʟʏɪɴɢ, ᴛʜʀᴇᴀᴛꜱ, ᴏʀ ᴛᴀʀɢᴇᴛᴇᴅ ɪɴꜱᴜʟᴛꜱ)", "&e3.3 - ʜᴀʀᴀꜱꜱᴍᴇɴᴛ &fɴᴏ ʙᴜʟʟʏɪɴɢ, ᴛʜʀᴇᴀᴛꜱ, ᴏʀ ᴛᴀʀɢᴇᴛᴇᴅ ɪɴꜱᴜʟᴛꜱ. &7(ᴜᴘ ᴛᴏ 3 ᴅᴀʏꜱ ʙᴀɴ + ᴡᴀʀɴɪɴɢ)");
        addRuleDefault("3.4", "3.4 - ɪɴᴀᴘᴘʀᴏᴘʀɪᴀᴛᴇ ᴄᴏɴᴛᴇɴᴛ (ɴᴏ ɪɴᴀᴘᴘʀᴏᴘʀɪᴀᴛᴇ ᴏʀ ꜱᴇxᴜᴀʟ ᴄᴏɴᴛᴇɴᴛ)", "&e3.4 - ɪɴᴀᴘᴘʀᴏᴘʀɪᴀᴛᴇ ᴄᴏɴᴛᴇɴᴛ &fɴᴏ ɪɴᴀᴘᴘʀᴏᴘʀɪᴀᴛᴇ ᴏʀ ꜱᴇxᴜᴀʟ ᴄᴏɴᴛᴇɴᴛ. &7(ᴜᴘ ᴛᴏ 3 ᴅᴀʏꜱ ʙᴀɴ - ɴᴏ ᴡᴀʀɴɪɴɢ)");
        addRuleDefault("3.5", "3.5 - ᴀᴅᴠᴇʀᴛɪꜱɪɴɢ (ɴᴏ ᴀᴅᴠᴇʀᴛɪꜱɪɴɢ ᴏᴛʜᴇʀ ꜱᴇʀᴠᴇʀꜱ ᴏʀ ꜱᴇʀᴠɪᴄᴇꜱ)", "&e3.5 - ᴀᴅᴠᴇʀᴛɪꜱɪɴɢ &fɴᴏ ᴀᴅᴠᴇʀᴛɪꜱɪɴɢ ᴏᴛʜᴇʀ ꜱᴇʀᴠᴇʀꜱ ᴏʀ ꜱᴇʀᴠɪᴄᴇꜱ. &7(ᴜᴘ ᴛᴏ 3 ᴅᴀʏꜱ ʙᴀɴ - ɴᴏ ᴡᴀʀɴɪɴɢ)");
        addRuleDefault("3.6", "3.6 - ꜰɪʟᴛᴇʀ ʙʏᴘᴀꜱꜱ (ᴅᴏ ɴᴏᴛ ɪɴᴛᴇɴᴛɪᴏɴᴀʟʟʏ ʙʏᴘᴀꜱꜱ ᴛʜᴇ ᴄʜᴀᴛ ꜰɪʟᴛᴇʀ)", "&e3.6 - ꜰɪʟᴛᴇʀ ʙʏᴘᴀꜱꜱ &fᴅᴏ ɴᴏᴛ ɪɴᴛᴇɴᴛɪᴏɴᴀʟʟʏ ʙʏᴘᴀꜱꜱ ᴛʜᴇ ᴄʜᴀᴛ ꜰɪʟᴛᴇʀ. &7(ᴜᴘ ᴛᴏ 30m ᴍᴜᴛᴇ - ɴᴏ ᴡᴀʀɴɪɴɢ)");
        addRuleDefault("3.7", "3.7 - ɪᴍᴘᴇʀꜱᴏɴᴀᴛɪᴏɴ (ᴅᴏ ɴᴏᴛ ᴘʀᴇᴛᴇɴᴅ ᴛᴏ ʙᴇ ꜱᴛᴀꜰꜰ ᴏʀ ᴀɴᴏᴛʜᴇʀ ᴘʟᴀʏᴇʀ)", "&e3.7 - ɪᴍᴘᴇʀꜱᴏɴᴀᴛɪᴏɴ &fᴅᴏ ɴᴏᴛ ᴘʀᴇᴛᴇɴᴅ ᴛᴏ ʙᴇ ꜱᴛᴀꜰꜰ ᴏʀ ᴀɴᴏᴛʜᴇʀ ᴘʟᴀʏᴇʀ. &7(ᴜᴘ ᴛᴏ 3 ᴅᴀʏꜱ ʙᴀɴ + ᴡᴀʀɴɪɴɢ)");
        addRuleDefault("3.8", "3.8 - ᴅɪꜱʀᴜᴘᴛɪᴏɴ (ᴅᴏ ɴᴏᴛ ɪɴᴛᴇɴᴛɪᴏɴᴀʟʟʏ ᴅɪꜱʀᴜᴘᴛ ᴄʜᴀᴛ ᴏʀ ᴄᴏɴᴠᴇʀꜱᴀᴛɪᴏɴꜱ)", "&e3.8 - ᴅɪꜱʀᴜᴘᴛɪᴏɴ &fᴅᴏ ɴᴏᴛ ɪɴᴛᴇɴᴛɪᴏɴᴀʟʟʏ ᴅɪꜱʀᴜᴘᴛ ᴄʜᴀᴛ ᴏʀ ᴄᴏɴᴠᴇʀꜱᴀᴛɪᴏɴꜱ. &7(ᴜᴘ ᴛᴏ 30m ᴍᴜᴛᴇ - ɴᴏ ᴡᴀʀɴɪɴɢ)");
        addRuleDefault("3.9", "3.9 - ʙᴇɢɢɪɴɢ ꜰᴏʀ ʀᴀɴᴋꜱ (ᴅᴏ ɴᴏᴛ ʙᴇɢ ꜱᴛᴀꜰꜰ ᴏʀ ᴏᴛʜᴇʀ ᴘʟᴀʏᴇʀꜱ ꜰᴏʀ ʀᴀɴᴋꜱ)", "&e3.9 - ʙᴇɢɢɪɴɢ ꜰᴏʀ ʀᴀɴᴋꜱ &fᴅᴏ ɴᴏᴛ ʙᴇɢ ꜱᴛᴀꜰꜰ ᴏʀ ᴏᴛʜᴇʀ ᴘʟᴀʏᴇʀꜱ ꜰᴏʀ ʀᴀɴᴋꜱ. &7(ᴜᴘ ᴛᴏ 30m ᴍᴜᴛᴇ - ɴᴏ ᴡᴀʀɴɪɴɢ)");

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

    private void overrideEssentialsCommands() {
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

        registerOurCommand("rules", "krikpunish.rules", new String[]{});
        registerOurCommand("ban", "krikpunish.ban", new String[]{});
        registerOurCommand("unban", "krikpunish.unban", new String[]{"pardon"});
        registerOurCommand("mute", "krikpunish.mute", new String[]{});
        registerOurCommand("unmute", "krikpunish.unmute", new String[]{});
        registerOurCommand("kick", "krikpunish.kick", new String[]{});
        registerOurCommand("kill", "krikpunish.kill", new String[]{});

        registerOurCommand("sethome", "essentialsnk.sethome", new String[]{"createhome"});
        registerOurCommand("home", "essentialsnk.home", new String[]{"homes"});
        registerOurCommand("delhome", "essentialsnk.delhome", new String[]{"remhome", "rmhome"});
        registerOurCommand("setwarp", "essentialsnk.setwarp", new String[]{"createwarp"});
        registerOurCommand("delwarp", "essentialsnk.delwarp", new String[]{"remwarp", "rmwarp"});
    }

    private void registerOurCommand(String name, String permission, String[] aliases) {
        PluginCommand<Main> cmd = new PluginCommand<>(name, this);
        cmd.setExecutor(this);
        cmd.setPermission(permission);
        if (aliases.length > 0) {
            cmd.setAliases(aliases);
        }
        getServer().getCommandMap().register("krikpunish", cmd);
    }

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

    private void openSetHomeMenu(Player player) {
        if (!player.hasPermission("essentialsnk.sethome")) {
            player.sendMessage(getMsg("messages.no-permission"));
            return;
        }
        FormWindowCustom form = new FormWindowCustom(getMsg("home-menu.sethome-title"));
        form.addElement(new ElementInput(
                getMsg("home-menu.sethome-label"),
                getMsg("home-menu.sethome-placeholder")
        ));
        player.showFormWindow(form, FORM_SETHOME);
    }

    private void openHomeListMenu(Player player) {
        if (!player.hasPermission("essentialsnk.home")) {
            player.sendMessage(getMsg("messages.no-permission"));
            return;
        }

        List<String> homes = getEssentialsPlayerHomes(player.getName());
        playerHomeButtons.put(player.getUniqueId(), homes);

        String content = homes.isEmpty()
                ? getMsg("home-menu.home-empty-content")
                : getMsg("home-menu.home-content");

        FormWindowSimple form = new FormWindowSimple(getMsg("home-menu.home-title"), content);

        for (String homeName : homes) {
            String btnText = getMsg("home-menu.home-button-format").replace("%home%", homeName);
            form.addButton(new ElementButton(btnText,
                    new ElementButtonImageData(ElementButtonImageData.IMAGE_DATA_TYPE_PATH, "textures/items/bed_red")));
        }

        if (player.hasPermission("essentialsnk.sethome")) {
            form.addButton(new ElementButton(getMsg("home-menu.btn-add-home"),
                    new ElementButtonImageData(ElementButtonImageData.IMAGE_DATA_TYPE_PATH, "textures/items/compass_item")));
        }
        if (!homes.isEmpty() && player.hasPermission("essentialsnk.delhome")) {
            form.addButton(new ElementButton(getMsg("home-menu.btn-del-home"),
                    new ElementButtonImageData(ElementButtonImageData.IMAGE_DATA_TYPE_PATH, "textures/blocks/barrier")));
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

        String content = homes.isEmpty()
                ? getMsg("home-menu.delhome-empty-content")
                : getMsg("home-menu.delhome-content");

        FormWindowSimple form = new FormWindowSimple(getMsg("home-menu.delhome-title"), content);

        for (String homeName : homes) {
            String btnText = getMsg("home-menu.delhome-button-format").replace("%home%", homeName);
            form.addButton(new ElementButton(btnText,
                    new ElementButtonImageData(ElementButtonImageData.IMAGE_DATA_TYPE_PATH, "textures/blocks/barrier")));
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
        form.addElement(new ElementInput(
                getMsg("warp-menu.setwarp-label"),
                getMsg("warp-menu.setwarp-placeholder")
        ));
        player.showFormWindow(form, FORM_SETWARP);
    }

    private void openDelWarpMenu(Player player) {
        if (!player.hasPermission("essentialsnk.delwarp")) {
            player.sendMessage(getMsg("messages.no-permission"));
            return;
        }

        List<String> warps = getEssentialsWarps();
        playerWarpButtons.put(player.getUniqueId(), warps);

        String content = warps.isEmpty()
                ? getMsg("warp-menu.delwarp-empty-content")
                : getMsg("warp-menu.delwarp-content");

        FormWindowSimple form = new FormWindowSimple(getMsg("warp-menu.delwarp-title"), content);

        for (String warpName : warps) {
            String btnText = getMsg("warp-menu.delwarp-button-format").replace("%warp%", warpName);
            form.addButton(new ElementButton(btnText,
                    new ElementButtonImageData(ElementButtonImageData.IMAGE_DATA_TYPE_PATH, "textures/blocks/barrier")));
        }

        form.addButton(new ElementButton(getMsg("menu.btn-close")));

        player.showFormWindow(form, FORM_DELWARP);
    }

    private List<String> getEssentialsPlayerHomes(String playerName) {
        List<String> list = new ArrayList<>();
        File essFolder = new File(getServer().getDataPath(), "plugins/EssentialsNK/Players");
        File playerFile = new File(essFolder, playerName.toLowerCase() + ".yml");
        if (!playerFile.exists()) {
            playerFile = new File(essFolder, playerName + ".yml");
        }
        if (!playerFile.exists()) {
            return list;
        }

        Config cfg = new Config(playerFile, Config.YAML);
        ConfigSection homesSection = cfg.getSection("homes");
        if (homesSection != null && !homesSection.isEmpty()) {
            list.addAll(homesSection.getKeys(false));
        }
        return list;
    }

    private List<String> getEssentialsWarps() {
        List<String> list = new ArrayList<>();
        File warpsFile = new File(getServer().getDataPath(), "plugins/EssentialsNK/warps.yml");
        if (warpsFile.exists()) {
            Config cfg = new Config(warpsFile, Config.YAML);
            list.addAll(cfg.getKeys(false));
        }
        File warpsDir = new File(getServer().getDataPath(), "plugins/EssentialsNK/Warps");
        if (warpsDir.exists() && warpsDir.isDirectory()) {
            File[] files = warpsDir.listFiles((dir, name) -> name.endsWith(".yml"));
            if (files != null) {
                for (File f : files) {
                    String warpName = f.getName().substring(0, f.getName().length() - 4);
                    if (!list.contains(warpName)) {
                        list.add(warpName);
                    }
                }
            }
        }
        return list;
    }

    @EventHandler
    public void onFormResponse(PlayerFormRespondedEvent event) {
        Player player = event.getPlayer();
        int formId = event.getFormID();
        if (event.wasClosed() || event.getResponse() == null) {
            return;
        }

        if (formId == FORM_RULES_MAIN && event.getResponse() instanceof FormResponseSimple response) {
            switch (response.getClickedButtonId()) {
                case 0 -> openCategoryRulesPage(player, "menu.title-server-rules",
                        List.of("1.1", "1.2", "1.3", "1.4", "1.5", "1.6", "1.7", "1.8"));
                case 1 -> openCategoryRulesPage(player, "menu.title-game-rules",
                        List.of("2.1", "2.2", "2.3", "2.4", "2.5", "2.6", "2.7", "2.8", "2.9"));
                case 2 -> openCategoryRulesPage(player, "menu.title-chat-rules",
                        List.of("3.1", "3.2", "3.3", "3.4", "3.5", "3.6", "3.7", "3.8", "3.9"));
                default -> { }
            }
        } else if (formId == FORM_RULES_SUB && event.getResponse() instanceof FormResponseSimple response) {
            if (response.getClickedButtonId() == 0) {
                openMainRulesMenu(player);
            }
        } else if (formId == FORM_SETHOME && event.getResponse() instanceof FormResponseCustom response) {
            String homeName = response.getInputResponse(0);
            if (homeName == null || homeName.trim().isEmpty()) {
                player.sendMessage(getMsg("home-menu.sethome-empty"));
                return;
            }
            String cleanName = homeName.trim().split("\\s+")[0];
            if (essSetHomeCmd != null) {
                essSetHomeCmd.execute(player, "sethome", new String[]{cleanName});
            }
        } else if (formId == FORM_HOME_LIST && event.getResponse() instanceof FormResponseSimple response) {
            int clicked = response.getClickedButtonId();
            List<String> homes = playerHomeButtons.getOrDefault(player.getUniqueId(), List.of());

            if (clicked >= 0 && clicked < homes.size()) {
                String selectedHome = homes.get(clicked);
                if (essHomeCmd != null) {
                    essHomeCmd.execute(player, "home", new String[]{selectedHome});
                }
                return;
            }

            int idx = homes.size();
            if (player.hasPermission("essentialsnk.sethome")) {
                if (clicked == idx) {
                    openSetHomeMenu(player);
                    return;
                }
                idx++;
            }
            if (!homes.isEmpty() && player.hasPermission("essentialsnk.delhome")) {
                if (clicked == idx) {
                    openDelHomeMenu(player);
                }
            }
        } else if (formId == FORM_DELHOME && event.getResponse() instanceof FormResponseSimple response) {
            int clicked = response.getClickedButtonId();
            List<String> homes = playerHomeButtons.getOrDefault(player.getUniqueId(), List.of());

            if (clicked >= 0 && clicked < homes.size()) {
                String selectedHome = homes.get(clicked);
                if (essDelHomeCmd != null) {
                    essDelHomeCmd.execute(player, "delhome", new String[]{selectedHome});
                }
            } else if (clicked == homes.size()) {
                openHomeListMenu(player);
            }
        } else if (formId == FORM_SETWARP && event.getResponse() instanceof FormResponseCustom response) {
            String warpName = response.getInputResponse(0);
            if (warpName == null || warpName.trim().isEmpty()) {
                player.sendMessage(getMsg("warp-menu.setwarp-empty"));
                return;
            }
            String cleanName = warpName.trim().split("\\s+")[0];
            if (essSetWarpCmd != null) {
                essSetWarpCmd.execute(player, "setwarp", new String[]{cleanName});
            }
        } else if (formId == FORM_DELWARP && event.getResponse() instanceof FormResponseSimple response) {
            int clicked = response.getClickedButtonId();
            List<String> warps = playerWarpButtons.getOrDefault(player.getUniqueId(), List.of());

            if (clicked >= 0 && clicked < warps.size()) {
                String selectedWarp = warps.get(clicked);
                if (essDelWarpCmd != null) {
                    essDelWarpCmd.execute(player, "delwarp", new String[]{selectedWarp});
                }
            }
        }
    }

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

            case "sethome", "createhome" -> {
                if (!(sender instanceof Player player)) {
                    sender.sendMessage(getMsg("messages.only-player"));
                    return true;
                }
                openSetHomeMenu(player);
                return true;
            }

            case "home", "homes" -> {
                if (!(sender instanceof Player player)) {
                    sender.sendMessage(getMsg("messages.only-player"));
                    return true;
                }
                openHomeListMenu(player);
                return true;
            }

            case "delhome", "remhome", "rmhome" -> {
                if (!(sender instanceof Player player)) {
                    sender.sendMessage(getMsg("messages.only-player"));
                    return true;
                }
                openDelHomeMenu(player);
                return true;
            }

            case "setwarp", "createwarp" -> {
                if (!(sender instanceof Player player)) {
                    sender.sendMessage(getMsg("messages.only-player"));
                    return true;
                }
                openSetWarpMenu(player);
                return true;
            }

            case "delwarp", "remwarp", "rmwarp" -> {
                if (!(sender instanceof Player player)) {
                    sender.sendMessage(getMsg("messages.only-player"));
                    return true;
                }
                openDelWarpMenu(player);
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
