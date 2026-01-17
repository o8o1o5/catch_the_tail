package dev.o8o1o5.catchTheTail.application;

import dev.o8o1o5.catchTheTail.CatchTheTail;
import dev.o8o1o5.catchTheTail.application.item.ItemManager; // Import ItemManager
import dev.o8o1o5.catchTheTail.domain.event.DiamondUpgradeKitUsedEvent;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class UpgradeKitHandler implements Listener {

    private final CatchTheTail plugin;
    private final ItemManager itemManager;

    public UpgradeKitHandler(CatchTheTail plugin) {
        this.plugin = plugin;
        this.itemManager = plugin.getItemManager();
    }

    @EventHandler
    public void onDiamondUpgradeKitUsed(DiamondUpgradeKitUsedEvent event) {
        Player player = event.getPlayer();
        ItemStack targetItem = event.getTargetItem();
        ItemStack upgradeKitItem = event.getUpgradeKitItem(); // Not directly consumed here, but for context if needed

        if (targetItem != null) {
            // Specific item targeted (drag-and-drop scenario)
            upgradeSingleItem(player, targetItem);
        }

        player.sendMessage(ChatColor.GREEN + "다이아몬드 업그레이드 키트가 사용되었습니다!");
    }

    private void upgradeSingleItem(Player player, ItemStack itemToUpgrade) {
        Material newMaterial = getDiamondEquivalent(itemToUpgrade.getType());
        if (newMaterial == null) {
            player.sendMessage(ChatColor.RED + "이 아이템은 업그레이드할 수 없습니다!");
            return;
        }

        ItemStack newItem = new ItemStack(newMaterial);

        int itemIndex = player.getInventory().first(itemToUpgrade);
        if (itemIndex == -1) {
            player.sendMessage(ChatColor.RED + "업그레이드할 아이템을 인벤토리에서 찾을 수 없습니다!");
            return;
        }

        player.getInventory().setItem(itemIndex, newItem);
        player.updateInventory();
        player.sendMessage(ChatColor.GOLD + itemToUpgrade.getItemMeta().getDisplayName() + ChatColor.GREEN + "이(가) 다이아몬드 아이템으로 업그레이드되었습니다!");
    }

    private boolean isEquipableIronItem(ItemStack item) {
        return item.getType() == Material.IRON_HELMET ||
               item.getType() == Material.IRON_CHESTPLATE ||
               item.getType() == Material.IRON_LEGGINGS ||
               item.getType() == Material.IRON_BOOTS ||
               item.getType() == Material.IRON_SWORD;
    }

    private Material getDiamondEquivalent(Material ironMaterial) {
        switch (ironMaterial) {
            case IRON_HELMET: return Material.DIAMOND_HELMET;
            case IRON_CHESTPLATE: return Material.DIAMOND_CHESTPLATE;
            case IRON_LEGGINGS: return Material.DIAMOND_LEGGINGS;
            case IRON_BOOTS: return Material.DIAMOND_BOOTS;
            case IRON_SWORD: return Material.DIAMOND_SWORD;
            default: return null;
        }
    }
}
