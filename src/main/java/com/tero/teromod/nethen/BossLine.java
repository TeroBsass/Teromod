package com.tero.teromod.nethen;

public enum BossLine {
    GREETING("greeting"),
    TALK_1("talk_1"),
    TALK_2("talk_2"),
    STORY_1("story_1"),
    STORY_2("story_2"),
    STORY_3("story_3"),
    WHO("who"),
    HINT("hint"),
    PROVOKED("provoked"),
    PHASE2("phase2"),
    PHASE3("phase3"),
    DEATH("death");

    public final String id;

    BossLine(String id) { this.id = id; }
}
