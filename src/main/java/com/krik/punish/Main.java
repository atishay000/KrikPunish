package com.krik.punish;

import cn.nukkit.Player;
import cn.nukkit.Server;
import cn.nukkit.command.*;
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
    private static final long MAX_DURATION_MS = 25_920_000_000L;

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
        saveResource("messages.yml", false);
        messagesConfig = new Config(new File(getDataFolder(), "messages.yml"), Config.YAML);
        punishmentsConfig = new Config(new File(getDataFolder(), "punishments.yml"), Config.YAML);
        punishmentsConfig.save();

        overrideCommands();
        getServer().getPluginManager().registerEvents(this, this);
        getLogger().info(TextFormat.GREEN + "KrikPunish enabled!");
    }

    @Override
    public void onDisable() {
        if (punishmentsConfig != null) punishmentsConfig.save();
        if (messagesConfig != null) messagesConfig.save();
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
                if (map instanceof SimpleCommandMap sm) sm.getCommands().remove(name);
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

    private void openMainRulesMenu(Player p) {
        FormWindowSimple form = new FormWindowSimple(getMsg("menu.main-title"), getMsg("menu.main-content"));
        form.addButton(new ElementButton(getMsg("menu.btn-server-rules"), new ElementButtonImageData("path", "textures/items/book_normal")));
        form.addButton(new ElementButton(getMsg("menu.btn-game-rules"), new ElementButtonImageData("path", "textures/items/diamond_sword")));
        form.addButton(new ElementButton(getMsg("menu.btn-chat-rules"), new ElementButtonImageData("path", "textures/items/paper")));
        form.addButton(new ElementButton(getMsg("menu.btn-close")));
        p.showFormWindow(form, FORM_RULES_MAIN);
    }

    private void openCategoryRulesPage(Player p, String titleKey, List<String> nums) {
        StringBuilder sb = new StringBuilder();
        for (String n : nums) sb.append(getMsg("rules." + n + ".menu")).append("\n\n");
        FormWindowSimple form = new FormWindowSimple(getMsg(titleKey), sb.toString());
        form.addButton(new ElementButton(getMsg("menu.btn-back")));
        form.addButton(new ElementButton(getMsg("menu.btn-close")));
        p.showFormWindow(form, FORM_RULES_SUB);
    }

    private void openSetHomeMenu(Player p) {
        if (!p.hasPermission("essentialsnk.sethome")) { p.sendMessage(getMsg("messages.no-permission")); return; }
        FormWindowCustom form = new FormWindowCustom(getMsg("home-menu.sethome-title"));
        form.addElement(new ElementInput(getMsg("home-menu.sethome-label"), getMsg("home-menu.sethome-placeholder")));
        p.showFormWindow(form, FORM_SETHOME);
    }

    private void openHomeListMenu(Player p) {
        if (!p.hasPermission("essentialsnk.home")) { p.sendMessage(getMsg("messages.no-permission")); return; }
        List<String> homes = getEssentialsHomes(p.getName());
        playerHomeButtons.put(p.getUniqueId(), homes);
        FormWindowSimple form = new FormWindowSimple(getMsg("home-menu.home-title"),
                homes.isEmpty() ? getMsg("home-menu.home-empty-content") : getMsg("home-menu.home-content"));
        for (String h : homes) {
            form.addButton(new ElementButton(getMsg("home-menu.home-button-format").replace("%home%", h),
                    new ElementButtonImageData("path", "textures/items/bed_red")));
        }
        if (p.hasPermission("essentialsnk.sethome")) {
            form.addButton(new ElementButton(getMsg("home-menu.btn-add-home"), new ElementButtonImageData("path", "textures/items/compass_item")));
        }
        if (!homes.isEmpty() && p.hasPermission("essentialsnk.delhome")) {
            form.addButton(new ElementButton(getMsg("home-menu.btn-del-home"), new ElementButtonImageData("path", "textures/blocks/barrier")));
        }
        form.addButton(new ElementButton(getMsg("menu.btn-close")));
        p.showFormWindow(form, FORM_HOME_LIST);
    }

    private void openDelHomeMenu(Player p) {
        if (!p.hasPermission("essentialsnk.delhome")) { p.sendMessage(getMsg("messages.no-permission")); return; }
        List<String> homes = getEssentialsHomes(p.getName());
        playerHomeButtons.put(p.getUniqueId(), homes);
        FormWindowSimple form = new FormWindowSimple(getMsg("home-menu.delhome-title"),
                homes.isEmpty() ? getMsg("home-menu.delhome-empty-content") : getMsg("home-menu.delhome-content"));
        for (String h : homes) {
            form.addButton(new ElementButton(getMsg("home-menu.delhome-button-format").replace("%home%", h),
                    new ElementButtonImageData("path", "textures/blocks/barrier")));
        }
        form.addButton(new ElementButton(getMsg("menu.btn-back")));
        form.addButton(new ElementButton(getMsg("menu.btn-close")));
        p.showFormWindow(form, FORM_DELHOME);
    }

    private void openSetWarpMenu(Player p) {
        if (!p.hasPermission("essentialsnk.setwarp")) { p.sendMessage(getMsg("messages.no-permission")); return; }
        FormWindowCustom form = new FormWindowCustom(getMsg("warp-menu.setwarp-title"));
        form.addElement(new ElementInput(getMsg("warp-menu.setwarp-label"), getMsg("warp-menu.setwarp-placeholder")));
        p.showFormWindow(form, FORM_SETWARP);
    }

    private void openDelWarpMenu(Player p) {
        if (!p.hasPermission("essentialsnk.delwarp")) { p.sendMessage(getMsg("messages.no-permission")); return; }
        List<String> warps = getEssentialsWarps();
        playerWarpButtons.put(p.getUniqueId(), warps);
        FormWindowSimple form = new FormWindowSimple(getMsg("warp-menu.delwarp-title"),
                warps.isEmpty() ? getMsg("warp-menu.delwarp-empty-content") : getMsg("warp-menu.delwarp-content"));
        for (String w : warps) {
            form.addButton(new ElementButton(getMsg("warp-menu.delwarp-button-format").replace("%warp%", w),
                    new ElementButtonImageData("path", "textures/blocks/barrier")));
        }
        form.addButton(new ElementButton(getMsg("menu.btn-close")));
        p.showFormWindow(form, FORM_DELWARP);
    }

    private File getEssFolder() {
        Plugin ess = getServer().getPluginManager().getPlugin("EssentialsNK");
        return ess != null ? ess.getDataFolder() : new File(getServer().getDataPath(), "plugins/EssentialsNK");
    }

    private List<String> getEssentialsHomes(String name) {
        Set<String> out = new LinkedHashSet<>();
        File dir = getEssFolder();
        for (String fn : new String[]{"home.yml", "homes.yml"}) {
            File f = new File(dir, fn);
            if (f.exists()) {
                Config cfg = new Config(f, Config.YAML);
                for (String key : cfg.getKeys(false)) {
                    if (key.equalsIgnoreCase(name)) {
                        ConfigSection sec = cfg.getSection(key);
                        if (sec != null) out.addAll(sec.getKeys(false));
                    }
                }
            }
        }
        for (String dn : new String[]{"Players", "players"}) {
            File pDir = new File(dir, dn);
            if (pDir.exists() && pDir.isDirectory()) {
                File[] files = pDir.listFiles((d, n) -> n.equalsIgnoreCase(name + ".yml"));
                if (files != null && files.length > 0) {
                    Config cfg = new Config(files[0], Config.YAML);
                    ConfigSection sec = cfg.getSection("homes");
                    if (sec != null) out.addAll(sec.getKeys(false));
                }
            }
        }
        try {
            Class<?> c = Class.forName("cn.yescallop.essentialsnk.EssentialsAPI");
            Object api = c.getMethod("getInstance").invoke(null);
            for (String m : new String[]{"getHomes", "getHomeMap"}) {
                try {
                    Object res = c.getMethod(m, String.class).invoke(api, name.toLowerCase());
                    if (res instanceof Map<?, ?> map) map.keySet().forEach(k -> out.add(String.valueOf(k)));
                    else if (res instanceof Collection<?> col) col.forEach(k -> out.add(String.valueOf(k)));
                } catch (NoSuchMethodException ignored) {}
            }
        } catch (Exception ignored) {}
        return new ArrayList<>(out);
    }

    private List<String> getEssentialsWarps() {
        Set<String> out = new LinkedHashSet<>();
        File dir = getEssFolder();
        for (String fn : new String[]{"warp.yml", "warps.yml"}) {
            File f = new File(dir, fn);
            if (f.exists()) out.addAll(new Config(f, Config.YAML).getKeys(false));
        }
        for (String dn : new String[]{"Warps", "warps"}) {
            File wDir = new File(dir, dn);
            if (wDir.exists() && wDir.isDirectory()) {
                File[] files = wDir.listFiles((d, n) -> n.endsWith(".yml"));
                if (files != null) for (File f : files) out.add(f.getName().substring(0, f.getName().length() - 4));
            }
        }
        try {
            Class<?> c = Class.forName("cn.yescallop.essentialsnk.EssentialsAPI");
            Object api = c.getMethod("getInstance").invoke(null);
            for (String m : new String[]{"getWarps", "getWarpMap"}) {
                try {
                    Object res = c.getMethod(m).invoke(api);
                    if (res instanceof Map<?, ?> map) map.keySet().forEach(k -> out.add(String.valueOf(k)));
                    else if (res instanceof Collection<?> col) col.forEach(k -> out.add(String.valueOf(k)));
                } catch (NoSuchMethodException ignored) {}
            }
        } catch (Exception ignored) {}
        return new ArrayList<>(out);
    }

    @EventHandler
    public void onFormResponse(PlayerFormRespondedEvent e) {
        Player p = e.getPlayer();
        int id = e.getFormID();
        if (e.wasClosed() || e.getResponse() == null) return;

        if (id == FORM_RULES_MAIN && e.getResponse() instanceof FormResponseSimple r) {
            switch (r.getClickedButtonId()) {
                case 0 -> openCategoryRulesPage(p, "menu.title-server-rules", List.of("1.1","1.2","1.3","1.4","1.5","1.6","1.7","1.8"));
                case 1 -> openCategoryRulesPage(p, "menu.title-game-rules", List.of("2.1","2.2","2.3","2.4","2.5","2.6","2.7","2.8","2.9"));
                case 2 -> openCategoryRulesPage(p, "menu.title-chat-rules", List.of("3.1","3.2","3.3","3.4","3.5","3.6","3.7","3.8","3.9"));
            }
        } else if (id == FORM_RULES_SUB && e.getResponse() instanceof FormResponseSimple r) {
            if (r.getClickedButtonId() == 0) openMainRulesMenu(p);
        } else if (id == FORM_SETHOME && e.getResponse() instanceof FormResponseCustom r) {
            String n = r.getInputResponse(0);
            if (n == null || n.trim().isEmpty()) { p.sendMessage(getMsg("home-menu.sethome-empty")); return; }
            if (essSetHomeCmd != null) essSetHomeCmd.execute(p, "sethome", new String[]{n.trim().split("\\s+")[0]});
        } else if (id == FORM_HOME_LIST && e.getResponse() instanceof FormResponseSimple r) {
            int c = r.getClickedButtonId();
            List<String> homes = playerHomeButtons.getOrDefault(p.getUniqueId(), List.of());
            if (c >= 0 && c < homes.size()) {
                if (essHomeCmd != null) essHomeCmd.execute(p, "home", new String[]{homes.get(c)});
                return;
            }
            int idx = homes.size();
            if (p.hasPermission("essentialsnk.sethome")) {
                if (c == idx) { openSetHomeMenu(p); return; }
                idx++;
            }
            if (!homes.isEmpty() && p.hasPermission("essentialsnk.delhome") && c == idx) openDelHomeMenu(p);
        } else if (id == FORM_DELHOME && e.getResponse() instanceof FormResponseSimple r) {
            int c = r.getClickedButtonId();
            List<String> homes = playerHomeButtons.getOrDefault(p.getUniqueId(), List.of());
            if (c >= 0 && c < homes.size()) {
                if (essDelHomeCmd != null) essDelHomeCmd.execute(p, "delhome", new String[]{homes.get(c)});
            } else if (c == homes.size()) {
                openHomeListMenu(p);
            }
        } else if (id == FORM_SETWARP && e.getResponse() instanceof FormResponseCustom r) {
            String n = r.getInputResponse(0);
            if (n == null || n.trim().isEmpty()) { p.sendMessage(getMsg("warp-menu.setwarp-empty")); return; }
            if (essSetWarpCmd != null) essSetWarpCmd.execute(p, "setwarp", new String[]{n.trim().split("\\s+")[0]});
        } else if (id == FORM_DELWARP && e.getResponse() instanceof FormResponseSimple r) {
            int c = r.getClickedButtonId();
            List<String> warps = playerWarpButtons.getOrDefault(p.getUniqueId(), List.of());
            if (c >= 0 && c < warps.size() && essDelWarpCmd != null) {
                essDelWarpCmd.execute(p, "delwarp", new String[]{warps.get(c)});
            }
        }
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        switch (command.getName().toLowerCase()) {
            case "rules" -> {
                if (!(sender instanceof Player p)) { sender.sendMessage(getMsg("messages.only-player")); return true; }
                openMainRulesMenu(p); return true;
            }
            case "sethome", "createhome" -> {
                if (!(sender instanceof Player p)) { sender.sendMessage(getMsg("messages.only-player")); return true; }
                if (args.length > 0 && essSetHomeCmd != null) { essSetHomeCmd.execute(p, "sethome", args); return true; }
                openSetHomeMenu(p); return true;
            }
            case "home", "homes" -> {
                if (!(sender instanceof Player p)) { sender.sendMessage(getMsg("messages.only-player")); return true; }
                if (args.length > 0 && essHomeCmd != null) { essHomeCmd.execute(p, "home", args); return true; }
                openHomeListMenu(p); return true;
            }
            case "delhome", "remhome", "rmhome" -> {
                if (!(sender instanceof Player p)) { sender.sendMessage(getMsg("messages.only-player")); return true; }
                if (args.length > 0 && essDelHomeCmd != null) { essDelHomeCmd.execute(p, "delhome", args); return true; }
                openDelHomeMenu(p); return true;
            }
            case "setwarp", "createwarp" -> {
                if (!(sender instanceof Player p)) { sender.sendMessage(getMsg("messages.only-player")); return true; }
                if (args.length > 0 && essSetWarpCmd != null) { essSetWarpCmd.execute(p, "setwarp", args); return true; }
                openSetWarpMenu(p); return true;
            }
            case "delwarp", "remwarp", "rmwarp" -> {
                if (!(sender instanceof Player p)) { sender.sendMessage(getMsg("messages.only-player")); return true; }
                if (args.length > 0 && essDelWarpCmd != null) { essDelWarpCmd.execute(p, "delwarp", args); return true; }
                openDelWarpMenu(p); return true;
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
        if (now >= expire) { punishmentsConfig.remove(key); punishmentsConfig.save(); return; }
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
        if (now >= expire) { punishmentsConfig.remove(key); punishmentsConfig.save(); return; }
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
