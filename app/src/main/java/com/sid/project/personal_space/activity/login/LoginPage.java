package com.sid.project.personal_space.activity.login;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.textfield.TextInputEditText;
import com.google.gson.reflect.TypeToken;
import com.sid.project.personal_space.R;
import com.sid.project.personal_space.activity.dashboard.UserDashboard;
import com.sid.project.personal_space.cache.CacheManager;
import com.sid.project.personal_space.model.User;
import com.sid.project.personal_space.model.UserPassword;
import com.sid.project.personal_space.utility.PasswordUtility;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class LoginPage extends AppCompatActivity {

    private AutoCompleteTextView selectUserSpinner;
    private TextInputEditText pinInputEditText, userEmailPhoneEditText, userPasswordEditText, userPinEditText;
    private MaterialButton loginButton, signInButton;
    private MaterialCardView loginPinCard;

    private CacheManager cacheManager;
    private List<User> userCache;
    private List<UserPassword> userPasswordsCache;
    private Map<String, String> userPinCache; // userId -> hashedPin

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
//        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_login_page);
         ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.login_layout), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        initializeResources();
        loadAndPrepareData();
        activityListeners();
    }

    private void initializeResources() {
        selectUserSpinner = findViewById(R.id.select_user_spinner);
        pinInputEditText = findViewById(R.id.pin_input_edit_text);
        userEmailPhoneEditText = findViewById(R.id.user_email_phone_edit_text);
        userPasswordEditText = findViewById(R.id.user_password_edit_text);
        userPinEditText = findViewById(R.id.user_pin_edit_text);
        loginButton = findViewById(R.id.login_button);
        signInButton = findViewById(R.id.signin_button);
        loginPinCard = findViewById(R.id.log_in_pin_card);

        cacheManager = new CacheManager(this);
    }

    private void loadAndPrepareData() {
        // Load caches
        userCache = cacheManager.getData("user_data", new TypeToken<List<User>>() {}.getType());
        userPasswordsCache = cacheManager.getData("user_password_data", new TypeToken<List<UserPassword>>() {}.getType());
        userPinCache = cacheManager.getData("user_pin_data", new TypeToken<Map<String, String>>() {}.getType());

        if (userCache == null) userCache = new ArrayList<>();
        if (userPasswordsCache == null) userPasswordsCache = new ArrayList<>();
        if (userPinCache == null || userPinCache.isEmpty()) {
            userPinCache = new HashMap<>();
            loginPinCard.setVisibility(View.GONE);
        }

        // Populate spinner
        List<String> userNames = new ArrayList<>();
        if (userPinCache != null) {
            for (User user : userCache) {
                if (userPinCache.containsKey(user.getUserId())) {
                    userNames.add(user.getName());
                }
            }
        }

        if (userNames.isEmpty()) {
            loginPinCard.setVisibility(View.GONE);
        } else {
            loginPinCard.setVisibility(View.VISIBLE);
        }

        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_dropdown_item_1line, userNames);
        selectUserSpinner.setAdapter(adapter);
    }

    private void activityListeners() {
        loginButton.setOnClickListener(v -> handlePinLogin());
        signInButton.setOnClickListener(v -> handleFirstTimeSignIn());
    }

    private void handlePinLogin() {
        String selectedUserName = selectUserSpinner.getText().toString();
        String pin = pinInputEditText.getText().toString();

        if (TextUtils.isEmpty(selectedUserName)) {
            selectUserSpinner.setError("Please select a user");
            return;
        }
        if (TextUtils.isEmpty(pin)) {
            pinInputEditText.setError("PIN is required");
            return;
        }

        User selectedUser = null;
        for (User user : userCache) {
            if (user.getName().equals(selectedUserName)) {
                selectedUser = user;
                break;
            }
        }

        if (selectedUser == null) {
            selectUserSpinner.setError("User not found");
            return;
        }

        String storedHashedPin = userPinCache.get(selectedUser.getUserId());
        String enteredHashedPin = PasswordUtility.hashPassword(pin);

        if (storedHashedPin != null && storedHashedPin.equals(enteredHashedPin)) {
            Toast.makeText(this, "Login Successful!", Toast.LENGTH_SHORT).show();
            Intent intent = new Intent(this, UserDashboard.class);
            intent.putExtra("user", selectedUser);
            startActivity(intent);
            finish();
        } else {
            pinInputEditText.setError("Incorrect PIN");
        }
    }

    private void handleFirstTimeSignIn() {
        String emailOrPhone = userEmailPhoneEditText.getText().toString().trim();
        String password = userPasswordEditText.getText().toString();
        String pin = userPinEditText.getText().toString();

        if (TextUtils.isEmpty(emailOrPhone) || TextUtils.isEmpty(password) || TextUtils.isEmpty(pin)) {
            Toast.makeText(this, "All fields are required", Toast.LENGTH_SHORT).show();
            return;
        }
        if (pin.length() != 4) {
            userPinEditText.setError("PIN must be 4 digits");
            return;
        }

        User targetUser = userCache.stream().filter(user -> user.getEmail().equalsIgnoreCase(emailOrPhone) || user.getMobile().equalsIgnoreCase(emailOrPhone)).findFirst().orElse(null);

        if (targetUser == null) {
            userEmailPhoneEditText.setError("User with this email/phone not found");
            return;
        }

        UserPassword userPassword = null;
        for (UserPassword up : userPasswordsCache) {
            if (up.getUserId().equals(targetUser.getUserId())) {
                userPassword = up;
                break;
            }
        }

        String enteredHashedPassword = PasswordUtility.hashPassword(password);

        if (userPassword != null && userPassword.getPassword().equals(enteredHashedPassword)) {
            if (userPinCache.containsKey(targetUser.getUserId())) {
                new AlertDialog.Builder(this)
                        .setTitle(R.string.update_pin_title)
                        .setMessage(R.string.update_pin_message)
                        .setPositiveButton(R.string.yes, (dialog, which) -> {
                            updatePin(targetUser, pin);
                        })
                        .setNegativeButton(R.string.no, null)
                        .show();
            } else {
                updatePin(targetUser, pin);
            }
        } else {
            userPasswordEditText.setError("Incorrect password");
        }
    }

    private void updatePin(User user, String pin) {
        String hashedPin = PasswordUtility.hashPassword(pin);
        userPinCache.put(user.getUserId(), hashedPin);
        cacheManager.saveData("user_pin_data", userPinCache);

        Toast.makeText(this, R.string.pin_updated_success, Toast.LENGTH_SHORT).show();

        Intent intent = new Intent(this, UserDashboard.class);
        intent.putExtra("user", user);
        startActivity(intent);
        finish();
    }
}
