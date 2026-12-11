package com.example.sharespace;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.AggregateSource;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

public class HomeFragment extends Fragment {

    private final List<Workspace> workspaces = new ArrayList<>();
    private WorkspaceAdapter workspaceAdapter;
    private TextView tvEmpty;
    private TextView tvEmptyTasks;
    private FirebaseFirestore db;
    private final List<Task> todayTasks = new ArrayList<>();
    private TaskAdapter taskAdapter;


    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_home, container, false);
        db = FirebaseFirestore.getInstance();

        // Greeting with the real first name
        int hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
        String greeting = hour < 12 ? "Good morning" : hour < 17 ? "Good afternoon" : "Good evening";
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        String first = "there";
        if (user != null && user.getDisplayName() != null && !user.getDisplayName().isEmpty()) {
            first = user.getDisplayName().split(" ")[0];
        }
        ((TextView) view.findViewById(R.id.tvGreeting)).setText(greeting + ", " + first + " 👋");

        tvEmpty = view.findViewById(R.id.tvEmptyWorkspaces);
        tvEmptyTasks = view.findViewById(R.id.tvEmptyTasks);

        // Workspaces now come from Firestore
        RecyclerView rvWorkspaces = view.findViewById(R.id.rvWorkspaces);
        rvWorkspaces.setLayoutManager(
                new LinearLayoutManager(requireContext(), LinearLayoutManager.HORIZONTAL, false));
        workspaceAdapter = new WorkspaceAdapter(workspaces, w -> {
            Intent intent = new Intent(requireContext(), WorkspaceDetailsActivity.class);
            intent.putExtra("workspace_id", w.getId());
            intent.putExtra("workspace_name", w.getName());
            startActivity(intent);
        });
        rvWorkspaces.setAdapter(workspaceAdapter);

        RecyclerView rvTasks = view.findViewById(R.id.rvTasks);
        rvTasks.setLayoutManager(new LinearLayoutManager(requireContext()));
        taskAdapter = new TaskAdapter(todayTasks);
        taskAdapter.setOnTaskClick(t ->
                TaskUtils.showActions(requireActivity(), t, false, this::loadTodayTasks));
        rvTasks.setAdapter(taskAdapter);

        view.findViewById(R.id.btnCreateWorkspace).setOnClickListener(v ->
                startActivity(new Intent(requireContext(), CreateWorkspaceActivity.class)));

        return view;
    }

    // Reload every time Home becomes visible, so a new workspace shows up straight away
    @Override
    public void onResume() {
        super.onResume();
        loadWorkspaces();
        loadTodayTasks();
    }

    // My tasks that are due today or overdue and not finished yet
    private void loadTodayTasks() {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) return;

        db.collection("tasks").whereEqualTo("assignedTo", user.getUid()).get()
                .addOnSuccessListener(snap -> {
                    if (!isAdded()) return;
                    long endOfToday = TaskUtils.endOfToday();
                    List<Task> loaded = new ArrayList<>();
                    for (DocumentSnapshot d : snap.getDocuments()) {
                        Task t = TaskUtils.fromDoc(d);
                        if (!t.isCompleted() && t.getDeadlineMillis() <= endOfToday) loaded.add(t);
                    }
                    TaskUtils.sortByDeadline(loaded);
                    todayTasks.clear();
                    todayTasks.addAll(loaded);
                    taskAdapter.notifyDataSetChanged();
                    tvEmptyTasks.setVisibility(todayTasks.isEmpty() ? View.VISIBLE : View.GONE);
                });
    }

    // Step 1: find the workspaces this user belongs to
    private void loadWorkspaces() {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) return;

        db.collection("memberships")
                .whereEqualTo("userId", user.getUid())
                .get()
                .addOnSuccessListener(snapshot -> {
                    if (!isAdded()) return;
                    workspaces.clear();
                    workspaceAdapter.notifyDataSetChanged();
                    tvEmpty.setVisibility(snapshot.isEmpty() ? View.VISIBLE : View.GONE);

                    for (DocumentSnapshot m : snapshot.getDocuments()) {
                        String workspaceId = m.getString("workspaceId");
                        if (workspaceId != null) loadWorkspace(workspaceId);
                    }
                })
                .addOnFailureListener(e -> {
                    if (isAdded()) {
                        Toast.makeText(requireContext(), "Could not load: " + e.getMessage(),
                                Toast.LENGTH_LONG).show();
                    }
                });
    }

    // Step 2: load one workspace, then count its members and tasks
    private void loadWorkspace(String workspaceId) {
        db.collection("workspaces").document(workspaceId).get()
                .addOnSuccessListener(doc -> {
                    if (!isAdded() || !doc.exists()) return;
                    String name = doc.getString("workspaceName");
                    if (name == null) return;

                    db.collection("memberships").whereEqualTo("workspaceId", workspaceId)
                            .count().get(AggregateSource.SERVER)
                            .addOnSuccessListener(members ->
                                    db.collection("tasks").whereEqualTo("workspaceId", workspaceId)
                                            .count().get(AggregateSource.SERVER)
                                            .addOnSuccessListener(taskCount -> {
                                                if (!isAdded()) return;
                                                for (Workspace w : workspaces) {
                                                    if (w.getId().equals(workspaceId)) return; // no duplicates
                                                }
                                                workspaces.add(new Workspace(workspaceId, name,
                                                        (int) members.getCount(), (int) taskCount.getCount()));
                                                workspaces.sort((a, b) -> a.getName().compareToIgnoreCase(b.getName()));
                                                workspaceAdapter.notifyDataSetChanged();
                                            }));
                });
    }
}