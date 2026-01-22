package dev.o8o1o5.catchTheTail.domain.event;

import dev.o8o1o5.catchTheTail.domain.player.GamePlayer;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;

public class DiamondUpgradeKitUsedEvent extends Event {
    private static final HandlerList handlers = new HandlerList();

    private final GamePlayer gamePlayer;
    private final ItemStack item;


    public DiamondUpgradeKitUsedEvent(GamePlayer player, ItemStack item) {
        this.gamePlayer = player;
        this.item = item;
    }

    public GamePlayer getGamePlayer() {
        return gamePlayer;
    }

    public ItemStack getItem() {
        return item;
    }

    @Override
    public @NotNull HandlerList getHandlers() {
        return handlers;
    }

    public static HandlerList getHandlerList() {
        return handlers;
    }
}