package clre20.customTicket.manager;

import clre20.customTicket.CustomTicket;
import clre20.customTicket.util.TextUtil;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Locale;
import java.util.logging.Level;

/**
 * 執行門票指令，支援前綴:
 * [console] 控制台 (預設)、[player] 玩家身分、[op] 暫時給予 OP、[message] 傳送訊息。
 */
public class CommandExecutorService {

    public static final String CONSOLE = "[console]";
    public static final String PLAYER = "[player]";
    public static final String OP = "[op]";
    public static final String MESSAGE = "[message]";

    private final CustomTicket plugin;

    public CommandExecutorService(CustomTicket plugin) {
        this.plugin = plugin;
    }

    public void executeAll(Player player, List<String> commands) {
        for (String line : commands) {
            try {
                execute(player, line);
            } catch (Exception e) {
                Throwable root = e;
                while (root.getCause() != null && root.getCause() != root) root = root.getCause();
                plugin.getLogger().log(Level.WARNING, plugin.getConfigManager().console("command-failed",
                        "%command%", line, "%reason%", root.getClass().getSimpleName() + ": " + root.getMessage()), e);
            }
        }
    }

    private void execute(Player player, String line) {
        if (line == null || line.isBlank()) return;
        String trimmed = line.trim();
        String lower = trimmed.toLowerCase(Locale.ROOT);

        String type = CONSOLE;
        for (String prefix : new String[]{CONSOLE, PLAYER, OP, MESSAGE}) {
            if (lower.startsWith(prefix)) {
                type = prefix;
                trimmed = trimmed.substring(prefix.length()).trim();
                break;
            }
        }

        String content = applyPlaceholders(player, trimmed);
        if (type.equals(MESSAGE)) {
            player.sendMessage(TextUtil.parse(content));
            return;
        }
        if (content.startsWith("/")) content = content.substring(1);
        if (content.isBlank()) return;

        switch (type) {
            case PLAYER -> player.performCommand(content);
            case OP -> {
                if (!plugin.getConfigManager().allowOpPrefix()) {
                    // 預設不允許暫時給 OP：改用玩家身分執行
                    if (warnedOp.add(line)) {
                        plugin.getLogger().warning(plugin.getConfigManager().console("op-disabled", "%command%", line));
                    }
                    player.performCommand(content);
                    return;
                }
                boolean wasOp = player.isOp();
                if (wasOp) {
                    player.performCommand(content);
                    return;
                }
                // 先記下來：伺服器若在這一刻崩潰，下次啟動會把這個玩家的 OP 取消；記不下來就不給 OP
                if (!OpGuard.mark(plugin, player.getUniqueId())) {
                    player.performCommand(content);
                    return;
                }
                try {
                    player.setOp(true);
                    player.performCommand(content);
                } finally {
                    player.setOp(false);
                    OpGuard.unmark(plugin, player.getUniqueId());
                }
            }
            default -> Bukkit.dispatchCommand(Bukkit.getConsoleSender(), content);
        }
    }

    /** 已經提示過「[op] 未開啟」的指令（每條只提示一次）。 */
    private final java.util.Set<String> warnedOp = java.util.concurrent.ConcurrentHashMap.newKeySet();

    public static String applyPlaceholders(Player player, String text) {
        Location loc = player.getLocation();
        return TextUtil.replace(text,
                "%player%", player.getName(),
                "%uuid%", player.getUniqueId(),
                "%world%", loc.getWorld() == null ? "" : loc.getWorld().getName(),
                "%x%", loc.getBlockX(),
                "%y%", loc.getBlockY(),
                "%z%", loc.getBlockZ());
    }

    /** 取得指令的類型標籤（介面顯示用）。 */
    public static String typeLabel(String line) {
        String lower = line == null ? "" : line.trim().toLowerCase(Locale.ROOT);
        var cfg = CustomTicket.getInstance().getConfigManager();
        if (lower.startsWith(PLAYER)) return cfg.text("type-player");
        if (lower.startsWith(OP)) return cfg.text("type-op");
        if (lower.startsWith(MESSAGE)) return cfg.text("type-message");
        return cfg.text("type-console");
    }
}
