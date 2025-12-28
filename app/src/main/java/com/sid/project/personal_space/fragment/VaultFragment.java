package com.sid.project.personal_space.fragment;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;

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
import com.sid.project.personal_space.utility.CryptoUtility;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

public class VaultFragment extends Fragment {

    private RecyclerView vaultRecyclerView;
    private CacheManager cacheManager;
    private User currentUser;
    private List<VaultDocument> allUserDocuments;
    private VaultAdapter adapter;
    private AutoCompleteTextView filterSpinner, sortSpinner;

    public static VaultFragment newInstance(User user) {
        VaultFragment fragment = new VaultFragment();
        Bundle args = new Bundle();
        args.putSerializable("user", user);
        fragment.setArguments(args);
        return fragment;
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
    }

    public void refreshVaultData() {
        loadAndDisplayVaultDocuments();
    }

    private void loadAndDisplayVaultDocuments() {
        List<String> encryptedDocs = cacheManager.getData("vault_documents", new TypeToken<List<String>>() {}.getType());
        allUserDocuments = new ArrayList<>();
        if (encryptedDocs == null) {
            // If there are no documents, ensure the adapter is cleared
            adapter = new VaultAdapter(new ArrayList<>(), currentUser);
            vaultRecyclerView.setAdapter(adapter);
            return;
        }

        Gson gson = new Gson();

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

        allUserDocuments.sort(Comparator.comparing(VaultDocument::getTitle));
        adapter = new VaultAdapter(allUserDocuments, currentUser);
        vaultRecyclerView.setAdapter(adapter);

        // Refresh spinners after data is loaded
        setupFilterSpinner();
        setupSortSpinner();
    }

    private void setupFilterSpinner() {
        Set<String> categories = new HashSet<>();
        categories.add(getString(R.string.all_categories));
        for (VaultDocument doc : allUserDocuments) {
            categories.add(doc.getCategory());
        }

        ArrayAdapter<String> filterAdapter = new ArrayAdapter<>(getContext(), android.R.layout.simple_dropdown_item_1line, new ArrayList<>(categories));
        filterSpinner.setAdapter(filterAdapter);
        filterSpinner.setText(getString(R.string.all_categories), false);
        filterSpinner.setOnItemClickListener((parent, view, position, id) -> {
            String selectedCategory = (String) parent.getItemAtPosition(position);
            filterDocuments(selectedCategory);
        });
    }

    private void setupSortSpinner() {
        List<String> sortOptions = new ArrayList<>();
        sortOptions.add(getString(R.string.sort_date_asc));
        sortOptions.add(getString(R.string.sort_date_desc));
        sortOptions.add(getString(R.string.sort_title_asc));
        sortOptions.add(getString(R.string.sort_title_desc));

        ArrayAdapter<String> sortAdapter = new ArrayAdapter<>(getContext(), android.R.layout.simple_dropdown_item_1line, sortOptions);
        sortSpinner.setAdapter(sortAdapter);
        sortSpinner.setText(getString(R.string.sort_title_asc), false);
        sortSpinner.setOnItemClickListener((parent, view, position, id) -> {
            String selectedSort = (String) parent.getItemAtPosition(position);
            sortDocuments(selectedSort);
        });
    }

    private void filterDocuments(String category) {
        List<VaultDocument> filteredList;
        if (category.equals(getString(R.string.all_categories))) {
            filteredList = new ArrayList<>(allUserDocuments);
        } else {
            filteredList = allUserDocuments.stream()
                    .filter(doc -> doc.getCategory().equals(category))
                    .collect(Collectors.toList());
        }
        adapter = new VaultAdapter(filteredList, currentUser);
        vaultRecyclerView.setAdapter(adapter);
    }

    private void sortDocuments(String sortOption) {
        List<VaultDocument> currentlyDisplayedDocs = new ArrayList<>();
        if (adapter != null) {
            currentlyDisplayedDocs.addAll(adapter.getDocuments());
        } else {
            currentlyDisplayedDocs.addAll(allUserDocuments);
        }

        if (sortOption.equals(getString(R.string.sort_date_asc))) {
            currentlyDisplayedDocs.sort(Comparator.comparing(VaultDocument::getDateOfCreation));
        } else if (sortOption.equals(getString(R.string.sort_date_desc))) {
            currentlyDisplayedDocs.sort(Comparator.comparing(VaultDocument::getDateOfCreation).reversed());
        } else if (sortOption.equals(getString(R.string.sort_title_asc))) {
            currentlyDisplayedDocs.sort(Comparator.comparing(VaultDocument::getTitle));
        } else if (sortOption.equals(getString(R.string.sort_title_desc))) {
            currentlyDisplayedDocs.sort(Comparator.comparing(VaultDocument::getTitle).reversed());
        }

        if (adapter != null) {
            adapter.updateDocuments(currentlyDisplayedDocs);
        }
    }

    public List<VaultDocument> getSelectedDocuments() {
        if (adapter != null) {
            return adapter.getSelectedItems();
        }
        return new ArrayList<>();
    }
    
    public boolean isInSelectMode() {
        return adapter != null && adapter.isSelectMode();
    }

    public void clearSelection() {
        if (adapter != null) {
            adapter.clearSelection();
        }
    }
}
