package clre20.customTicket.gui;

import clre20.customTicket.manager.EditorManager.EditorSession;
import clre20.customTicket.model.Ticket;
import clre20.customTicket.util.TextUtil;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** 建立 / 編輯門票的主介面。 */
public class TicketEditorGui extends EditorGui {

    private static final int SLOT_ITEM = 13;
    private static final int SLOT_NAME = 19;
    private static final int SLOT_LORE = 20;
    private static final int SLOT_COMMANDS = 21;
    private static final int SLOT_PROMPT = 22;
    private static final int SLOT_PERMISSION = 23;
    private static final int SLOT_COOLDOWN = 24;
    private static final int SLOT_GLOW = 25;
    private static final int SLOT_SAVE = 48;
    private static final int SLOT_CANCEL = 50;

    public TicketEditorGui(EditorSession session) {
        super(session);
        createInventory(54, plugin.getConfigManager().guiTitle("editor-title", "%name%", session.getDraft().getId()));
        render();
    }

    private void render() {
        var cfg = plugin.getConfigManager();
        inventory.clear();
        Ticket t = session.getDraft();

        if (t.getBaseItem() == null) {
            inventory.setItem(SLOT_ITEM, button(Material.BARRIER, cfg.text("editor.no-item.name"), cfg.lines("editor.no-item.lore")));
        } else {
            ItemStack preview = plugin.getTicketManager().buildPreview(t);
            preview.editMeta(meta -> {
                List<Component> lore = meta.lore() == null ? new ArrayList<>() : new ArrayList<>(meta.lore());
                lore.add(TextUtil.parseItem(" "));
                lore.add(TextUtil.parseItem(cfg.text("editor.preview-hint")));
                meta.lore(lore);
            });
            inventory.setItem(SLOT_ITEM, preview);
        }

        inventory.setItem(SLOT_NAME, button(Material.NAME_TAG, cfg.text("editor.name.name"),
                cfg.lines("editor.name.lore", "%value%", t.getDisplayName())));

        String none = cfg.text("value-none");
        List<String> lore = new ArrayList<>(cfg.lines("editor.lore.header"));
        lore.addAll(valueLines(t.getLore(), none));
        lore.addAll(cfg.lines("editor.lore.footer"));
        inventory.setItem(SLOT_LORE, button(Material.WRITABLE_BOOK, cfg.text("editor.lore.name"), lore));

        List<String> cmds = new ArrayList<>(cfg.lines("editor.commands.header", "%count%", t.getCommands().size()));
        cmds.addAll(valueLines(t.getCommands(), none));
        cmds.addAll(cfg.lines("editor.commands.footer"));
        inventory.setItem(SLOT_COMMANDS, button(Material.COMMAND_BLOCK, cfg.text("editor.commands.name"), cmds));

        List<String> prompt = new ArrayList<>(cfg.lines("editor.prompt.header"));
        prompt.addAll(valueLines(t.getPrompt(), none));
        prompt.addAll(cfg.lines("editor.prompt.footer"));
        inventory.setItem(SLOT_PROMPT, button(Material.OAK_SIGN, cfg.text("editor.prompt.name"), prompt));

        inventory.setItem(SLOT_PERMISSION, button(Material.TRIPWIRE_HOOK, cfg.text("editor.permission.name"),
                cfg.lines("editor.permission.lore", "%value%", t.hasPermission() ? t.getPermission() : cfg.text("editor.permission.none"))));

        inventory.setItem(SLOT_COOLDOWN, button(Material.CLOCK, cfg.text("editor.cooldown.name"),
                cfg.lines("editor.cooldown.lore", "%value%", t.getCooldown() > 0
                        ? cfg.text("editor.cooldown.seconds", "%seconds%", t.getCooldown()) : cfg.text("editor.cooldown.none"))));

        inventory.setItem(SLOT_GLOW, button(t.isGlow() ? Material.ENCHANTED_BOOK : Material.BOOK, cfg.text("editor.glow.name"),
                cfg.lines("editor.glow.lore", "%value%", cfg.text(t.isGlow() ? "editor.glow.enabled" : "editor.glow.disabled"))));

        inventory.setItem(SLOT_SAVE, button(Material.LIME_CONCRETE, cfg.text("editor.save.name"), cfg.lines("editor.save.lore")));
        inventory.setItem(SLOT_CANCEL, button(Material.RED_CONCRETE, cfg.text("editor.cancel.name"), cfg.lines("editor.cancel.lore")));

        fill(Material.GRAY_STAINED_GLASS_PANE);
    }

