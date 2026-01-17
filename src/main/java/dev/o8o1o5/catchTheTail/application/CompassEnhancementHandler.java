package dev.o8o1o5.catchTheTail.application;

import dev.o8o1o5.catchTheTail.CatchTheTail;
import dev.o8o1o5.catchTheTail.application.item.ItemManager;
import dev.o8o1o5.catchTheTail.application.player.PlayerManager;
import dev.o8o1o5.catchTheTail.domain.event.CompassCooldownEnhanceModuleUsedEvent;
import dev.o8o1o5.catchTheTail.domain.event.CompassStealthEnhanceModuleUsedEvent;
import dev.o8o1o5.catchTheTail.domain.event.CompassGlowingEnhanceModuleUsedEvent;
import dev.o8o1o5.catchTheTail.domain.player.GamePlayer;
import org.bukkit.ChatColor;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.ArrayList;
import java.util.List;

public class CompassEnhancementHandler implements Listener {

    private final CatchTheTail plugin;
    private final PlayerManager playerManager;
    private final ItemManager itemManager;

    // Define NamespacedKeys for storing module data in Compass ItemStack's NBT
    private static final NamespacedKey COOLDOWN_MODULE_KEY = new NamespacedKey("catchthetail", "cooldown_module_amount");
    private static final NamespacedKey STEALTH_MODULE_KEY = new NamespacedKey("catchthetail", "stealth_module_active");
    private static final NamespacedKey GLOWING_MODULE_KEY = new NamespacedKey("catchthetail", "glowing_module_active");

    public CompassEnhancementHandler(CatchTheTail plugin, PlayerManager playerManager, ItemManager itemManager) {
        this.plugin = plugin;
        this.playerManager = playerManager;
        this.itemManager = itemManager;
    }

    @EventHandler
    public void onCompassCooldownEnhanceModuleUsed(CompassCooldownEnhanceModuleUsedEvent event) {
        GamePlayer gamePlayer = event.getGamePlayer();
        ItemStack compassItem = event.getCompassItem();

        // Check for non-redundancy
        if (gamePlayer.getCompassCooldownReductionAmount() > 0) {
            event.getBukkitPlayer().sendMessage(ChatColor.RED + "[나침반 강화] " + ChatColor.GRAY + "이미 재사용 대기시간 모듈이 적용되어 있습니다.");
            return;
        }

        // 1. Update GamePlayer state
        // Assuming each module reduces cooldown by 5 seconds as per lore
        gamePlayer.setCompassCooldownReductionAmount(5); // Assuming only one cooldown module can be applied

        // 2. Update Compass ItemStack NBT to persist enhancement
        ItemMeta meta = compassItem.getItemMeta();
        if (meta != null) {
            meta.getPersistentDataContainer().set(COOLDOWN_MODULE_KEY, PersistentDataType.INTEGER, gamePlayer.getCompassCooldownReductionAmount());
            compassItem.setItemMeta(meta);
        }

        // 3. Update Compass Lore
        updateCompassLoreWithEnhancements(gamePlayer.getBukkitPlayer(), compassItem);

        // 4. Provide feedback to player
        event.getBukkitPlayer().sendMessage(ChatColor.AQUA + "[나침반 강화] " + ChatColor.GREEN + "재사용 대기시간 모듈이 적용되었습니다! (총 " + gamePlayer.getCompassCooldownReductionAmount() + "초 감소)");

        // 5. Consume one module item from the player's cursor
        ItemStack moduleItem = event.getModuleItem();
        moduleItem.setAmount(moduleItem.getAmount() - 1);
        if (moduleItem.getAmount() == 0) {
            event.getBukkitPlayer().setItemOnCursor(null);
        } else {
            event.getBukkitPlayer().setItemOnCursor(moduleItem);
        }

    }

    @EventHandler
    public void onCompassStealthEnhanceModuleUsed(CompassStealthEnhanceModuleUsedEvent event) {
        GamePlayer gamePlayer = event.getGamePlayer();
        ItemStack compassItem = event.getCompassItem();

        // Check for non-redundancy
        if (gamePlayer.hasCompassStealthModule()) {
            event.getBukkitPlayer().sendMessage(ChatColor.RED + "[나침반 강화] " + ChatColor.GRAY + "이미 잠행 모듈이 적용되어 있습니다.");
            return;
        }

        // 1. Update GamePlayer state
        gamePlayer.setHasCompassStealthModule(true);

        // 2. Update Compass ItemStack NBT to persist enhancement
        ItemMeta meta = compassItem.getItemMeta();
        if (meta != null) {
            meta.getPersistentDataContainer().set(STEALTH_MODULE_KEY, PersistentDataType.BOOLEAN, true);
            compassItem.setItemMeta(meta);
        }

        // 3. Update Compass Lore
        updateCompassLoreWithEnhancements(gamePlayer.getBukkitPlayer(), compassItem);

        // 4. Provide feedback to player
        event.getBukkitPlayer().sendMessage(ChatColor.AQUA + "[나침반 강화] " + ChatColor.GREEN + "잠행 모듈이 적용되었습니다! (사용 시 알람 비활성화)");

        // 5. Consume one module item from the player's cursor
        ItemStack moduleItem = event.getModuleItem();
        moduleItem.setAmount(moduleItem.getAmount() - 1);
        if (moduleItem.getAmount() == 0) {
            event.getBukkitPlayer().setItemOnCursor(null);
        } else {
            event.getBukkitPlayer().setItemOnCursor(moduleItem);
        }

    }

