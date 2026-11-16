package com.example.sharespace.ui.analytics;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.example.sharespace.model.MemberWorkload;
import com.example.sharespace.model.Membership;
import com.example.sharespace.model.Task;
import com.example.sharespace.model.User;
import com.example.sharespace.model.Workspace;
import com.example.sharespace.repository.AuthRepository;
import com.example.sharespace.repository.DataCallback;
import com.example.sharespace.repository.PreferenceManager;
import com.example.sharespace.repository.TaskRepository;
import com.example.sharespace.repository.WorkspaceRepository;
import com.example.sharespace.util.UserUtils;

import java.util.ArrayList;
import java.util.List;

public class AnalyticsViewModel extends AndroidViewModel {

    private final WorkspaceRepository workspaceRepository;
    private final TaskRepository taskRepository;
    private final AuthRepository authRepository;
    private final PreferenceManager preferenceManager;

    private final MutableLiveData<Workspace> activeWorkspaceLiveData = new MutableLiveData<>();
    private final MutableLiveData<Integer> totalTasksLiveData = new MutableLiveData<>(0);
    private final MutableLiveData<Integer> completedTasksLiveData = new MutableLiveData<>(0);
    private final MutableLiveData<Integer> pendingTasksLiveData = new MutableLiveData<>(0);
    private final MutableLiveData<Integer> overdueTasksLiveData = new MutableLiveData<>(0);
    private final MutableLiveData<Float> completionRateLiveData = new MutableLiveData<>(0f);
    private final MutableLiveData<List<MemberWorkload>> memberWorkloadsLiveData = new MutableLiveData<>(new ArrayList<>());
    private final MutableLiveData<String> fairWorkInsightLiveData = new MutableLiveData<>("Analyzing workspace workload distribution...");
    private final MutableLiveData<String> statusMessageLiveData = new MutableLiveData<>();
    private final MutableLiveData<Boolean> isLoadingLiveData = new MutableLiveData<>(false);

    public AnalyticsViewModel(@NonNull Application application) {
        super(application);
        this.workspaceRepository = WorkspaceRepository.getInstance(application);
        this.taskRepository = TaskRepository.getInstance(application);
        this.authRepository = AuthRepository.getInstance(application);
        this.preferenceManager = PreferenceManager.getInstance(application);

        loadAnalyticsData();
    }

    public LiveData<Workspace> getActiveWorkspaceLiveData() {
        return activeWorkspaceLiveData;
    }

    public LiveData<Integer> getTotalTasksLiveData() {
        return totalTasksLiveData;
    }

    public LiveData<Integer> getCompletedTasksLiveData() {
        return completedTasksLiveData;
    }

    public LiveData<Integer> getPendingTasksLiveData() {
        return pendingTasksLiveData;
    }

    public LiveData<Integer> getOverdueTasksLiveData() {
        return overdueTasksLiveData;
    }

    public LiveData<Float> getCompletionRateLiveData() {
        return completionRateLiveData;
    }

    public LiveData<List<MemberWorkload>> getMemberWorkloadsLiveData() {
        return memberWorkloadsLiveData;
    }

    public LiveData<String> getFairWorkInsightLiveData() {
        return fairWorkInsightLiveData;
    }

    public LiveData<String> getStatusMessageLiveData() {
        return statusMessageLiveData;
    }

    public LiveData<Boolean> getIsLoadingLiveData() {
        return isLoadingLiveData;
    }

    public void loadAnalyticsData() {
        isLoadingLiveData.setValue(true);
        User currentUser = authRepository.getCurrentUser();
        String userId = currentUser != null ? currentUser.getUserId() : "usr_demo";

        workspaceRepository.getWorkspaces(userId, new DataCallback<List<Workspace>>() {
            @Override
            public void onSuccess(List<Workspace> workspaces) {
                if (workspaces != null && !workspaces.isEmpty()) {
                    String savedWsId = preferenceManager.getActiveWorkspaceId();
                    Workspace targetWs = null;
                    if (savedWsId != null) {
                        for (Workspace w : workspaces) {
                            if (savedWsId.equals(w.getWorkspaceId())) {
                                targetWs = w;
                                break;
                            }
                        }
                    }
                    if (targetWs == null) {
                        targetWs = workspaces.get(0);
                    }
                    activeWorkspaceLiveData.postValue(targetWs);
                    computeWorkspaceAnalytics(targetWs.getWorkspaceId());
                } else {
                    activeWorkspaceLiveData.postValue(null);
                    isLoadingLiveData.postValue(false);
                    resetMetrics();
                }
            }

            @Override
            public void onError(Exception e) {
                isLoadingLiveData.postValue(false);
                statusMessageLiveData.postValue("Failed to load workspace analytics: " + e.getMessage());
                resetMetrics();
            }
        });
    }

    private void resetMetrics() {
        totalTasksLiveData.postValue(0);
        completedTasksLiveData.postValue(0);
        pendingTasksLiveData.postValue(0);
        overdueTasksLiveData.postValue(0);
        completionRateLiveData.postValue(0f);
        memberWorkloadsLiveData.postValue(new ArrayList<>());
        fairWorkInsightLiveData.postValue("No active workspace or tasks found.");
    }

