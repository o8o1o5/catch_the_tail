package dev.o8o1o5.catchTheTail.domain.game;

public enum GameState {
    WAITING,    // 게임 시작 대기 중
    RUNNING,    // 게임 진행 중
    SHOWDOWN,   // 쇼다운 단계
    ENDED       // 게임 종료
}
