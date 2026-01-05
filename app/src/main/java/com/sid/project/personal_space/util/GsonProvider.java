
package com.sid.project.personal_space.util;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import java.util.Date;

public class GsonProvider {
    private static final String DATE_FORMAT = "MMM d, yyyy HH:mm:ss";
    private static Gson instance;

    private GsonProvider() {
    }

    public static synchronized Gson getInstance() {
        if (instance == null) {
            instance = new GsonBuilder()
                    .setDateFormat(DATE_FORMAT)
                    .create();
        }
        return instance;
    }
}
