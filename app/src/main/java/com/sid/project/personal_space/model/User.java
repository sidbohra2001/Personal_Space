package com.sid.project.personal_space.model;

import java.io.Serializable;
import java.util.Date;

public class User implements Serializable {
    private String userId;
    private String name;
    private String email;
    private String mobile;
    private Date dob;

    public User(String userId, String name, String email, String mobile, Date dob) {
        this.userId = userId;
        this.name = name;
        this.email = email;
        this.mobile = mobile;
        this.dob = dob;
    }

    public String getUserId() {
        return userId;
    }

    public void setUserId(String userId) {
        this.userId = userId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getMobile() {
        return mobile;
    }

    public void setMobile(String mobile) {
        this.mobile = mobile;
    }

    public Date getDob() {
        return dob;
    }

    public void setDob(Date dob) {
        this.dob = dob;
    }
}
