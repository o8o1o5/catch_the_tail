package dev.o8o1o5.catchTheTail.domain.event;

import dev.o8o1o5.catchTheTail.domain.player.GamePlayer;
import lombok.Getter;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.NotNull;

@Getter
public class SupplySignalConverterUsedEvent extends Event {
    private static final HandlerList handlers = new HandlerList();

    private final GamePlayer gamePlayer;

    public SupplySignalConverterUsedEvent(GamePlayer gamePlayer) {
        this.gamePlayer = gamePlayer;
    }

    public GamePlayer getGamePlayer() {
        return gamePlayer;
    }

    @Override
    public @NotNull HandlerList getHandlers() {
        return handlers;
    }

    public static HandlerList getHandlerList() {
        return handlers;
    }
}
