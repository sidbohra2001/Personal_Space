package com.sid.project.personal_space.adapter;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.biometric.BiometricPrompt;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.sid.project.personal_space.R;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class VaultViewAdapter extends RecyclerView.Adapter<VaultViewAdapter.ViewHolder> {

    private final Context context;
    private final List<Map.Entry<String, String>> data;

    public VaultViewAdapter(Context context, Map<String, String> data) {
        this.context = context;
        this.data = new ArrayList<>(data.entrySet());
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.layout_vault_view_item, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Map.Entry<String, String> entry = data.get(position);
        holder.key.setText(entry.getKey());
        holder.value.setText("********"); // Masked value
        holder.isValueVisible = false;
        holder.viewButton.setSelected(false);

        holder.viewButton.setOnClickListener(v -> {
            if (holder.isValueVisible) {
                holder.value.setText("********");
                holder.isValueVisible = false;
                holder.viewButton.setSelected(false);
            } else {
                BiometricPrompt.PromptInfo promptInfo = new BiometricPrompt.PromptInfo.Builder()
                        .setTitle(context.getString(R.string.biometric_title))
                        .setSubtitle(context.getString(R.string.biometric_subtitle))
                        .setNegativeButtonText("Cancel")
                        .build();

                BiometricPrompt biometricPrompt = new BiometricPrompt((AppCompatActivity) context, ContextCompat.getMainExecutor(context),
                        new BiometricPrompt.AuthenticationCallback() {
                            @Override
                            public void onAuthenticationSucceeded(@NonNull BiometricPrompt.AuthenticationResult result) {
                                super.onAuthenticationSucceeded(result);
                                holder.value.setText(entry.getValue());
                                holder.isValueVisible = true;
                                holder.viewButton.setSelected(true);
                            }
                        });

                biometricPrompt.authenticate(promptInfo);
            }
        });

        holder.copyButton.setOnClickListener(v -> {
            ClipboardManager clipboard = (ClipboardManager) context.getSystemService(Context.CLIPBOARD_SERVICE);
            ClipData clip = ClipData.newPlainText("Vault_Value", entry.getValue());
            clipboard.setPrimaryClip(clip);
            Toast.makeText(context, R.string.value_copied, Toast.LENGTH_SHORT).show();
        });
    }

    @Override
    public int getItemCount() {
        return data.size();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        TextView key, value;
        ImageButton viewButton, copyButton;
        boolean isValueVisible;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            key = itemView.findViewById(R.id.key_text_view);
            value = itemView.findViewById(R.id.value_text_view);
            viewButton = itemView.findViewById(R.id.view_button);
            copyButton = itemView.findViewById(R.id.copy_button);
        }
    }
}
