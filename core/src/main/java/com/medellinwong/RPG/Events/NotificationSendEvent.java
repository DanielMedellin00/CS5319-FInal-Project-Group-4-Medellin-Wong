package com.medellinwong.RPG.Events;

public class NotificationSendEvent {

    private final String message;

    public NotificationSendEvent(String message) {
        this.message = message;
    }

    public String getMessage() {
        return message;
    }
}
