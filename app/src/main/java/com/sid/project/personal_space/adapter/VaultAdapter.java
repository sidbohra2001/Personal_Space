package com.sid.project.personal_space.adapter;

import android.content.Context;
import android.content.Intent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.card.MaterialCardView;
import com.sid.project.personal_space.R;
import com.sid.project.personal_space.activity.vault.ViewVaultDocument;
import com.sid.project.personal_space.model.User;
import com.sid.project.personal_space.model.VaultDocument;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class VaultAdapter extends RecyclerView.Adapter<VaultAdapter.VaultViewHolder> {

    private List<VaultDocument> documents;
    private final User currentUser;
    private boolean isSelectMode = false;
    private final List<VaultDocument> selectedItems = new ArrayList<>();
    private SelectionListener selectionListener;

    public interface SelectionListener {
        void onSelectionChanged(int selectionCount);
    }

    public VaultAdapter(List<VaultDocument> documents, User currentUser, SelectionListener selectionListener) {
        this.documents = documents;
        this.currentUser = currentUser;
        this.selectionListener = selectionListener;
    }

    @NonNull
    @Override
    public VaultViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.layout_vault_document_item, parent, false);
        return new VaultViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull VaultViewHolder holder, int position) {
        VaultDocument document = documents.get(position);
        holder.bind(document);

        holder.itemView.setOnClickListener(v -> {
            if (isSelectMode) {
                toggleSelection(document);
                if (selectedItems.isEmpty()) {
                    isSelectMode = false;
                    notifyDataSetChanged();
                } else {
                    notifyItemChanged(position);
                }
            } else {
                Context context = holder.itemView.getContext();
                Intent intent = new Intent(context, ViewVaultDocument.class);
                intent.putExtra("document", document);
                intent.putExtra("user", currentUser);
                context.startActivity(intent);
            }
        });

        holder.itemView.setOnLongClickListener(v -> {
            if (!isSelectMode) {
                isSelectMode = true;
                toggleSelection(document);
                notifyDataSetChanged();
            }
            return true;
        });
    }

    @Override
    public int getItemCount() {
        return documents.size();
    }

    public List<VaultDocument> getDocuments() {
        return documents;
    }

    public void toggleSelection(VaultDocument document) {
        if (selectedItems.contains(document)) {
            selectedItems.remove(document);
        } else {
            selectedItems.add(document);
        }
        if (selectionListener != null) {
            selectionListener.onSelectionChanged(selectedItems.size());
        }
    }

    public void clearSelection() {
        isSelectMode = false;
        selectedItems.clear();
        if (selectionListener != null) {
            selectionListener.onSelectionChanged(0);
        }
        notifyDataSetChanged();
    }

    public void updateDocuments(List<VaultDocument> newDocuments) {
        this.documents.clear();
        this.documents.addAll(newDocuments);
        notifyDataSetChanged();
    }

    public boolean isSelectMode() {
        return isSelectMode;
    }

    public List<VaultDocument> getSelectedItems() {
        return selectedItems;
    }

    class VaultViewHolder extends RecyclerView.ViewHolder {
        private final TextView titleTextView;
        private final TextView categoryTextView;
        private final TextView lastModifiedTextView;
        final MaterialCardView cardView;


        public VaultViewHolder(@NonNull View itemView) {
            super(itemView);
            titleTextView = itemView.findViewById(R.id.document_title);
            categoryTextView = itemView.findViewById(R.id.document_category);
            lastModifiedTextView = itemView.findViewById(R.id.document_last_modified);
            cardView = (MaterialCardView) itemView;
        }

        public void bind(VaultDocument document) {
            titleTextView.setText(document.getTitle());
            categoryTextView.setText(document.getCategory());

            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault());
            String formattedDate = sdf.format(document.getDateOfModification());
            lastModifiedTextView.setText(String.format("Modified: %s", formattedDate));

            if (isSelectMode) {
                cardView.setCardBackgroundColor(
                        selectedItems.contains(document) ? 
                                ContextCompat.getColor(itemView.getContext(), R.color.green_900) :
                                ContextCompat.getColor(itemView.getContext(), R.color.slate_card_background)
                );
            } else {
                cardView.setCardBackgroundColor(ContextCompat.getColor(itemView.getContext(), R.color.slate_card_background));
            }
        }
    }
}
