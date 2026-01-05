package com.sid.project.personal_space.fragment;

import android.content.Context;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import com.sid.project.personal_space.R;
import com.sid.project.personal_space.adapter.VaultAdapter;
import com.sid.project.personal_space.cache.CacheManager;
import com.sid.project.personal_space.model.User;
import com.sid.project.personal_space.model.VaultDocument;
import com.sid.project.personal_space.util.GsonProvider;
import com.sid.project.personal_space.utility.CryptoUtility;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

public class VaultFragment extends Fragment implements VaultAdapter.SelectionListener {

    private RecyclerView vaultRecyclerView;
    private CacheManager cacheManager;
    private User currentUser;
    private List<VaultDocument> allUserDocuments;
    private VaultAdapter adapter;
    private AutoCompleteTextView filterSpinner, sortSpinner;
    private TextView vaultInstructionText;
    private TextView noDocumentsText;
    private SelectionListener selectionListener;

    public interface SelectionListener {
        void onSelectionChanged(int selectionCount);
    }

    public static VaultFragment newInstance(User user) {
        VaultFragment fragment = new VaultFragment();
        Bundle args = new Bundle();
        args.putSerializable("user", user);
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public void onAttach(@NonNull Context context) {
        super.onAttach(context);
        if (context instanceof SelectionListener) {
            selectionListener = (SelectionListener) context;
        } else {
            throw new RuntimeException(context.toString() + " must implement SelectionListener");
        }
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (getArguments() != null) {
            currentUser = (User) getArguments().getSerializable("user");
        }
        if (getActivity() != null) {
            cacheManager = new CacheManager(getActivity());
        }
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_vault, container, false);
        vaultRecyclerView = view.findViewById(R.id.vault_recycler_view);
        vaultRecyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        filterSpinner = view.findViewById(R.id.filter_spinner);
        sortSpinner = view.findViewById(R.id.sort_spinner);
        vaultInstructionText = view.findViewById(R.id.vault_instruction_text);
        noDocumentsText = view.findViewById(R.id.no_documents_text);
        return view;
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        // Initial load is handled by onResume()
    }

    @Override
    public void onResume() {
        super.onResume();
        loadAndDisplayVaultDocuments();
        clearSelection();
    }

    public void refreshVaultData() {
        loadAndDisplayVaultDocuments();
    }

    private void loadAndDisplayVaultDocuments() {
        List<String> encryptedDocs = cacheManager.getData("vault_documents", new TypeToken<List<String>>() {}.getType());
        allUserDocuments = new ArrayList<>();
        if (encryptedDocs == null) {
            adapter = new VaultAdapter(new ArrayList<>(), currentUser, this);
            vaultRecyclerView.setAdapter(adapter);
            updateVisibility();
            return;
        }

        Gson gson = GsonProvider.getInstance();

        for (String encryptedDoc : encryptedDocs) {
            try {
                String jsonDoc = CryptoUtility.decrypt(encryptedDoc, currentUser.getUserId());
                VaultDocument document = gson.fromJson(jsonDoc, VaultDocument.class);
                if (document != null && document.getUserId().equals(currentUser.getUserId())) {
                    allUserDocuments.add(document);
                }
            } catch (Exception e) {
                e.printStackTrace();
                // Handle decryption error, maybe skip this document
            }
        }

        adapter = new VaultAdapter(new ArrayList<>(), currentUser, this);
        vaultRecyclerView.setAdapter(adapter);

        setupFilterSpinner();
        setupSortSpinner();
        clearSelection();
        applyFilterAndSort();
    }

    private void setupFilterSpinner() {
        Set<String> categories = new LinkedHashSet<>();
        categories.add(getString(R.string.all_categories));
        for (VaultDocument doc : allUserDocuments) {
            categories.add(doc.getCategory());
        }

        ArrayAdapter<String> filterAdapter = new ArrayAdapter<>(getContext(), android.R.layout.simple_dropdown_item_1line, new ArrayList<>(categories));
        filterSpinner.setAdapter(filterAdapter);
        filterSpinner.setText(getString(R.string.all_categories), false);
        filterSpinner.setOnItemClickListener((parent, view, position, id) -> applyFilterAndSort());
    }

