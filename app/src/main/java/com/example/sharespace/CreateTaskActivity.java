package com.example.sharespace;

import android.app.DatePickerDialog;
import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.textfield.MaterialAutoCompleteTextView;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import java.util.Calendar;

public class CreateTaskActivity extends AppCompatActivity {

    private static final String[] MONTHS = {"Jan", "Feb", "Mar", "Apr", "May", "Jun",
            "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"};

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_create_task);
        UiUtils.applyInsets(findViewById(R.id.main));

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());

        // Assign-to dropdown (later: members of the workspace)
        String[] people = {"Sanika", "Rahul", "Priya", "Ananya"};
        MaterialAutoCompleteTextView actAssignTo = findViewById(R.id.actAssignTo);
        actAssignTo.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, people));
        actAssignTo.setText(people[0], false);

        // Priority dropdown
        String[] priorities = {"Low", "Medium", "High"};
        MaterialAutoCompleteTextView actPriority = findViewById(R.id.actPriority);
        actPriority.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, priorities));
        actPriority.setText(priorities[1], false);

        // Date pickers
        TextInputEditText etStart = findViewById(R.id.etStart);
        TextInputEditText etDeadline = findViewById(R.id.etDeadline);
        TextInputLayout tilStart = findViewById(R.id.tilStart);
        TextInputLayout tilDeadline = findViewById(R.id.tilDeadline);

        etStart.setOnClickListener(v -> pickDate(etStart));
        tilStart.setEndIconOnClickListener(v -> pickDate(etStart));
        etDeadline.setOnClickListener(v -> pickDate(etDeadline));
        tilDeadline.setEndIconOnClickListener(v -> pickDate(etDeadline));

        TextInputLayout tilTitle = findViewById(R.id.tilTitle);
        TextInputEditText etTitle = findViewById(R.id.etTitle);

        // Demo only: nothing is saved yet
        findViewById(R.id.btnCreate).setOnClickListener(v -> {
            String title = etTitle.getText() == null ? "" : etTitle.getText().toString().trim();
            if (title.isEmpty()) {
                tilTitle.setError("Enter a task title");
                return;
            }
            tilTitle.setError(null);
            Toast.makeText(this, "Task \"" + title + "\" created (demo)", Toast.LENGTH_SHORT).show();
            finish();
        });
    }

    private void pickDate(TextInputEditText target) {
        Calendar c = Calendar.getInstance();
        new DatePickerDialog(this, (view, year, month, day) ->
                target.setText(day + " " + MONTHS[month] + " " + year),
                c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH)).show();
    }
}