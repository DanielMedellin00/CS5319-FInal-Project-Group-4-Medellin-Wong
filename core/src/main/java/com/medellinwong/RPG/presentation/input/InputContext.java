package com.medellinwong.RPG.presentation.input;

public interface InputContext {

    boolean keyDown(int keycode);

    boolean keyUp(int keycode);

    default void enter() {}

    default void exit() {}
}
