package com.medellinwong.RPG.Player;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class Character {

    private final String name;

    private float health;
    private float maxHealth;

    private final float baseHealth;
    private final int baseMana;

    private int mana;
    private int maxMana;

    private int level = 1;
    private int experience = 0;

    private final List<Action> actions;

    private String spritePath = "";

    private boolean boss = false;

    public boolean canUseAction(Action action) {

        return mana >= action.getManaCost();
    }

    public void spendMana(int amount) {

        mana -= amount;
    }

    public void takeDamage(int amount) {

        health -= amount;
        health = Math.max(0, health);
    }

    public void heal(int amount) {

        health += amount;
        health = Math.min(maxHealth, health);
    }

    public String getName(){
        return name;
    }

    public float getHealth(){
        return health;
    }

    public float getMaxHealth(){
        return maxHealth;
    }

    public int getMana(){
        return mana;
    }

    public Character(String name, float health, int mana){
        this.name = name;
        this.baseHealth = health;
        this.baseMana = mana;

        this.health = baseHealth;
        this.maxHealth = baseHealth;
        this.mana = baseMana;
        this.maxMana = baseMana;

        this.actions = new ArrayList<>();
    }

    public void reset(){
        health = maxHealth;
        mana = maxMana;
    }

    public void addAction(Action action) {
        actions.add(action);
    }

    public boolean isBoss() {
        return boss;
    }

    public void setBoss(boolean boss) {
        this.boss = boss;
    }

    public String getSpritePath() {
        return spritePath;
    }

    public void setSpritePath(String spritePath) {
        this.spritePath = spritePath == null ? "" : spritePath;
    }

    public List<Action> getActions() {
        return Collections.unmodifiableList(actions);
    }

    public boolean isAlive() {
        return health > 0;
    }

    public int gainExperience(int amount) {
        experience += amount;

        int levelsGained = 0;

        while (experience >= getExperienceToNextLevel()) {
            experience -= getExperienceToNextLevel();
            level++;
            levelsGained++;

            levelUp();
        }

        return levelsGained;
    }

    private void levelUp() {
        maxHealth += (baseHealth * 0.1f);
        maxMana += (int) (1 + (baseMana*0.05));

        health = maxHealth;
        mana = maxMana;
    }

    public int getLevel() {
        return level;
    }

    public int getExperience() {
        return experience;
    }

    public int getExperienceToNextLevel() {
        return 15 * (int) Math.pow(level, 1.25);
    }

}
