package com.medellinwong.RPG.Events;

import com.medellinwong.RPG.Player.Action;
import com.medellinwong.RPG.Player.Character;

import java.util.List;


public record ActionResolvedEvent(Character actor, Action action, List<Character> targets,
                                  float power, String summary) { }
