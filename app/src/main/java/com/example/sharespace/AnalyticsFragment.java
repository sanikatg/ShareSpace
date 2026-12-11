package com.example.sharespace;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import com.google.android.material.progressindicator.LinearProgressIndicator;
import com.google.android.material.textfield.MaterialAutoCompleteTextView;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class AnalyticsFragment extends Fragment {

    private FirebaseFirestore db;
    private LayoutInflater layoutInflater;

    private final List<String> wsIds = new ArrayList<>();
    private final List<String> wsNames = new ArrayList<>();
    private String selectedId = null;
    private int loadToken = 0; // ignores results of an older, outdated load

    private MaterialAutoCompleteTextView actWorkspace;
    private TextView tvTotal, tvCompleted, tvPending, tvOverdue;
    private TextView tvPercent, tvProgressCaption, tvFairWork;
    private LinearProgressIndicator progressOverall;
    private LinearLayout workloadList;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_analytics, container, false);
        db = FirebaseFirestore.getInstance();
        layoutInflater = inflater;

        actWorkspace = view.findViewById(R.id.actWorkspace);
        tvTotal = view.findViewById(R.id.tvTotal);
        tvCompleted = view.findViewById(R.id.tvCompleted);
        tvPending = view.findViewById(R.id.tvPending);
        tvOverdue = view.findViewById(R.id.tvOverdue);
        tvPercent = view.findViewById(R.id.tvPercent);
        tvProgressCaption = view.findViewById(R.id.tvProgressCaption);
        tvFairWork = view.findViewById(R.id.tvFairWork);
        progressOverall = view.findViewById(R.id.progressOverall);
        workloadList = view.findViewById(R.id.workloadList);

        actWorkspace.setOnItemClickListener((parent, v, position, id) -> {
            selectedId = wsIds.get(position);
            loadAnalytics();
        });

        return view;
    }

    @Override
    public void onResume() {
        super.onResume();
        loadWorkspaces();
    }

    // Workspaces this user belongs to
    private void loadWorkspaces() {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) return;

        db.collection("memberships").whereEqualTo("userId", user.getUid()).get()
                .addOnSuccessListener(snap -> {
                    if (!isAdded()) return;
                    List<DocumentSnapshot> docs = snap.getDocuments();
                    if (docs.isEmpty()) {
                        showNoWorkspace();
                        return;
                    }
                    int[] remaining = {docs.size()};
                    List<String[]> loaded = new ArrayList<>(); // {id, name}

                    for (DocumentSnapshot m : docs) {
                        String wsId = m.getString("workspaceId");
                        if (wsId == null) {
                            if (--remaining[0] == 0) applyWorkspaces(loaded);
                            continue;
                        }
                        db.collection("workspaces").document(wsId).get().addOnCompleteListener(task -> {
                            if (task.isSuccessful() && task.getResult().exists()
                                    && task.getResult().getString("workspaceName") != null) {
                                loaded.add(new String[]{wsId, task.getResult().getString("workspaceName")});
                            }
                            if (--remaining[0] == 0) applyWorkspaces(loaded);
                        });
                    }
                })
                .addOnFailureListener(this::showError);
    }

    private void applyWorkspaces(List<String[]> loaded) {
        if (!isAdded()) return;
        if (loaded.isEmpty()) {
            showNoWorkspace();
            return;
        }
        loaded.sort((a, b) -> a[1].compareToIgnoreCase(b[1]));

        wsIds.clear();
        wsNames.clear();
        for (String[] w : loaded) {
            wsIds.add(w[0]);
            wsNames.add(w[1]);
        }
        actWorkspace.setAdapter(new ArrayAdapter<>(requireContext(),
                android.R.layout.simple_list_item_1, wsNames));

        // Keep the previous choice if it still exists
        if (selectedId == null || !wsIds.contains(selectedId)) selectedId = wsIds.get(0);
        actWorkspace.setText(wsNames.get(wsIds.indexOf(selectedId)), false);

        loadAnalytics();
    }

    private void showNoWorkspace() {
        wsIds.clear();
        wsNames.clear();
        selectedId = null;
        actWorkspace.setText("", false);
        workloadList.removeAllViews();
        tvTotal.setText("0");
        tvCompleted.setText("0");
        tvPending.setText("0");
        tvOverdue.setText("0");
        tvPercent.setText("0%");
        progressOverall.setProgress(0);
        tvProgressCaption.setText("0 of 0 tasks completed");
        tvFairWork.setText("Create or join a workspace to see analytics.");
    }

    // Loads the tasks and the members of the selected workspace, then draws the screen
    private void loadAnalytics() {
        final int token = ++loadToken;
        final String wsId = selectedId;
        final List<Task> tasks = new ArrayList<>();
        final Map<String, String> members = new HashMap<>(); // userId -> name
        final int[] pending = {2};

        db.collection("tasks").whereEqualTo("workspaceId", wsId).get()
                .addOnSuccessListener(snap -> {
                    for (DocumentSnapshot d : snap.getDocuments()) tasks.add(TaskUtils.fromDoc(d));
                    if (--pending[0] == 0 && token == loadToken) render(tasks, members);
                })
                .addOnFailureListener(this::showError);

        db.collection("memberships").whereEqualTo("workspaceId", wsId).get()
                .addOnSuccessListener(snap -> {
                    List<DocumentSnapshot> docs = snap.getDocuments();
                    if (docs.isEmpty()) {
                        if (--pending[0] == 0 && token == loadToken) render(tasks, members);
                        return;
                    }
                    int[] left = {docs.size()};
                    for (DocumentSnapshot m : docs) {
                        String uid = m.getString("userId");
                        db.collection("users").document(uid).get().addOnCompleteListener(t -> {
                            String name = "Unknown";
                            if (t.isSuccessful() && t.getResult().exists()
                                    && t.getResult().getString("name") != null) {
                                name = t.getResult().getString("name");
                            }
                            members.put(uid, name);
                            if (--left[0] == 0 && --pending[0] == 0 && token == loadToken) {
                                render(tasks, members);
                            }
                        });
                    }
                })
                .addOnFailureListener(this::showError);
    }

    private void render(List<Task> tasks, Map<String, String> members) {
        if (!isAdded()) return;

        // Counts
        int total = tasks.size(), completed = 0, overdue = 0, pending = 0;
        Map<String, Integer> openCount = new HashMap<>();
        Map<String, String> names = new HashMap<>(members);
        for (String uid : members.keySet()) openCount.put(uid, 0); // members with no tasks show 0

        for (Task t : tasks) {
            if (t.isCompleted()) {
                completed++;
                continue;
            }
            if (t.isOverdue()) overdue++; else pending++;

            String uid = t.getAssignedTo();
            if (!names.containsKey(uid)) {
                names.put(uid, t.getAssignedToName().isEmpty() ? "Unknown" : t.getAssignedToName());
            }
            openCount.put(uid, openCount.getOrDefault(uid, 0) + 1);
        }

        int percent = total == 0 ? 0 : completed * 100 / total;
        tvTotal.setText(String.valueOf(total));
        tvCompleted.setText(String.valueOf(completed));
        tvPending.setText(String.valueOf(pending));
        tvOverdue.setText(String.valueOf(overdue));
        tvPercent.setText(percent + "%");
        progressOverall.setProgress(percent);
        tvProgressCaption.setText(completed + " of " + total + " tasks completed");

        // Workload: busiest member first
        List<Map.Entry<String, Integer>> rows = new ArrayList<>(openCount.entrySet());
        rows.sort((a, b) -> {
            if (!a.getValue().equals(b.getValue())) return b.getValue() - a.getValue();
            return names.get(a.getKey()).compareToIgnoreCase(names.get(b.getKey()));
        });

        int max = rows.isEmpty() ? 0 : rows.get(0).getValue();
        int min = rows.isEmpty() ? 0 : rows.get(rows.size() - 1).getValue();
        boolean uneven = rows.size() >= 2 && (max - min) >= 2;

        workloadList.removeAllViews();
        for (Map.Entry<String, Integer> r : rows) {
            View row = layoutInflater.inflate(R.layout.item_workload, workloadList, false);
            int count = r.getValue();

            ((TextView) row.findViewById(R.id.tvName)).setText(names.get(r.getKey()));
            ((TextView) row.findViewById(R.id.tvCount)).setText(
                    count + (count == 1 ? " open task" : " open tasks"));

            LinearProgressIndicator bar = row.findViewById(R.id.progress);
            bar.setProgress(max == 0 ? 0 : count * 100 / max);

            // FairWork: highlight members with the lightest load
            if (uneven && count == min) {
                bar.setIndicatorColor(ContextCompat.getColor(requireContext(), R.color.accent));
            }
            workloadList.addView(row);
        }

        // FairWork message (task count only, so it is an indicator, not proof)
        if (rows.size() < 2) {
            tvFairWork.setText("⚖️ FairWork: add more members to compare workloads.");
        } else if (uneven) {
            String lightest = names.get(rows.get(rows.size() - 1).getKey());
            String busiest = names.get(rows.get(0).getKey());
            tvFairWork.setText("⚖️ FairWork: " + lightest + " currently has fewer open tasks ("
                    + min + " vs " + max + " for " + busiest + ").\nBased on task count only.");
        } else {
            tvFairWork.setText("⚖️ FairWork: open tasks look evenly distributed.\nBased on task count only.");
        }
    }

    private void showError(Exception e) {
        if (isAdded()) {
            Toast.makeText(requireContext(), "Could not load analytics: " + e.getMessage(),
                    Toast.LENGTH_LONG).show();
        }
    }
}