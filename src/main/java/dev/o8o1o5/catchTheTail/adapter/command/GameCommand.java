package dev.o8o1o5.catchTheTail.adapter.command;

import dev.o8o1o5.catchTheTail.CatchTheTail;
import dev.o8o1o5.catchTheTail.application.game.GameManager;
import dev.o8o1o5.catchTheTail.application.game.GameSession;
import dev.o8o1o5.catchTheTail.application.player.PlayerManager;
import dev.o8o1o5.catchTheTail.domain.player.GamePlayer;
import dev.o8o1o5.catchTheTail.infrastructure.util.CommandConstants;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.jetbrains.annotations.NotNull;

import java.util.UUID;

public class GameCommand implements CommandExecutor {

    private final PlayerManager playerManager;
    private final GameManager gameManager;

    public GameCommand(CatchTheTail plugin) {
        this.playerManager = plugin.getPlayerManager();
        this.gameManager = plugin.getGameManager();
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {
        if (args.length > 0) {
            if (args[0].equalsIgnoreCase(CommandConstants.ARG_START)) {
                if (!sender.hasPermission(CommandConstants.PERM_ADMIN)) {
                    sender.sendMessage(CommandConstants.MSG_NO_PERMISSION);
                    return true;
                }

                GameManager.StartGameResult result = gameManager.startLobbyGame();
                switch (result) {
                    case SUCCESS:
                        Bukkit.broadcastMessage(String.format(CommandConstants.MSG_GAME_STARTED_BY_ADMIN, sender.getName()));
                        break;
                    case NOT_ENOUGH_PLAYERS:
                        sender.sendMessage(CommandConstants.MSG_NOT_ENOUGH_PLAYERS);
                        break;
                    case ALREADY_IN_PROGRESS:
                        sender.sendMessage(CommandConstants.MSG_ALREADY_IN_PROGRESS);
                        break;
                }
                return true;
            } else if (args[0].equalsIgnoreCase(CommandConstants.ARG_FORCE_START)) {
                if (!sender.hasPermission(CommandConstants.PERM_ADMIN)) {
                    sender.sendMessage(CommandConstants.MSG_NO_PERMISSION);
                    return true;
                }
                if (args.length < 2) {
                    sender.sendMessage(CommandConstants.USAGE_FORCE_START);
                    return true;
                }

                @SuppressWarnings("deprecation")
                UUID targetUuid = Bukkit.getOfflinePlayer(args[1]).getUniqueId();
                GamePlayer targetGamePlayer = playerManager.getGamePlayer(targetUuid);

                if (targetGamePlayer == null || !targetGamePlayer.isOnline()) {
                    sender.sendMessage(String.format(CommandConstants.MSG_PLAYER_NOT_FOUND_OR_OFFLINE, args[1]));
                    return true;
                }

                gameManager.forceStartGame(targetGamePlayer.getPlayerUuid());
                Bukkit.broadcastMessage(String.format(CommandConstants.MSG_GAME_FORCE_STARTED_BY_ADMIN, sender.getName(), targetGamePlayer.getBukkitPlayer().getName()));
                return true;
            } else if (args[0].equalsIgnoreCase(CommandConstants.ARG_STOP)) {
                if (!sender.hasPermission(CommandConstants.PERM_ADMIN)) {
                    sender.sendMessage(CommandConstants.MSG_NO_PERMISSION);
                    return true;
                }
                gameManager.stopGame();
                Bukkit.broadcastMessage(String.format(CommandConstants.MSG_GAME_STOPPED_BY_ADMIN, sender.getName()));
                return true;
            } else if (args[0].equalsIgnoreCase(CommandConstants.ARG_PRISON)) {
                if (!sender.hasPermission(CommandConstants.PERM_ADMIN)) {
                    sender.sendMessage(CommandConstants.MSG_NO_PERMISSION);
                    return true;
                }
                if (args.length < 3) {
                    sender.sendMessage(CommandConstants.USAGE_PRISON);
                    return true;
                }

                @SuppressWarnings("deprecation")
                UUID targetUuid = Bukkit.getOfflinePlayer(args[1]).getUniqueId();
                GamePlayer targetGamePlayer = playerManager.getGamePlayer(targetUuid);

                if (targetGamePlayer == null || !targetGamePlayer.isOnline()) {
                    sender.sendMessage(String.format(CommandConstants.MSG_PLAYER_NOT_FOUND_OR_OFFLINE, args[1]));
                    return true;
                }

                int duration;
                try {
                    duration = Integer.parseInt(args[2]);
                    if (duration <= 0) {
                        sender.sendMessage(CommandConstants.MSG_TIME_MUST_BE_POSITIVE);
                        return true;
                    }
                } catch (NumberFormatException e) {
                    sender.sendMessage(CommandConstants.MSG_INVALID_TIME);
                    return true;
                }

                GameSession activeSession = gameManager.getActiveGameSession();
                if (activeSession == null) {
                    sender.sendMessage(CommandConstants.MSG_GAME_NOT_IN_PROGRESS);
                    return true;
                }
                activeSession.getPrisonManager().addPrisoner(targetGamePlayer.getPlayerUuid(), duration);
                sender.sendMessage(String.format(CommandConstants.MSG_PLAYER_IMPRISONED, targetGamePlayer.getBukkitPlayer().getName(), duration));
                return true;
            }
        }

        sender.sendMessage(CommandConstants.MSG_INVALID_COMMAND_USAGE);
        return true;
    }
}
