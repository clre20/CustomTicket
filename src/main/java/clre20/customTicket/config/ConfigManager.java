package clre20.customTicket.config;

import clre20.customTicket.CustomTicket;
import clre20.customTicket.util.TextUtil;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.Configuration;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * config.yml（設定）與 messages.yml（所有顯示文字）。
 * 兩個檔案在啟動與重載時都會補齊缺少的項目並保留使用者的值。
 * 1.0.x 的文字放在 config.yml 的 prefix／gui／messages，第一次啟動新版時會自動搬到 messages.yml。
 */
public class ConfigManager {

    private static final String[] MOVED = {"prefix", "gui", "messages"};

    private final CustomTicket plugin;
    private volatile YamlConfiguration messages = new YamlConfiguration();
    private volatile YamlConfiguration messageDefaults = new YamlConfiguration();

    public ConfigManager(CustomTicket plugin) {
        this.plugin = plugin;
    }

    public void load() {
        plugin.saveDefaultConfig();
        plugin.reloadConfig();
        FileConfiguration config = plugin.getConfig();
        YamlConfiguration jarConfig = jar("config.yml");
        config.setDefaults(jarConfig);

        File msgFile = new File(plugin.getDataFolder(), "messages.yml");
        boolean migrate = !msgFile.exists() && config.contains("messages", true);
        if (!msgFile.exists()) {
            plugin.saveResource("messages.yml", false);
        }
        messageDefaults = jar("messages.yml");
        YamlConfiguration user = YamlConfiguration.loadConfiguration(msgFile);
        boolean changed = false;
        if (migrate) {
            // 舊版的文字（使用者可能改過）搬到 messages.yml
            for (String root : MOVED) {
                if (config.isConfigurationSection(root)) {
                    for (String key : config.getConfigurationSection(root).getKeys(true)) {
                        String path = root + "." + key;
                        if (!config.isConfigurationSection(path) && config.contains(path, true)) {
                            user.set(path, config.get(path));
                        }
                    }
                } else if (config.contains(root, true)) {
                    user.set(root, config.get(root));
                }
            }
            changed = true;
        }
        int filled = fill(user, messageDefaults);
        if (changed || filled > 0) {
            try {
                user.save(msgFile);
            } catch (Exception e) {
                plugin.getLogger().warning("messages.yml: " + e.getMessage());
            }
        }
        messages = user;
        updateConfig(config, jarConfig, migrate);
        if (migrate) {
            plugin.getLogger().info(console("messages-migrated"));
        }
    }

    private YamlConfiguration jar(String name) {
        try (InputStream in = plugin.getResource(name)) {
            if (in != null) {
                return YamlConfiguration.loadConfiguration(new InputStreamReader(in, StandardCharsets.UTF_8));
            }
        } catch (Exception e) {
            plugin.getLogger().warning(name + ": " + e.getMessage());
        }
        return new YamlConfiguration();
    }

    /** 補上缺少的項目（保留註解），回傳補上的數量。 */
    private static int fill(YamlConfiguration user, Configuration defaults) {
        int added = 0;
        for (String key : defaults.getKeys(true)) {
            if (user.contains(key, true)) continue;
            if (defaults.isConfigurationSection(key)) {
                user.createSection(key);
            } else {
                user.set(key, defaults.get(key));
                added++;
            }
            if (defaults instanceof YamlConfiguration y) {
                user.setComments(key, y.getComments(key));
                user.setInlineComments(key, y.getInlineComments(key));
            }
        }
        return added;
    }

