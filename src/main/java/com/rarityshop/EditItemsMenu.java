package com.rarityshop;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.List;

/**
 * ジャンルの中身を編集する画面。
 * 自分のインベントリのアイテムをクリック=追加 / 上のアイテム 左クリック=レア度変更・右クリック=外す
 */
public final class EditItemsMenu extends Gui {
    private static final int PER = 45;

    private final ShopPlugin plugin;
    private final Player player;
    private final Genre genre;
    private int page;

    public EditItemsMenu(ShopPlugin plugin, Player player, Genre genre, int page) {
        this.plugin = plugin;
        this.player = player;
        this.genre = genre;
        this.page = page;
        inv = Bukkit.createInventory(this, 54, Ui.c("<dark_red>編集: <white>" + Ui.esc(genre.name())));
        render();
    }

    private void render() {
        List<Material> mats = new ArrayList<>(genre.items());
        int pages = Math.max(1, (mats.size() + PER - 1) / PER);
        page = Math.max(0, Math.min(page, pages - 1));
        inv.clear();
        for (int i = 0; i < PER; i++) {
            int idx = page * PER + i;
            if (idx < mats.size()) inv.setItem(i, display(mats.get(idx)));
        }
        for (int i = 45; i < 54; i++) inv.setItem(i, Ui.filler());
        if (page > 0) inv.setItem(45, Ui.named(Material.ARROW, "<white>前のページ"));
        if (page < pages - 1) inv.setItem(53, Ui.named(Material.ARROW, "<white>次のページ"));
        inv.setItem(46, Ui.named(genre.icon(), "<aqua>アイコンを変更",
                "<gray>メインハンドに持っているアイテムに設定します"));
        inv.setItem(48, Ui.named(Material.BOOK, "<yellow>使い方",
                "<gray>自分のインベントリのアイテムをクリック: 追加",
                "<gray>上のアイテムを左クリック: レア度を変更",
                "<gray>上のアイテムを右クリック: ジャンルから外す"));
        inv.setItem(49, Ui.named(Material.BARRIER, "<red>戻る"));
    }

    private ItemStack display(Material m) {
        ItemStack it = new ItemStack(m);
        ItemMeta meta = it.getItemMeta();
        Entry e = plugin.catalog().ensureEntry(m);
        meta.lore(List.of(
                Ui.c("<gray>レア度: " + e.rarity().tag()),
                Ui.c("<gray>売却価格: <yellow>" + Ui.esc(plugin.money(plugin.prices().sellPrice(m)))),
                Ui.c("<gray>購入価格: <green>" + Ui.esc(plugin.money(plugin.prices().buyPrice(m)))),
                Ui.c(" "),
                Ui.c("<dark_gray>左クリック: レア度を変更"),
                Ui.c("<dark_gray>右クリック: ジャンルから外す")));
        it.setItemMeta(meta);
        return it;
    }

    private void add(Material m) {
        if (!plugin.catalog().isAllowed(m)) {
            player.sendMessage(Ui.c("<red>このアイテムは追加できません(入手不可、または1個しか入手できないアイテム)。"));
            return;
        }
        if (!genre.items().add(m)) {
            player.sendMessage(Ui.c("<yellow>すでにこのジャンルに入っています。"));
            return;
        }
        plugin.catalog().ensureEntry(m);
        plugin.catalog().save();
        render();
    }

    @Override
    public void onClick(InventoryClickEvent e) {
        e.setCancelled(true);
        Inventory clicked = e.getClickedInventory();
        if (clicked == null) return;
        if (clicked != inv) {
            ItemStack cur = e.getCurrentItem();
            if (cur != null && !cur.getType().isAir()) add(cur.getType());
            return;
        }
        int s = e.getRawSlot();
        if (s == 45) {
            page--;
            render();
        } else if (s == 53) {
            page++;
            render();
        } else if (s == 46) {
            ItemStack h = player.getInventory().getItemInMainHand();
            if (h.getType().isAir()) {
                player.sendMessage(Ui.c("<red>アイコンにしたいアイテムをメインハンドに持ってください。"));
            } else {
                genre.setIcon(h.getType());
                plugin.catalog().save();
                render();
            }
        } else if (s == 49) {
            new EditMenu(plugin, player).open(player);
        } else if (s >= 0 && s < PER) {
            List<Material> mats = new ArrayList<>(genre.items());
            int idx = page * PER + s;
            if (idx >= mats.size()) return;
            Material m = mats.get(idx);
            switch (e.getClick()) {
                case LEFT -> {
                    plugin.catalog().cycleRarity(m);
                    render();
                }
                case RIGHT -> {
                    genre.items().remove(m);
                    plugin.catalog().save();
                    render();
                }
                default -> { }
            }
        }
    }
}
