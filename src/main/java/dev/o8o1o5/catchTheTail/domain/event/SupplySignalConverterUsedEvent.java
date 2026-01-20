package dev.o8o1o5.catchTheTail.domain.event;

import dev.o8o1o5.catchTheTail.domain.player.GamePlayer;
import lombok.Getter;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;

@Getter
public class SupplySignalConverterUsedEvent extends Event {

    private static final HandlerList handlers = new HandlerList();
    private final Player player;

    public SupplySignalConverterUsedEvent(Player player) {
        this.player = player;
    }

    public Player getPlayer() {
        return player;
    }

    @Override
    public HandlerList getHandlers() {
        return handlers;
    }

    public static HandlerList getHandlerList() {
        return handlers;
    }
}