    /** 補齊 config.yml；版本 1 → 2：文字搬走、update-checker 開關改名。 */
    private void updateConfig(FileConfiguration config, YamlConfiguration jarConfig, boolean migrated) {
        int jarVersion = jarConfig.getInt("config-version", 1);
        boolean changed = false;
        if (config.getInt("config-version", 0) < 2 && jarVersion >= 2) {
            if (config.contains("update-checker.enabled", true)) {
                config.set("update-checker.check-on-startup", config.getBoolean("update-checker.enabled", true));
                config.set("update-checker.enabled", null);
            }
            if (config.contains("update-checker.notify-op", true)) {
                config.set("update-checker.notify-on-join", config.getBoolean("update-checker.notify-op", true));
                config.set("update-checker.notify-op", null);
            }
            if (migrated) {
                for (String root : MOVED) {
                    config.set(root, null);
                }
            }
            changed = true;
        }
        List<String> added = new ArrayList<>();
        for (String key : jarConfig.getKeys(true)) {
            if (config.contains(key, true)) continue;
            if (jarConfig.isConfigurationSection(key)) {
                config.createSection(key);
            } else {
                config.set(key, jarConfig.get(key));
                added.add(key);
            }
            config.setComments(key, jarConfig.getComments(key));
            config.setInlineComments(key, jarConfig.getInlineComments(key));
        }
        if (config.getInt("config-version", 0) < jarVersion) {
            config.set("config-version", jarVersion);
            changed = true;
        }
        if (changed || !added.isEmpty()) {
            plugin.saveConfig();
            if (!added.isEmpty()) {
                plugin.getLogger().info(console("config-filled", "%count%", added.size(), "%keys%", String.join(", ", added)));
            }
        }
    }

    // ---------------- 文字 ----------------

    public String prefix() {
        return raw("prefix");
    }

    /** messages.yml 的原始文字，找不到時回傳路徑。 */
    public String raw(String path) {
        String s = messages.getString(path);
        return s != null ? s : messageDefaults.getString(path, path);
    }

    public List<String> rawList(String path, Object... pairs) {
        List<String> lines = messages.isList(path) ? messages.getStringList(path) : messageDefaults.getStringList(path);
        List<String> result = new ArrayList<>(lines.size());
        for (String line : lines) {
            result.add(TextUtil.replace(line, pairs));
        }
        return result;
    }

    public String rawMessage(String key, Object... pairs) {
        return TextUtil.replace(raw("messages." + key), pairs);
    }

    public List<String> rawMessageList(String key, Object... pairs) {
        return rawList("messages." + key, pairs);
    }

    public String guiTitle(String key, Object... pairs) {
        return TextUtil.replace(raw("gui." + key), pairs);
    }

    /** 介面按鈕文字（gui-text.*）。 */
    public String text(String key, Object... pairs) {
        return TextUtil.replace(raw("gui-text." + key), pairs);
    }

    public List<String> lines(String key, Object... pairs) {
        return rawList("gui-text." + key, pairs);
    }

    /** 後台訊息（去掉色碼）。 */
    public String console(String key, Object... pairs) {
        return TextUtil.toPlainText(TextUtil.parse(TextUtil.replace(raw("console." + key), pairs)));
    }

    public void send(CommandSender sender, String key, Object... pairs) {
        sender.sendMessage(TextUtil.parse(prefix() + rawMessage(key, pairs)));
    }

    public void sendRaw(CommandSender sender, String text) {
        sender.sendMessage(TextUtil.parse(prefix() + text));
    }

    // ---------------- 設定 ----------------

    public int inputTimeoutSeconds() {
        return Math.max(5, plugin.getConfig().getInt("chat-input-timeout", 60));
    }

    public boolean updateCheckEnabled() {
        return plugin.getConfig().getBoolean("update-checker.check-on-startup", true);
    }

    public boolean updateNotifyOnJoin() {
        return plugin.getConfig().getBoolean("update-checker.notify-on-join", true);
    }

    /** 是否允許指令使用 [op] 前綴（預設關閉；關閉時 [op] 以玩家身分執行）。 */
    public boolean allowOpPrefix() {
        return plugin.getConfig().getBoolean("commands.allow-op-prefix", false);
    }

    /** 冷卻資料定時存檔間隔（秒）。 */
    public int saveIntervalSeconds() {
        return Math.max(10, Math.min(3600, plugin.getConfig().getInt("storage.save-interval-seconds", 60)));
    }
}
