package com.sid.project.personal_space.cache;

import android.content.Context;
import android.content.SharedPreferences;

import com.google.gson.Gson;
import com.sid.project.personal_space.util.GsonProvider;

import java.lang.reflect.Type;

public class CacheManager {
    private static final String PREF_NAME = "PersonalSpaceCache";
    private final SharedPreferences sharedPreferences;
    private final Gson gson;

    /**
     * Constructor for CacheManager.
     *
     * @param context The application context.
     */
    public CacheManager(Context context) {
        sharedPreferences = context.getSharedPreferences(
                PREF_NAME,
                Context.MODE_PRIVATE
        );
        gson = GsonProvider.getInstance();
    }

    /**
     * Saves an object to the cache. The object will be converted to a JSON string.
     *
     * @param key   The key with which to associate the object.
     * @param value The value to be stored.
     * @param <T>   The type of the object.
     */
    public <T> void saveData(String key, T value) {
        SharedPreferences.Editor editor = sharedPreferences.edit();
        editor.putString(key, gson.toJson(value));
        editor.apply();
    }

    /**
     * Retrieves an object from the cache for a given key.
     *
     * @param key      The key of the object to retrieve.
     * @param classOfT The class of the object to be returned (e.g., User.class).
     * @param <T>      The type of the object.
     * @return The retrieved object, or null if not found or if an error occurs.
     */
    public <T> T getData(String key, Class<T> classOfT) {
        String jsonString = sharedPreferences.getString(key, null);
        if (null == jsonString) return null;
        return gson.fromJson(jsonString, classOfT);
    }

    /**
     * Retrieves a list of objects from the cache.
     *
     * @param key     The key of the list to retrieve.
     * @param typeOfT The type token for the list (e.g., new TypeToken<List<User>>(){}.getType()).
     * @param <T>     The generic type of the list.
     * @return The retrieved list of objects, or null if not found.
     */
    public <T> T getData(String key, Type typeOfT) {
        String jsonString = sharedPreferences.getString(key, null);
        if (null == jsonString) return null;
        return gson.fromJson(jsonString, typeOfT);
    }

    /**
     * Clears a specific key-value pair from the cache.
     *
     * @param key The key to remove.
     */
    public void clearData(String key) {
        SharedPreferences.Editor editor = sharedPreferences.edit();
        editor.remove(key);
        editor.apply();
    }

    /**
     * Clears all data from the cache.
     */
    public void clearAll() {
        SharedPreferences.Editor editor = sharedPreferences.edit();
        editor.clear();
        editor.apply();
    }
}
