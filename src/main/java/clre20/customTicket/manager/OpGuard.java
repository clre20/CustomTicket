package clre20.customTicket.manager;

import clre20.customTicket.CustomTicket;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.UUID;

/**
 * [op] 前綴的保險：暫時給 OP 前先寫一個標記檔（只有在 allow-op-prefix 開啟時才會用到），執行完刪掉。
 * 伺服器若在這一刻崩潰，下次啟動時看到標記就把那位玩家的 OP 取消。
 * 這裡寫檔是同步的：必須在給 OP 之前確定寫入，且只發生在少數管理員設定的 [op] 指令。
 */
public final class OpGuard {

    private OpGuard() {
    }

    private static File file(CustomTicket plugin, UUID id) {
        return new File(plugin.getDataFolder(), "op-guard/" + id + ".lock");
    }

    /** @return 是否寫入成功（失敗時呼叫端不可給 OP） */
    static boolean mark(CustomTicket plugin, UUID id) {
        File f = file(plugin, id);
        try {
            f.getParentFile().mkdirs();
            Files.writeString(f.toPath(), String.valueOf(System.currentTimeMillis()), StandardCharsets.UTF_8);
            return true;
        } catch (IOException e) {
            plugin.getLogger().warning(plugin.getConfigManager().console("op-guard-failed", "%reason%", e.getMessage()));
            return false;
        }
    }

    static void unmark(CustomTicket plugin, UUID id) {
        File f = file(plugin, id);
        if (f.exists() && !f.delete()) {
            f.deleteOnExit();
        }
    }

    /** 啟動時：取消上次殘留的暫時 OP。 */
    public static void restore(CustomTicket plugin) {
        File[] locks = new File(plugin.getDataFolder(), "op-guard").listFiles((d, n) -> n.endsWith(".lock"));
        if (locks == null) return;
        for (File lock : locks) {
            String name = lock.getName();
            try {
                UUID id = UUID.fromString(name.substring(0, name.length() - 5));
                OfflinePlayer p = Bukkit.getOfflinePlayer(id);
                if (p.isOp()) {
                    p.setOp(false);
                    plugin.getLogger().warning(plugin.getConfigManager().console("op-guard-restored", "%player%",
                            p.getName() == null ? id.toString() : p.getName()));
                }
            } catch (IllegalArgumentException ignored) {
                // 不是我們的檔案
            }
            lock.delete();
        }
    }
}
