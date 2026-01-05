package com.sid.project.personal_space.activity.vault;

import android.content.Intent;
import android.os.Bundle;
import android.text.InputFilter;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import com.sid.project.personal_space.R;
import com.sid.project.personal_space.activity.dashboard.UserDashboard;
import com.sid.project.personal_space.cache.CacheManager;
import com.sid.project.personal_space.model.User;
import com.sid.project.personal_space.model.VaultDocument;
import com.sid.project.personal_space.util.GsonProvider;
import com.sid.project.personal_space.utility.CryptoUtility;

import java.util.ArrayList;
import java.util.Date;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public class CreateVaultDocument extends AppCompatActivity {

    private TextInputEditText titleEditText;
    private AutoCompleteTextView categorySpinner;
    private MaterialButton addPairButton, resetButton, saveButton;
    private LinearLayout keyValuePairContainer;
    private User currentUser;
    private CacheManager cacheManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_create_vault_document);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.create_vault_document_layout), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        currentUser = (User) getIntent().getSerializableExtra("user");
        cacheManager = new CacheManager(this);

        initializeViews();
        setupCategorySpinner();

        // Add initial empty row
        addKeyValuePairView(null, null);

        addPairButton.setOnClickListener(v -> {
            if (keyValuePairContainer.getChildCount() > 0) {
                View lastView = keyValuePairContainer.getChildAt(keyValuePairContainer.getChildCount() - 1);
                TextInputEditText keyEditText = lastView.findViewById(R.id.key_edit_text);
                TextInputEditText valueEditText = lastView.findViewById(R.id.value_edit_text);
                String key = keyEditText.getText().toString().trim();
                String value = valueEditText.getText().toString().trim();

                if (key.isEmpty() || value.isEmpty()) {
                    Toast.makeText(CreateVaultDocument.this, "Previous Key-Value pair needs to be filled first", Toast.LENGTH_SHORT).show();
                } else {
                    addKeyValuePairView(null, null);
                }
            } else {
                addKeyValuePairView(null, null);
            }
        });
        resetButton.setOnClickListener(v -> showResetConfirmationDialog());
        saveButton.setOnClickListener(v -> saveDocument());
        updateMoveButtons();
    }

    private void initializeViews() {
        titleEditText = findViewById(R.id.title_edit_text);
        categorySpinner = findViewById(R.id.category_spinner);
        keyValuePairContainer = findViewById(R.id.key_value_pairs_container);
        addPairButton = findViewById(R.id.add_pair_button);
        resetButton = findViewById(R.id.reset_button);
        saveButton = findViewById(R.id.save_button);
    }

    private void setupCategorySpinner() {
        // Use a Set to store unique categories, preventing duplicates
        Set<String> categories = new HashSet<>();
        categories.add("SOCIAL MEDIA");
        categories.add("BANK");
        categories.add("PERSONAL");

        // Get existing encrypted documents from cache
        List<String> encryptedDocs = cacheManager.getData("vault_documents", new TypeToken<List<String>>() {}.getType());

        if (encryptedDocs != null && currentUser != null) {
            Gson gson = GsonProvider.getInstance();
            for (String encryptedDoc : encryptedDocs) {
                try {
                    // Decrypt each document
                    String jsonDoc = CryptoUtility.decrypt(encryptedDoc, currentUser.getUserId());
                    VaultDocument document = gson.fromJson(jsonDoc, VaultDocument.class);

                    // Check if the document belongs to the current user and has a category
                    if (document.getUserId().equals(currentUser.getUserId()) && document.getCategory() != null && !document.getCategory().isEmpty()) {
                        categories.add(document.getCategory().toUpperCase());
                    }
                } catch (Exception e) {
                    // Decryption will fail for other users' documents, which is expected.
                    // We can safely ignore these errors.
                    e.printStackTrace();
                }
            }
        }

        // Create an adapter and set it on the spinner
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_dropdown_item_1line, new ArrayList<>(categories));
        categorySpinner.setAdapter(adapter);

        // Enforce uppercase input for new categories
        categorySpinner.setFilters(new InputFilter[]{new InputFilter.AllCaps()});
    }

    private void addKeyValuePairView(String key, String value) {
        LayoutInflater inflater = LayoutInflater.from(this);
        View view = inflater.inflate(R.layout.layout_key_value_pair, keyValuePairContainer, false);

        TextInputEditText keyEditText = view.findViewById(R.id.key_edit_text);
        TextInputEditText valueEditText = view.findViewById(R.id.value_edit_text);
        ImageButton removePairButton = view.findViewById(R.id.remove_pair_button);
        ImageButton moveUpButton = view.findViewById(R.id.move_up_button);
        ImageButton moveDownButton = view.findViewById(R.id.move_down_button);

        removePairButton.setOnClickListener(v -> {
            keyValuePairContainer.removeView(view);
            if (keyValuePairContainer.getChildCount() == 0) {
                addKeyValuePairView(null, null);
            }
            updateMoveButtons();
        });

        moveUpButton.setOnClickListener(v -> {
            int index = keyValuePairContainer.indexOfChild(view);
            if (index > 0) {
                keyValuePairContainer.removeViewAt(index);
                keyValuePairContainer.addView(view, index - 1);
                updateMoveButtons();
            }
        });

        moveDownButton.setOnClickListener(v -> {
            int index = keyValuePairContainer.indexOfChild(view);
            if (index < keyValuePairContainer.getChildCount() - 1) {
                keyValuePairContainer.removeViewAt(index);
                keyValuePairContainer.addView(view, index + 1);
                updateMoveButtons();
            }
        });

        if (key != null) {
            keyEditText.setText(key);
        }
        if (value != null) {
            valueEditText.setText(value);
        }

        keyValuePairContainer.addView(view);
        updateMoveButtons();
    }

    private void updateMoveButtons() {
        for (int i = 0; i < keyValuePairContainer.getChildCount(); i++) {
            View child = keyValuePairContainer.getChildAt(i);
            ImageButton moveUpButton = child.findViewById(R.id.move_up_button);
            ImageButton moveDownButton = child.findViewById(R.id.move_down_button);
            moveUpButton.setVisibility(i == 0 ? View.GONE : View.VISIBLE);
            moveDownButton.setVisibility(i == keyValuePairContainer.getChildCount() - 1 ? View.GONE : View.VISIBLE);
        }
    }

    private void showResetConfirmationDialog() {
        new AlertDialog.Builder(this)
                .setTitle(R.string.reset_confirmation_title)
                .setMessage(R.string.reset_confirmation_message)
                .setPositiveButton(R.string.yes, (dialog, which) -> {
                    resetPage();
                })
                .setNegativeButton(R.string.no, null)
                .show();
    }

    private void resetPage() {
        titleEditText.setText("");
        categorySpinner.setText("");
        keyValuePairContainer.removeAllViews();
        addKeyValuePairView(null, null);
    }

    private void saveDocument() {
        String title = titleEditText.getText().toString().trim();
        String category = categorySpinner.getText().toString().trim();

        if (TextUtils.isEmpty(title)) {
            titleEditText.setError("Title is required");
            titleEditText.requestFocus();
            return;
        }

        if (TextUtils.isEmpty(category)) {
            categorySpinner.setError("Category is required");
            categorySpinner.requestFocus();
            return;
        }

        Map<String, String> data = new LinkedHashMap<>();
        for (int i = 0; i < keyValuePairContainer.getChildCount(); i++) {
            View view = keyValuePairContainer.getChildAt(i);
            TextInputEditText keyEditText = view.findViewById(R.id.key_edit_text);
            TextInputEditText valueEditText = view.findViewById(R.id.value_edit_text);
            String key = keyEditText.getText().toString().trim();
            String value = valueEditText.getText().toString().trim();

            if (!key.isEmpty() && !value.isEmpty()) {
                data.put(key, value);
            }
        }

        if (data.isEmpty()) {
            Toast.makeText(this, "Please enter at least one key-value pair", Toast.LENGTH_SHORT).show();
            return;
        }

        String docId = "DOC_" + UUID.randomUUID().toString();
        Date now = new Date();

        VaultDocument document = new VaultDocument(docId, currentUser.getUserId(), title, category.toUpperCase(), data, now);

        try {
            String jsonDocument = GsonProvider.getInstance().toJson(document);
            String encryptedDocument = CryptoUtility.encrypt(jsonDocument, currentUser.getUserId());

            List<String> vaultDocuments = cacheManager.getData("vault_documents", new TypeToken<List<String>>() {}.getType());
            if (vaultDocuments == null) {
                vaultDocuments = new ArrayList<>();
            }
            vaultDocuments.add(encryptedDocument);
            cacheManager.saveData("vault_documents", vaultDocuments);

            Toast.makeText(this, R.string.document_saved_success_message, Toast.LENGTH_SHORT).show();
            
            Intent intent = new Intent(this, UserDashboard.class);
            intent.putExtra("user", currentUser);
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            startActivity(intent);
            finish();

        } catch (Exception e) {
            e.printStackTrace();
            Toast.makeText(this, "Error saving document", Toast.LENGTH_SHORT).show();
        }
    }
}
