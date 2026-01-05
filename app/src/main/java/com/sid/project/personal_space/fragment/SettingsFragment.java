package com.sid.project.personal_space.fragment;

import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.biometric.BiometricPrompt;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import com.sid.project.personal_space.R;
import com.sid.project.personal_space.WelcomeScreen;
import com.sid.project.personal_space.cache.CacheManager;
import com.sid.project.personal_space.model.User;
import com.sid.project.personal_space.model.UserPassword;
import com.sid.project.personal_space.model.VaultDocument;
import com.sid.project.personal_space.util.GsonProvider;
import com.sid.project.personal_space.utility.CryptoUtility;
import com.sid.project.personal_space.utility.PasswordUtility;

import java.util.List;
import java.util.Map;
import java.util.concurrent.Executor;

public class SettingsFragment extends Fragment {

    private CacheManager cacheManager;
    private User currentUser;
    private Executor executor;
    private BiometricPrompt biometricPrompt;
    private static final String ARG_USER = "user";

    public SettingsFragment() {
        // Required empty public constructor
    }

    public static SettingsFragment newInstance(User user) {
        SettingsFragment fragment = new SettingsFragment();
        Bundle args = new Bundle();
        args.putSerializable(ARG_USER, user);
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (getActivity() != null) {
            cacheManager = new CacheManager(getActivity());
        }
        loadCurrentUser();
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_settings, container, false);

        Button resetPinButton = view.findViewById(R.id.reset_pin_button);
        Button resetPasswordButton = view.findViewById(R.id.reset_password_button);
        Button logoutButton = view.findViewById(R.id.logout_button);
        Button signOutButton = view.findViewById(R.id.sign_out_button);
        Button deleteAccountButton = view.findViewById(R.id.delete_account_button);

        resetPinButton.setOnClickListener(v -> showResetPinDialog());
        resetPasswordButton.setOnClickListener(v -> showResetPasswordDialog());
        logoutButton.setOnClickListener(v -> logout());
        signOutButton.setOnClickListener(v -> showSignOutConfirmation());
        deleteAccountButton.setOnClickListener(v -> showDeleteAccountConfirmation());

