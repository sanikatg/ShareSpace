package com.example.sharespace;

import android.content.Intent;
import android.os.Bundle;
import android.text.InputType;
import android.util.Patterns;
import android.view.View;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class WorkspaceDetailsActivity extends AppCompatActivity {

    private FirebaseFirestore db;
    private String workspaceId;
    private String myUid;
    private String workspaceName;

    private final List<Member> members = new ArrayList<>();
    private MemberAdapter memberAdapter;
    private TextView tvInfo;
    private MaterialButton btnAddMember, btnCreateTask;

    private final List<Task> tasks = new ArrayList<>();
    private TaskAdapter taskAdapter;
    private boolean isAdmin = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_workspace_details);
        UiUtils.applyInsets(findViewById(R.id.main));

        db = FirebaseFirestore.getInstance();
        myUid = FirebaseAuth.getInstance().getCurrentUser().getUid();
        workspaceId = getIntent().getStringExtra("workspace_id");
        workspaceName = getIntent().getStringExtra("workspace_name");
        if (workspaceName == null) workspaceName = "Workspace";

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setTitle(workspaceName);
        toolbar.setNavigationOnClickListener(v -> finish());

        ((TextView) findViewById(R.id.tvInitial)).setText(workspaceName.substring(0, 1).toUpperCase());
        ((TextView) findViewById(R.id.tvName)).setText(workspaceName);
        tvInfo = findViewById(R.id.tvInfo);
        btnAddMember = findViewById(R.id.btnAddMember);
        btnCreateTask = findViewById(R.id.btnCreateTask);

        // Members (real data)
        RecyclerView rvMembers = findViewById(R.id.rvMembers);
        rvMembers.setLayoutManager(new LinearLayoutManager(this));
        memberAdapter = new MemberAdapter(members, this::confirmRemove);
        rvMembers.setAdapter(memberAdapter);

        // Tasks are still sample data until the tasks step
        RecyclerView rvTasks = findViewById(R.id.rvTasks);
        rvTasks.setLayoutManager(new LinearLayoutManager(this));
        taskAdapter = new TaskAdapter(tasks);
        taskAdapter.setShowAssignee(true);
        taskAdapter.setOnTaskClick(t -> TaskUtils.showActions(this, t, isAdmin, this::loadTasks));
        rvTasks.setAdapter(taskAdapter);

        btnAddMember.setOnClickListener(v -> showAddMemberDialog());

        btnCreateTask.setOnClickListener(v -> {
            Intent intent = new Intent(this, CreateTaskActivity.class);
            intent.putExtra("workspace_id", workspaceId);
            startActivity(intent);
        });

        // View Tasks / View Members toggle
        View membersHeading = findViewById(R.id.tvMembersHeading);
        MaterialButton btnViewTasks = findViewById(R.id.btnViewTasks);
        final boolean[] tasksOnly = {false};
        btnViewTasks.setOnClickListener(v -> {
            tasksOnly[0] = !tasksOnly[0];
            int visibility = tasksOnly[0] ? View.GONE : View.VISIBLE;
            membersHeading.setVisibility(visibility);
            rvMembers.setVisibility(visibility);
            btnViewTasks.setText(tasksOnly[0] ? "View Members" : "View Tasks");
        });

        loadMembers();
    }
    @Override
    protected void onResume() {
        super.onResume();
        loadTasks(); // refresh after coming back from Create Task
    }

    private void loadTasks() {
        db.collection("tasks").whereEqualTo("workspaceId", workspaceId).get()
                .addOnSuccessListener(snap -> {
                    List<Task> loaded = new ArrayList<>();
                    for (DocumentSnapshot d : snap.getDocuments()) loaded.add(TaskUtils.fromDoc(d));
                    TaskUtils.sortByDeadline(loaded);

                    tasks.clear();
                    tasks.addAll(loaded);
                    taskAdapter.notifyDataSetChanged();
                    ((TextView) findViewById(R.id.tvTasksHeading)).setText("Tasks · " + tasks.size());
                    findViewById(R.id.tvNoTasks).setVisibility(tasks.isEmpty() ? View.VISIBLE : View.GONE);
                })
                .addOnFailureListener(e -> Toast.makeText(this,
                        "Could not load tasks: " + e.getMessage(), Toast.LENGTH_LONG).show());
    }

    // Load memberships of this workspace, then each member's name from USERS
    private void loadMembers() {
        db.collection("memberships").whereEqualTo("workspaceId", workspaceId).get()
                .addOnSuccessListener(snap -> {
                    List<DocumentSnapshot> docs = snap.getDocuments();
                    List<Member> loaded = new ArrayList<>();
                    if (docs.isEmpty()) {
                        showMembers(loaded);
                        return;
                    }
                    int[] remaining = {docs.size()};
                    for (DocumentSnapshot m : docs) {
                        String userId = m.getString("userId");
                        String role = m.getString("role");
                        db.collection("users").document(userId).get()
                                .addOnCompleteListener(task -> {
                                    String name = "Unknown";
                                    if (task.isSuccessful() && task.getResult().exists()
                                            && task.getResult().getString("name") != null) {
                                        name = task.getResult().getString("name");
                                    }
                                    loaded.add(new Member(userId, name,
                                            "ADMIN".equals(role) ? "Admin" : "Member"));
                                    remaining[0]--;
                                    if (remaining[0] == 0) showMembers(loaded);
                                });
                    }
                })
                .addOnFailureListener(e -> Toast.makeText(this,
                        "Could not load members: " + e.getMessage(), Toast.LENGTH_LONG).show());
    }

    private void showMembers(List<Member> loaded) {
        // Admins first, then alphabetical
        loaded.sort((a, b) -> {
            if (a.getRole().equals(b.getRole())) return a.getName().compareToIgnoreCase(b.getName());
            return a.getRole().equals("Admin") ? -1 : 1;
        });

        boolean isAdmin = false;
        for (Member m : loaded) {
            if (m.getUserId().equals(myUid) && m.getRole().equals("Admin")) isAdmin = true;
        }
        this.isAdmin = isAdmin;
        members.clear();
        members.addAll(loaded);
        memberAdapter.setViewer(isAdmin, myUid);
        memberAdapter.notifyDataSetChanged();

        tvInfo.setText(members.size() + (members.size() == 1 ? " Member" : " Members")
                + (isAdmin ? " · You are Admin" : " · You are Member"));

        // Only Admins can add members and create tasks
        btnAddMember.setVisibility(isAdmin ? View.VISIBLE : View.GONE);
        btnCreateTask.setVisibility(isAdmin ? View.VISIBLE : View.GONE);
    }

    // Add a member by the email they registered with
    private void showAddMemberDialog() {
        EditText input = new EditText(this);
        input.setHint("member@example.com");
        input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);

        FrameLayout container = new FrameLayout(this);
        int pad = (int) (20 * getResources().getDisplayMetrics().density);
        container.setPadding(pad, 8, pad, 0);
        container.addView(input);

        new MaterialAlertDialogBuilder(this)
                .setTitle("Add member")
                .setMessage("Enter the email they used to register on ShareSpace.")
                .setView(container)
                .setPositiveButton("Add", (d, w) ->
                        addMemberByEmail(input.getText().toString().trim().toLowerCase()))
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void addMemberByEmail(String email) {
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            Toast.makeText(this, "Enter a valid email", Toast.LENGTH_SHORT).show();
            return;
        }

        db.collection("users").whereEqualTo("email", email).limit(1).get()
                .addOnSuccessListener(snap -> {
                    if (snap.isEmpty()) {
                        Toast.makeText(this,
                                "No ShareSpace account with that email. Ask them to register first.",
                                Toast.LENGTH_LONG).show();
                        return;
                    }
                    String userId = snap.getDocuments().get(0).getString("userId");
                    String membershipId = workspaceId + "_" + userId;

                    db.collection("memberships").document(membershipId).get()
                            .addOnSuccessListener(existing -> {
                                if (existing.exists()) {
                                    Toast.makeText(this, "Already a member of this workspace",
                                            Toast.LENGTH_SHORT).show();
                                    return;
                                }
                                Map<String, Object> membership = new HashMap<>();
                                membership.put("membershipId", membershipId);
                                membership.put("workspaceId", workspaceId);
                                membership.put("userId", userId);
                                membership.put("role", "MEMBER");
                                membership.put("joinedAt", FieldValue.serverTimestamp());

                                db.collection("memberships").document(membershipId).set(membership)
                                        .addOnSuccessListener(a -> {
                                            Toast.makeText(this, "Member added", Toast.LENGTH_SHORT).show();
                                            loadMembers();
                                        })
                                        .addOnFailureListener(e -> Toast.makeText(this,
                                                "Failed: " + e.getMessage(), Toast.LENGTH_LONG).show());
                            });
                })
                .addOnFailureListener(e -> Toast.makeText(this,
                        "Failed: " + e.getMessage(), Toast.LENGTH_LONG).show());
    }

    private void confirmRemove(Member member) {
        new MaterialAlertDialogBuilder(this)
                .setTitle("Remove " + member.getName() + "?")
                .setMessage("They will lose access to this workspace.")
                .setPositiveButton("Remove", (d, w) ->
                        db.collection("memberships")
                                .document(workspaceId + "_" + member.getUserId())
                                .delete()
                                .addOnSuccessListener(a -> {
                                    Toast.makeText(this, "Member removed", Toast.LENGTH_SHORT).show();
                                    loadMembers();
                                })
                                .addOnFailureListener(e -> Toast.makeText(this,
                                        "Failed: " + e.getMessage(), Toast.LENGTH_LONG).show()))
                .setNegativeButton("Cancel", null)
                .show();
    }
}