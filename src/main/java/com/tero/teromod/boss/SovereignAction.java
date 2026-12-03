package com.tero.teromod.boss;

/**
 * Everything the boss can be "doing". The id is synced to clients; the client starts the animation
 * {@code assets/teromod/neoforge/animations/entity/sovereign_<anim>.json} for the current action.
 * To add an attack: add a value here, an animation file, and handle it in AbyssalSovereign#tickAction.
 */
public enum SovereignAction {
    NONE(null, 0),
    SLASH_A("slash_a", 20),
    SLASH_B("slash_b", 20),
    CROSS("cross", 28),
    LUNGE("lunge", 18),
    PARRY("parry", 14),
    BLINK("blink", 10),
    DIVE("dive", 22),
    KNEEL("kneel", 180),
    LASER("laser", 72),
    CAST("cast", 30),
    ROAR("roar", 60),
    BREATH("breath", 52),
    STOMP("stomp", 24),
    STAGGER("stagger", 40),
    SPAWN("spawn", 60),
    ROOF_SLASH("roof_slash", 140),
    DEATH("death", 70);

    public final String animation;
    public final int length;

    SovereignAction(String animation, int length) {
        this.animation = animation;
        this.length = length;
    }

    public static SovereignAction byId(int id) {
        SovereignAction[] all = values();
        return id >= 0 && id < all.length ? all[id] : NONE;
    }
}
