package com.rarityshop;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;

import java.util.ArrayList;
import java.util.List;

/** /shop のトップ画面: ジャンル一覧 */
public final class GenreMenu extends Gui {
    private final ShopPlugin plugin;
    private final Player player;
    private final List<Genre> list = new ArrayList<>();

    public GenreMenu(ShopPlugin plugin, Player player) {
        this.plugin = plugin;
        this.player = player;
        for (Genre g : plugin.catalog().genres()) {
            if (!g.items().isEmpty()) list.add(g);
        }
        inv = Bukkit.createInventory(this, 54, Ui.c("<dark_green>ショップ"));
        for (int i = 0; i < 54; i++) inv.setItem(i, null);
        for (int i = 0; i < Math.min(45, list.size()); i++) {
            Genre g = list.get(i);
            inv.setItem(i, Ui.named(g.icon(), "<white><bold>" + Ui.esc(g.name()),
                    "<gray>アイテム数: <white>" + g.items().size(), "<dark_gray>クリックで開く"));
        }
        for (int i = 45; i < 54; i++) inv.setItem(i, Ui.filler());
        inv.setItem(49, Ui.named(Material.GOLD_INGOT, "<yellow>所持金: <white>" + Ui.esc(plugin.balanceText(player))));
    }

    @Override
    public void onClick(InventoryClickEvent e) {
        e.setCancelled(true);
        if (e.getClickedInventory() != inv) return;
        int s = e.getRawSlot();
        if (s >= 0 && s < Math.min(45, list.size())) {
            new ItemListMenu(plugin, player, list.get(s), 0).open(player);
        }
    }
}
