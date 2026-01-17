package dev.o8o1o5.catchTheTail.domain.event;

import dev.o8o1o5.catchTheTail.application.item.CustomGameItem;
import dev.o8o1o5.catchTheTail.domain.player.GamePlayer;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;
import org.bukkit.inventory.ItemStack;

import java.util.Objects;

public class CompassCooldownEnhanceModuleUsedEvent extends Event {
    private static final HandlerList HANDLERS = new HandlerList();

    private final Player bukkitPlayer;
    private final GamePlayer gamePlayer;
    private final ItemStack compassItem;
    private final ItemStack moduleItem;
    private final CustomGameItem moduleCustomGameItem;

    public CompassCooldownEnhanceModuleUsedEvent(Player bukkitPlayer, GamePlayer gamePlayer, ItemStack compassItem, ItemStack moduleItem, CustomGameItem moduleCustomGameItem) {
        this.bukkitPlayer = Objects.requireNonNull(bukkitPlayer, "Bukkit Player cannot be null");
        this.gamePlayer = Objects.requireNonNull(gamePlayer, "GamePlayer cannot be null");
        this.compassItem = Objects.requireNonNull(compassItem, "Compass ItemStack cannot be null");
        this.moduleItem = Objects.requireNonNull(moduleItem, "Module ItemStack cannot be null");
        this.moduleCustomGameItem = Objects.requireNonNull(moduleCustomGameItem, "Module CustomGameItem cannot be null");
    }

    public Player getBukkitPlayer() {
        return bukkitPlayer;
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

    public CustomGameItem getModuleCustomGameItem() {
        return moduleCustomGameItem;
    }

    @Override
    public HandlerList getHandlers() {
        return HANDLERS;
    }

    public static HandlerList getHandlerList() {
        return HANDLERS;
    }
}
