package com.example.sharespace;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class AnalyticsViewModel extends ViewModel {

    // One member's row in the workload chart
    public static class Row {
        public final String name;
        public final int count;

        Row(String name, int count) {
            this.name = name;
            this.count = count;
        }
    }

    // Everything the Analytics screen displays
    public static class Summary {
        public int total, completed, pending, overdue, percent;
        public final List<Row> rows = new ArrayList<>();
        public int min;            // the lightest workload
        public boolean uneven;     // true when the gap between busiest and lightest is 2 or more
        public String fairWork = "";
    }

    private final AuthRepository authRepo = new AuthRepository();
    private final WorkspaceRepository workspaceRepo = new WorkspaceRepository();
    private final MemberRepository memberRepo = new MemberRepository();
    private final TaskRepository taskRepo = new TaskRepository();

    private String selectedId = null;
    private int loadToken = 0; // lets us ignore the result of an older, outdated load

    private final MutableLiveData<List<Workspace>> workspaces = new MutableLiveData<>();
    private final MutableLiveData<Summary> summary = new MutableLiveData<>();
    private final MutableLiveData<Boolean> loading = new MutableLiveData<>(false);
    private final MutableLiveData<String> error = new MutableLiveData<>();

    public LiveData<List<Workspace>> getWorkspaces() { return workspaces; }
    public LiveData<Summary> getSummary() { return summary; }
    public LiveData<Boolean> isLoading() { return loading; }
    public LiveData<String> getError() { return error; }
    public String getSelectedId() { return selectedId; }
    public void clearError() { error.setValue(null); }

    public void loadWorkspaces() {
        String uid = authRepo.getUid();
        if (uid == null) return;

        loading.setValue(true);
        workspaceRepo.loadMyWorkspaces(uid, new RepoCallback<List<Workspace>>() {
            @Override
            public void onSuccess(List<Workspace> result) {
                // Keep the previous choice if it still exists
                boolean stillThere = false;
                for (Workspace w : result) {
                    if (w.getId().equals(selectedId)) stillThere = true;
                }
                if (!stillThere) selectedId = result.isEmpty() ? null : result.get(0).getId();

                workspaces.setValue(result);
                if (selectedId == null) {
                    loading.setValue(false);
                } else {
                    loadSummary();
                }
            }

            @Override
            public void onError(Exception e) {
                loading.setValue(false);
                error.setValue(ErrorUtils.friendly(e));
            }
        });
    }

    public void selectWorkspace(String workspaceId) {
        selectedId = workspaceId;
        loadSummary();
    }

    // Loads tasks and members of the selected workspace, then computes the numbers
    private void loadSummary() {
        if (selectedId == null) return;

        final int token = ++loadToken;
        final String workspaceId = selectedId;
        final List<Task> tasks = new ArrayList<>();
        final List<Member> members = new ArrayList<>();
        final int[] pending = {2};
        final boolean[] failed = {false};

        loading.setValue(true);

        taskRepo.loadWorkspaceTasks(workspaceId, new RepoCallback<List<Task>>() {
            @Override
            public void onSuccess(List<Task> result) {
                tasks.addAll(result);
                if (--pending[0] == 0 && token == loadToken && !failed[0]) finish(tasks, members);
            }

            @Override
            public void onError(Exception e) {
                fail(token, failed, e);
            }
        });

        memberRepo.loadMembers(workspaceId, new RepoCallback<List<Member>>() {
            @Override
            public void onSuccess(List<Member> result) {
                members.addAll(result);
                if (--pending[0] == 0 && token == loadToken && !failed[0]) finish(tasks, members);
            }

            @Override
            public void onError(Exception e) {
                fail(token, failed, e);
            }
        });
    }

    private void fail(int token, boolean[] failed, Exception e) {
        if (token != loadToken || failed[0]) return;
        failed[0] = true;
        loading.setValue(false);
        error.setValue(ErrorUtils.friendly(e));
    }

    private void finish(List<Task> tasks, List<Member> members) {
        summary.setValue(compute(tasks, members));
        loading.setValue(false);
    }

    // Counts:    completed | overdue (open and past deadline) | pending (the rest of the open tasks)
    // Workload:  number of OPEN tasks per member, including members with zero
    private Summary compute(List<Task> tasks, List<Member> members) {
        Summary s = new Summary();
        s.total = tasks.size();

        Map<String, Integer> openCount = new HashMap<>();
        Map<String, String> names = new HashMap<>();
        for (Member m : members) {
            names.put(m.getUserId(), m.getName());
            openCount.put(m.getUserId(), 0);
        }

        for (Task t : tasks) {
            if (t.isCompleted()) {
                s.completed++;
                continue;
            }
            if (t.isOverdue()) s.overdue++; else s.pending++;

            String uid = t.getAssignedTo();
            if (!names.containsKey(uid)) {
                names.put(uid, t.getAssignedToName().isEmpty() ? "Unknown" : t.getAssignedToName());
            }
            openCount.put(uid, openCount.getOrDefault(uid, 0) + 1);
        }
        s.percent = s.total == 0 ? 0 : s.completed * 100 / s.total;

        // Busiest member first
        List<Map.Entry<String, Integer>> entries = new ArrayList<>(openCount.entrySet());
        entries.sort((a, b) -> {
            if (!a.getValue().equals(b.getValue())) return b.getValue() - a.getValue();
            return names.get(a.getKey()).compareToIgnoreCase(names.get(b.getKey()));
        });
        for (Map.Entry<String, Integer> e : entries) {
            s.rows.add(new Row(names.get(e.getKey()), e.getValue()));
        }

        // FairWork looks at task counts only, so it is an indicator, not proof
        int max = s.rows.isEmpty() ? 0 : s.rows.get(0).count;
        s.min = s.rows.isEmpty() ? 0 : s.rows.get(s.rows.size() - 1).count;
        s.uneven = s.rows.size() >= 2 && (max - s.min) >= 2;

        if (s.rows.size() < 2) {
            s.fairWork = "⚖️ FairWork: add more members to compare workloads.";
        } else if (s.uneven) {
            s.fairWork = "⚖️ FairWork: " + s.rows.get(s.rows.size() - 1).name
                    + " currently has fewer open tasks (" + s.min + " vs " + max
                    + " for " + s.rows.get(0).name + ").\nBased on task count only.";
        } else {
            s.fairWork = "⚖️ FairWork: open tasks look evenly distributed.\nBased on task count only.";
        }
        return s;
    }
}