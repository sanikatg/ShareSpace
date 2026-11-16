package com.example.sharespace;

import com.google.android.material.button.MaterialButton;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.widget.NestedScrollView;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.google.android.material.appbar.MaterialToolbar;
import java.util.ArrayList;
import java.util.List;

public class WorkspaceDetailsActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_workspace_details);
        UiUtils.applyInsets(findViewById(R.id.main));

        // Workspace name sent from the Home screen
        String name = getIntent().getStringExtra("workspace_name");
        if (name == null) name = "My Home";

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setTitle(name);
        toolbar.setNavigationOnClickListener(v -> finish());

        ((TextView) findViewById(R.id.tvInitial)).setText(name.substring(0, 1).toUpperCase());
        ((TextView) findViewById(R.id.tvName)).setText(name);

        // Dummy members (later: loaded from MEMBERSHIPS + USERS)
        List<Member> members = new ArrayList<>();
        members.add(new Member("Sanika", "Admin"));
        members.add(new Member("Rahul", "Member"));
        members.add(new Member("Priya", "Member"));
        members.add(new Member("Ananya", "Member"));

        RecyclerView rvMembers = findViewById(R.id.rvMembers);
        rvMembers.setLayoutManager(new LinearLayoutManager(this));
        rvMembers.setAdapter(new MemberAdapter(members));

        // Dummy tasks
        List<Task> tasks = new ArrayList<>();
        tasks.add(new Task("Buy groceries", "Today", "High", "To Do"));
        tasks.add(new Task("Clean kitchen", "Tomorrow", "Medium", "In Progress"));
        tasks.add(new Task("Pay electricity bill", "Today", "High", "To Do"));

        RecyclerView rvTasks = findViewById(R.id.rvTasks);
        rvTasks.setLayoutManager(new LinearLayoutManager(this));
        rvTasks.setAdapter(new TaskAdapter(tasks));

        // Buttons
        findViewById(R.id.btnAddMember).setOnClickListener(v ->
                Toast.makeText(this, "Invitation sent (demo)", Toast.LENGTH_SHORT).show());

        findViewById(R.id.btnCreateTask).setOnClickListener(v ->
                startActivity(new Intent(this, CreateTaskActivity.class)));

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
    }
}