    @Override
    public void handleClick(InventoryClickEvent event, Player player) {
        Ticket t = session.getDraft();

        if (!isTopSlot(event)) {
            // 點擊自己背包的物品 → 複製為門票物品（不會拿走原物品）
            ItemStack clicked = event.getCurrentItem();
            if (clicked == null || clicked.getType().isAir()) return;
            ItemStack base = clicked.clone();
            base.editMeta(meta -> {
                meta.getPersistentDataContainer().remove(plugin.getTicketManager().KEY_TICKET_ID);
                meta.getPersistentDataContainer().remove(plugin.getTicketManager().KEY_TICKET_REV);
            });
            t.setBaseItem(base);
            plugin.getConfigManager().send(player, "item-set", "%item%", base.getType().name());
            render();
            return;
        }

        switch (event.getRawSlot()) {
            case SLOT_NAME -> askInput(player, "input-name", t::setDisplayName, () -> reopen(player));
            case SLOT_LORE -> askInput(player, "input-lore", text -> t.setLore(splitLines(text)), () -> reopen(player));
            case SLOT_PROMPT -> askInput(player, "input-prompt", text -> t.setPrompt(splitLines(text)), () -> reopen(player));
            case SLOT_PERMISSION -> askInput(player, "input-permission",
                    text -> t.setPermission(text.equals(plugin.getConfigManager().raw("words.none")) || text.equalsIgnoreCase("none")
                            ? "" : text.replace(" ", "")),
                    () -> reopen(player));
            case SLOT_COOLDOWN -> askInput(player, "input-cooldown", text -> {
                try {
                    int value = Integer.parseInt(text);
                    if (value < 0) throw new NumberFormatException();
                    t.setCooldown(value);
                } catch (NumberFormatException e) {
                    plugin.getConfigManager().send(player, "invalid-number");
                }
            }, () -> reopen(player));
            case SLOT_GLOW -> {
                t.setGlow(!t.isGlow());
                render();
            }
            case SLOT_COMMANDS -> later(() -> new CommandListGui(session).open(player));
            case SLOT_SAVE -> save(player);
            case SLOT_CANCEL -> {
                plugin.getEditorManager().end(player.getUniqueId());
                plugin.getConfigManager().send(player, "editor-cancelled");
                later(player::closeInventory);
            }
            default -> {
            }
        }
    }

    private void save(Player player) {
        Ticket t = session.getDraft();
        if (t.getBaseItem() == null) {
            plugin.getConfigManager().send(player, "no-item-set");
            return;
        }
        if (session.isNew() && plugin.getTicketManager().exists(t.getId())) {
            plugin.getConfigManager().send(player, "ticket-exists", "%name%", t.getId());
            return;
        }
        if (!plugin.getTicketManager().save(t.copy())) return;
        plugin.getEditorManager().end(player.getUniqueId());
        plugin.getItemSyncManager().syncOnlinePlayers();
        plugin.getConfigManager().send(player, "ticket-saved", "%name%", t.getId());
        later(player::closeInventory);
    }

    private void reopen(Player player) {
        new TicketEditorGui(session).open(player);
    }

    /** 以 | 分行，輸入「清除」代表清空。 */
    static List<String> splitLines(String text) {
        if (text.equals(clre20.customTicket.CustomTicket.getInstance().getConfigManager().raw("words.clear")) || text.equalsIgnoreCase("clear")) return new ArrayList<>();
        return new ArrayList<>(Arrays.asList(text.split("\\|", -1)));
    }
}