    private void setupSortSpinner() {
        List<String> sortOptions = new LinkedList<>();
        sortOptions.add(getString(R.string.sort_title_asc));
        sortOptions.add(getString(R.string.sort_title_desc));
        sortOptions.add(getString(R.string.sort_date_asc));
        sortOptions.add(getString(R.string.sort_date_desc));
        sortOptions.add(getString(R.string.sort_mod_date_asc));
        sortOptions.add(getString(R.string.sort_mod_date_desc));

        ArrayAdapter<String> sortAdapter = new ArrayAdapter<>(getContext(), android.R.layout.simple_dropdown_item_1line, sortOptions);
        sortSpinner.setAdapter(sortAdapter);
        sortSpinner.setText(getString(R.string.sort_title_asc), false);
        sortSpinner.setOnItemClickListener((parent, view, position, id) -> applyFilterAndSort());
    }

    private void applyFilterAndSort() {
        clearSelection();
        String selectedCategory = filterSpinner.getText().toString();
        String selectedSort = sortSpinner.getText().toString();

        List<VaultDocument> filteredList;
        if (selectedCategory.equals(getString(R.string.all_categories))) {
            filteredList = new ArrayList<>(allUserDocuments);
        } else {
            filteredList = allUserDocuments.stream()
                    .filter(doc -> doc.getCategory().equals(selectedCategory))
                    .collect(Collectors.toList());
        }

        if (selectedSort.equals(getString(R.string.sort_date_asc))) {
            filteredList.sort(Comparator.comparing(VaultDocument::getDateOfCreation));
        } else if (selectedSort.equals(getString(R.string.sort_date_desc))) {
            filteredList.sort(Comparator.comparing(VaultDocument::getDateOfCreation).reversed());
        } else if (selectedSort.equals(getString(R.string.sort_title_asc))) {
            filteredList.sort(Comparator.comparing(VaultDocument::getTitle));
        } else if (selectedSort.equals(getString(R.string.sort_title_desc))) {
            filteredList.sort(Comparator.comparing(VaultDocument::getTitle).reversed());
        } else if (selectedSort.equals(getString(R.string.sort_mod_date_asc))) {
            filteredList.sort(Comparator.comparing(VaultDocument::getDateOfModification));
        } else if (selectedSort.equals(getString(R.string.sort_mod_date_desc))) {
            filteredList.sort(Comparator.comparing(VaultDocument::getDateOfModification).reversed());
        }

        adapter.updateDocuments(filteredList);
        updateVisibility();
    }

    public List<VaultDocument> getSelectedDocuments() {
        return adapter != null ? adapter.getSelectedItems() : new ArrayList<>();
    }

    public boolean isInSelectMode() {
        return adapter != null && adapter.isSelectMode();
    }

    public void clearSelection() {
        if (adapter != null) {
            adapter.clearSelection();
        }
    }

    @Override
    public void onSelectionChanged(int selectionCount) {
        if (selectionListener != null) {
            selectionListener.onSelectionChanged(selectionCount);
        }
        if (allUserDocuments.isEmpty()) return;
        if (selectionCount > 0) {
            vaultInstructionText.setText(R.string.vault_instruction_click_to_select);
        } else {
            vaultInstructionText.setText(R.string.vault_instruction_hold_to_select);
        }
    }

    private void updateVisibility() {
        if (adapter == null || adapter.getItemCount() == 0) {
            noDocumentsText.setVisibility(View.VISIBLE);
            vaultInstructionText.setVisibility(View.GONE);
        } else {
            noDocumentsText.setVisibility(View.GONE);
            vaultInstructionText.setVisibility(View.VISIBLE);
        }
    }

    public void deleteSelectedDocuments() {
        List<VaultDocument> selectedDocs = getSelectedDocuments();
        if (selectedDocs.isEmpty()) return;

        List<String> encryptedDocs = cacheManager.getData("vault_documents", new TypeToken<List<String>>() {}.getType());
        if (encryptedDocs == null) return;

        List<String> docIdsToDelete = selectedDocs.stream().map(VaultDocument::getDocId).collect(Collectors.toList());

        encryptedDocs.removeIf(encryptedDoc -> {
            try {
                String jsonDoc = CryptoUtility.decrypt(encryptedDoc, currentUser.getUserId());
                VaultDocument doc = GsonProvider.getInstance().fromJson(jsonDoc, VaultDocument.class);
                return doc != null && docIdsToDelete.contains(doc.getDocId());
            } catch (Exception e) {
                return false;
            }
        });

        cacheManager.saveData("vault_documents", encryptedDocs);
        refreshVaultData();
    }
}
