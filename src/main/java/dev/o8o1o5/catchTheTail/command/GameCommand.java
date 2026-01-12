package dev.o8o1o5.catchTheTail.command;

import dev.o8o1o5.catchTheTail.CatchTheTail;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

public class GameCommand implements CommandExecutor {

    private final CatchTheTail plugin;

    public GameCommand(CatchTheTail plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {
        if (args.length > 0) {
            if (args[0].equalsIgnoreCase("시작")) {
                if (!sender.hasPermission("catchthetail.admin")) {
                    sender.sendMessage("§c권한이 없습니다.");
                    return true;
                }

                List<Player> players = new ArrayList<>(plugin.getServer().getOnlinePlayers());

                if (players.size() < 2) {
                    sender.sendMessage("§c꼬리잡기 게임을 시작하려면 최소 2명 이상의 플레이어가 필요합니다.");
                    return true;
                }

                plugin.getGameManager().startGame(players);
                Bukkit.broadcastMessage("§a[알림] 관리자 " + sender.getName() + " 님에 의해 꼬리잡기 게임이 시작되었습니다!");
                return true;
            } else if (args[0].equalsIgnoreCase("강제시작")) {
                if (!sender.hasPermission("catchthetail.admin")) {
                    sender.sendMessage("§c권한이 없습니다.");
                    return true;
                }
                if (!(sender instanceof Player)) {
                    sender.sendMessage("§c이 명령어는 플레이어만 사용할 수 있습니다.");
                    return true;
                }

                Player player = (Player) sender;
                plugin.getGameManager().forceStartGame(player);
                Bukkit.broadcastMessage("§a[알림] 관리자 " + sender.getName() + " 님에 의해 꼬리잡기 게임이 강제로 시작되었습니다!");
                return true;
            }
        }

        sender.sendMessage("§e잘못된 명령어입니다. /꼬리잡기 시작 또는 /꼬리잡기 강제시작");
        return true;
    }
}
