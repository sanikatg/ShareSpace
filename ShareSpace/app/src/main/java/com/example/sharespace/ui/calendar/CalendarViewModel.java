package com.example.sharespace.ui.calendar;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.example.sharespace.model.Task;
import com.example.sharespace.model.User;
import com.example.sharespace.model.Workspace;
import com.example.sharespace.repository.AuthRepository;
import com.example.sharespace.repository.DataCallback;
import com.example.sharespace.repository.PreferenceManager;
import com.example.sharespace.repository.TaskRepository;
import com.example.sharespace.repository.WorkspaceRepository;
import com.example.sharespace.util.DateTimeUtils;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

public class CalendarViewModel extends AndroidViewModel {

    public static final String CAT_SELECTED_DATE = "Selected Date";
    public static final String CAT_UPCOMING = "Upcoming";
    public static final String CAT_OVERDUE = "Overdue";
    public static final String CAT_ALL = "All Deadlines";

    private final TaskRepository taskRepository;
    private final AuthRepository authRepository;
    private final WorkspaceRepository workspaceRepository;
    private final PreferenceManager preferenceManager;

    private Calendar selectedCalendar = Calendar.getInstance();

    private final MutableLiveData<List<Task>> allTasksLiveData = new MutableLiveData<>(new ArrayList<>());
    private final MutableLiveData<List<Task>> displayTasksLiveData = new MutableLiveData<>(new ArrayList<>());

    private final MutableLiveData<Integer> selectedDateCountLiveData = new MutableLiveData<>(0);
    private final MutableLiveData<Integer> upcomingCountLiveData = new MutableLiveData<>(0);
    private final MutableLiveData<Integer> overdueCountLiveData = new MutableLiveData<>(0);
    private final MutableLiveData<Integer> allCountLiveData = new MutableLiveData<>(0);

    private final MutableLiveData<Workspace> activeWorkspaceLiveData = new MutableLiveData<>();
    private final MutableLiveData<String> selectedCategoryLiveData = new MutableLiveData<>(CAT_SELECTED_DATE);
    private final MutableLiveData<String> statusMessageLiveData = new MutableLiveData<>();

    public CalendarViewModel(@NonNull Application application) {
        super(application);
        this.taskRepository = TaskRepository.getInstance(application);
        this.authRepository = AuthRepository.getInstance(application);
        this.workspaceRepository = WorkspaceRepository.getInstance(application);
        this.preferenceManager = PreferenceManager.getInstance(application);

        loadData();
    }

    public LiveData<List<Task>> getDisplayTasksLiveData() {
        return displayTasksLiveData;
    }

    public LiveData<Calendar> getSelectedCalendarLiveData() {
        MutableLiveData<Calendar> liveData = new MutableLiveData<>(selectedCalendar);
        return liveData;
    }

    public Calendar getSelectedCalendar() {
        return selectedCalendar;
    }

    public LiveData<Integer> getSelectedDateCountLiveData() {
        return selectedDateCountLiveData;
    }

    public LiveData<Integer> getUpcomingCountLiveData() {
        return upcomingCountLiveData;
    }

    public LiveData<Integer> getOverdueCountLiveData() {
        return overdueCountLiveData;
    }

    public LiveData<Integer> getAllCountLiveData() {
        return allCountLiveData;
    }

    public LiveData<Workspace> getActiveWorkspaceLiveData() {
        return activeWorkspaceLiveData;
    }

    public LiveData<String> getSelectedCategoryLiveData() {
        return selectedCategoryLiveData;
    }

    public LiveData<String> getStatusMessageLiveData() {
        return statusMessageLiveData;
    }

    public void loadData() {
        User currentUser = authRepository.getCurrentUser();
        String userId = currentUser != null ? currentUser.getUserId() : "usr_demo";

        workspaceRepository.getWorkspaces(userId, new DataCallback<List<Workspace>>() {
            @Override
            public void onSuccess(List<Workspace> workspaces) {
                if (workspaces != null && !workspaces.isEmpty()) {
                    String savedWsId = preferenceManager.getActiveWorkspaceId();
                    Workspace target = null;
                    if (savedWsId != null) {
                        for (Workspace w : workspaces) {
                            if (savedWsId.equals(w.getWorkspaceId())) {
                                target = w;
                                break;
                            }
                        }
                    }
                    if (target == null) target = workspaces.get(0);
                    activeWorkspaceLiveData.postValue(target);
                    loadTasksForWorkspace(target.getWorkspaceId());
                } else {
                    activeWorkspaceLiveData.postValue(null);
                    allTasksLiveData.postValue(new ArrayList<>());
                    processFilteredTasks();
                }
            }

            @Override
            public void onError(Exception e) {
                statusMessageLiveData.postValue("Failed to load workspaces for calendar");
            }
        });
    }

