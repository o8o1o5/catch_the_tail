package dev.o8o1o5.catchTheTail.listener;

import dev.o8o1o5.catchTheTail.CatchTheTail;
import org.bukkit.*;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

public class GameListener implements Listener {
    private final CatchTheTail plugin;

    public GameListener(CatchTheTail plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onPlayerDeath(PlayerDeathEvent event) {
        if (!plugin.getGameManager().isGameInProgress()) {
            return;
        }

        Player victim = event.getEntity();
        Player killer = victim.getKiller();

        if (killer == null) {
            handleNaturalDeath(victim, event);
            return;
        }

        UUID hunterTargetId = plugin.getGameManager().getTargetManager().getTarget(killer.getUniqueId());

        if (victim.getUniqueId().equals(hunterTargetId)) {
            handleCorrectKill(killer, victim);
        } else {
            handleWrongKill(killer, victim, event);
        }
    }

    private void handleNaturalDeath(Player victim, PlayerDeathEvent event) {
        Bukkit.broadcastMessage("§7[사망] §f" + victim.getName() + "님이 자연사했습니다.");

        // 인벤토리 보존 및 아이템 페널티 적용
        event.getDrops().clear();
        event.setKeepInventory(true);
        event.setKeepLevel(true);
        applyItemPenalty(victim);


        new BukkitRunnable() {
            @Override
            public void run() {
                victim.spigot().respawn();
                plugin.getGameManager().getPrisonManager().addPrisoner(victim, 60);
                victim.sendMessage("§c자연사하여 감옥에 1분간 갇혔습니다.");
            }
        }.runTaskLater(plugin, 1L);
    }

    private void handleCorrectKill(Player killer, Player victim) {
        Bukkit.broadcastMessage("§a[사냥] §f" + killer.getName() + "님이 타겟 " + victim.getName() + " 님을 사냥했습니다!");
        plugin.getGameManager().handleTargetInheritance(killer, victim);
    }

    private void handleWrongKill(Player killer, Player victim, PlayerDeathEvent event) {
        Bukkit.broadcastMessage("§c[범죄] §f" + killer.getName() + "님이 엉뚱한 사람을 죽였습니다!");
        plugin.getGameManager().getPrisonManager().addPrisoner(killer, 180);

        // --- 살인자에게 페널티 적용 ---
        // 1. 체력 감소
        AttributeInstance maxHealth = killer.getAttribute(Attribute.MAX_HEALTH);
        if (maxHealth != null) {
            double newHealth = Math.max(4.0, maxHealth.getBaseValue() - 4.0); // 최소 체력 2하트(4)
            maxHealth.setBaseValue(newHealth);
            killer.sendMessage("§c[패널티] §f잘못된 살인으로 최대 체력이 영구적으로 감소했습니다.");
        }

        // 2. 아이템 페널티 적용
        applyItemPenalty(killer);


        // --- 피해자 보호 로직 ---
        event.setKeepInventory(true);
        event.getDrops().clear();
        event.setKeepLevel(true);

        // 피해자를 즉시 서바이벌 모드로 부활시키는 로직
        new BukkitRunnable() {
            @Override
            public void run() {
                victim.spigot().respawn();

                // 리스폰 후 안전한 장소로 텔레포트
                Location safeLocation = plugin.getGameManager().getRandomSafeLocation();
                if (safeLocation != null) {
                    victim.teleport(safeLocation);
                }

                victim.setGameMode(GameMode.SURVIVAL);
                victim.sendMessage("§e잘못된 살인을 당해 아이템이 보존되어 즉시 부활합니다.");
            }
        }.runTaskLater(plugin, 1L);
    }

    private void applyItemPenalty(Player player) {
        PlayerInventory inventory = player.getInventory();
        for (int i = 0; i < 36; i++) { // 갑옷과 왼손을 제외한 메인 인벤토리 (0-35)
            ItemStack item = inventory.getItem(i);
            if (item == null || item.getType() == Material.AIR) {
                continue;
            }

            String typeName = item.getType().name();
            // 검, 도끼, 곡괭이류가 아니면 아이템 제거
            if (!(typeName.endsWith("_SWORD") || typeName.endsWith("_AXE") || typeName.endsWith("_PICKAXE"))) {
                inventory.setItem(i, null);
            }
        }
        player.sendMessage("§c[패널티] §f도끼, 곡괭이, 검을 제외한 모든 아이템이 소멸되었습니다.");
    }

}

