package clre20.customTicket.update;

import clre20.customTicket.CustomTicket;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.function.Consumer;

/** 透過 GitHub Releases 檢查新版本。 */
public class UpdateChecker {

    public static final String REPO = "clre20/CustomTicket";
    public static final String RELEASES_URL = "https://github.com/" + REPO + "/releases";

    /** newer：GitHub 比較新；dev：目前版本比 GitHub 新（開發版）。 */
    public record Result(boolean success, boolean newer, boolean dev, String latest, String url, String error) {
    }

    private static final long CACHE_MS = 10 * 60 * 1000L;
    private static final long FAIL_CACHE_MS = 60 * 1000L;

    private final CustomTicket plugin;
    private volatile Result lastResult;
    private long checkedAt;
    private java.util.concurrent.CompletableFuture<Result> inFlight;

    public UpdateChecker(CustomTicket plugin) {
        this.plugin = plugin;
    }

    public String currentVersion() {
        return plugin.getPluginMeta().getVersion();
    }

    /** 檢查（10 分鐘內用快取，不會定時輪詢；讀 github.com 轉址，不受 API 次數限制）。回呼在主執行緒。 */
    public void check(Consumer<Result> callback) {
        java.util.concurrent.CompletableFuture<Result> f;
        synchronized (this) {
            long now = System.currentTimeMillis();
            Result cached = lastResult;
            long ttl = cached != null && !cached.success() ? FAIL_CACHE_MS : CACHE_MS;
            if (cached != null && now - checkedAt < ttl) {
                f = java.util.concurrent.CompletableFuture.completedFuture(cached);
            } else if (inFlight != null) {
                f = inFlight;
            } else {
                checkedAt = now;
                f = UpdateLookup.latest(REPO, "CustomTicket/" + currentVersion()).handle((latest, err) -> {
                    Result r;
                    if (err != null) {
                        Throwable c = err.getCause() != null ? err.getCause() : err;
                        r = new Result(false, false, false, null, RELEASES_URL, c.getClass().getSimpleName());
                    } else if (latest == null) {
                        r = new Result(false, false, false, null, RELEASES_URL,
                                plugin.getConfigManager().raw("messages.update-no-release"));
                    } else {
                        int cmp = UpdateLookup.compare(latest, currentVersion());
                        r = new Result(true, cmp > 0, cmp < 0, latest, RELEASES_URL + "/tag/v" + latest, null);
                    }
                    synchronized (UpdateChecker.this) {
                        lastResult = r;
                        inFlight = null;
                    }
                    return r;
                });
                inFlight = f;
            }
        }
        f.thenAccept(result -> {
            if (callback != null && plugin.isEnabled()) {
                Bukkit.getScheduler().runTask(plugin, () -> callback.accept(result));
            }
        });
    }

    /** 將結果傳送給指定對象。 */
    public void report(CommandSender sender, Result result) {
        var cfg = plugin.getConfigManager();
        if (!result.success()) {
            cfg.send(sender, "update-failed", "%error%", result.error());
        } else if (result.newer()) {
            cfg.send(sender, "update-available", "%latest%", result.latest(), "%version%", currentVersion(), "%url%", result.url());
        } else if (result.dev()) {
            cfg.send(sender, "update-dev", "%latest%", result.latest(), "%version%", currentVersion());
        } else {
            cfg.send(sender, "update-latest");
        }
    }

    /** 有新版本時提醒（必要時先查詢，10 分鐘快取）。 */
    public void notifyIfAvailable(CommandSender sender) {
        check(result -> {
            if (result.success() && result.newer()) report(sender, result);
        });
    }
}
