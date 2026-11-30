package com.rarityshop;

import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;

/** このプラグインの全GUIの親クラス。標準ではクリック・ドラッグをすべてキャンセルする */
public abstract class Gui implements InventoryHolder {
    protected Inventory inv;

    @Override
    public Inventory getInventory() { return inv; }

    public void open(Player p) { p.openInventory(inv); }

    public void onClick(InventoryClickEvent e) { e.setCancelled(true); }

    public void onDrag(InventoryDragEvent e) { e.setCancelled(true); }

    public void onClose(InventoryCloseEvent e) {}
}
