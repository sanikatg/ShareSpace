package com.example.sharespace;

import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.textfield.MaterialAutoCompleteTextView;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

public class CreateWorkspaceActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_create_workspace);
        UiUtils.applyInsets(findViewById(R.id.main));

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());

        // Workspace type dropdown
        String[] types = {"Family", "Shared Apartment", "Student Group", "Caregiving", "Other"};
        MaterialAutoCompleteTextView actType = findViewById(R.id.actType);
        actType.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, types));
        actType.setText(types[0], false);

        TextInputLayout tilName = findViewById(R.id.tilName);
        TextInputEditText etName = findViewById(R.id.etName);

        // Demo only: nothing is saved yet
        findViewById(R.id.btnCreate).setOnClickListener(v -> {
            String name = etName.getText() == null ? "" : etName.getText().toString().trim();
            if (name.isEmpty()) {
                tilName.setError("Enter a workspace name");
                return;
            }
            tilName.setError(null);
            Toast.makeText(this, "Workspace \"" + name + "\" created (demo)", Toast.LENGTH_SHORT).show();
            finish();
        });
    }
}