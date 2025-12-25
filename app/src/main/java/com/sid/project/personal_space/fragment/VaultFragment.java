package com.sid.project.personal_space.fragment;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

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
import java.util.List;
import java.util.stream.Collectors;

public class VaultFragment extends Fragment {

    private RecyclerView vaultRecyclerView;
    private CacheManager cacheManager;
    private User currentUser;

    public VaultFragment() {
        // Required empty public constructor
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (getActivity() != null) {
            cacheManager = new CacheManager(getActivity());
            currentUser = (User) getActivity().getIntent().getSerializableExtra("user");
        }
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_vault, container, false);
        vaultRecyclerView = view.findViewById(R.id.vault_recycler_view);
        vaultRecyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        return view;
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        loadVaultDocuments();
    }

    private void loadVaultDocuments() {
        List<String> encryptedDocs = cacheManager.getData("vault_documents", new TypeToken<List<String>>() {}.getType());
        if (encryptedDocs == null) {
            return; // No documents to show
        }

        List<VaultDocument> userDocuments = new ArrayList<>();
        Gson gson = new Gson();

        for (String encryptedDoc : encryptedDocs) {
            try {
                String jsonDoc = CryptoUtility.decrypt(encryptedDoc, currentUser.getUserId());
                VaultDocument document = gson.fromJson(jsonDoc, VaultDocument.class);
                if (document.getUserId().equals(currentUser.getUserId())) {
                    userDocuments.add(document);
                }
            } catch (Exception e) {
                e.printStackTrace();
                // Handle decryption error, maybe skip this document
            }
        }

        VaultAdapter adapter = new VaultAdapter(userDocuments);
        vaultRecyclerView.setAdapter(adapter);
    }
}
