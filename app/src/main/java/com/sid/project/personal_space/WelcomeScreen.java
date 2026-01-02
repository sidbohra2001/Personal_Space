package com.sid.project.personal_space;

import android.app.AlertDialog;
import android.content.Intent;
import android.content.res.Resources;
import android.os.Bundle;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.widget.LinearLayout;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textview.MaterialTextView;
import com.sid.project.personal_space.activity.createaccount.CreateAccountPage;
import com.sid.project.personal_space.activity.login.LoginPage;
import com.sid.project.personal_space.animate.ButtonAnimations;
import com.sid.project.personal_space.cache.CacheManager;

public class WelcomeScreen extends AppCompatActivity {

    private MaterialButton logInButton, createAccountButton, clearAllDataButton;
    private CacheManager cacheManager;
    private LinearLayout welcomeScreenLogo;
    private MaterialTextView welcomeText, welcomeScreenAppName;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
//        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_welcome_screen);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        initializeResources();
        assignListeners();
        animateWelcomeScreen();

        if(savedInstanceState == null){
            new AlertDialog.Builder(this, R.style.CustomAlertDialog)
                    .setTitle("Data Warning")
                    .setMessage(R.string.welcome_screen_data_warning)
                    .setPositiveButton(android.R.string.ok, (dialog, which) -> dialog.dismiss())
                    .show();
        }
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

        welcomeScreenLogo = findViewById(R.id.welcome_screen_logo);
        welcomeText = findViewById(R.id.welcome_text);
        welcomeScreenAppName = findViewById(R.id.welcome_screen_app_name);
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

    private void animateWelcomeScreen() {
        welcomeScreenLogo.animate().alpha(1f).translationY(0).setDuration(500).setInterpolator(new AccelerateDecelerateInterpolator()).setStartDelay(200).start();
        welcomeText.animate().alpha(1f).translationY(0).setDuration(500).setInterpolator(new AccelerateDecelerateInterpolator()).setStartDelay(400).start();
        welcomeScreenAppName.animate().alpha(1f).translationY(0).setDuration(500).setInterpolator(new AccelerateDecelerateInterpolator()).setStartDelay(600).start();
        logInButton.animate().alpha(1f).translationY(0).setDuration(500).setInterpolator(new AccelerateDecelerateInterpolator()).setStartDelay(800).start();
        createAccountButton.animate().alpha(1f).translationY(0).setDuration(500).setInterpolator(new AccelerateDecelerateInterpolator()).setStartDelay(1000).start();
    }
}
