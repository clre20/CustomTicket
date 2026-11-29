package clre20.customTicket.listener;

import clre20.customTicket.CustomTicket;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryOpenEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

/** 門票物品同步、更新提醒與離線清理。 */
public class PlayerListener implements Listener {

    private final CustomTicket plugin;

    public PlayerListener(CustomTicket plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        plugin.getItemSyncManager().syncPlayer(player);

        // 有 HttpHub 時由 HttpHub 統一提醒（避免重複提醒與重複查詢）
        if (player.hasPermission("customticket.version") && plugin.getConfigManager().updateNotifyOnJoin()
                && !Bukkit.getPluginManager().isPluginEnabled("HttpHub")) {
            java.util.UUID id = player.getUniqueId();
            Bukkit.getScheduler().runTaskLater(plugin, () -> {
                Player p = Bukkit.getPlayer(id);
                if (p != null) plugin.getUpdateChecker().notifyIfAvailable(p);
            }, 60L);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onInventoryOpen(InventoryOpenEvent event) {
        // 開啟箱子等容器時同步裡面的門票
        plugin.getItemSyncManager().syncInventory(event.getInventory());
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        plugin.getChatInputManager().cancelSilently(event.getPlayer().getUniqueId());
        plugin.getCooldownManager().cleanup(event.getPlayer().getUniqueId());
        plugin.getEditorManager().end(event.getPlayer().getUniqueId());
    }
}
