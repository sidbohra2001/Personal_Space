package com.sid.project.personal_space.activity.vault;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.os.Environment;
import android.provider.DocumentsContract;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.biometric.BiometricPrompt;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import com.sid.project.personal_space.R;
import com.sid.project.personal_space.activity.dashboard.UserDashboard;
import com.sid.project.personal_space.adapter.VaultViewAdapter;
import com.sid.project.personal_space.cache.CacheManager;
import com.sid.project.personal_space.model.User;
import com.sid.project.personal_space.model.VaultDocument;
import com.sid.project.personal_space.util.GsonProvider;
import com.sid.project.personal_space.utility.CryptoUtility;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.security.SecureRandom;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.Executor;

public class ViewVaultDocument extends AppCompatActivity {

    private VaultDocument document;
    private User currentUser;
    private CacheManager cacheManager;
    private TextView title, category, creationDate, docId;
    private RecyclerView dataTable;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
//        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_view_vault_document);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.view_vault_document), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        document = (VaultDocument) getIntent().getSerializableExtra("document");
        currentUser = (User) getIntent().getSerializableExtra("user");
        cacheManager = new CacheManager(this);

        initializeViews();
        populateUi();

        Button deleteButton = findViewById(R.id.delete_button);
        Button exportButton = findViewById(R.id.export_button);
        Button editButton = findViewById(R.id.edit_button);
        deleteButton.setOnClickListener(v -> showDeleteConfirmationDialog());
        exportButton.setOnClickListener(v -> showExportBiometricPrompt());
        editButton.setOnClickListener(v -> showEditBiometricPrompt());
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshDocumentData();
    }

    private void initializeViews() {
        title = findViewById(R.id.view_document_title);
        category = findViewById(R.id.view_document_category);
        creationDate = findViewById(R.id.view_document_creation_date);
        docId = findViewById(R.id.view_document_doc_id);
        dataTable = findViewById(R.id.document_data_recycler_view);
    }

    private void populateUi() {
        title.setText(document.getTitle());
        category.setText(document.getCategory());
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
        creationDate.setText(String.format("Created: %s", sdf.format(document.getDateOfCreation())));
        docId.setText(document.getDocId());

        dataTable.setLayoutManager(new LinearLayoutManager(this));
        VaultViewAdapter adapter = new VaultViewAdapter(this, document.getData());
        dataTable.setAdapter(adapter);
    }

    private void refreshDocumentData() {
        List<String> encryptedDocs = cacheManager.getData("vault_documents", new TypeToken<List<String>>() {}.getType());
        if (encryptedDocs == null) {
            finish(); // Document list is empty, so this doc can't exist
            return;
        }

        Gson gson = GsonProvider.getInstance();
        for (String encryptedDoc : encryptedDocs) {
            try {
                String jsonDoc = CryptoUtility.decrypt(encryptedDoc, currentUser.getUserId());
                VaultDocument doc = gson.fromJson(jsonDoc, VaultDocument.class);
                if (doc != null && doc.getDocId().equals(document.getDocId())) {
                    document = doc;
                    populateUi();
                    return;
                }
            } catch (Exception e) {
                // Ignore decryption errors for other users
            }
        }
        // If we get here, the document was not found (likely deleted)
        finish();
    }

    private void showDeleteConfirmationDialog() {
        new AlertDialog.Builder(this)
                .setTitle(R.string.delete_confirmation_title)
                .setMessage(R.string.delete_confirmation_message)
                .setPositiveButton(R.string.yes, (dialog, which) -> {
                    showDeleteBiometricPrompt();
                })
                .setNegativeButton(R.string.no, null)
                .show();
    }

    private void showDeleteBiometricPrompt() {
        Executor executor = ContextCompat.getMainExecutor(this);
        BiometricPrompt biometricPrompt = new BiometricPrompt(this, executor, new BiometricPrompt.AuthenticationCallback() {
            @Override
            public void onAuthenticationSucceeded(@NonNull BiometricPrompt.AuthenticationResult result) {
                super.onAuthenticationSucceeded(result);
                deleteDocument();
            }
        });

        BiometricPrompt.PromptInfo promptInfo = new BiometricPrompt.PromptInfo.Builder()
                .setTitle(getString(R.string.biometric_title))
                .setSubtitle(getString(R.string.biometric_subtitle))
                .setNegativeButtonText(getString(R.string.cancel))
                .build();
        biometricPrompt.authenticate(promptInfo);
    }

    private void deleteDocument() {
        List<String> encryptedDocs = cacheManager.getData("vault_documents", new TypeToken<List<String>>() {}.getType());
        if (encryptedDocs != null) {
            encryptedDocs.removeIf(encryptedDoc -> {
                try {
                    String jsonDoc = CryptoUtility.decrypt(encryptedDoc, currentUser.getUserId());
                    VaultDocument doc = GsonProvider.getInstance().fromJson(jsonDoc, VaultDocument.class);
                    return doc != null && doc.getDocId().equals(document.getDocId());
                } catch (Exception e) {
                    e.printStackTrace();
                    return false;
                }
            });
            cacheManager.saveData("vault_documents", encryptedDocs);
            Toast.makeText(this, R.string.document_deleted_success, Toast.LENGTH_SHORT).show();
            Intent intent = new Intent(this, UserDashboard.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            startActivity(intent);
            finish();
        }
    }

    private void showEditBiometricPrompt() {
        Executor executor = ContextCompat.getMainExecutor(this);
        BiometricPrompt biometricPrompt = new BiometricPrompt(this, executor, new BiometricPrompt.AuthenticationCallback() {
            @Override
            public void onAuthenticationSucceeded(@NonNull BiometricPrompt.AuthenticationResult result) {
                super.onAuthenticationSucceeded(result);
                Intent intent = new Intent(ViewVaultDocument.this, EditVaultDocument.class);
                intent.putExtra("document", document);
                intent.putExtra("user", currentUser);
                startActivity(intent);
            }
        });

        BiometricPrompt.PromptInfo promptInfo = new BiometricPrompt.PromptInfo.Builder()
                .setTitle(getString(R.string.biometric_title))
                .setSubtitle(getString(R.string.biometric_subtitle))
                .setNegativeButtonText(getString(R.string.cancel))
                .build();
        biometricPrompt.authenticate(promptInfo);
    }

    private void showExportBiometricPrompt() {
        Executor executor = ContextCompat.getMainExecutor(this);
        BiometricPrompt biometricPrompt = new BiometricPrompt(this, executor, new BiometricPrompt.AuthenticationCallback() {
            @Override
            public void onAuthenticationSucceeded(@NonNull BiometricPrompt.AuthenticationResult result) {
                super.onAuthenticationSucceeded(result);
                exportDocument();
            }
        });

        BiometricPrompt.PromptInfo promptInfo = new BiometricPrompt.PromptInfo.Builder()
                .setTitle(getString(R.string.biometric_title))
                .setSubtitle(getString(R.string.biometric_subtitle))
                .setNegativeButtonText(getString(R.string.cancel))
                .build();
        biometricPrompt.authenticate(promptInfo);
    }

    private void exportDocument() {
        String tempKey = generateTemporaryKey();
        try {
            String jsonDocument = GsonProvider.getInstance().toJson(document);
            String encryptedData = CryptoUtility.encryptExport(jsonDocument, tempKey);

            File file = saveEncryptedDataToFile(encryptedData);
            showExportDialog(tempKey, file);

        } catch (Exception e) {
            e.printStackTrace();
            Toast.makeText(this, "Error exporting document", Toast.LENGTH_SHORT).show();
        }
    }

    private String generateTemporaryKey() {
        SecureRandom random = new SecureRandom();
        int num = random.nextInt(999999);
        return String.format(Locale.US, "%06d", num);
    }

    private File saveEncryptedDataToFile(String encryptedData) throws IOException {
        SimpleDateFormat sdf = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault());
        String fileName = "vault_export_1_docs_" + sdf.format(new Date()) + ".txt";
        File dir = new File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), "PersonalSpace");
        if (!dir.exists()) {
            dir.mkdirs();
        }
        File file = new File(dir, fileName);
        try (FileOutputStream fos = new FileOutputStream(file)) {
            fos.write(encryptedData.getBytes());
        }
        file.setReadOnly();
        return file;
    }

    private void showExportDialog(String key, File file) {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        LayoutInflater inflater = this.getLayoutInflater();
        View dialogView = inflater.inflate(R.layout.dialog_export, null);
        builder.setView(dialogView)
                .setCancelable(false);

        TextView keyTextView = dialogView.findViewById(R.id.export_key_textview);
        TextView pathTextView = dialogView.findViewById(R.id.export_path_textview);
        Button copyKeyButton = dialogView.findViewById(R.id.copy_key_button);
        Button goToButton = dialogView.findViewById(R.id.go_to_file_button);
        TextView timerTextView = dialogView.findViewById(R.id.timer_textview);
        Button okButton = dialogView.findViewById(R.id.ok_button);

        keyTextView.setText(key);
        pathTextView.setText("File saved to: " + file.getAbsolutePath());

        AlertDialog dialog = builder.create();

        copyKeyButton.setOnClickListener(v -> {
            ClipboardManager clipboard = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
            ClipData clip = ClipData.newPlainText("Export Key", key);
            clipboard.setPrimaryClip(clip);
            Toast.makeText(this, R.string.key_copied_message, Toast.LENGTH_SHORT).show();
        });

        goToButton.setOnClickListener(v -> {
            File parentDir = file.getParentFile();
            if (parentDir == null) {
                Toast.makeText(this, "Cannot open file location.", Toast.LENGTH_SHORT).show();
                dialog.dismiss();
                return;
            }

            Uri dirUri = FileProvider.getUriForFile(this, getApplicationContext().getPackageName() + ".provider", parentDir);
            Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
            intent.setDataAndType(dirUri, "*/*");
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
}
