package com.sid.project.personal_space.adapter;

import android.content.Context;
import android.content.Intent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.sid.project.personal_space.R;
import com.sid.project.personal_space.activity.vault.ViewVaultDocument;
import com.sid.project.personal_space.model.User;
import com.sid.project.personal_space.model.VaultDocument;

import java.text.SimpleDateFormat;
import java.util.List;
import java.util.Locale;

public class VaultAdapter extends RecyclerView.Adapter<VaultAdapter.VaultViewHolder> {

    private final List<VaultDocument> documents;
    private final User currentUser;

    public VaultAdapter(List<VaultDocument> documents, User currentUser) {
        this.documents = documents;
        this.currentUser = currentUser;
    }

    @NonNull
    @Override
    public VaultViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.layout_vault_document_item, parent, false);
        return new VaultViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull VaultViewHolder holder, int position) {
        holder.bind(documents.get(position));
    }

    @Override
    public int getItemCount() {
        return documents.size();
    }

    public List<VaultDocument> getDocuments() {
        return documents;
    }

    class VaultViewHolder extends RecyclerView.ViewHolder {
        private final TextView titleTextView;
        private final TextView categoryTextView;
        private final TextView lastModifiedTextView;

        public VaultViewHolder(@NonNull View itemView) {
            super(itemView);
            titleTextView = itemView.findViewById(R.id.document_title);
            categoryTextView = itemView.findViewById(R.id.document_category);
            lastModifiedTextView = itemView.findViewById(R.id.document_last_modified);

            itemView.setOnClickListener(v -> {
                int position = getAdapterPosition();
                if (position != RecyclerView.NO_POSITION) {
                    Context context = itemView.getContext();
                    Intent intent = new Intent(context, ViewVaultDocument.class);
                    intent.putExtra("document", documents.get(position));
                    intent.putExtra("user", currentUser);
                    context.startActivity(intent);
                }
            });
        }

        public void bind(VaultDocument document) {
            titleTextView.setText(document.getTitle());
            categoryTextView.setText(document.getCategory());

            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault());
            String formattedDate = sdf.format(document.getDateOfModification());
            lastModifiedTextView.setText(String.format("Modified: %s", formattedDate));
        }
    }
}