    private void computeWorkspaceAnalytics(String workspaceId) {
        workspaceRepository.getMembershipsForWorkspace(workspaceId, new DataCallback<List<Membership>>() {
            @Override
            public void onSuccess(List<Membership> memberships) {
                List<Membership> mems = memberships != null ? memberships : new ArrayList<>();

                taskRepository.getTasksForWorkspace(workspaceId, new DataCallback<List<Task>>() {
                    @Override
                    public void onSuccess(List<Task> tasks) {
                        isLoadingLiveData.postValue(false);
                        List<Task> taskList = tasks != null ? tasks : new ArrayList<>();
                        processMetricsAndWorkloads(taskList, mems);
                    }

                    @Override
                    public void onError(Exception e) {
                        isLoadingLiveData.postValue(false);
                        statusMessageLiveData.postValue("Failed to load tasks for analytics");
                        processMetricsAndWorkloads(new ArrayList<>(), mems);
                    }
                });
            }

            @Override
            public void onError(Exception e) {
                isLoadingLiveData.postValue(false);
                taskRepository.getTasksForWorkspace(workspaceId, new DataCallback<List<Task>>() {
                    @Override
                    public void onSuccess(List<Task> tasks) {
                        processMetricsAndWorkloads(tasks != null ? tasks : new ArrayList<>(), new ArrayList<>());
                    }

                    @Override
                    public void onError(Exception err) {
                        processMetricsAndWorkloads(new ArrayList<>(), new ArrayList<>());
                    }
                });
            }
        });
    }

    private void processMetricsAndWorkloads(List<Task> tasks, List<Membership> memberships) {
        int total = tasks.size();
        int completed = 0;
        int pending = 0;
        int overdue = 0;
        long now = System.currentTimeMillis();

        for (Task t : tasks) {
            String status = t.getStatus() != null ? t.getStatus() : Task.STATUS_PENDING;
            if (Task.STATUS_COMPLETED.equalsIgnoreCase(status)) {
                completed++;
            } else {
                pending++;
                if (t.getDeadline() > 0 && t.getDeadline() < now) {
                    overdue++;
                }
            }
        }

        float rate = total > 0 ? ((float) completed / total) * 100f : 0f;

        totalTasksLiveData.postValue(total);
        completedTasksLiveData.postValue(completed);
        pendingTasksLiveData.postValue(pending);
        overdueTasksLiveData.postValue(overdue);
        completionRateLiveData.postValue(rate);

        // Calculate member workloads
        List<MemberWorkload> workloads = new ArrayList<>();
        if (memberships.isEmpty()) {
            List<String> userIds = new ArrayList<>();
            for (Task t : tasks) {
                String assignee = t.getAssignedTo();
                if (assignee != null && !assignee.isEmpty() && !userIds.contains(assignee)) {
                    userIds.add(assignee);
                }
            }
            if (userIds.isEmpty()) {
                userIds.add("usr_demo");
                userIds.add("usr_alice");
            }
            for (String uid : userIds) {
                memberships.add(new Membership("mem_" + uid, "", uid, Membership.ROLE_MEMBER, System.currentTimeMillis()));
            }
        }

        int maxTasks = 0;
        int minTasks = Integer.MAX_VALUE;
        String busiestMember = "";
        String lightestMember = "";

        for (Membership m : memberships) {
            String uid = m.getUserId();
            String name = UserUtils.getUserDisplayName(getApplication(), uid);
            String email = UserUtils.getUserEmail(getApplication(), uid);
            String role = m.getRole() != null ? m.getRole() : Membership.ROLE_MEMBER;

            int mTotal = 0;
            int mCompleted = 0;
            int mPending = 0;
            int mOverdue = 0;

            for (Task t : tasks) {
                if (uid.equals(t.getAssignedTo())) {
                    mTotal++;
                    String status = t.getStatus() != null ? t.getStatus() : Task.STATUS_PENDING;
                    if (Task.STATUS_COMPLETED.equalsIgnoreCase(status)) {
                        mCompleted++;
                    } else {
                        mPending++;
                        if (t.getDeadline() > 0 && t.getDeadline() < now) {
                            mOverdue++;
                        }
                    }
                }
            }

            if (mTotal > maxTasks) {
                maxTasks = mTotal;
                busiestMember = name;
            }
            if (mTotal < minTasks) {
                minTasks = mTotal;
                lightestMember = name;
            }

            workloads.add(new MemberWorkload(uid, name, email, role, mTotal, mCompleted, mPending, mOverdue));
        }

        memberWorkloadsLiveData.postValue(workloads);

        // Generate FairWork Insight
        String insight;
        if (total == 0) {
            insight = "FairWork Insight: No tasks in this workspace yet. Create tasks and assign them to team members to track workload distribution.";
        } else if (maxTasks - minTasks >= 3 && maxTasks >= 4) {
            insight = "FairWork Alert: Workload imbalance detected! " + busiestMember + " has " + maxTasks + " tasks while " + lightestMember + " has " + minTasks + ". Consider redistributing pending tasks to ensure team wellbeing.";
        } else if (overdue > 0) {
            insight = "FairWork Notice: There are " + overdue + " overdue task(s) in this workspace. Prioritize reviewing pending items and clearing blockers.";
        } else {
            insight = "FairWork Insight: Workload distribution is well-balanced across all team members. Great job maintaining fair collaboration!";
        }
        fairWorkInsightLiveData.postValue(insight);
    }

    public void refresh() {
        loadAnalyticsData();
    }
}
