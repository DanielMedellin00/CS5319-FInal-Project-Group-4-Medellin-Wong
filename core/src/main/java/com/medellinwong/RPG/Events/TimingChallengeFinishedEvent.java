package com.medellinwong.RPG.Events;

import com.medellinwong.RPG.Systems.TimingChallengeSystem;

public record TimingChallengeFinishedEvent(TimingChallengeSystem.Mode mode,
                                           int successes, int total, float power) { }
