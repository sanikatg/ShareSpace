package com.example.sharespace;

import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.MaterialAutoCompleteTextView;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.WriteBatch;
import java.util.HashMap;
import java.util.Map;

public class CreateWorkspaceActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_create_workspace);
        UiUtils.applyInsets(findViewById(R.id.main));

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());

        String[] types = {"Family", "Shared Apartment", "Student Group", "Caregiving", "Other"};
        MaterialAutoCompleteTextView actType = findViewById(R.id.actType);
        actType.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, types));
        actType.setText(types[0], false);

        TextInputLayout tilName = findViewById(R.id.tilName);
        TextInputEditText etName = findViewById(R.id.etName);
        TextInputEditText etDescription = findViewById(R.id.etDescription);
        MaterialButton btnCreate = findViewById(R.id.btnCreate);

        FirebaseFirestore db = FirebaseFirestore.getInstance();

        btnCreate.setOnClickListener(v -> {
            String name = etName.getText() == null ? "" : etName.getText().toString().trim();
            String description = etDescription.getText() == null ? "" : etDescription.getText().toString().trim();
            String type = actType.getText().toString();

            if (name.isEmpty()) {
                tilName.setError("Enter a workspace name");
                return;
            }
            tilName.setError(null);

            FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
            if (user == null) return;

            btnCreate.setEnabled(false);
            btnCreate.setText("Creating...");

            // The workspace document
            DocumentReference wsRef = db.collection("workspaces").document();
            String workspaceId = wsRef.getId();

            Map<String, Object> workspace = new HashMap<>();
            workspace.put("workspaceId", workspaceId);
            workspace.put("workspaceName", name);
            workspace.put("description", description);
            workspace.put("workspaceType", type);
            workspace.put("createdBy", user.getUid());
            workspace.put("createdAt", FieldValue.serverTimestamp());

            // The creator becomes ADMIN of this workspace
            String membershipId = workspaceId + "_" + user.getUid();
            Map<String, Object> membership = new HashMap<>();
            membership.put("membershipId", membershipId);
            membership.put("workspaceId", workspaceId);
            membership.put("userId", user.getUid());
            membership.put("role", "ADMIN");
            membership.put("joinedAt", FieldValue.serverTimestamp());

            // Write both together so we never get one without the other
            WriteBatch batch = db.batch();
            batch.set(wsRef, workspace);
            batch.set(db.collection("memberships").document(membershipId), membership);

            batch.commit()
                    .addOnSuccessListener(a -> {
                        Toast.makeText(this, "Workspace created", Toast.LENGTH_SHORT).show();
                        finish();
                    })
                    .addOnFailureListener(e -> {
                        btnCreate.setEnabled(true);
                        btnCreate.setText("Create Workspace");
                        Toast.makeText(this, "Failed: " + e.getMessage(), Toast.LENGTH_LONG).show();
                    });
        });
    }
}