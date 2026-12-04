package com.medellinwong.RPG.Input;

public interface InputContext {

    boolean keyDown(int keycode);

    boolean keyUp(int keycode);

    default void enter() {}

    default void exit() {}
}
