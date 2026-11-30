package com.rarityshop;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;

/** /sell のGUI。上の45マスにアイテムを入れて閉じると、売却できるものだけ売れて残りは返却される */
public final class SellMenu extends Gui {
    private final ShopPlugin plugin;
    private final Player player;
    private boolean done;

    public SellMenu(ShopPlugin plugin, Player player) {
        this.plugin = plugin;
        this.player = player;
        inv = Bukkit.createInventory(this, 54, Ui.c("<dark_green>売却 <gray>(閉じると売却)"));
        for (int i = 45; i < 54; i++) inv.setItem(i, Ui.filler());
        refresh();
    }

    public void refresh() {
        double total = 0;
        int unsellable = 0;
        for (int i = 0; i < 45; i++) {
            ItemStack it = inv.getItem(i);
            if (it == null || it.getType().isAir()) continue;
            double v = plugin.prices().sellValue(it);
            if (v < 0) unsellable++;
            else total += v;
        }
        String warn = unsellable > 0 ? "<red>売却できないスタック: " + unsellable + " (返却されます)" : "<dark_gray>-";
        inv.setItem(49, Ui.named(Material.GOLD_INGOT,
                "<yellow>売却見込み: <green>" + Ui.esc(plugin.money(PriceService.round(total))),
                "<gray>ウィンドウを閉じると売却されます", warn));
    }

    private void refreshLater() {
        Bukkit.getScheduler().runTask(plugin, this::refresh);
    }

    @Override
    public void onClick(InventoryClickEvent e) {
        int raw = e.getRawSlot();
        if (raw >= 45 && raw < 54) {
            e.setCancelled(true);
            return;
        }
        refreshLater();
    }

    @Override
    public void onDrag(InventoryDragEvent e) {
        for (int s : e.getRawSlots()) {
            if (s >= 45 && s < 54) {
                e.setCancelled(true);
                return;
            }
        }
        refreshLater();
    }

    @Override
    public void onClose(InventoryCloseEvent e) { settle(); }

    /** 売却を確定する。二重実行はしない(プラグイン停止時にも呼ばれる) */
    public void settle() {
        if (done) return;
        done = true;
        List<ItemStack> sold = new ArrayList<>();
        List<ItemStack> back = new ArrayList<>();
        double total = 0;
        int count = 0;
        for (int i = 0; i < 45; i++) {
            ItemStack it = inv.getItem(i);
            if (it == null || it.getType().isAir()) continue;
            double v = plugin.prices().sellValue(it);
            if (v >= 0) {
                sold.add(it);
                total += v;
                count += it.getAmount();
            } else {
                back.add(it);
            }
        }
        inv.clear();
        total = PriceService.round(total);
        if (total > 0 && !plugin.pay(player, total)) {
            back.addAll(sold);
            player.sendMessage(Ui.c("<red>経済システムが利用できないため売却できませんでした。アイテムを返却します。"));
            total = 0;
        }
        for (ItemStack it : back) {
            for (ItemStack left : player.getInventory().addItem(it).values()) {
                player.getWorld().dropItemNaturally(player.getLocation(), left);
            }
        }
        if (total > 0) {
            player.sendMessage(Ui.c("<green>売却しました: <white>" + count + "個 <green>+" + Ui.esc(plugin.money(total))));
        }
        if (!back.isEmpty() && total > 0) {
            player.sendMessage(Ui.c("<gray>売却できないアイテムは返却しました。"));
        }
    }
}
