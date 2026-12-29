package com.tero.teromod.nethen;

public enum BossState {
    IDLE, PHASE1, TO_PHASE2, PHASE2, TO_PHASE3, PHASE3;

    public boolean sitting() { return this == IDLE || this == PHASE1; }

    public boolean changing() { return this == TO_PHASE2 || this == TO_PHASE3; }

    /** 0, 1, 2 - номер фазы для расчёта здоровья. */
    public int phaseIndex() {
        return switch (this) {
            case IDLE, PHASE1 -> 0;
            case TO_PHASE2, PHASE2 -> 1;
            case TO_PHASE3, PHASE3 -> 2;
        };
    }
}
