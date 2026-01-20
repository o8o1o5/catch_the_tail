package dev.o8o1o5.catchTheTail.domain.event;

import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;
import org.bukkit.event.inventory.InventoryClickEvent; // Added this import
import org.bukkit.inventory.ItemStack;

public class DiamondUpgradeKitUsedEvent extends Event {
    private static final HandlerList handlers = new HandlerList();
    private final Player player;
    private final ItemStack upgradeKitItem; // The upgrade kit itself


    public DiamondUpgradeKitUsedEvent(Player player, ItemStack upgradeKitItem) {
        this.player = player;
        this.upgradeKitItem = upgradeKitItem;
    }

    public Player getPlayer() {
        return player;
    }

    public ItemStack getUpgradeKitItem() {
        return upgradeKitItem;
    }

    @Override
    public HandlerList getHandlers() {
        return handlers;
    }

    public static HandlerList getHandlerList() {
        return handlers;
    }
}