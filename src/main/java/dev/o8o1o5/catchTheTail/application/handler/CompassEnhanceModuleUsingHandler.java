package dev.o8o1o5.catchTheTail.application.handler;

import dev.o8o1o5.catchTheTail.CatchTheTail;
import dev.o8o1o5.catchTheTail.application.item.ItemManager;
import dev.o8o1o5.catchTheTail.domain.event.CompassCooldownEnhanceModuleUsedEvent;
import dev.o8o1o5.catchTheTail.domain.event.CompassStealthEnhanceModuleUsedEvent;
import dev.o8o1o5.catchTheTail.domain.event.CompassGlowingEnhanceModuleUsedEvent;
import dev.o8o1o5.catchTheTail.domain.item.ItemConstants;
import dev.o8o1o5.catchTheTail.domain.player.GamePlayer;
import org.bukkit.ChatColor;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

public class CompassEnhanceModuleUsingHandler implements Listener {

    private final CatchTheTail plugin;
    private final ItemManager itemManager;

    public CompassEnhanceModuleUsingHandler(CatchTheTail plugin) {
        this.plugin = plugin;
        this.itemManager = plugin.getItemManager();
    }

    @EventHandler
    public void onCompassCooldownEnhanceModuleUsed(CompassCooldownEnhanceModuleUsedEvent event) {
        GamePlayer gamePlayer = event.getGamePlayer();
        Player player = gamePlayer.getBukkitPlayer();
        ItemStack compassItem = event.getCompassItem();

        // Check for non-redundancy
        if (itemManager.hasCompassEnhanceModule(compassItem, ItemConstants.COMPASS_OF_HATRED_COOLDOWN_ENHANCE_MODULE_KEY)) {
            player.sendMessage(ChatColor.RED + "[나침반 강화] " + ChatColor.GRAY + "이미 재사용 대기시간 모듈이 적용되어 있습니다.");
            return;
        }

        // TODO: 여기도 Fucking hard coded constant 발견....... FUCKKKKKKKKKKKKKKKKKKK려차
        // 참고: application.item.itemManager 클래스에도 5초 상수가 잇따..
        // 2. Update Compass ItemStack NBT to persist enhancement
        ItemMeta meta = compassItem.getItemMeta();
        if (meta != null) {
            meta.getPersistentDataContainer().set(ItemConstants.COMPASS_OF_HATRED_COOLDOWN_ENHANCE_MODULE_KEY, PersistentDataType.INTEGER, 5);
            compassItem.setItemMeta(meta);
        }

        // 3. Update Compass Lore
        itemManager.updateCompassLore(gamePlayer);

        // 4. Provide feedback to player
        player.sendMessage(ChatColor.AQUA + "[나침반 강화] " + ChatColor.GREEN + "재사용 대기시간 모듈이 적용되었습니다!");

        // 5. Consume one module item from the player's cursor
        ItemStack moduleItem = event.getModuleItem();
        moduleItem.setAmount(moduleItem.getAmount() - 1);
        if (moduleItem.getAmount() == 0) {
            player.setItemOnCursor(null);
        } else {
            player.setItemOnCursor(moduleItem);
        }

    }

    @EventHandler
    public void onCompassStealthEnhanceModuleUsed(CompassStealthEnhanceModuleUsedEvent event) {
        GamePlayer gamePlayer = event.getGamePlayer();
        Player player = gamePlayer.getBukkitPlayer();
        ItemStack compassItem = event.getCompassItem();

        // Check for non-redundancy
        if (itemManager.hasCompassEnhanceModule(compassItem, ItemConstants.COMPASS_OF_HATRED_STEALTH_ENHANCE_MODULE_KEY)) {
            player.sendMessage(ChatColor.RED + "[나침반 강화] " + ChatColor.GRAY + "이미 잠행 모듈이 적용되어 있습니다.");
            return;
        }

        // 2. Update Compass ItemStack NBT to persist enhancement
        ItemMeta meta = compassItem.getItemMeta();
        if (meta != null) {
            meta.getPersistentDataContainer().set(ItemConstants.COMPASS_OF_HATRED_STEALTH_ENHANCE_MODULE_KEY, PersistentDataType.BOOLEAN, true);
            compassItem.setItemMeta(meta);
        }

        // 3. Update Compass Lore
        itemManager.updateCompassLore(gamePlayer);

        // 4. Provide feedback to player
        player.sendMessage(ChatColor.AQUA + "[나침반 강화] " + ChatColor.GREEN + "잠행 모듈이 적용되었습니다!");

        // 5. Consume one module item from the player's cursor
        ItemStack moduleItem = event.getModuleItem();
        moduleItem.setAmount(moduleItem.getAmount() - 1);
        if (moduleItem.getAmount() == 0) {
            player.setItemOnCursor(null);
        } else {
            player.setItemOnCursor(moduleItem);
        }

    }

    @EventHandler
    public void onCompassGlowingEnhanceModuleUsed(CompassGlowingEnhanceModuleUsedEvent event) {
        GamePlayer gamePlayer = event.getGamePlayer();
        Player player = gamePlayer.getBukkitPlayer();
        ItemStack compassItem = event.getCompassItem();

        // Check for non-redundancy
        if (itemManager.hasCompassEnhanceModule(compassItem, ItemConstants.COMPASS_OF_HATRED_GLOWING_ENHANCE_MODULE_KEY)) {
            player.sendMessage(ChatColor.RED + "[나침반 강화] " + ChatColor.GRAY + "이미 발광 모듈이 적용되어 있습니다.");
            return;
        }

        // 2. Update Compass ItemStack NBT to persist enhancement
        ItemMeta meta = compassItem.getItemMeta();
        if (meta != null) {
            meta.getPersistentDataContainer().set(ItemConstants.COMPASS_OF_HATRED_GLOWING_ENHANCE_MODULE_KEY, PersistentDataType.BOOLEAN, true);
            compassItem.setItemMeta(meta);
        }

        // 3. Update Compass Lore
        itemManager.updateCompassLore(gamePlayer);

        // 4. Provide feedback to player
        player.sendMessage(ChatColor.AQUA + "[나침반 강화] " + ChatColor.GREEN + "발광 모듈이 적용되었습니다!");

        // 5. Consume one module item from the player's cursor
        ItemStack moduleItem = event.getModuleItem();
        moduleItem.setAmount(moduleItem.getAmount() - 1);
        if (moduleItem.getAmount() == 0) {
            player.setItemOnCursor(null);
        } else {
            player.setItemOnCursor(moduleItem);
        }
    }
}
