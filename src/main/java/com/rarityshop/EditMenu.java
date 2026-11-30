package com.rarityshop;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;

import java.util.ArrayList;
import java.util.List;

/** /shopedit のトップ画面: ジャンルの作成・名前変更・削除・中身の編集 */
public final class EditMenu extends Gui {
    private final ShopPlugin plugin;
    private final Player player;
    private final List<Genre> list = new ArrayList<>();
    private String pendingDelete;
    private long pendingUntil;

    public EditMenu(ShopPlugin plugin, Player player) {
        this.plugin = plugin;
        this.player = player;
        list.addAll(plugin.catalog().genres());
        inv = Bukkit.createInventory(this, 54, Ui.c("<dark_red>ショップ編集"));
        for (int i = 0; i < Math.min(45, list.size()); i++) {
            Genre g = list.get(i);
            inv.setItem(i, Ui.named(g.icon(), "<white><bold>" + Ui.esc(g.name()),
                    "<gray>ID: " + Ui.esc(g.id()),
                    "<gray>アイテム数: <white>" + g.items().size(),
                    g.builtin() ? "<dark_gray>標準ジャンル" : "<dark_gray>カスタムジャンル",
                    " ",
                    "<yellow>左クリック: アイテムを編集",
                    "<yellow>右クリック: 名前を変更",
                    "<red>Shift+右クリック: 削除 (5秒以内にもう一度)"));
        }
        for (int i = 45; i < 54; i++) inv.setItem(i, Ui.filler());
        inv.setItem(49, Ui.named(Material.NETHER_STAR, "<green><bold>新規ジャンル作成",
                "<gray>クリック後、チャットでジャンル名を入力します"));
    }

    @Override
    public void onClick(InventoryClickEvent e) {
        e.setCancelled(true);
        if (e.getClickedInventory() != inv) return;
        int s = e.getRawSlot();
        if (s == 49) {
            plugin.prompt(player, "<yellow>新しいジャンル名をチャットに入力してください <gray>(cancel で中止)", text -> {
                if (text.isBlank() || text.equalsIgnoreCase("cancel")) {
                    new EditMenu(plugin, player).open(player);
                    return;
                }
                Genre g = plugin.catalog().createCustom(text.length() > 24 ? text.substring(0, 24) : text);
                player.sendMessage(Ui.c("<green>ジャンルを作成しました。インベントリのアイテムをクリックして追加できます。"));
                new EditItemsMenu(plugin, player, g, 0).open(player);
            });
            return;
        }
        if (s < 0 || s >= 45 || s >= list.size()) return;
        Genre g = list.get(s);
        switch (e.getClick()) {
            case LEFT -> new EditItemsMenu(plugin, player, g, 0).open(player);
            case RIGHT -> plugin.prompt(player,
                    "<yellow>「" + Ui.esc(g.name()) + "」の新しい名前を入力してください <gray>(cancel で中止)", text -> {
                        if (!text.isBlank() && !text.equalsIgnoreCase("cancel")) {
                            g.setName(text.length() > 24 ? text.substring(0, 24) : text);
                            plugin.catalog().save();
                        }
                        new EditMenu(plugin, player).open(player);
                    });
            case SHIFT_RIGHT -> {
                long now = System.currentTimeMillis();
                if (g.id().equals(pendingDelete) && now < pendingUntil) {
                    plugin.catalog().deleteGenre(g.id());
                    player.sendMessage(Ui.c("<red>ジャンル「" + Ui.esc(g.name()) + "」を削除しました。"));
                    new EditMenu(plugin, player).open(player);
                } else {
                    pendingDelete = g.id();
                    pendingUntil = now + 5000;
                    player.sendMessage(Ui.c("<red>もう一度 Shift+右クリックで「" + Ui.esc(g.name()) + "」を削除します。"));
                }
            }
            default -> { }
        }
    }
}
