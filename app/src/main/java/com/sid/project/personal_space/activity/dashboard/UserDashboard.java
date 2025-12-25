package com.sid.project.personal_space.activity.dashboard;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.Fragment;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.sid.project.personal_space.R;
import com.sid.project.personal_space.activity.vault.CreateVaultDocument;
import com.sid.project.personal_space.model.User;
import com.sid.project.personal_space.fragment.ProfileFragment;
import com.sid.project.personal_space.fragment.SettingsFragment;
import com.sid.project.personal_space.fragment.VaultFragment;

public class UserDashboard extends AppCompatActivity {

    private BottomNavigationView bottomNavigationView;
    private FloatingActionButton fabAddEntry, fabFilter, fabSort;
    private User user;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_user_dashboard);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.user_dashboard_layout), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        user = (User) getIntent().getSerializableExtra("user");

        initializeViews();
        activityListeners();

        // Set initial fragment
        if (savedInstanceState == null) {
            bottomNavigationView.setSelectedItemId(R.id.navigation_profile);
        }
    }

    private void initializeViews() {
        bottomNavigationView = findViewById(R.id.bottom_navigation);
        fabAddEntry = findViewById(R.id.fab_add_entry);
        fabFilter = findViewById(R.id.fab_filter);
        fabSort = findViewById(R.id.fab_sort);
    }

    private void activityListeners() {
        bottomNavigationView.setOnItemSelectedListener(item -> {
            Fragment selectedFragment = null;
            int itemId = item.getItemId();
            if (itemId == R.id.navigation_vault) {
                selectedFragment = new VaultFragment();
                fabAddEntry.setVisibility(View.VISIBLE);
                fabFilter.setVisibility(View.VISIBLE);
                fabSort.setVisibility(View.VISIBLE);
            } else if (itemId == R.id.navigation_profile) {
                selectedFragment = ProfileFragment.newInstance(user);
                fabAddEntry.setVisibility(View.GONE);
                fabFilter.setVisibility(View.GONE);
                fabSort.setVisibility(View.GONE);
            } else if (itemId == R.id.navigation_settings) {
                selectedFragment = new SettingsFragment();
                fabAddEntry.setVisibility(View.GONE);
                fabFilter.setVisibility(View.GONE);
                fabSort.setVisibility(View.GONE);
            }

            if (selectedFragment != null) {
                getSupportFragmentManager().beginTransaction()
                        .replace(R.id.fragment_container, selectedFragment)
                        .commit();
            }
            return true;
        });

        fabAddEntry.setOnClickListener(v -> {
            Intent intent = new Intent(this, CreateVaultDocument.class);
            intent.putExtra("user", user);
            startActivity(intent);
        });
    }
}
