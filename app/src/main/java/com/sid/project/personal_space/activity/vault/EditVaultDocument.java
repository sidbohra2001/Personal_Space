package com.sid.project.personal_space.activity.vault;

import android.os.Bundle;
import android.text.InputFilter;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import com.sid.project.personal_space.R;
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

public class EditVaultDocument extends AppCompatActivity {

    private TextInputEditText titleEditText;
    private AutoCompleteTextView categorySpinner;
    private MaterialButton addPairButton, saveButton;
    private LinearLayout keyValuePairContainer;
    private User currentUser;
    private VaultDocument documentToEdit;
    private CacheManager cacheManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_create_vault_document); // Reusing the same layout
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.create_vault_document_layout), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        currentUser = (User) getIntent().getSerializableExtra("user");
        documentToEdit = (VaultDocument) getIntent().getSerializableExtra("document");
        cacheManager = new CacheManager(this);

        initializeViews();
        setupCategorySpinner();
        prefillData();

        addPairButton.setOnClickListener(v -> {
            if (keyValuePairContainer.getChildCount() > 0) {
                View lastView = keyValuePairContainer.getChildAt(keyValuePairContainer.getChildCount() - 1);
                TextInputEditText keyEditText = lastView.findViewById(R.id.key_edit_text);
                String key = keyEditText.getText().toString().trim();

                if (key.isEmpty()) {
                    Toast.makeText(EditVaultDocument.this, "Previous Key needs to be filled first", Toast.LENGTH_SHORT).show();
                } else {
                    addKeyValuePairView(null, null);
                }
            } else {
                addKeyValuePairView(null, null);
            }
        });
        saveButton.setOnClickListener(v -> saveChanges());
        updateMoveButtons();
    }

    private void initializeViews() {
        titleEditText = findViewById(R.id.title_edit_text);
        categorySpinner = findViewById(R.id.category_spinner);
        keyValuePairContainer = findViewById(R.id.key_value_pairs_container);
        addPairButton = findViewById(R.id.add_pair_button);
        saveButton = findViewById(R.id.save_button);

        TextView heading = findViewById(R.id.create_document_heading);
        heading.setText(R.string.edit_document_title);
        TextView subheadingEditText = findViewById(R.id.create_document_subheading);
        subheadingEditText.setText(R.string.edit_document_subheading);

        // Hide the reset and remove buttons as they are not needed in this context
        findViewById(R.id.reset_button).setVisibility(View.GONE);
    }

    private void setupCategorySpinner() {
        Set<String> categories = new HashSet<>();
        categories.add("SOCIAL MEDIA");
        categories.add("BANK");
        categories.add("PERSONAL");

        List<String> encryptedDocs = cacheManager.getData("vault_documents", new TypeToken<List<String>>() {}.getType());

        if (encryptedDocs != null && currentUser != null) {
            Gson gson = GsonProvider.getInstance();
            for (String encryptedDoc : encryptedDocs) {
                try {
                    String jsonDoc = CryptoUtility.decrypt(encryptedDoc, currentUser.getUserId());
                    VaultDocument document = gson.fromJson(jsonDoc, VaultDocument.class);

                    if (document.getUserId().equals(currentUser.getUserId()) && document.getCategory() != null && !document.getCategory().isEmpty()) {
                        categories.add(document.getCategory().toUpperCase());
                    }
                } catch (Exception e) {
                    e.printStackTrace();
                }
            }
        }

        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_dropdown_item_1line, new ArrayList<>(categories));
        categorySpinner.setAdapter(adapter);
        categorySpinner.setFilters(new InputFilter[]{new InputFilter.AllCaps()});
    }

    private void prefillData() {
        titleEditText.setText(documentToEdit.getTitle());
        categorySpinner.setText(documentToEdit.getCategory(), false);

        keyValuePairContainer.removeAllViews(); // Clear the container first

        for (Map.Entry<String, String> entry : documentToEdit.getData().entrySet()) {
            addKeyValuePairView(entry.getKey(), ""); // Values are not prefilled
        }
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
            updateMoveButtons();
            if (keyValuePairContainer.getChildCount() == 0) {
                addKeyValuePairView(null, null);
            }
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
            // Key is not editable in edit mode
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

    private void saveChanges() {
        String title = titleEditText.getText().toString().trim();
        String category = categorySpinner.getText().toString().trim();

        if (TextUtils.isEmpty(title)) {
            titleEditText.setError("Title is required");
            return;
        }

        Map<String, String> finalData = new LinkedHashMap<>();
        for (int i = 0; i < keyValuePairContainer.getChildCount(); i++) {
            View view = keyValuePairContainer.getChildAt(i);
            TextInputEditText keyEditText = view.findViewById(R.id.key_edit_text);
            TextInputEditText valueEditText = view.findViewById(R.id.value_edit_text);
            String key = keyEditText.getText().toString().trim();
            String value = valueEditText.getText().toString().trim();

            if (key.isEmpty()) {
                continue; // Ignore rows where the key is empty
            }

            if (!TextUtils.isEmpty(value)) {
                // User entered a new value, so we use it.
                finalData.put(key, value);
            } else {
                // User did not enter a new value, so we keep the old one.
                if (documentToEdit.getData().containsKey(key)) {
                    finalData.put(key, documentToEdit.getData().get(key));
                }
            }
        }

        if (finalData.isEmpty()) {
            Toast.makeText(this, "Please enter at least one key-value pair", Toast.LENGTH_SHORT).show();
            return;
        }

        documentToEdit.setTitle(title);
        documentToEdit.setCategory(category.toUpperCase());
        documentToEdit.setData(finalData);
        documentToEdit.setDateOfModification(new Date());

        try {
            String jsonDocument = GsonProvider.getInstance().toJson(documentToEdit);
            String encryptedDocument = CryptoUtility.encrypt(jsonDocument, currentUser.getUserId());

            List<String> vaultDocuments = cacheManager.getData("vault_documents", new TypeToken<List<String>>() {}.getType());
            if (vaultDocuments == null) {
                vaultDocuments = new ArrayList<>();
            }

            // Find and replace the old document
            for (int i = 0; i < vaultDocuments.size(); i++) {
                String encryptedDoc = vaultDocuments.get(i);
                try {
                    String docJson = CryptoUtility.decrypt(encryptedDoc, currentUser.getUserId());
                    VaultDocument doc = GsonProvider.getInstance().fromJson(docJson, VaultDocument.class);
                    if (doc.getDocId().equals(documentToEdit.getDocId())) {
                        vaultDocuments.set(i, encryptedDocument);
                        break;
                    }
                } catch (Exception e) {
                    // Ignore decryption errors for other users
                }
            }

            cacheManager.saveData("vault_documents", vaultDocuments);
            Toast.makeText(this, "Document updated successfully!", Toast.LENGTH_SHORT).show();
            finish();

        } catch (Exception e) {
            e.printStackTrace();
            Toast.makeText(this, "Error updating document", Toast.LENGTH_SHORT).show();
        }
    }
}
