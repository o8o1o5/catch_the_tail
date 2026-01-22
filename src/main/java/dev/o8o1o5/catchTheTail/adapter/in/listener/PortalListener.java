package dev.o8o1o5.catchTheTail.adapter.in.listener;

import org.bukkit.ChatColor;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerPortalEvent;
import org.bukkit.event.world.PortalCreateEvent;

public class PortalListener implements Listener {

    @EventHandler
    public void onPortalTeleport(PlayerPortalEvent event) {
        Player player = event.getPlayer();

        event.setCancelled(true);

        player.sendMessage(ChatColor.RED + "[시스템] 이 세계의 균열이 닫혀 다른 차원으로 이동할 수 없습니다.");
    }

    @EventHandler
    public void onPortalCreate(PortalCreateEvent event) {
        event.setCancelled(true);
    }
}
