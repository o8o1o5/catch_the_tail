package dev.o8o1o5.catchTheTail.application.handler;

import dev.o8o1o5.catchTheTail.CatchTheTail;
import dev.o8o1o5.catchTheTail.application.game.GameManager;
import dev.o8o1o5.catchTheTail.application.target.TargetManager;
import dev.o8o1o5.catchTheTail.application.player.PlayerManager;
import dev.o8o1o5.catchTheTail.domain.event.TargetInfoPaperUsedEvent;
import dev.o8o1o5.catchTheTail.domain.player.GamePlayer;
import dev.o8o1o5.catchTheTail.domain.player.PlayerRole;
import net.kyori.adventure.sound.Sound;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.inventory.ItemStack;

import java.util.List;
import java.util.Random;
import java.util.UUID;
import java.util.stream.Collectors;

public class TargetInfoPaperUsingHandler implements Listener {

    private final PlayerManager playerManager;
    private final GameManager gameManager;
    private final Random random = new Random();

    public TargetInfoPaperUsingHandler(CatchTheTail plugin) {
        this.playerManager = plugin.getPlayerManager();
        this.gameManager = plugin.getGameManager();
    }

    @EventHandler
    public void onTargetInfoPaperUsed(TargetInfoPaperUsedEvent event) {
        GamePlayer gamePlayer = event.getGamePlayer();
        Player player = gamePlayer.getBukkitPlayer();
        ItemStack targetInfoPaperItem = event.getItem();

        GamePlayer userGamePlayer = playerManager.getGamePlayer(player.getUniqueId());

        if (userGamePlayer == null) {
            return;
        }

        if (!gameManager.isGameInProgress() || gameManager.getActiveGameSession() == null) {
            player.sendMessage(ChatColor.RED + "[타겟 정보] 게임이 진행 중이 아닙니다.");
            return;
        }

        TargetManager currentTargetManager = gameManager.getActiveGameSession().getTargetManager();
        if (currentTargetManager == null) {
            player.sendMessage(ChatColor.RED + "[타겟 정보] 타겟 매니저를 찾을 수 없습니다.");
            return;
        }

        // Get all active players who are online and not in the lobby/dead
        List<GamePlayer> allActivePlayers = playerManager.getAllGamePlayers().stream()
                .filter(GamePlayer::isOnline)
                .filter(gp -> gp.getRole() == PlayerRole.HUNTER || gp.getRole() == PlayerRole.TARGET)
                .collect(Collectors.toList());

        if (allActivePlayers.size() < 2) {
            player.sendMessage(ChatColor.RED + "[타겟 정보] 정보를 조회할 충분한 플레이어가 없습니다.");
            return;
        }

        // --- Select Player A ---
        // Player A should be a random active player, not necessarily a hunter, but who *has* a target.
        // Also, Player A should not be the user of the paper, if possible, for more interesting deductions.
        final GamePlayer playerA;
        List<GamePlayer> eligiblePlayerAs = allActivePlayers.stream()
                .filter(gp -> !gp.getPlayerUuid().equals(userGamePlayer.getPlayerUuid())) // Exclude the user
                .filter(gp -> currentTargetManager.getTarget(gp.getPlayerUuid()) != null) // Ensure Player A has a target
                .collect(Collectors.toList());

        if (eligiblePlayerAs.isEmpty()) {
            player.sendMessage(ChatColor.RED + "[타겟 정보] 타겟을 가진 다른 플레이어를 찾을 수 없습니다.");
            return;
        }
        playerA = eligiblePlayerAs.get(random.nextInt(eligiblePlayerAs.size()));


        // Find Player A's target (Player B)
        final UUID playerB_ActualUUID = currentTargetManager.getTarget(playerA.getPlayerUuid());
        String playerB_Name;
        if (playerB_ActualUUID != null) {
            GamePlayer playerB_GamePlayer = playerManager.getGamePlayer(playerB_ActualUUID);
            playerB_Name = (playerB_GamePlayer != null && playerB_GamePlayer.isOnline()) ? playerB_GamePlayer.getBukkitPlayer().getName() : "알 수 없음";
        } else {
            playerB_Name = "알 수 없음"; // Should not happen given the filter above, but as a safeguard
        }

        // --- Select Player C (Plausible Alternative) ---
        // Player C must be: active, online, NOT Player A, NOT Player B, NOT the user of the paper.
        GamePlayer playerC_GamePlayer = null;
        List<GamePlayer> eligiblePlayerCs = allActivePlayers.stream()
                .filter(gp -> !gp.getPlayerUuid().equals(playerA.getPlayerUuid()))
                .filter(gp -> (playerB_ActualUUID == null || !gp.getPlayerUuid().equals(playerB_ActualUUID))) // Use the final playerB_ActualUUID
                .filter(gp -> !gp.getPlayerUuid().equals(userGamePlayer.getPlayerUuid()))
                .collect(Collectors.toList());

        if (!eligiblePlayerCs.isEmpty()) {
            playerC_GamePlayer = eligiblePlayerCs.get(random.nextInt(eligiblePlayerCs.size()));
        }

        // --- Construct Message ---
        String playerA_DisplayName = playerA.getBukkitPlayer().getName();
        String message;

        if (playerC_GamePlayer != null) {
            String playerC_Name = playerC_GamePlayer.getBukkitPlayer().getName();
            message = ChatColor.GREEN + "[타겟 정보] " + playerA_DisplayName + "님의 타겟은 " + playerB_Name + " 또는 " + playerC_Name + " 입니다.";
        } else {
            // Fallback if no suitable Player C is found (e.g., 2-player game)
            message = ChatColor.GREEN + "[타겟 정보] " + playerA_DisplayName + "님의 타겟은 " + playerB_Name + " 입니다.";
        }

        player.sendMessage(message);
        player.playSound(Sound.sound(
                org.bukkit.Sound.ITEM_BOOK_PAGE_TURN,
                Sound.Source.PLAYER,
                0.8f,
                1.2f
        ));

        targetInfoPaperItem.setAmount(targetInfoPaperItem.getAmount() - 1);
        player.updateInventory();
    }
}
