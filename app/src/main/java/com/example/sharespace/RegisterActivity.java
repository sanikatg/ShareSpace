package com.example.sharespace;

import android.content.Intent;
import android.os.Bundle;
import android.util.Patterns;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.UserProfileChangeRequest;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import java.util.HashMap;
import java.util.Map;

public class RegisterActivity extends AppCompatActivity {

    private FirebaseAuth auth;
    private FirebaseFirestore db;
    private MaterialButton btnRegister;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);

        auth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        TextInputEditText etName = findViewById(R.id.etName);
        TextInputEditText etEmail = findViewById(R.id.etEmail);
        TextInputEditText etPassword = findViewById(R.id.etPassword);
        TextInputEditText etConfirm = findViewById(R.id.etConfirm);
        btnRegister = findViewById(R.id.btnRegister);

        btnRegister.setOnClickListener(v -> {
            String name = text(etName);
            String email = text(etEmail);
            String password = text(etPassword);
            String confirm = text(etConfirm);

            // Validation
            if (name.isEmpty()) { etName.setError("Enter your name"); return; }
            if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
                etEmail.setError("Enter a valid email"); return;
            }
            if (password.length() < 6) {
                etPassword.setError("Password must be at least 6 characters"); return;
            }
            if (!password.equals(confirm)) {
                etConfirm.setError("Passwords do not match"); return;
            }

            setLoading(true);

            // 1. Create the account in Firebase Authentication
            auth.createUserWithEmailAndPassword(email, password)
                    .addOnSuccessListener(result -> {
                        FirebaseUser user = result.getUser();
                        // 2. Save the name on the account
                        UserProfileChangeRequest request = new UserProfileChangeRequest.Builder()
                                .setDisplayName(name).build();
                        user.updateProfile(request).addOnCompleteListener(task ->
                                saveUserAndContinue(user, name, email));
                    })
                    .addOnFailureListener(e -> {
                        setLoading(false);
                        Toast.makeText(this, ErrorUtils.friendly(e), Toast.LENGTH_LONG).show();
                    });
        });

        findViewById(R.id.tvLogin).setOnClickListener(v -> finish());
    }

    // 3. Save a profile document in the USERS collection
    private void saveUserAndContinue(FirebaseUser user, String name, String email) {
        Map<String, Object> data = new HashMap<>();
        data.put("userId", user.getUid());
        data.put("name", name);
        data.put("email", email.toLowerCase());
        data.put("profileImage", "");
        data.put("createdAt", FieldValue.serverTimestamp());

        db.collection("users").document(user.getUid()).set(data)
                .addOnCompleteListener(task -> {
                    Intent intent = new Intent(this, MainActivity.class);
                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                    startActivity(intent);
                });
    }

    private void setLoading(boolean loading) {
        btnRegister.setEnabled(!loading);
        btnRegister.setText(loading ? "Creating account..." : "Register");
    }

    private String text(TextInputEditText field) {
        return field.getText() == null ? "" : field.getText().toString().trim();
    }
}