package clre20.customTicket.manager;

import clre20.customTicket.CustomTicket;
import org.bukkit.Bukkit;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/**
 * 每位玩家、每種門票的使用冷卻。
 * 記憶體為主，有變動時標記髒資料，定時與關服時寫到 cooldowns/cooldowns.yml（重啟後長冷卻不會被繞過）；
 * 存檔與玩家離線時清掉已經到期的項目，不會越存越多。只在主執行緒使用。
 */
public class CooldownManager {

    private final CustomTicket plugin;
    private final Map<UUID, Map<String, Long>> cooldowns = new HashMap<>();
    private final File file;
    private final Object writeLock = new Object();
    private boolean dirty;

    public CooldownManager(CustomTicket plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "cooldowns/cooldowns.yml");
    }

    /** 剩餘冷卻秒數（無條件進位），0 代表可使用。 */
    public long remainingSeconds(UUID player, String ticketId) {
        Map<String, Long> map = cooldowns.get(player);
        if (map == null) return 0;
        Long until = map.get(ticketId.toLowerCase(Locale.ROOT));
        if (until == null) return 0;
        long remaining = until - System.currentTimeMillis();
        if (remaining <= 0) {
            map.remove(ticketId.toLowerCase(Locale.ROOT));
            if (map.isEmpty()) cooldowns.remove(player);
            dirty = true;
            return 0;
        }
        return (remaining + 999) / 1000;
    }

    public void apply(UUID player, String ticketId, int seconds) {
        if (seconds <= 0) return;
        cooldowns.computeIfAbsent(player, k -> new HashMap<>())
                .put(ticketId.toLowerCase(Locale.ROOT), System.currentTimeMillis() + seconds * 1000L);
        dirty = true;
    }

    public void clearTicket(String ticketId) {
        String key = ticketId.toLowerCase(Locale.ROOT);
        for (Map<String, Long> map : cooldowns.values()) {
            if (map.remove(key) != null) dirty = true;
        }
        cooldowns.values().removeIf(Map::isEmpty);
    }

    /** 玩家離線：清掉他已經到期的冷卻。 */
    public void cleanup(UUID player) {
        Map<String, Long> map = cooldowns.get(player);
        if (map == null) return;
        long now = System.currentTimeMillis();
        if (map.values().removeIf(until -> until <= now)) dirty = true;
        if (map.isEmpty()) cooldowns.remove(player);
    }

    public void load() {
        cooldowns.clear();
        if (!file.isFile()) return;
        YamlConfiguration y = YamlConfiguration.loadConfiguration(file);
        long now = System.currentTimeMillis();
        for (String id : y.getKeys(false)) {
            ConfigurationSection sec = y.getConfigurationSection(id);
            if (sec == null) continue;
            UUID uuid;
            try {
                uuid = UUID.fromString(id);
            } catch (IllegalArgumentException e) {
                continue;
            }
            for (String ticket : sec.getKeys(false)) {
                long until = sec.getLong(ticket);
                if (until > now) cooldowns.computeIfAbsent(uuid, k -> new HashMap<>()).put(ticket, until);
            }
        }
    }

    /** 主執行緒產生內容，背景寫檔（有變動才寫）。 */
    public void saveAsync() {
        String content = snapshot();
        if (content == null) return;
        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> write(content));
    }

    /** 關服時同步寫入。 */
    public void saveNow() {
        String content = snapshot();
        if (content != null) write(content);
    }

    private String snapshot() {
        if (!dirty) return null;
        dirty = false;
        long now = System.currentTimeMillis();
        YamlConfiguration y = new YamlConfiguration();
        Iterator<Map.Entry<UUID, Map<String, Long>>> it = cooldowns.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<UUID, Map<String, Long>> e = it.next();
            e.getValue().values().removeIf(until -> until <= now);
            if (e.getValue().isEmpty()) {
                it.remove();
                continue;
            }
            for (Map.Entry<String, Long> t : e.getValue().entrySet()) {
                y.set(e.getKey() + "." + t.getKey(), t.getValue());
            }
        }
        return y.saveToString();
    }

    private void write(String content) {
        synchronized (writeLock) {
            try {
                file.getParentFile().mkdirs();
                File tmp = new File(file.getParentFile(), file.getName() + ".tmp");
                Files.writeString(tmp.toPath(), content, StandardCharsets.UTF_8);
                Files.move(tmp.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING);
            } catch (IOException e) {
                dirty = true;
                plugin.getLogger().warning(plugin.getConfigManager().console("cooldown-save-failed", "%reason%", e.getMessage()));
            }
        }
    }
}
