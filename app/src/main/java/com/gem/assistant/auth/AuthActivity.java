package com.gem.assistant.auth;

import android.content.Intent;
import android.os.Bundle;
import android.os.CancellationSignal;
import android.widget.Button;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.credentials.Credential;
import androidx.credentials.CredentialManager;
import androidx.credentials.CredentialManagerCallback;
import androidx.credentials.CustomCredential;
import androidx.credentials.GetCredentialRequest;
import androidx.credentials.GetCredentialResponse;
import androidx.credentials.exceptions.GetCredentialException;

import com.gem.assistant.MainActivity;
import com.gem.assistant.R;
import com.gem.assistant.ThemeHelper;
import com.google.android.libraries.identity.googleid.GetGoogleIdOption;
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential;
import com.google.firebase.auth.AuthCredential;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.GoogleAuthProvider;

import java.util.concurrent.Executors;

public class AuthActivity extends AppCompatActivity {
    private FirebaseAuth firebaseAuth;
    private TextView tvStatus;
    private Button btnSignIn;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        ThemeHelper.applySavedTheme(this);
        super.onCreate(savedInstanceState);

        firebaseAuth = FirebaseAuth.getInstance();
        if (firebaseAuth.getCurrentUser() != null) {
            goToMain();
            return;
        }

        setContentView(R.layout.activity_auth);
        ThemeHelper.applyImmersiveMode(this);
        tvStatus = findViewById(R.id.tv_auth_status);
        btnSignIn = findViewById(R.id.btn_google_sign_in);
        btnSignIn.setOnClickListener(v -> launchGoogleSignIn());
    }

    private void launchGoogleSignIn() {
        btnSignIn.setEnabled(false);
        tvStatus.setText("AUTHENTICATING...");

        String webClientId = getString(R.string.default_web_client_id);
        GetGoogleIdOption googleIdOption = new GetGoogleIdOption.Builder()
                .setFilterByAuthorizedAccounts(false)
                .setServerClientId(webClientId)
                .setAutoSelectEnabled(true)
                .build();

        GetCredentialRequest request = new GetCredentialRequest.Builder()
                .addCredentialOption(googleIdOption)
                .build();

        CredentialManager credentialManager = CredentialManager.create(this);
        credentialManager.getCredentialAsync(
                this,
                request,
                new CancellationSignal(),
                Executors.newSingleThreadExecutor(),
                new CredentialManagerCallback<>() {
                    @Override
                    public void onResult(GetCredentialResponse response) {
                        handleCredential(response.getCredential());
                    }

                    @Override
                    public void onError(@NonNull GetCredentialException e) {
                        runOnUiThread(() -> {
                            btnSignIn.setEnabled(true);
                            tvStatus.setText("SIGN-IN FAILED: " + e.getMessage());
                        });
                    }
                }
        );
    }

    private void handleCredential(Credential credential) {
        if (credential instanceof CustomCredential
                && GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL.equals(credential.getType())) {
            GoogleIdTokenCredential googleCred = GoogleIdTokenCredential.createFrom(credential.getData());
            AuthCredential firebaseCred = GoogleAuthProvider.getCredential(googleCred.getIdToken(), null);
            firebaseAuth.signInWithCredential(firebaseCred)
                    .addOnSuccessListener(authResult -> goToMain())
                    .addOnFailureListener(e -> runOnUiThread(() -> {
                        btnSignIn.setEnabled(true);
                        tvStatus.setText("FIREBASE AUTH ERROR: " + e.getMessage());
                    }));
        } else {
            runOnUiThread(() -> {
                btnSignIn.setEnabled(true);
                tvStatus.setText("UNSUPPORTED CREDENTIAL TYPE");
            });
        }
    }

    private void goToMain() {
        startActivity(new Intent(this, MainActivity.class));
        finish();
    }
}
