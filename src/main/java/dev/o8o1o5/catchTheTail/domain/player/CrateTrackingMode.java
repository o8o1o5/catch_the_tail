package dev.o8o1o5.catchTheTail.domain.player;

import lombok.Getter;

@Getter
public enum CrateTrackingMode {
    NEAREST_ALL("전체"),
    NEAREST_MEDIUM("중급"),
    NEAREST_HIGH("상급"),
    NEAREST_EPIC("최상급");

    private final String displayName;

    CrateTrackingMode(String displayName) {
        this.displayName = displayName;
    }

    public CrateTrackingMode getNext() {
        switch (this) {
            case NEAREST_ALL:
                return NEAREST_MEDIUM;
            case NEAREST_MEDIUM:
                return NEAREST_HIGH;
            case NEAREST_HIGH:
                return NEAREST_EPIC;
            case NEAREST_EPIC:
                return NEAREST_ALL;
            default:
                return NEAREST_ALL;
        }
    }

    public String getDisplayName() {
        return displayName;
    }
}
