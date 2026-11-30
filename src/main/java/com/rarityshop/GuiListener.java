package com.rarityshop;

import io.papermc.paper.event.player.AsyncChatEvent;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import java.util.function.Consumer;

public final class GuiListener implements Listener {
    private final ShopPlugin plugin;

    public GuiListener(ShopPlugin plugin) { this.plugin = plugin; }

    @EventHandler
    public void onClick(InventoryClickEvent e) {
        if (e.getView().getTopInventory().getHolder(false) instanceof Gui g) g.onClick(e);
    }

    @EventHandler
    public void onDrag(InventoryDragEvent e) {
        if (e.getView().getTopInventory().getHolder(false) instanceof Gui g) g.onDrag(e);
    }

    @EventHandler
    public void onClose(InventoryCloseEvent e) {
        if (e.getInventory().getHolder(false) instanceof Gui g) g.onClose(e);
    }

    /** /shopedit のチャット入力(ジャンル名など)を受け取る */
    @EventHandler
    public void onChat(AsyncChatEvent e) {
        Consumer<String> h = plugin.prompts().remove(e.getPlayer().getUniqueId());
        if (h == null) return;
        e.setCancelled(true);
        String text = PlainTextComponentSerializer.plainText().serialize(e.message()).trim();
        Bukkit.getScheduler().runTask(plugin, () -> h.accept(text));
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent e) {
        plugin.prompts().remove(e.getPlayer().getUniqueId());
    }
}
