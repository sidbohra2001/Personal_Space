package com.sid.project.personal_space.activity.vault;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.LinearLayout;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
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
import com.sid.project.personal_space.utility.CryptoUtility;

import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class CreateVaultDocument extends AppCompatActivity {

    private TextInputEditText titleEditText;
    private AutoCompleteTextView categorySpinner;
    private MaterialButton addCategoryButton, addPairButton, removePairButton, resetButton, saveButton;
    private LinearLayout keyValuePairContainer;
    private User currentUser;
    private CacheManager cacheManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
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
        addPairButton.setOnClickListener(v -> addKeyValuePairView(null, null));
        removePairButton.setOnClickListener(v -> removeLastKeyValuePair());
        resetButton.setOnClickListener(v -> showResetConfirmationDialog());
        saveButton.setOnClickListener(v -> saveDocument());
    }

    private void initializeViews() {
        titleEditText = findViewById(R.id.title_edit_text);
        categorySpinner = findViewById(R.id.category_spinner);
        addCategoryButton = findViewById(R.id.add_category_button);
        keyValuePairContainer = findViewById(R.id.key_value_pairs_container);
        addPairButton = findViewById(R.id.add_pair_button);
        removePairButton = findViewById(R.id.remove_pair_button);
        resetButton = findViewById(R.id.reset_button);
        saveButton = findViewById(R.id.save_button);
    }

    private void setupCategorySpinner() {
        // TODO: Fetch categories from user's vault documents
        List<String> categories = new ArrayList<>();
        categories.add("Social Media");
        categories.add("Bank");
        categories.add("Work");

        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_dropdown_item_1line, categories);
        categorySpinner.setAdapter(adapter);
    }

    private void addKeyValuePairView(String key, String value) {
        LayoutInflater inflater = LayoutInflater.from(this);
        View view = inflater.inflate(R.layout.layout_key_value_pair, keyValuePairContainer, false);

        TextInputEditText keyEditText = view.findViewById(R.id.key_edit_text);
        TextInputEditText valueEditText = view.findViewById(R.id.value_edit_text);

        if (key != null) {
            keyEditText.setText(key);
        }
        if (value != null) {
            valueEditText.setText(value);
        }

        keyValuePairContainer.addView(view);
    }

    private void removeLastKeyValuePair() {
        if (keyValuePairContainer.getChildCount() > 1) {
            keyValuePairContainer.removeViewAt(keyValuePairContainer.getChildCount() - 1);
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

        Map<String, String> data = new HashMap<>();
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

        VaultDocument document = new VaultDocument(docId, currentUser.getUserId(), title, category, data, now, now);

        try {
            String jsonDocument = new Gson().toJson(document);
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
