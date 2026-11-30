package com.rarityshop;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.List;

/** ジャンル内のアイテム一覧(購入画面) */
public final class ItemListMenu extends Gui {
    private static final int PER = 45;

    private final ShopPlugin plugin;
    private final Player player;
    private final Genre genre;
    private final List<Material> mats;
    private final int page;
    private final int pages;

    public ItemListMenu(ShopPlugin plugin, Player player, Genre genre, int page) {
        this.plugin = plugin;
        this.player = player;
        this.genre = genre;
        this.mats = new ArrayList<>(genre.items());
        this.pages = Math.max(1, (mats.size() + PER - 1) / PER);
        this.page = Math.max(0, Math.min(page, pages - 1));
        inv = Bukkit.createInventory(this, 54,
                Ui.c("<dark_green>" + Ui.esc(genre.name()) + " <gray>(" + (this.page + 1) + "/" + pages + ")"));
        for (int i = 0; i < PER; i++) {
            int idx = this.page * PER + i;
            if (idx < mats.size()) inv.setItem(i, display(mats.get(idx)));
        }
        for (int i = 45; i < 54; i++) inv.setItem(i, Ui.filler());
        if (this.page > 0) inv.setItem(45, Ui.named(Material.ARROW, "<white>前のページ"));
        if (this.page < pages - 1) inv.setItem(53, Ui.named(Material.ARROW, "<white>次のページ"));
        inv.setItem(49, Ui.named(Material.BARRIER, "<red>ジャンル一覧へ戻る"));
        updateBalance();
    }

    private void updateBalance() {
        inv.setItem(48, Ui.named(Material.GOLD_INGOT, "<yellow>所持金: <white>" + Ui.esc(plugin.balanceText(player))));
    }

    private ItemStack display(Material m) {
        ItemStack it = new ItemStack(m);
        ItemMeta meta = it.getItemMeta();
        Entry e = plugin.catalog().entry(m);
        double buy = plugin.prices().buyPrice(m);
        double sell = plugin.prices().sellPrice(m);
        meta.lore(List.of(
                Ui.c("<gray>レア度: " + (e == null ? "-" : e.rarity().tag())),
                Ui.c("<gray>購入価格: <green>" + Ui.esc(plugin.money(buy))),
                Ui.c("<gray>売却価格: <yellow>" + Ui.esc(plugin.money(sell))),
                Ui.c(" "),
                Ui.c("<dark_gray>左クリック: 1個購入"),
                Ui.c("<dark_gray>右クリック: 16個購入"),
                Ui.c("<dark_gray>Shift+左クリック: 64個購入")));
        it.setItemMeta(meta);
        return it;
    }

    @Override
    public void onClick(InventoryClickEvent e) {
        e.setCancelled(true);
        if (e.getClickedInventory() != inv) return;
        int s = e.getRawSlot();
        if (s == 45 && page > 0) {
            new ItemListMenu(plugin, player, genre, page - 1).open(player);
        } else if (s == 53 && page < pages - 1) {
            new ItemListMenu(plugin, player, genre, page + 1).open(player);
        } else if (s == 49) {
            new GenreMenu(plugin, player).open(player);
        } else if (s >= 0 && s < PER) {
            int idx = page * PER + s;
            if (idx >= mats.size()) return;
            int qty = switch (e.getClick()) {
                case LEFT -> 1;
                case RIGHT -> 16;
                case SHIFT_LEFT -> 64;
                default -> 0;
            };
            if (qty > 0) {
                plugin.buy(player, mats.get(idx), qty);
                updateBalance();
            }
        }
    }
}
