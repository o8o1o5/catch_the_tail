package dev.o8o1o5.catchTheTail.adapter.listener;

import dev.o8o1o5.catchTheTail.application.item.ItemConstants;

import dev.o8o1o5.catchTheTail.CatchTheTail;
import dev.o8o1o5.catchTheTail.application.game.GameManager;
import dev.o8o1o5.catchTheTail.application.player.PlayerManager;
import dev.o8o1o5.catchTheTail.domain.player.GamePlayer;
import dev.o8o1o5.catchTheTail.application.item.ItemManager;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.ItemStack;

public class ItemListener implements Listener {
    private final CatchTheTail plugin;
    private final PlayerManager playerManager;
    private final GameManager gameManager;

    public ItemListener(CatchTheTail plugin) {
        this.plugin = plugin;
        this.playerManager = plugin.getPlayerManager();

        this.gameManager = plugin.getGameManager();
    }

    @EventHandler
    public void onCompassInteract(PlayerInteractEvent event) {
        if (event.getAction() != Action.RIGHT_CLICK_AIR && event.getAction() != Action.RIGHT_CLICK_BLOCK) {
            return;
        }

        Player bukkitPlayer = event.getPlayer();
        ItemStack item = bukkitPlayer.getInventory().getItemInMainHand();
        ItemStack compassOfHatredRef = plugin.getItemManager().createItem(ItemConstants.COMPASS_OF_HATRED_ID, 1);

        if (compassOfHatredRef != null && item.isSimilar(compassOfHatredRef)) {
            GamePlayer gamePlayer = playerManager.getGamePlayer(bukkitPlayer.getUniqueId());
            gameManager.useCompassOfHatred(gamePlayer, bukkitPlayer.isSneaking(), item);
        }
    }

    @EventHandler
    public void onLanceOfRetributionInteract(PlayerInteractEvent event) {
        if (event.getAction() != Action.RIGHT_CLICK_AIR && event.getAction() != Action.RIGHT_CLICK_BLOCK) {
            return;
        }

        Player bukkitPlayer = event.getPlayer();
        ItemStack item = bukkitPlayer.getInventory().getItemInMainHand();
        ItemStack lanceOfRetributionRef = plugin.getItemManager().createItem(ItemConstants.LANCE_OF_RETRIBUTION_ID, 1);

        if (lanceOfRetributionRef != null && item.isSimilar(lanceOfRetributionRef)) {
            event.setCancelled(true); // Prevent default item use (e.g., eating if it were food)
            GamePlayer gamePlayer = playerManager.getGamePlayer(bukkitPlayer.getUniqueId());
            gameManager.useLanceOfRetribution(gamePlayer, item);
        }
    }
}