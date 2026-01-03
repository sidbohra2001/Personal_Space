package com.sid.project.personal_space.activity.createaccount;

import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.gson.reflect.TypeToken;
import com.sid.project.personal_space.R;
import com.sid.project.personal_space.WelcomeScreen;
import com.sid.project.personal_space.cache.CacheManager;
import com.sid.project.personal_space.model.User;
import com.sid.project.personal_space.model.UserPassword;
import com.sid.project.personal_space.utility.PasswordUtility;

import java.text.SimpleDateFormat;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

public class CreateAccountPage extends AppCompatActivity {

    private TextInputEditText usernameEditText, emailEditText, mobileEditText, dobEditText, passwordEditText, confirmPasswordEditText;
    private MaterialButton createAccountButton;
    private CacheManager cacheManager;
    private Calendar selectedDate;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
//        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_create_account_page);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.create_account_layout), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        initializeResources();
        activityListeners();
    }


    // =================================== USER CREATED METHODS ======================================
    private void initializeResources() {

        cacheManager = new CacheManager(CreateAccountPage.this);

        usernameEditText = findViewById(R.id.username_edit_text);
        emailEditText = findViewById(R.id.email_edit_text);
        mobileEditText = findViewById(R.id.mobile_edit_text);
        dobEditText = findViewById(R.id.dob_edit_text);
        passwordEditText = findViewById(R.id.password_edit_text);
        confirmPasswordEditText = findViewById(R.id.confirm_password_edit_text);
        createAccountButton = findViewById(R.id.create_account_button);
    }

    private void activityListeners() {
        dobEditText.setOnClickListener(v -> {
            final Calendar calendar = Calendar.getInstance();
            int year = calendar.get(Calendar.YEAR);
            int month = calendar.get(Calendar.MONTH);
            int day = calendar.get(Calendar.DAY_OF_MONTH);

            DatePickerDialog datePickerDialog = new DatePickerDialog(
                    CreateAccountPage.this,
                    (view, year1, monthOfYear, dayOfMonth) -> {
                        selectedDate = Calendar.getInstance();
                        selectedDate.set(year1, monthOfYear, dayOfMonth);
                        SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy", Locale.US);
                        dobEditText.setText(sdf.format(selectedDate.getTime()));
                    },
                    year, month, day);
            datePickerDialog.show();
        });

        createAccountButton.setOnClickListener(v -> {
            String username = usernameEditText.getText().toString().trim();
            String email = emailEditText.getText().toString().trim();
            String mobile = mobileEditText.getText().toString().trim();
            String dob = dobEditText.getText().toString().trim();
            String password = passwordEditText.getText().toString();
            String confirmPassword = confirmPasswordEditText.getText().toString();

            if (TextUtils.isEmpty(username)) {
                usernameEditText.setError("Username is required");
                usernameEditText.requestFocus();
                return;
            }

            if (TextUtils.isEmpty(email)) {
                emailEditText.setError("Email is required");
                emailEditText.requestFocus();
                return;
            }

            if(!email.matches("[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\\.[a-zA-Z]{2,}")) {
                emailEditText.setError("Email should follow format xyx@yyy.zzz");
                emailEditText.requestFocus();
                return;
            }

            if (TextUtils.isEmpty(mobile)) {
                mobileEditText.setError("Mobile number is required");
                mobileEditText.requestFocus();
                return;
            }

            if(!mobile.matches("\\d{10}")) {
                mobileEditText.setError("Mobile number should be 10 digits");
                mobileEditText.requestFocus();
                return;
            }

            if (TextUtils.isEmpty(dob)) {
                dobEditText.setError("Date of Birth is required");
                dobEditText.requestFocus();
                return;
            }

            if (!PasswordUtility.isValidPassword(password)) {
                passwordEditText.setError("Password must be at least 8 characters long and contain at least one uppercase letter, one lowercase letter, one number, and one special character (#,$,!,@)");
                passwordEditText.requestFocus();
                return;
            }

            if (TextUtils.isEmpty(confirmPassword)) {
                confirmPasswordEditText.setError("Please confirm your password");
                confirmPasswordEditText.requestFocus();
                return;
            }

            if (!password.equals(confirmPassword)) {
                confirmPasswordEditText.setError("Passwords do not match");
                confirmPasswordEditText.requestFocus();
                return;
            }

            List<String> userEmailsCache = cacheManager.getData("users_email_cache", new TypeToken<List<String>>() {
            }.getType());
            if (null != userEmailsCache && userEmailsCache.contains(email)) {
                emailEditText.setError("Email already exists");
                emailEditText.requestFocus();
                return;
            }

            if(!isValidDate(dob)) {
                dobEditText.setError("DOB format should be: dd/MM/yyyy");
                dobEditText.requestFocus();
                return;
            }

            if(LocalDate.parse(dob, DateTimeFormatter.ofPattern("dd/MM/yyyy")).isAfter(LocalDate.now().minusYears(18))) {
                Toast.makeText(this, "You must be 18+ to use this app", Toast.LENGTH_SHORT).show();
                dobEditText.requestFocus();
                return;
            }

            new AlertDialog.Builder(this)
                    .setTitle("Confirm Account Creation")
                    .setMessage("Username: " + username + "\nEmail: " + email + "\nMobile: " + mobile + "\nDOB: "+dob)
                    .setPositiveButton("CONFIRM", (dialog, which) -> {
                        User user = new User("USER_"+UUID.randomUUID().toString(), username, email, mobile, selectedDate.getTime());
                        UserPassword userPassword = new UserPassword(user.getUserId(), PasswordUtility.hashPassword(password));

                        List<User> userCache = cacheManager.getData("user_data", new TypeToken<List<User>>() {
                        }.getType());
                        if (null == userCache) userCache = new ArrayList<>();
                        userCache.add(user);

                        List<UserPassword> userPasswordsCache = cacheManager.getData("user_password_data", new TypeToken<List<UserPassword>>() {
                        }.getType());
                        if (null == userPasswordsCache) userPasswordsCache = new ArrayList<>();
                        userPasswordsCache.add(userPassword);

                        List<String> userEmailListCache = cacheManager.getData("users_email_cache", new TypeToken<List<String>>() {
                        }.getType());
                        if (null == userEmailListCache) userEmailListCache = new ArrayList<>();
                        userEmailListCache.add(email);

                        cacheManager.saveData("users_email_cache", userEmailListCache);
                        cacheManager.saveData("user_password_data", userPasswordsCache);
                        cacheManager.saveData("user_data", userCache);

                        Toast.makeText(this, "Account Created for " + username, Toast.LENGTH_SHORT).show();

                        Intent intent = new Intent(this, WelcomeScreen.class);
                        startActivity(intent);
                    })
                    .setNegativeButton("Cancel", null)
                    .show();

        });
    }

    private boolean isValidDate(String dateStr) {
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd/MM/yyyy", Locale.US);
        try {
            LocalDate.parse(dateStr, formatter);
            return true;
        } catch (java.time.format.DateTimeParseException e) {
            return false;
        }
    }
}
