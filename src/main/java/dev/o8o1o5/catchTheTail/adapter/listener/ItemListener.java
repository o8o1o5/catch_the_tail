package dev.o8o1o5.catchTheTail.adapter.listener;

import dev.o8o1o5.catchTheTail.application.item.ItemConstants;

import dev.o8o1o5.catchTheTail.CatchTheTail;
import dev.o8o1o5.catchTheTail.application.game.GameManager;
import dev.o8o1o5.catchTheTail.application.player.PlayerManager;

import dev.o8o1o5.catchTheTail.domain.event.*;
import dev.o8o1o5.catchTheTail.domain.player.GamePlayer;
import dev.o8o1o5.catchTheTail.application.item.CustomGameItem;
import dev.o8o1o5.catchTheTail.application.item.GameItemRegistry;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;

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
    public void onPlayerInteract(PlayerInteractEvent event) {
        if (event.getAction() != Action.RIGHT_CLICK_AIR && event.getAction() != Action.RIGHT_CLICK_BLOCK) {
            return;
        }

        Player bukkitPlayer = event.getPlayer();
        ItemStack item = bukkitPlayer.getInventory().getItemInMainHand();

        if (item == null || item.getType().isAir()) {
            return;
        }

        String itemId = plugin.getItemManager().getItemId(item);
        if (itemId == null) {
            return;
        }

        // Player (주로 여기서는 bukkitPlayer 류의) 를 gamePlayer로 정제하는 과정은 Hanlder에 위임하는 것이 좋습니다.
        // 하지만 리팩토링이 완료되지 않은 경우 (LANCE_OF_RETRIBUTION의 경우) 가 존재하므로 일단은 그대로 둡니다.
        // TODO: refactor - responsibility separation
        GamePlayer gamePlayer = playerManager.getGamePlayer(bukkitPlayer.getUniqueId());
        if (gamePlayer == null) {
            return; // Not a game player, so no custom item logic
        }

        switch (itemId) {
            case ItemConstants.COMPASS_OF_HATRED_ID:
                gameManager.useCompassOfHatred(gamePlayer, bukkitPlayer.isSneaking(), item);
                break;

            case ItemConstants.LANCE_OF_RETRIBUTION_ID:
                event.setCancelled(true); // Prevent default item use
                gameManager.useLanceOfRetribution(gamePlayer, item);
                break;

            case ItemConstants.TARGET_INFO_PAPER_ID:
                event.setCancelled(true); // Prevent default item use
                Bukkit.getPluginManager().callEvent(new TargetInfoPaperUsedEvent(bukkitPlayer, item));
                break;

            case ItemConstants.SUPPLY_SIGNAL_CONVERTER_ID:
                event.setCancelled(true); // Prevent default item use
                Bukkit.getPluginManager().callEvent(new SupplySignalConverterUsedEvent(bukkitPlayer));
                break;

            case ItemConstants.DIAMOND_UPGRADE_KIT_ID:
                event.setCancelled(true); // Prevent default item use
                Bukkit.getPluginManager().callEvent(new DiamondUpgradeKitUsedEvent(bukkitPlayer, item));
                break;
        }
    }


    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player)) return;
        Player bukkitPlayer = (Player) event.getWhoClicked();
        GamePlayer gamePlayer = playerManager.getGamePlayer(bukkitPlayer.getUniqueId());
        if (gamePlayer == null) return;
        if (!(event.getClickedInventory() instanceof PlayerInventory)) return;

        ItemStack clickedItem = event.getCurrentItem();
        ItemStack cursorItem = event.getCursor();

        if (cursorItem == null || cursorItem.getType().isAir()) return;

        String cursorItemId = plugin.getItemManager().getItemId(cursorItem);
        if (cursorItemId == null) return;

        // Handle Compass of Hatred module application
        if (isCompassEnhanceModule(cursorItemId)) {
            if (clickedItem != null && !clickedItem.getType().isAir()) {
                String clickedItemId = plugin.getItemManager().getItemId(clickedItem);
                if (ItemConstants.COMPASS_OF_HATRED_ID.equals(clickedItemId)) {
                    CustomGameItem cursorCustomItem = GameItemRegistry.getItem(cursorItemId);
                    handleModuleApplication(bukkitPlayer, gamePlayer, clickedItem, cursorItem, cursorCustomItem);
                    event.setCancelled(true);
                    return;
                }
            }
        }

        // Handle Diamond Upgrade Kit application
        // REMOVED: Drag-and-drop functionality for Diamond Upgrade Kit.
        // It is now handled by right-click (onPlayerInteract).
    }

    private boolean isCompassEnhanceModule(String itemId) {
        return ItemConstants.COMPASS_OF_HATRED_COOLDOWN_ENHANCE_MODULE.equals(itemId) ||
               ItemConstants.COMPASS_OF_HATRED_STEALTH_ENHANCE_MODULE.equals(itemId) ||
               ItemConstants.COMPASS_OF_HATRED_GLOWING_ENHANCE_MODULE.equals(itemId);
    }

    private void handleModuleApplication(Player bukkitPlayer, GamePlayer gamePlayer, ItemStack compassItem, ItemStack moduleItem, CustomGameItem moduleCustomGameItem) {
        // Dispatch the appropriate custom event based on the module ID
        switch (moduleCustomGameItem.getId()) {
            case ItemConstants.COMPASS_OF_HATRED_COOLDOWN_ENHANCE_MODULE:
                Bukkit.getPluginManager().callEvent(new CompassCooldownEnhanceModuleUsedEvent(bukkitPlayer, gamePlayer, compassItem, moduleItem, moduleCustomGameItem));
                break;
            case ItemConstants.COMPASS_OF_HATRED_STEALTH_ENHANCE_MODULE:
                Bukkit.getPluginManager().callEvent(new CompassStealthEnhanceModuleUsedEvent(bukkitPlayer, gamePlayer, compassItem, moduleItem, moduleCustomGameItem));
                break;
            case ItemConstants.COMPASS_OF_HATRED_GLOWING_ENHANCE_MODULE:
                Bukkit.getPluginManager().callEvent(new CompassGlowingEnhanceModuleUsedEvent(bukkitPlayer, gamePlayer, compassItem, moduleItem, moduleCustomGameItem));
                break;
            default:
                // Log a warning if an unhandled module is somehow used
                plugin.getLogger().warning("Unhandled compass enhance module used: " + moduleCustomGameItem.getId());
                break;
        }
    }
}