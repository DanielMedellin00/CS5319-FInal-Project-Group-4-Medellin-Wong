package com.medellinwong.RPG.Events;

import com.medellinwong.RPG.Player.Character;

import java.util.List;

public class PartyCreatedEvent {
    private final List<Character> party;

    public PartyCreatedEvent(List<Character> party){
        this.party = party;
    }

    public List<Character> getParty(){
        return party;
    }
}
