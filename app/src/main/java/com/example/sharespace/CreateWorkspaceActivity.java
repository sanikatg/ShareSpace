package com.example.sharespace;

import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.MaterialAutoCompleteTextView;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

public class CreateWorkspaceActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_create_workspace);
        UiUtils.applyInsets(findViewById(R.id.main));

        CreateWorkspaceViewModel viewModel =
                new ViewModelProvider(this).get(CreateWorkspaceViewModel.class);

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

        btnCreate.setOnClickListener(v -> {
            String name = etName.getText() == null ? "" : etName.getText().toString().trim();
            String description = etDescription.getText() == null ? ""
                    : etDescription.getText().toString().trim();

            if (name.isEmpty()) {
                tilName.setError("Enter a workspace name");
                return;
            }
            tilName.setError(null);
            viewModel.create(name, description, actType.getText().toString());
        });

        viewModel.isLoading().observe(this, loading -> {
            btnCreate.setEnabled(!loading);
            btnCreate.setText(loading ? "Creating..." : "Create Workspace");
        });

        viewModel.isCreated().observe(this, created -> {
            if (created) {
                Toast.makeText(this, "Workspace created", Toast.LENGTH_SHORT).show();
                finish();
            }
        });

        viewModel.getError().observe(this, message -> {
            if (message != null) {
                Toast.makeText(this, message, Toast.LENGTH_LONG).show();
                viewModel.clearError();
            }
        });
    }
}