    private void loadTasksForWorkspace(String workspaceId) {
        taskRepository.getTasksForWorkspace(workspaceId, new DataCallback<List<Task>>() {
            @Override
            public void onSuccess(List<Task> tasks) {
                List<Task> list = tasks != null ? tasks : new ArrayList<>();
                allTasksLiveData.postValue(list);
                processFilteredTasks();
            }

            @Override
            public void onError(Exception e) {
                statusMessageLiveData.postValue("Failed to load tasks for calendar");
            }
        });
    }

    public void setSelectedDate(int year, int month, int dayOfMonth) {
        selectedCalendar.set(Calendar.YEAR, year);
        selectedCalendar.set(Calendar.MONTH, month);
        selectedCalendar.set(Calendar.DAY_OF_MONTH, dayOfMonth);
        selectedCalendar.set(Calendar.HOUR_OF_DAY, 12);
        selectedCalendar.set(Calendar.MINUTE, 0);

        processFilteredTasks();
    }

    public void setCategoryFilter(String category) {
        selectedCategoryLiveData.setValue(category);
        processFilteredTasks();
    }

    private void processFilteredTasks() {
        List<Task> allTasks = allTasksLiveData.getValue();
        if (allTasks == null) allTasks = new ArrayList<>();

        long startOfSelected = DateTimeUtils.getStartOfDay(selectedCalendar);
        long endOfSelected = DateTimeUtils.getEndOfDay(selectedCalendar);

        List<Task> selectedDateList = new ArrayList<>();
        List<Task> upcomingList = new ArrayList<>();
        List<Task> overdueList = new ArrayList<>();

        for (Task t : allTasks) {
            long deadline = t.getDeadline();
            boolean isCompleted = Task.STATUS_COMPLETED.equalsIgnoreCase(t.getStatus());

            if (DateTimeUtils.isSameDay(deadline, selectedCalendar)) {
                selectedDateList.add(t);
            }

            if (!isCompleted && deadline < startOfSelected) {
                overdueList.add(t);
            } else if (!isCompleted && deadline > endOfSelected) {
                upcomingList.add(t);
            }
        }

        selectedDateCountLiveData.postValue(selectedDateList.size());
        upcomingCountLiveData.postValue(upcomingList.size());
        overdueCountLiveData.postValue(overdueList.size());
        allCountLiveData.postValue(allTasks.size());

        String category = selectedCategoryLiveData.getValue();
        if (category == null) category = CAT_SELECTED_DATE;

        List<Task> displayList;
        if (CAT_UPCOMING.equals(category)) {
            displayList = upcomingList;
        } else if (CAT_OVERDUE.equals(category)) {
            displayList = overdueList;
        } else if (CAT_ALL.equals(category)) {
            displayList = allTasks;
        } else {
            displayList = selectedDateList;
        }

        displayTasksLiveData.postValue(displayList);
    }

    public void updateTaskStatus(Task task, String newStatus) {
        if (task == null || newStatus == null) return;

        task.setStatus(newStatus);
        if (Task.STATUS_COMPLETED.equalsIgnoreCase(newStatus)) {
            task.setCompletedAt(System.currentTimeMillis());
        } else {
            task.setCompletedAt(0);
        }

        taskRepository.updateTask(task, new DataCallback<Void>() {
            @Override
            public void onSuccess(Void data) {
                statusMessageLiveData.postValue("Status updated to " + newStatus);
                loadData();
            }

            @Override
            public void onError(Exception e) {
                statusMessageLiveData.postValue("Failed to update status: " + e.getMessage());
            }
        });
    }

    public void refresh() {
        loadData();
    }
}
