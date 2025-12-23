package com.sid.project.personal_space;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.button.MaterialButton;
import com.sid.project.personal_space.activity.createaccount.CreateAccountPage;
import com.sid.project.personal_space.activity.login.LoginPage;
import com.sid.project.personal_space.animate.ButtonAnimations;
import com.sid.project.personal_space.cache.CacheManager;

public class WelcomeScreen extends AppCompatActivity {

    private MaterialButton logInButton, createAccountButton, clearAllDataButton;
    private CacheManager cacheManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_welcome_screen);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        initializeResources();
        assignListeners();
    }

    // ================================================ OVERRIDDEN METHODS =========================================================

    @Override
    protected void onStart() {
        super.onStart();
    }

    @Override
    protected void onStop() {
        super.onStop();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
    }

    @Override
    protected void onPause() {
        super.onPause();
    }

    @Override
    protected void onResume() {
        super.onResume();
    }

    // ================================================ USER DEFINED METHODS =========================================================

    private void initializeResources() {
        cacheManager = new CacheManager(this);

        logInButton = findViewById(R.id.welcome_screen_log_in);
        createAccountButton = findViewById(R.id.welcome_screen_create_account);
        clearAllDataButton = findViewById(R.id.clear_all_data_button);
    }

    private void assignListeners() {
        logInButton.setOnClickListener(v -> {
            ButtonAnimations.animateButtonClick(v);
            Intent intent = new Intent(this, LoginPage.class);
            startActivity(intent);
        });
        createAccountButton.setOnClickListener(v -> {
            ButtonAnimations.animateButtonClick(v);
            Intent intent = new Intent(this, CreateAccountPage.class);
            startActivity(intent);
        });
        clearAllDataButton.setOnClickListener(v -> {
            cacheManager.clearAll();
            Toast.makeText(this, "All data cleared", Toast.LENGTH_SHORT).show();
        });
    }
}