    @EventHandler
    public void onCompassGlowingEnhanceModuleUsed(CompassGlowingEnhanceModuleUsedEvent event) {
        GamePlayer gamePlayer = event.getGamePlayer();
        ItemStack compassItem = event.getCompassItem();

        // Check for non-redundancy
        if (gamePlayer.hasCompassGlowingModule()) {
            event.getBukkitPlayer().sendMessage(ChatColor.RED + "[나침반 강화] " + ChatColor.GRAY + "이미 발광 모듈이 적용되어 있습니다.");
            return;
        }

        // 1. Update GamePlayer state
        gamePlayer.setHasCompassGlowingModule(true);

        // 2. Update Compass ItemStack NBT to persist enhancement
        ItemMeta meta = compassItem.getItemMeta();
        if (meta != null) {
            meta.getPersistentDataContainer().set(GLOWING_MODULE_KEY, PersistentDataType.BOOLEAN, true);
            compassItem.setItemMeta(meta);
        }

        // 3. Update Compass Lore
        updateCompassLoreWithEnhancements(gamePlayer.getBukkitPlayer(), compassItem);

        // 4. Provide feedback to player
        event.getBukkitPlayer().sendMessage(ChatColor.AQUA + "[나침반 강화] " + ChatColor.GREEN + "발광 모듈이 적용되었습니다! (사용 시 대상에게 발광 효과 부여)");

        // 5. Consume one module item from the player's cursor
        ItemStack moduleItem = event.getModuleItem();
        moduleItem.setAmount(moduleItem.getAmount() - 1);
        if (moduleItem.getAmount() == 0) {
            event.getBukkitPlayer().setItemOnCursor(null);
        } else {
            event.getBukkitPlayer().setItemOnCursor(moduleItem);
        }
    }

    // Helper method to update compass lore with all current enhancements
    private void updateCompassLoreWithEnhancements(Player bukkitPlayer, ItemStack compassItem) {
        ItemMeta meta = compassItem.getItemMeta();
        if (meta == null) return;

        List<String> lore = meta.hasLore() ? new ArrayList<>(meta.getLore()) : new ArrayList<>();

        // Remove old enhancement specific lore lines
        lore.removeIf(line -> line.contains("재사용 대기시간 감소:") || line.contains("잠행 활성화:") || line.contains("발광 활성화:"));

        GamePlayer gamePlayer = playerManager.getGamePlayer(bukkitPlayer.getUniqueId());
        if (gamePlayer == null) return; // Should not happen here, but for safety

        // Add Cooldown Reduction Lore
        if (gamePlayer.getCompassCooldownReductionAmount() > 0) {
            lore.add(ChatColor.DARK_AQUA + "재사용 대기시간 감소: " + ChatColor.WHITE + gamePlayer.getCompassCooldownReductionAmount() + "초");
        }
        // Add Stealth Lore
        if (gamePlayer.hasCompassStealthModule()) {
            lore.add(ChatColor.DARK_PURPLE + "잠행 활성화: " + ChatColor.WHITE + "사용 시 알람 비활성화");
        }
        // Add Glowing Lore
        if (gamePlayer.hasCompassGlowingModule()) {
            lore.add(ChatColor.YELLOW + "발광 활성화: " + ChatColor.WHITE + "사용 시 대상에게 발광 효과 (3초)");
        }
        
        meta.setLore(lore);
        compassItem.setItemMeta(meta);

        // Ensure the level and points lore is also correctly updated by calling the ItemManager
        itemManager.updateCompassLore(bukkitPlayer);
    }

    // This method will be responsible for loading the enhancement states from the compass item when player logs in/game starts.
    // It should be called when a player gets their compass. (e.g., in giveStartingKit or on player join)
    public void loadEnhancementsFromCompass(GamePlayer gamePlayer, ItemStack compassItem) {
        ItemMeta meta = compassItem.getItemMeta();
        if (meta == null) return;

        // Load Cooldown Module state
        Integer cooldownReduction = meta.getPersistentDataContainer().get(COOLDOWN_MODULE_KEY, PersistentDataType.INTEGER);
        gamePlayer.setCompassCooldownReductionAmount(cooldownReduction != null ? cooldownReduction : 0);

        // Load Stealth Module state
        Boolean stealthActive = meta.getPersistentDataContainer().get(STEALTH_MODULE_KEY, PersistentDataType.BOOLEAN);
        gamePlayer.setHasCompassStealthModule(stealthActive != null && stealthActive);

        // Load Glowing Module state
        Boolean glowingActive = meta.getPersistentDataContainer().get(GLOWING_MODULE_KEY, PersistentDataType.BOOLEAN);
        gamePlayer.setHasCompassGlowingModule(glowingActive != null && glowingActive);
    }
}
