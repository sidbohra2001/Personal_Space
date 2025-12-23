package com.sid.project.personal_space.model;

import java.io.Serializable;

public class UserPassword implements Serializable {
    private String userId;
    private String password;

    public UserPassword(String userId, String password) {
        this.userId = userId;
        this.password = password;
    }

    public String getUserId() {
        return userId;
    }

    public void setUserId(String userId) {
        this.userId = userId;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }
}