        return view;
    }

    private void loadCurrentUser() {
        currentUser = (User) getArguments().getSerializable(ARG_USER);
    }

    private void showResetPinDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(getContext(), R.style.CustomAlertDialog);
        View dialogView = getLayoutInflater().inflate(R.layout.dialog_reset_pin, null);
        builder.setView(dialogView);

        final EditText pinInput = dialogView.findViewById(R.id.pin_edit_text);
        Button okButton = dialogView.findViewById(R.id.ok_button);
        Button cancelButton = dialogView.findViewById(R.id.cancel_button);

        final AlertDialog dialog = builder.create();

        okButton.setOnClickListener(v -> {
            String newPin = pinInput.getText().toString();
            if (newPin.length() == 4 && TextUtils.isDigitsOnly(newPin)) {
                authenticateAndPerformAction("reset_pin", newPin);
                dialog.dismiss();
            } else {
                Toast.makeText(getContext(), "PIN must be 4 digits", Toast.LENGTH_SHORT).show();
            }
        });

        cancelButton.setOnClickListener(v -> dialog.dismiss());

        dialog.show();
    }

    private void showResetPasswordDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(getContext(), R.style.CustomAlertDialog);
        View dialogView = getLayoutInflater().inflate(R.layout.dialog_reset_password, null);
        builder.setView(dialogView);

        final EditText newPassword = dialogView.findViewById(R.id.new_password_edit_text);
        final EditText confirmPassword = dialogView.findViewById(R.id.confirm_password_edit_text);
        Button okButton = dialogView.findViewById(R.id.ok_button);
        Button cancelButton = dialogView.findViewById(R.id.cancel_button);

        final AlertDialog dialog = builder.create();

        okButton.setOnClickListener(v -> {
            String newPass = newPassword.getText().toString();
            String confirmPass = confirmPassword.getText().toString();

            if (TextUtils.isEmpty(newPass) || TextUtils.isEmpty(confirmPass)){
                Toast.makeText(getContext(), "Password cannot be empty", Toast.LENGTH_SHORT).show();
                return;
            }

            if (newPass.equals(confirmPass)) {
                authenticateAndPerformAction("reset_password", newPass);
                dialog.dismiss();
            } else {
                Toast.makeText(getContext(), "Passwords do not match", Toast.LENGTH_SHORT).show();
            }
        });

        cancelButton.setOnClickListener(v -> dialog.dismiss());

        dialog.show();
    }

    private void logout() {
        Intent intent = new Intent(getActivity(), WelcomeScreen.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        getActivity().finish();
    }

    private void showSignOutConfirmation() {
        new AlertDialog.Builder(getContext(), R.style.CustomAlertDialog)
                .setTitle("Sign Out")
                .setMessage("On sign out, you will lose your current PIN. Upon re-signin, you will need to create a new PIN. Your stored documents and data will be safe. Are you sure you want to sign out?")
                .setPositiveButton("Sign Out", (dialog, which) -> {
                    authenticateAndPerformAction("sign_out", null);
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void showDeleteAccountConfirmation() {
        new AlertDialog.Builder(getContext(), R.style.CustomAlertDialog)
                .setTitle("Delete Account")
                .setMessage("This action is irreversible. All your account-related details and stored documents will be permanently deleted. You are advised to export your documents first as a backup and note down the Decryption Key. Are you sure you want to delete your account?")
                .setPositiveButton("Delete", (dialog, which) -> {
                    authenticateAndPerformAction("delete_account", null);
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void authenticateAndPerformAction(String action, @Nullable String data) {
        executor = ContextCompat.getMainExecutor(getContext());
        biometricPrompt = new BiometricPrompt(this, executor, new BiometricPrompt.AuthenticationCallback() {
            @Override
            public void onAuthenticationSucceeded(@NonNull BiometricPrompt.AuthenticationResult result) {
                super.onAuthenticationSucceeded(result);
                switch (action) {
                    case "reset_pin":
                        resetPin(data);
                        break;
                    case "reset_password":
                        resetPassword(data);
                        break;
                    case "sign_out":
                        signOut();
                        break;
                    case "delete_account":
                        deleteAccount();
                        break;
                }
            }
        });

        BiometricPrompt.PromptInfo.Builder promptInfoBuilder = new BiometricPrompt.PromptInfo.Builder()
                .setTitle(getString(R.string.biometric_title))
                .setNegativeButtonText(getString(R.string.cancel));

        switch (action) {
            case "reset_pin":
                promptInfoBuilder.setSubtitle("Authenticate to reset your PIN");
                break;
            case "reset_password":
                promptInfoBuilder.setSubtitle("Authenticate to reset your password");
                break;
            case "sign_out":
                promptInfoBuilder.setSubtitle("Authenticate to sign out");
                break;
            case "delete_account":
                promptInfoBuilder.setSubtitle("Authenticate to delete your account");
                break;
        }

        biometricPrompt.authenticate(promptInfoBuilder.build());
    }

    private void resetPin(String newPin) {
        String hashedPin = PasswordUtility.hashPassword(newPin);
        Map<String, String> userPinCache = cacheManager.getData("user_pin_data", new TypeToken<Map<String, String>>() {}.getType());
        userPinCache.put(currentUser.getUserId(), hashedPin);
        cacheManager.saveData("user_pin_data", userPinCache);
        Toast.makeText(getContext(), "PIN reset successfully", Toast.LENGTH_SHORT).show();
        logout();
    }

    private void resetPassword(String newPassword) {
        List<UserPassword> userPasswordCache = cacheManager.getData("user_password_data", new TypeToken<List<UserPassword>>() {}.getType());
        if (userPasswordCache != null) {
            for (UserPassword userPassword : userPasswordCache) {
                if (userPassword.getUserId().equals(currentUser.getUserId())) {
                    userPassword.setPassword(PasswordUtility.hashPassword(newPassword));
                    break;
                }
            }
            cacheManager.saveData("user_password_data", userPasswordCache);
            Toast.makeText(getContext(), "Password reset successfully", Toast.LENGTH_SHORT).show();
        }
        logout();
    }

    private void signOut() {
        Map<String, String> userPinCache = cacheManager.getData("user_pin_data", new TypeToken<Map<String, String>>() {}.getType());
        userPinCache.remove(currentUser.getUserId());
        cacheManager.saveData("user_pin_data", userPinCache);
        logout();
    }

    private void deleteAccount() {
        // Remove user from users list
        List<User> users = cacheManager.getData("user_data", new TypeToken<List<User>>() {}.getType());
        if (users != null) {
            users.removeIf(user -> user.getUserId().equals(currentUser.getUserId()));
            cacheManager.saveData("user_data", users);
        }

        // Remove user-password from user-password list
        List<UserPassword> userPasswordCache = cacheManager.getData("user_password_data", new TypeToken<List<UserPassword>>() {}.getType());
        if (userPasswordCache != null) {
            userPasswordCache.removeIf(userPassword -> userPassword.getUserId().equals(currentUser.getUserId()));
            cacheManager.saveData("user_password_data", users);
        }

        // Remove user-email from user-email list
        List<String> userEmailCache = cacheManager.getData("users_email_cache", new TypeToken<List<String>>() {}.getType());
        if (userEmailCache != null) {
            userEmailCache.removeIf(email -> email.equals(currentUser.getEmail()));
            cacheManager.saveData("users_email_cache", userEmailCache);
        }

        // Remove user's PIN
        Map<String, String> userPinCache = cacheManager.getData("user_pin_data", new TypeToken<Map<String, String>>() {}.getType());
        userPinCache.remove(currentUser.getUserId());
        cacheManager.saveData("user_pin_data", userPinCache);

        // Remove user's documents
        List<String> encryptedDocs = cacheManager.getData("vault_documents", new TypeToken<List<String>>() {}.getType());
        if (encryptedDocs != null) {
            encryptedDocs.removeIf(encryptedDoc -> {
                try {
                    String jsonDoc = CryptoUtility.decrypt(encryptedDoc, currentUser.getUserId());
                    VaultDocument doc = GsonProvider.getInstance().fromJson(jsonDoc, VaultDocument.class);
                    return doc != null && doc.getUserId().equals(currentUser.getUserId());
                } catch (Exception e) {
                    return false;
                }
            });
            cacheManager.saveData("vault_documents", encryptedDocs);
        }


        Toast.makeText(getContext(), "Account deleted successfully", Toast.LENGTH_SHORT).show();
        logout();
    }
}
