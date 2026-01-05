package com.sid.project.personal_space.activity.dashboard;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.os.Environment;
import android.os.Handler;
import android.provider.DocumentsContract;
import android.provider.MediaStore;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.activity.OnBackPressedCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.biometric.BiometricPrompt;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.Fragment;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import com.sid.project.personal_space.R;
import com.sid.project.personal_space.WelcomeScreen;
import com.sid.project.personal_space.activity.vault.CreateVaultDocument;
import com.sid.project.personal_space.cache.CacheManager;
import com.sid.project.personal_space.fragment.ProfileFragment;
import com.sid.project.personal_space.fragment.SettingsFragment;
import com.sid.project.personal_space.fragment.VaultFragment;
import com.sid.project.personal_space.model.User;
import com.sid.project.personal_space.model.VaultDocument;
import com.sid.project.personal_space.util.GsonProvider;
import com.sid.project.personal_space.utility.CryptoUtility;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.security.SecureRandom;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.UUID;
import java.util.concurrent.Executor;

public class UserDashboard extends AppCompatActivity implements VaultFragment.SelectionListener {

    private BottomNavigationView bottomNavigationView;
    private FloatingActionButton fabAddEntry;
    private FloatingActionButton fabImportEntry;
    private FloatingActionButton fabExportEntry;
    private FloatingActionButton fabDeleteEntry;
    private User user;
    private CacheManager cacheManager;
    private ActivityResultLauncher<Intent> filePickerLauncher;
    private Uri selectedFileUri;
    private TextView selectedFilePathTextView;
    private boolean doubleBackToExitPressedOnce = false;


    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
//        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_user_dashboard);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.user_dashboard_layout), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        user = (User) getIntent().getSerializableExtra("user");
        cacheManager = new CacheManager(this);
        List<User> userCaches = cacheManager.getData("user_data", new TypeToken<List<User>>() {}.getType());
        user = userCaches.stream().filter(x -> x.getUserId().equals(user.getUserId())).findFirst().orElse(null);

        initializeViews();
        activityListeners();

        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (doubleBackToExitPressedOnce) {
                    Intent intent = new Intent(getApplicationContext(), WelcomeScreen.class);
                    intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                    startActivity(intent);
                    finish();
                    return;
                }

                doubleBackToExitPressedOnce = true;
                Toast.makeText(UserDashboard.this, "Press back again to logout", Toast.LENGTH_SHORT).show();

