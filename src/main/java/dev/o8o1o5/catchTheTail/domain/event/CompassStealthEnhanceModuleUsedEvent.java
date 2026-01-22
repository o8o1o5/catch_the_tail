package dev.o8o1o5.catchTheTail.domain.event;

import dev.o8o1o5.catchTheTail.domain.item.GameItemInfo;
import dev.o8o1o5.catchTheTail.domain.player.GamePlayer;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;

public class CompassStealthEnhanceModuleUsedEvent extends Event {
    private static final HandlerList handlers = new HandlerList();

    private final GamePlayer gamePlayer;
    private final ItemStack compassItem;
    private final ItemStack moduleItem;
    private final GameItemInfo moduleGameItem;

    public CompassStealthEnhanceModuleUsedEvent(GamePlayer gamePlayer, ItemStack compassItem, ItemStack moduleItem, GameItemInfo moduleGameItem) {
        this.gamePlayer = gamePlayer;
        this.compassItem = compassItem;
        this.moduleItem = moduleItem;
        this.moduleGameItem = moduleGameItem;
    }

    public GamePlayer getGamePlayer() {
        return gamePlayer;
    }

    public ItemStack getCompassItem() {
        return compassItem;
    }

    public ItemStack getModuleItem() {
        return moduleItem;
    }

    public GameItemInfo getModuleCustomGameItem() {
        return moduleGameItem;
    }

    @Override
    public @NotNull HandlerList getHandlers() {
        return handlers;
    }

    public static HandlerList getHandlerList() {
        return handlers;
    }
}
