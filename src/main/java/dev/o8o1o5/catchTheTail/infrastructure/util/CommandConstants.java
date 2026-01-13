package dev.o8o1o5.catchTheTail.infrastructure.util;

public final class CommandConstants {

    // Permissions
    public static final String PERM_ADMIN = "catchthetail.admin";

    // Command Arguments
    public static final String ARG_START = "시작";
    public static final String ARG_FORCE_START = "강제시작";
    public static final String ARG_STOP = "종료";
    public static final String ARG_PRISON = "감옥";

    // Messages - Errors
    public static final String MSG_NO_PERMISSION = "§c권한이 없습니다.";
    public static final String MSG_NOT_ENOUGH_PLAYERS = "§c꼬리잡기 게임을 시작하려면 최소 2명 이상의 대기 플레이어가 필요합니다.";
    public static final String MSG_ALREADY_IN_PROGRESS = "§c이미 게임이 진행 중입니다.";
    public static final String MSG_PLAYER_NOT_FOUND_OR_OFFLINE = "§c플레이어 %s 을(를) 찾을 수 없거나 오프라인 상태입니다.";
    public static final String MSG_INVALID_TIME = "§c유효한 시간을 입력해주세요.";
    public static final String MSG_TIME_MUST_BE_POSITIVE = "§c시간은 양수여야 합니다.";
    public static final String MSG_GAME_NOT_IN_PROGRESS = "§c게임이 진행 중이지 않습니다.";
    public static final String MSG_INVALID_COMMAND_USAGE = "§e잘못된 명령어입니다. 사용법: /꼬리잡기 <시작|강제시작 <플레이어이름>|종료|감옥 <플레이어이름> <시간(초)>>";


    // Messages - Usage
    public static final String USAGE_FORCE_START = "§c사용법: /꼬리잡기 강제시작 <플레이어이름>";
    public static final String USAGE_PRISON = "§c사용법: /꼬리잡기 감옥 <플레이어이름> <시간(초)>";

    // Messages - Broadcasts & Info
    public static final String MSG_GAME_STARTED_BY_ADMIN = "§a[알림] 관리자 %s 님에 의해 꼬리잡기 게임이 시작되었습니다!";
    public static final String MSG_GAME_FORCE_STARTED_BY_ADMIN = "§a[알림] 관리자 %s 님에 의해 %s 님을 포함하여 꼬리잡기 게임이 강제로 시작되었습니다!";
    public static final String MSG_GAME_STOPPED_BY_ADMIN = "§a[알림] 관리자 %s 님에 의해 꼬리잡기 게임이 종료되었습니다!";
    public static final String MSG_PLAYER_IMPRISONED = "§a[알림] %s 님을 %d초간 감옥에 보냈습니다.";

    private CommandConstants() {
        // Prevent instantiation
    }
}