                new Handler().postDelayed(() -> doubleBackToExitPressedOnce = false, 2000);
            }
        });

        filePickerLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                result -> {
                    if (result.getResultCode() == Activity.RESULT_OK && result.getData() != null) {
                        selectedFileUri = result.getData().getData();
                        if (selectedFilePathTextView != null) {
                            selectedFilePathTextView.setText(selectedFileUri.getPath());
                        }
                    }
                });

        if (savedInstanceState == null) {
            loadFragment(ProfileFragment.newInstance(user));
            bottomNavigationView.setSelectedItemId(R.id.navigation_profile);
            fabAddEntry.setVisibility(View.GONE);
            fabImportEntry.setVisibility(View.GONE);
            fabExportEntry.setVisibility(View.GONE);
            fabDeleteEntry.setVisibility(View.GONE);
        }
    }

    private void initializeViews() {
        bottomNavigationView = findViewById(R.id.bottom_navigation);
        fabAddEntry = findViewById(R.id.fab_add_entry);
        fabImportEntry = findViewById(R.id.fab_import_entry);
        fabExportEntry = findViewById(R.id.fab_export_entry);
        fabDeleteEntry = findViewById(R.id.fab_delete_entry);
    }

    private void activityListeners() {
        bottomNavigationView.setOnItemSelectedListener(item -> {
            Fragment selectedFragment = null;
            int itemId = item.getItemId();
            if (itemId == R.id.navigation_vault) {
                selectedFragment = VaultFragment.newInstance(user);
                fabAddEntry.setVisibility(View.VISIBLE);
                fabImportEntry.setVisibility(View.VISIBLE);
                fabExportEntry.setVisibility(View.VISIBLE);
                fabDeleteEntry.setVisibility(View.GONE);
            } else if (itemId == R.id.navigation_profile) {
                selectedFragment = ProfileFragment.newInstance(user);
                fabAddEntry.setVisibility(View.GONE);
                fabImportEntry.setVisibility(View.GONE);
                fabExportEntry.setVisibility(View.GONE);
                fabDeleteEntry.setVisibility(View.GONE);
            } else if (itemId == R.id.navigation_settings) {
                selectedFragment = SettingsFragment.newInstance(user);
                fabAddEntry.setVisibility(View.GONE);
                fabImportEntry.setVisibility(View.GONE);
                fabExportEntry.setVisibility(View.GONE);
                fabDeleteEntry.setVisibility(View.GONE);
            }

            if (selectedFragment != null) {
                loadFragment(selectedFragment);
            }
            return true;
        });

        fabAddEntry.setOnClickListener(v -> {
            Intent intent = new Intent(this, CreateVaultDocument.class);
            intent.putExtra("user", user);
            startActivity(intent);
        });

        fabImportEntry.setOnClickListener(v -> showImportDialog());

        fabExportEntry.setOnClickListener(v -> showExportDialog());

        fabDeleteEntry.setOnClickListener(v -> showDeleteBiometricPrompt());
    }

    private void loadFragment(Fragment fragment) {
        getSupportFragmentManager().beginTransaction()
                .replace(R.id.fragment_container, fragment)
                .commit();
    }

    private void openFilePicker() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("*/*");
        filePickerLauncher.launch(intent);
    }

    private void showImportDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        LayoutInflater inflater = this.getLayoutInflater();
        View dialogView = inflater.inflate(R.layout.dialog_import_file, null);
        builder.setView(dialogView);

        final TextInputEditText keyInput = dialogView.findViewById(R.id.decryption_key_edit_text);
        selectedFilePathTextView = dialogView.findViewById(R.id.selected_file_path);

        selectedFileUri = null;
        selectedFilePathTextView.setText("No file selected");

        final AlertDialog dialog = builder.create();

        dialogView.findViewById(R.id.select_file_button).setOnClickListener(v -> openFilePicker());

        dialogView.findViewById(R.id.import_button).setOnClickListener(v -> {
            String key = keyInput.getText().toString();
            if (selectedFileUri == null) {
                Toast.makeText(this, "Please select a file first.", Toast.LENGTH_SHORT).show();
                return;
            }

            try {
                String fileContent = readFileContent(selectedFileUri);
                importDocuments(key, fileContent);
                dialog.dismiss();
            } catch (IOException e) {
                e.printStackTrace();
                Toast.makeText(this, "Failed to read file", Toast.LENGTH_SHORT).show();
            }
        });

        dialogView.findViewById(R.id.cancel_button).setOnClickListener(v -> dialog.dismiss());

        dialog.show();
    }

    private String readFileContent(Uri uri) throws IOException {
        StringBuilder stringBuilder = new StringBuilder();
        try (InputStream inputStream = getContentResolver().openInputStream(uri);
             BufferedReader reader = new BufferedReader(new InputStreamReader(inputStream))) {
            String line;
            while ((line = reader.readLine()) != null) {
                stringBuilder.append(line);
            }
        }
        return stringBuilder.toString();
    }

    private void importDocuments(String key, String fileContent) {
        if (key.isEmpty() || fileContent.isEmpty()) {
            Toast.makeText(this, "Key and file content cannot be empty", Toast.LENGTH_SHORT).show();
            return;
        }

        try {
            String decryptedJson = CryptoUtility.decryptImport(fileContent, key);
            Gson gson = GsonProvider.getInstance();
            if (decryptedJson.trim().startsWith("[")) {
                List<VaultDocument> importedDocuments = gson.fromJson(decryptedJson, new TypeToken<List<VaultDocument>>() {}.getType());
                saveDocuments(importedDocuments);
            } else {
                VaultDocument importedDocument = gson.fromJson(decryptedJson, VaultDocument.class);
                List<VaultDocument> importedDocuments = new ArrayList<>();
                if (importedDocument != null) {
                    importedDocuments.add(importedDocument);
                }
                saveDocuments(importedDocuments);
            }

            if (selectedFileUri != null) {
                try {
                    if (DocumentsContract.deleteDocument(getContentResolver(), selectedFileUri)) {
                        Toast.makeText(this, "Imported file deleted.", Toast.LENGTH_SHORT).show();
                    } else {
                        Toast.makeText(this, "Failed to delete imported file.", Toast.LENGTH_SHORT).show();
                    }
                } catch (Exception e) {
                    e.printStackTrace();
                    Toast.makeText(this, "Failed to delete imported file.", Toast.LENGTH_SHORT).show();
                }
            }

        } catch (Exception e) {
            e.printStackTrace();
            Toast.makeText(this, "Import failed. Check the key and file content.", Toast.LENGTH_LONG).show();
        }
    }

    private void saveDocuments(List<VaultDocument> documents) throws Exception {
        if (documents != null && !documents.isEmpty()) {
            List<String> encryptedDocs = cacheManager.getData("vault_documents", new TypeToken<List<String>>() {}.getType());
            if (encryptedDocs == null) {
                encryptedDocs = new ArrayList<>();
            }

            for (VaultDocument doc : documents) {
                doc.setDocId("DOC_"+UUID.randomUUID().toString());
                doc.setUserId(user.getUserId());
                doc.setDateOfModification(new Date());
                String updatedJsonDoc = GsonProvider.getInstance().toJson(doc);
                String encryptedDoc = CryptoUtility.encrypt(updatedJsonDoc, user.getUserId());
                encryptedDocs.add(encryptedDoc);
            }

            cacheManager.saveData("vault_documents", encryptedDocs);

            Fragment currentFragment = getSupportFragmentManager().findFragmentById(R.id.fragment_container);
            if (currentFragment instanceof VaultFragment) {
                ((VaultFragment) currentFragment).refreshVaultData();
            }
            Toast.makeText(this, "Documents imported successfully", Toast.LENGTH_SHORT).show();
        }
    }

    private void showExportDialog() {
        Fragment currentFragment = getSupportFragmentManager().findFragmentById(R.id.fragment_container);
        if (!(currentFragment instanceof VaultFragment)) return;

        VaultFragment vaultFragment = (VaultFragment) currentFragment;
        List<VaultDocument> selectedDocuments = vaultFragment.getSelectedDocuments();

        if (selectedDocuments.isEmpty()) {
            Toast.makeText(this, "No documents selected for export.", Toast.LENGTH_SHORT).show();
            return;
        }

        Executor executor = ContextCompat.getMainExecutor(this);
        BiometricPrompt biometricPrompt = new BiometricPrompt(this, executor, new BiometricPrompt.AuthenticationCallback() {
            @Override
            public void onAuthenticationSucceeded(@NonNull BiometricPrompt.AuthenticationResult result) {
                super.onAuthenticationSucceeded(result);
                String key = generateRandomKey();
                String jsonToEncrypt = GsonProvider.getInstance().toJson(selectedDocuments);

                try {
                    String encryptedData = CryptoUtility.encryptExport(jsonToEncrypt, key);
                    saveFileToDownloads(encryptedData, key, String.valueOf(selectedDocuments.size()));
                } catch (Exception e) {
                    e.printStackTrace();
                    Toast.makeText(UserDashboard.this, "Export failed.", Toast.LENGTH_SHORT).show();
                }
                vaultFragment.clearSelection();
            }
        });

        BiometricPrompt.PromptInfo promptInfo = new BiometricPrompt.PromptInfo.Builder()
                .setTitle(getString(R.string.biometric_title))
                .setSubtitle("Authenticate to export documents")
                .setNegativeButtonText(getString(R.string.cancel))
                .build();
        biometricPrompt.authenticate(promptInfo);
    }

    private void saveFileToDownloads(String data, String key, String numberOfFiles) {
        SimpleDateFormat sdf = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault());
        String fileName = "vault_export_" + numberOfFiles + "_docs_" + sdf.format(new Date()) + ".txt";

        Uri fileUri;

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                ContentValues values = new ContentValues();
                values.put(MediaStore.MediaColumns.DISPLAY_NAME, fileName);
                values.put(MediaStore.MediaColumns.MIME_TYPE, "text/plain");
                values.put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/PersonalSpace");

                fileUri = getContentResolver().insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values);
                if (fileUri == null) {
                    throw new IOException("Failed to create new MediaStore record.");
                }
                try (OutputStream outputStream = getContentResolver().openOutputStream(fileUri)) {
                    if (outputStream == null) {
                        throw new IOException("Failed to open output stream.");
                    }
                    outputStream.write(data.getBytes());
                }
            } else {
                File downloadsDir = new File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), "PersonalSpace");
                if (!downloadsDir.exists()) {
                    downloadsDir.mkdirs();
                }
                File file = new File(downloadsDir, fileName);
                try (FileOutputStream fos = new FileOutputStream(file)) {
                    fos.write(data.getBytes());
                }
                fileUri = FileProvider.getUriForFile(this, getApplicationContext().getPackageName() + ".provider", file);
            }

            showExportSuccessDialog(key, fileUri, fileName);

        } catch (IOException e) {
            e.printStackTrace();
            Toast.makeText(this, "Failed to save file.", Toast.LENGTH_SHORT).show();
        }
    }

    private void showExportSuccessDialog(String key, Uri fileUri, String fileName) {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        LayoutInflater inflater = this.getLayoutInflater();
        View dialogView = inflater.inflate(R.layout.dialog_export, null);
        builder.setView(dialogView)
                .setCancelable(false); // Prevent dismissing on outside touch

        TextView exportKeyTextView = dialogView.findViewById(R.id.export_key_textview);
        TextView exportPathTextView = dialogView.findViewById(R.id.export_path_textview);
        Button copyKeyButton = dialogView.findViewById(R.id.copy_key_button);
        Button goToFleButton = dialogView.findViewById(R.id.go_to_file_button);
        TextView timerTextView = dialogView.findViewById(R.id.timer_textview);
        Button okButton = dialogView.findViewById(R.id.ok_button);

        exportKeyTextView.setText(key);
        exportPathTextView.setText("File saved to: Downloads/PersonalSpace/"+fileName);

        final AlertDialog dialog = builder.create();

        copyKeyButton.setOnClickListener(v -> {
            ClipboardManager clipboard = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
            ClipData clip = ClipData.newPlainText("Export Key", key);
            clipboard.setPrimaryClip(clip);
            Toast.makeText(this, "Key copied to clipboard", Toast.LENGTH_SHORT).show();
        });

        goToFleButton.setOnClickListener(v -> {
            Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
            intent.setDataAndType(fileUri, "*/*");
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            if (intent.resolveActivity(getPackageManager()) != null) {
                startActivity(intent);
            } else {
                Toast.makeText(this, "No file manager found to handle this action", Toast.LENGTH_SHORT).show();
            }
//            dialog.dismiss();
        });

        timerTextView.setVisibility(View.VISIBLE);
        okButton.setVisibility(View.VISIBLE);

        new CountDownTimer(3000, 1000) {
            public void onTick(long millisUntilFinished) {
                timerTextView.setText("Please wait: " + millisUntilFinished / 1000);
            }

            public void onFinish() {
                timerTextView.setVisibility(View.GONE);
                okButton.setEnabled(true);
            }
        }.start();

        okButton.setOnClickListener(v -> dialog.dismiss());

        dialog.show();
    }

    private String generateRandomKey() {
        SecureRandom random = new SecureRandom();
        int num = random.nextInt(999999);
        return String.format(Locale.US, "%06d", num);
    }

    @Override
    public void onSelectionChanged(int selectionCount) {
        if (selectionCount > 0) {
            fabImportEntry.setVisibility(View.INVISIBLE);
            fabDeleteEntry.setVisibility(View.VISIBLE);
        } else {
            fabImportEntry.setVisibility(View.VISIBLE);
            fabDeleteEntry.setVisibility(View.GONE);
        }
    }

    private void showDeleteBiometricPrompt() {
        Executor executor = ContextCompat.getMainExecutor(this);
        BiometricPrompt biometricPrompt = new BiometricPrompt(this, executor, new BiometricPrompt.AuthenticationCallback() {
            @Override
            public void onAuthenticationSucceeded(@NonNull BiometricPrompt.AuthenticationResult result) {
                super.onAuthenticationSucceeded(result);
                deleteSelectedDocuments();
            }
        });

        BiometricPrompt.PromptInfo promptInfo = new BiometricPrompt.PromptInfo.Builder()
                .setTitle(getString(R.string.biometric_title))
                .setSubtitle(getString(R.string.delete_confirmation_message))
                .setNegativeButtonText(getString(R.string.cancel))
                .build();
        biometricPrompt.authenticate(promptInfo);
    }

    private void deleteSelectedDocuments() {
        Fragment currentFragment = getSupportFragmentManager().findFragmentById(R.id.fragment_container);
        if (currentFragment instanceof VaultFragment) {
            ((VaultFragment) currentFragment).deleteSelectedDocuments();
        }
    }
}
