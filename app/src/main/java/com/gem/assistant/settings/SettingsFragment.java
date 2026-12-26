package com.gem.assistant.settings;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.gem.assistant.R;
import com.gem.assistant.ThemeHelper;
import com.gem.assistant.api.AiConfig;
import com.gem.assistant.auth.AuthActivity;
import com.gem.assistant.db.AppDbHelper;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;

public class SettingsFragment extends Fragment {
    private Button btnTheme;
    private Button btnGemini;
    private Button btnGroq;
    private EditText etModel;
    private EditText etApiKey;
    private TextView tvStatus;
    private String selectedProvider;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_settings, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        btnTheme = view.findViewById(R.id.btn_toggle_theme);
        btnGemini = view.findViewById(R.id.btn_provider_gemini);
        btnGroq = view.findViewById(R.id.btn_provider_groq);
        etModel = view.findViewById(R.id.et_model_id);
        etApiKey = view.findViewById(R.id.et_api_key);
        tvStatus = view.findViewById(R.id.tv_settings_status);
        TextView tvAccount = view.findViewById(R.id.tv_account_email);

        updateThemeLabel();
        btnTheme.setOnClickListener(v -> {
            ThemeHelper.toggleTheme(requireContext());
            updateThemeLabel();
        });

        selectedProvider = AiConfig.getProvider(requireContext());
        refreshProviderUi();

        btnGemini.setOnClickListener(v -> {
            selectedProvider = AiConfig.PROVIDER_GEMINI;
            AiConfig.setProvider(requireContext(), selectedProvider);
            refreshProviderUi();
        });
        btnGroq.setOnClickListener(v -> {
            selectedProvider = AiConfig.PROVIDER_GROQ;
            AiConfig.setProvider(requireContext(), selectedProvider);
            refreshProviderUi();
        });

        view.findViewById(R.id.btn_save_ai).setOnClickListener(v -> {
            AiConfig.setModel(requireContext(), selectedProvider, etModel.getText().toString());
            AiConfig.setByoKey(requireContext(), selectedProvider, etApiKey.getText().toString());
            tvStatus.setText("SAVED " + selectedProvider + " CONFIG.");
        });

        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user != null && user.getEmail() != null) {
            tvAccount.setText("ACCOUNT: " + user.getEmail());
        }

        view.findViewById(R.id.btn_sign_out).setOnClickListener(v -> signOut());
        view.findViewById(R.id.btn_delete_account).setOnClickListener(v -> confirmDeleteAccount());
    }

    private void updateThemeLabel() {
        boolean dark = ThemeHelper.isDarkMode(requireContext());
        btnTheme.setText(dark ? "THEME: [DARK]" : "THEME: [LIGHT]");
    }

    private void refreshProviderUi() {
        int bgPrimary = ContextCompat.getColor(requireContext(), R.color.bg_primary);
        int inkPrimary = ContextCompat.getColor(requireContext(), R.color.ink_primary);
        boolean isGemini = AiConfig.PROVIDER_GEMINI.equals(selectedProvider);

        btnGemini.setBackgroundResource(isGemini ? R.drawable.bg_eink_box_active : R.drawable.bg_eink_box);
        btnGemini.setTextColor(isGemini ? bgPrimary : inkPrimary);
        btnGroq.setBackgroundResource(!isGemini ? R.drawable.bg_eink_box_active : R.drawable.bg_eink_box);
        btnGroq.setTextColor(!isGemini ? bgPrimary : inkPrimary);

        etModel.setText(AiConfig.getModel(requireContext()));
        etApiKey.setText(AiConfig.getSavedByoKey(requireContext(), selectedProvider));
    }

    private void signOut() {
        FirebaseAuth.getInstance().signOut();
        Intent intent = new Intent(requireContext(), AuthActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
    }

    private void confirmDeleteAccount() {
        new AlertDialog.Builder(requireContext())
                .setTitle("Delete Account")
                .setMessage("This will permanently delete your Firebase account, Firestore data, and local history.")
                .setPositiveButton("DELETE", (d, w) -> deleteAccount())
                .setNegativeButton("CANCEL", null)
                .show();
    }

    private void deleteAccount() {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        new AppDbHelper(requireContext()).clearAllData();
        AiConfig.clearAll(requireContext());
        if (user == null) {
            signOut();
            return;
        }
        String uid = user.getUid();
        FirebaseFirestore.getInstance().collection("users").document(uid).delete();
        user.delete()
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        signOut();
                    } else {
                        String msg = task.getException() != null ? task.getException().getMessage() : "Re-authentication required.";
                        tvStatus.setText("DELETE FAILED: " + msg);
                    }
                });
    }
}
