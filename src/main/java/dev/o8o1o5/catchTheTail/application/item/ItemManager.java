package dev.o8o1o5.catchTheTail.application.item;

import dev.o8o1o5.catchTheTail.application.CompassEnhanceModuleHandler;
import dev.o8o1o5.catchTheTail.application.player.PlayerManager;
import dev.o8o1o5.catchTheTail.domain.player.GamePlayer;
import dev.o8o1o5.myTextures.api.MyTexturesAPI;
import dev.o8o1o5.myTextures.api.TexturesModule;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.List;

import dev.o8o1o5.catchTheTail.CatchTheTail; // Add import for CatchTheTail

public class ItemManager extends TexturesModule {

    private final CatchTheTail plugin;
    private PlayerManager playerManager;
    private CompassEnhanceModuleHandler compassEnhancementHandler; // CompassEnhancementHandler 필드를 private로 변경

    public ItemManager(CatchTheTail plugin) { // 생성자 수정
        super("CatchTheTail");
        this.plugin = plugin;
    }

    @Override
    public void onRegister() {
        // This is called after all managers are initialized
        this.playerManager = plugin.getPlayerManager();

        // Iterate through the registry and register all custom items
        GameItemRegistry.getAllItems().values().forEach(customItem -> {
            register(customItem.toTexturesItemBuilder());
        });
    }

    public void updateCompassLore(Player player) {
        if (playerManager == null) {
            this.playerManager = plugin.getPlayerManager();
        }
        GamePlayer gamePlayer = playerManager.getGamePlayer(player.getUniqueId());
        if (gamePlayer == null) {
            return;
        }

        ItemStack compassRef = createItem(ItemConstants.COMPASS_OF_HATRED_ID, 1);
        if (compassRef == null) return;

        for (ItemStack item : player.getInventory().getContents()) {
            if (item != null && ItemConstants.COMPASS_OF_HATRED_ID.equals(getItemId(item))) {
                ItemMeta meta = item.getItemMeta();
                if (meta == null) continue;

                List<String> lore = meta.hasLore() ? new ArrayList<>(meta.getLore()) : new ArrayList<>();

                // Remove the old level line
                lore.removeIf(line -> line.startsWith("§7레벨:"));

                // Add the new level line
                int level = gamePlayer.getCompassLevel();
                int pointsInLevel = gamePlayer.getCompassPoints() % 5;
                lore.add("§7레벨: §bLv." + level + " [" + pointsInLevel + "/5]");

                // 기존 강화 Lore 줄 제거
                lore.removeIf(line -> line.contains("재사용 대기시간 감소:") || line.contains("잠행 활성화:") || line.contains("발광 활성화:"));

                // 강화 Lore 추가
                if (gamePlayer.getCompassCooldownReductionAmount() > 0) {
                    lore.add(ChatColor.DARK_AQUA + "재사용 대기시간 감소: " + ChatColor.WHITE + gamePlayer.getCompassCooldownReductionAmount() + "초");
                }
                if (gamePlayer.hasCompassStealthModule()) {
                    lore.add(ChatColor.DARK_PURPLE + "잠행 활성화: " + ChatColor.WHITE + "사용 시 알람 비활성화");
                }
                if (gamePlayer.hasCompassGlowingModule()) {
                    lore.add(ChatColor.YELLOW + "발광 활성화: " + ChatColor.WHITE + "사용 시 대상에게 발광 효과 (3초)");
                }

                meta.setLore(lore); // 통합된 Lore 설정
                item.setItemMeta(meta);
            }
        }
    }

    public ItemStack createItem(String id, int amount) {
        plugin.getLogger().info("createItem called for ID: " + id + ", amount: " + amount);
        // Retrieve CustomGameItem definition
        CustomGameItem customItem = GameItemRegistry.getItem(id);
        if (customItem == null) {
            plugin.getLogger().warning("  - Attempted to create unknown item ID: " + id);
            return null;
        }

        ItemStack item = MyTexturesAPI.createItem(id); // MyTexturesAPI still uses the ID
        if (item == null) {
            plugin.getLogger().warning("  - MyTexturesAPI failed to create item with ID: " + id);
            return null;
        }

        item.setAmount(amount);
        plugin.getLogger().info("  - Successfully created item " + id);
        return item;
    }

    // Update this to reflect the new ItemConstants
    public String getItemId(ItemStack item) {
        if (item == null) {
            plugin.getLogger().info("getItemId called with null item. Returning null.");
            return null;
        }
        String itemId = MyTexturesAPI.getItemId(item);
        plugin.getLogger().info("getItemId called for item: " + item.getType().name() + ", returned ID: " + itemId);
        return itemId;
    }

    public void setCompassEnhancementHandler (CompassEnhanceModuleHandler compassEnhancementHandler){
        this.compassEnhancementHandler = compassEnhancementHandler;
    }
}

