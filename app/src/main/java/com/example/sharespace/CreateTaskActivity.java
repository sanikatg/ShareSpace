package com.example.sharespace;

import android.app.DatePickerDialog;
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
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

public class CreateTaskActivity extends AppCompatActivity {

    private static final String[] MONTHS = {"Jan", "Feb", "Mar", "Apr", "May", "Jun",
            "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"};

    private CreateTaskViewModel viewModel;

    private final List<String> memberIds = new ArrayList<>();
    private final List<String> memberNames = new ArrayList<>();
    private int selectedMember = -1;

    private long startMillis = 0;
    private long deadlineMillis = 0;
    private TextInputLayout tilDeadline;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_create_task);
        UiUtils.applyInsets(findViewById(R.id.main));

        viewModel = new ViewModelProvider(this).get(CreateTaskViewModel.class);
        viewModel.setWorkspaceId(getIntent().getStringExtra("workspace_id"));
        String myUid = new AuthRepository().getUid();

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());

        MaterialAutoCompleteTextView actAssignTo = findViewById(R.id.actAssignTo);
        MaterialAutoCompleteTextView actPriority = findViewById(R.id.actPriority);
        TextInputEditText etTitle = findViewById(R.id.etTitle);
        TextInputEditText etDescription = findViewById(R.id.etDescription);
        TextInputEditText etStart = findViewById(R.id.etStart);
        TextInputEditText etDeadline = findViewById(R.id.etDeadline);
        TextInputLayout tilTitle = findViewById(R.id.tilTitle);
        TextInputLayout tilStart = findViewById(R.id.tilStart);
        tilDeadline = findViewById(R.id.tilDeadline);
        MaterialButton btnCreate = findViewById(R.id.btnCreate);

        String[] priorities = {"Low", "Medium", "High"};
        actPriority.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, priorities));
        actPriority.setText(priorities[1], false);

        actAssignTo.setOnItemClickListener((parent, view, position, id) ->
                selectedMember = memberNames.indexOf((String) parent.getItemAtPosition(position)));

        etStart.setOnClickListener(v -> pickDate(etStart, false));
        tilStart.setEndIconOnClickListener(v -> pickDate(etStart, false));
        etDeadline.setOnClickListener(v -> pickDate(etDeadline, true));
        tilDeadline.setEndIconOnClickListener(v -> pickDate(etDeadline, true));

        btnCreate.setOnClickListener(v -> {
            String title = etTitle.getText() == null ? "" : etTitle.getText().toString().trim();
            String description = etDescription.getText() == null ? ""
                    : etDescription.getText().toString().trim();

            if (title.isEmpty()) {
                tilTitle.setError("Enter a task title");
                return;
            }
            tilTitle.setError(null);

            if (selectedMember < 0 || selectedMember >= memberIds.size()) {
                Toast.makeText(this, "Members are still loading, try again", Toast.LENGTH_SHORT).show();
                return;
            }
            if (deadlineMillis == 0) {
                tilDeadline.setError("Pick a deadline");
                return;
            }
            long start = startMillis == 0 ? System.currentTimeMillis() : startMillis;
            if (deadlineMillis < start) {
                tilDeadline.setError("Deadline cannot be before the start date");
                return;
            }

            viewModel.createTask(title, description,
                    memberIds.get(selectedMember), memberNames.get(selectedMember),
                    actPriority.getText().toString(), start, deadlineMillis);
        });

        // The screen only observes the ViewModel
        viewModel.getMembers().observe(this, list -> {
            List<Member> sorted = new ArrayList<>(list);
            sorted.sort((a, b) -> a.getName().compareToIgnoreCase(b.getName()));

            memberIds.clear();
            memberNames.clear();
            for (Member m : sorted) {
                memberIds.add(m.getUserId());
                memberNames.add(m.getName());
            }
            if (memberNames.isEmpty()) return;

            actAssignTo.setAdapter(new ArrayAdapter<>(this,
                    android.R.layout.simple_list_item_1, memberNames));

            // Default to yourself
            selectedMember = Math.max(0, memberIds.indexOf(myUid));
            actAssignTo.setText(memberNames.get(selectedMember), false);
        });

        viewModel.isLoading().observe(this, loading -> {
            btnCreate.setEnabled(!loading);
            btnCreate.setText(loading ? "Creating..." : "Create Task");
        });

        viewModel.isCreated().observe(this, created -> {
            if (created) {
                Toast.makeText(this, "Task created", Toast.LENGTH_SHORT).show();
                finish();
            }
        });

        viewModel.getError().observe(this, message -> {
            if (message != null) {
                Toast.makeText(this, message, Toast.LENGTH_LONG).show();
                viewModel.clearError();
            }
        });

        viewModel.loadMembers();
    }

    private void pickDate(TextInputEditText target, boolean isDeadline) {
        Calendar now = Calendar.getInstance();
        new DatePickerDialog(this, (view, year, month, day) -> {
            Calendar c = Calendar.getInstance();
            if (isDeadline) {
                c.set(year, month, day, 23, 59, 59); // due by the end of that day
            } else {
                c.set(year, month, day, 0, 0, 0);
            }
            c.set(Calendar.MILLISECOND, 0);

            if (isDeadline) {
                deadlineMillis = c.getTimeInMillis();
                tilDeadline.setError(null);
            } else {
                startMillis = c.getTimeInMillis();
            }
            target.setText(day + " " + MONTHS[month] + " " + year);
        }, now.get(Calendar.YEAR), now.get(Calendar.MONTH), now.get(Calendar.DAY_OF_MONTH)).show();
    }
}