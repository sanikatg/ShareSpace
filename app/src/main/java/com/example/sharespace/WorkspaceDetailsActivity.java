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
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.progressindicator.LinearProgressIndicator;
import java.util.ArrayList;
import java.util.List;

public class WorkspaceDetailsActivity extends AppCompatActivity {

    private WorkspaceDetailsViewModel viewModel;
    private String workspaceId;

    private final List<Member> members = new ArrayList<>();
    private final List<Task> tasks = new ArrayList<>();
    private MemberAdapter memberAdapter;
    private TaskAdapter taskAdapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_workspace_details);
        UiUtils.applyInsets(findViewById(R.id.main));

        workspaceId = getIntent().getStringExtra("workspace_id");
        String workspaceName = getIntent().getStringExtra("workspace_name");
        if (workspaceName == null) workspaceName = "Workspace";

        viewModel = new ViewModelProvider(this).get(WorkspaceDetailsViewModel.class);
        viewModel.setWorkspaceId(workspaceId);

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setTitle(workspaceName);
        toolbar.setNavigationOnClickListener(v -> finish());

        final String wsName = workspaceName;
        toolbar.inflateMenu(R.menu.workspace_menu);
        toolbar.getMenu().findItem(R.id.action_delete_workspace).setVisible(false); // Admin only
        toolbar.setOnMenuItemClickListener(item -> {
            if (item.getItemId() == R.id.action_delete_workspace) confirmDeleteWorkspace(wsName);
            return true;
        });

        ((TextView) findViewById(R.id.tvInitial)).setText(workspaceName.substring(0, 1).toUpperCase());
        ((TextView) findViewById(R.id.tvName)).setText(workspaceName);

        TextView tvInfo = findViewById(R.id.tvInfo);
        TextView tvTasksHeading = findViewById(R.id.tvTasksHeading);
        TextView tvNoTasks = findViewById(R.id.tvNoTasks);
        MaterialButton btnAddMember = findViewById(R.id.btnAddMember);
        MaterialButton btnCreateTask = findViewById(R.id.btnCreateTask);
        LinearProgressIndicator progress = findViewById(R.id.progressDetails);

        // Lists
        RecyclerView rvMembers = findViewById(R.id.rvMembers);
        rvMembers.setLayoutManager(new LinearLayoutManager(this));
        memberAdapter = new MemberAdapter(members, this::confirmRemove);
        rvMembers.setAdapter(memberAdapter);

        RecyclerView rvTasks = findViewById(R.id.rvTasks);
        rvTasks.setLayoutManager(new LinearLayoutManager(this));
        taskAdapter = new TaskAdapter(tasks);
        taskAdapter.setShowAssignee(true);
        taskAdapter.setOnTaskClick(t -> TaskUtils.chooseAction(this, t,
                Boolean.TRUE.equals(viewModel.isAdmin().getValue()),
                new TaskUtils.ActionListener() {
                    @Override
                    public void onStatus(String newStatus) {
                        viewModel.updateStatus(t, newStatus);
                    }

                    @Override
                    public void onDelete() {
                        viewModel.deleteTask(t);
                    }
                }));
        rvTasks.setAdapter(taskAdapter);

        // Buttons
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

        // The screen only observes the ViewModel
        viewModel.getMembers().observe(this, list -> {
            boolean isAdmin = Boolean.TRUE.equals(viewModel.isAdmin().getValue());
            members.clear();
            members.addAll(list);
            memberAdapter.setViewer(isAdmin, viewModel.getMyUid());
            memberAdapter.notifyDataSetChanged();
            tvInfo.setText(members.size() + (members.size() == 1 ? " Member" : " Members")
                    + (isAdmin ? " · You are Admin" : " · You are Member"));
        });

        viewModel.isAdmin().observe(this, isAdmin -> {
            // Only Admins can add members, create tasks and delete the workspace
            btnAddMember.setVisibility(isAdmin ? View.VISIBLE : View.GONE);
            btnCreateTask.setVisibility(isAdmin ? View.VISIBLE : View.GONE);
            toolbar.getMenu().findItem(R.id.action_delete_workspace).setVisible(isAdmin);
        });

        viewModel.isDeleted().observe(this, deleted -> {
            if (deleted) {
                Toast.makeText(this, "Workspace deleted", Toast.LENGTH_SHORT).show();
                finish();
            }
        });

        viewModel.getTasks().observe(this, list -> {
            tasks.clear();
            tasks.addAll(list);
            taskAdapter.notifyDataSetChanged();
            tvTasksHeading.setText("Tasks · " + tasks.size());
            tvNoTasks.setVisibility(tasks.isEmpty() ? View.VISIBLE : View.GONE);
        });

        viewModel.isLoading().observe(this, loading ->
                progress.setVisibility(loading ? View.VISIBLE : View.GONE));

        viewModel.getError().observe(this, message -> {
            if (message != null) {
                Toast.makeText(this, message, Toast.LENGTH_LONG).show();
                viewModel.clearError();
            }
        });

        viewModel.getMessage().observe(this, message -> {
            if (message != null) {
                Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
                viewModel.clearMessage();
            }
        });
    }

    // Reload after coming back from Create Task
    @Override
    protected void onResume() {
        super.onResume();
        viewModel.load();
    }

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
                .setPositiveButton("Add", (d, w) -> {
                    String email = input.getText().toString().trim().toLowerCase();
                    if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
                        Toast.makeText(this, "Enter a valid email", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    viewModel.addMember(email);
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void confirmRemove(Member member) {
        new MaterialAlertDialogBuilder(this)
                .setTitle("Remove " + member.getName() + "?")
                .setMessage("They will lose access to this workspace.")
                .setPositiveButton("Remove", (d, w) -> viewModel.removeMember(member))
                .setNegativeButton("Cancel", null)
                .show();
    }
    private void confirmDeleteWorkspace(String name) {
        new MaterialAlertDialogBuilder(this)
                .setTitle("Delete \"" + name + "\"?")
                .setMessage("All of its tasks and memberships will be permanently deleted "
                        + "for everyone. This cannot be undone.")
                .setPositiveButton("Delete", (d, w) -> viewModel.deleteWorkspace())
                .setNegativeButton("Cancel", null)
                .show();
    }
}