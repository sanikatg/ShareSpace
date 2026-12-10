package com.example.sharespace;

import android.app.DatePickerDialog;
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
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.WriteBatch;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class CreateTaskActivity extends AppCompatActivity {

    private static final String[] MONTHS = {"Jan", "Feb", "Mar", "Apr", "May", "Jun",
            "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"};

    private FirebaseFirestore db;
    private String workspaceId;
    private String myUid;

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

        db = FirebaseFirestore.getInstance();
        workspaceId = getIntent().getStringExtra("workspace_id");
        myUid = FirebaseAuth.getInstance().getCurrentUser().getUid();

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

        // The "Assign to" list is filled with the real members of this workspace
        actAssignTo.setOnItemClickListener((parent, view, position, id) ->
                selectedMember = memberNames.indexOf((String) parent.getItemAtPosition(position)));
        loadMembers(actAssignTo);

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

            btnCreate.setEnabled(false);
            btnCreate.setText("Creating...");

            String assigneeId = memberIds.get(selectedMember);
            String assigneeName = memberNames.get(selectedMember);

            DocumentReference taskRef = db.collection("tasks").document();
            Map<String, Object> task = new HashMap<>();
            task.put("taskId", taskRef.getId());
            task.put("workspaceId", workspaceId);
            task.put("title", title);
            task.put("description", description);
            task.put("assignedTo", assigneeId);
            task.put("assignedToName", assigneeName);
            task.put("createdBy", myUid);
            task.put("startDate", start);
            task.put("deadline", deadlineMillis);
            task.put("priority", actPriority.getText().toString().toUpperCase());
            task.put("status", "PENDING");
            task.put("createdAt", FieldValue.serverTimestamp());

            WriteBatch batch = db.batch();
            batch.set(taskRef, task);

            // Tell the assignee, unless they assigned it to themselves
            if (!assigneeId.equals(myUid)) {
                DocumentReference nRef = db.collection("notifications").document();
                batch.set(nRef, TaskUtils.notificationData(nRef.getId(), assigneeId, workspaceId,
                        taskRef.getId(), "New task assigned to you: " + title));
            }

            batch.commit()
                    .addOnSuccessListener(a -> {
                        Toast.makeText(this, "Task created", Toast.LENGTH_SHORT).show();
                        finish();
                    })
                    .addOnFailureListener(e -> {
                        btnCreate.setEnabled(true);
                        btnCreate.setText("Create Task");
                        Toast.makeText(this, "Failed: " + e.getMessage(), Toast.LENGTH_LONG).show();
                    });
        });
    }

    private void loadMembers(MaterialAutoCompleteTextView dropdown) {
        db.collection("memberships").whereEqualTo("workspaceId", workspaceId).get()
                .addOnSuccessListener(snap -> {
                    List<DocumentSnapshot> docs = snap.getDocuments();
                    if (docs.isEmpty()) return;
                    int[] remaining = {docs.size()};
                    List<String[]> loaded = new ArrayList<>(); // {userId, name}

                    for (DocumentSnapshot m : docs) {
                        String userId = m.getString("userId");
                        db.collection("users").document(userId).get().addOnCompleteListener(task -> {
                            String name = "Unknown";
                            if (task.isSuccessful() && task.getResult().exists()
                                    && task.getResult().getString("name") != null) {
                                name = task.getResult().getString("name");
                            }
                            loaded.add(new String[]{userId, name});
                            remaining[0]--;
                            if (remaining[0] == 0) applyMembers(dropdown, loaded);
                        });
                    }
                })
                .addOnFailureListener(e -> Toast.makeText(this,
                        "Could not load members: " + e.getMessage(), Toast.LENGTH_LONG).show());
    }

    private void applyMembers(MaterialAutoCompleteTextView dropdown, List<String[]> loaded) {
        loaded.sort((a, b) -> a[1].compareToIgnoreCase(b[1]));
        memberIds.clear();
        memberNames.clear();
        for (String[] m : loaded) {
            memberIds.add(m[0]);
            memberNames.add(m[1]);
        }
        dropdown.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, memberNames));

        // Default to yourself
        selectedMember = Math.max(0, memberIds.indexOf(myUid));
        dropdown.setText(memberNames.get(selectedMember), false);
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