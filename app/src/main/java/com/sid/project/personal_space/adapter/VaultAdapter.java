package com.sid.project.personal_space.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.sid.project.personal_space.R;
import com.sid.project.personal_space.model.VaultDocument;

import java.text.SimpleDateFormat;
import java.util.List;
import java.util.Locale;

public class VaultAdapter extends RecyclerView.Adapter<VaultAdapter.VaultViewHolder> {

    private final List<VaultDocument> documents;

    public VaultAdapter(List<VaultDocument> documents) {
        this.documents = documents;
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

    static class VaultViewHolder extends RecyclerView.ViewHolder {
        private final TextView titleTextView;
        private final TextView categoryTextView;
        private final TextView lastModifiedTextView;

        public VaultViewHolder(@NonNull View itemView) {
            super(itemView);
            titleTextView = itemView.findViewById(R.id.document_title);
            categoryTextView = itemView.findViewById(R.id.document_category);
            lastModifiedTextView = itemView.findViewById(R.id.document_last_modified);
        }

        public void bind(VaultDocument document) {
            titleTextView.setText(document.getTitle());
            categoryTextView.setText(document.getCategory());

            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault());
            String formattedDate = sdf.format(document.getDateOfUpdate());
            lastModifiedTextView.setText(formattedDate);
        }
    }
}
