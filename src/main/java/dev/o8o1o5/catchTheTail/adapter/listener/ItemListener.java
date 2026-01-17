package dev.o8o1o5.catchTheTail.adapter.listener;

import dev.o8o1o5.catchTheTail.application.item.ItemConstants;

import dev.o8o1o5.catchTheTail.CatchTheTail;
import dev.o8o1o5.catchTheTail.application.game.GameManager;
import dev.o8o1o5.catchTheTail.application.player.PlayerManager;
import dev.o8o1o5.catchTheTail.domain.player.GamePlayer;
import dev.o8o1o5.catchTheTail.application.item.ItemManager;
import dev.o8o1o5.catchTheTail.application.item.CustomGameItem;
import dev.o8o1o5.catchTheTail.application.item.GameItemRegistry;
import dev.o8o1o5.catchTheTail.application.item.ItemCategory;
import dev.o8o1o5.catchTheTail.domain.event.CompassCooldownEnhanceModuleUsedEvent;
import dev.o8o1o5.catchTheTail.domain.event.CompassStealthEnhanceModuleUsedEvent;
import dev.o8o1o5.catchTheTail.domain.event.CompassGlowingEnhanceModuleUsedEvent;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.ClickType; // Add this import
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;

import java.util.Objects; // Add this import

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

        if (item == null || item.getType().isAir()) {
            return;
        }

        if (ItemConstants.COMPASS_OF_HATRED_ID.equals(plugin.getItemManager().getItemId(item))) {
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

        if (ItemConstants.LANCE_OF_RETRIBUTION_ID.equals(plugin.getItemManager().getItemId(item))) {
            event.setCancelled(true); // Prevent default item use (e.g., eating if it were food)
            GamePlayer gamePlayer = playerManager.getGamePlayer(bukkitPlayer.getUniqueId());
            gameManager.useLanceOfRetribution(gamePlayer, item);
        }
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        // Ensure it's a player clicking in their own inventory
        if (!(event.getWhoClicked() instanceof Player)) return;
        Player bukkitPlayer = (Player) event.getWhoClicked();
        GamePlayer gamePlayer = playerManager.getGamePlayer(bukkitPlayer.getUniqueId());
        if (gamePlayer == null) return;

        // Check if the clicked inventory is the player's main inventory (not hotbar clicks etc. which are handled by PlayerInteractEvent)
        // or specifically target the main inventory or off-hand slot for interaction.
        // For simplicity, we are handling clicks where cursor item is dropped onto another item in any player inventory slot.
        if (!(event.getClickedInventory() instanceof PlayerInventory)) return;


        ItemStack clickedItem = event.getCurrentItem(); // Item in the clicked slot
        ItemStack cursorItem = event.getCursor();     // Item held by the cursor

        // We are looking for a scenario where a module is on the cursor and dropped onto a compass
        if (cursorItem != null && !cursorItem.getType().isAir()) {
            CustomGameItem cursorCustomItem = GameItemRegistry.getItem(plugin.getItemManager().getItemId(cursorItem));

            // Check if the cursor item is an upgrade module
            if (cursorCustomItem != null && cursorCustomItem.getCategories().contains(ItemCategory.UPGRADE)) {
                // Now check if the clicked item (the target) is a Compass of Hatred
                if (clickedItem != null && !clickedItem.getType().isAir()) {
                    CustomGameItem clickedCustomItem = GameItemRegistry.getItem(plugin.getItemManager().getItemId(clickedItem));

                    if (clickedCustomItem != null && clickedCustomItem.getId().equals(ItemConstants.COMPASS_OF_HATRED_ID)) {
                        // Player is applying a module to the Compass of Hatred!
                        handleModuleApplication(bukkitPlayer, gamePlayer, clickedItem, cursorItem, cursorCustomItem);

                        event.setCancelled(true); // Cancel the event to prevent default item moving behavior
                        // 모듈 아이템의 실제 소모는 CompassEnhancementHandler에서 처리됩니다.


                        // Update the compass item in the inventory.
                        // This might require re-setting the item or just relying on subsequent event handlers to update NBT/Lore.
                        // For now, we dispatch the event, and the actual modification will be in the event listener.
                        // We do not modify the compassItem directly here.
                    }
                }
            }
        }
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