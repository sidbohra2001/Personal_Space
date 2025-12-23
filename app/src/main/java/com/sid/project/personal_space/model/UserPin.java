package com.sid.project.personal_space.model;

import java.io.Serializable;

public class UserPin implements Serializable {
    private String userId;
    private String pin;

    public UserPin(String userId, String pin) {
        this.userId = userId;
        this.pin = pin;
    }

    public String getUserId() {
        return userId;
    }

    public void setUserId(String userId) {
        this.userId = userId;
    }

    public String getPin() {
        return pin;
    }

    public void setPin(String pin) {
        this.pin = pin;
    }
}
