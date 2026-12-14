package com.example.sharespace;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

public class CalendarViewModel extends ViewModel {

    private final AuthRepository authRepo = new AuthRepository();
    private final TaskRepository taskRepo = new TaskRepository();

    private final List<Task> allTasks = new ArrayList<>();
    private long selectedStart = -1; // start of the tapped day, or -1 for "all upcoming"

    private final MutableLiveData<List<Task>> shown = new MutableLiveData<>();
    private final MutableLiveData<Long> selectedDay = new MutableLiveData<>(-1L);
    private final MutableLiveData<Boolean> loading = new MutableLiveData<>(false);
    private final MutableLiveData<String> error = new MutableLiveData<>();

    public LiveData<List<Task>> getShown() { return shown; }
    public LiveData<Long> getSelectedDay() { return selectedDay; }
    public LiveData<Boolean> isLoading() { return loading; }
    public LiveData<String> getError() { return error; }
    public void clearError() { error.setValue(null); }

    public void load() {
        String uid = authRepo.getUid();
        if (uid == null) return;

        loading.setValue(true);
        taskRepo.loadMyTasks(uid, new RepoCallback<List<Task>>() {
            @Override
            public void onSuccess(List<Task> result) {
                allTasks.clear();
                allTasks.addAll(result);
                recompute();
                loading.setValue(false);
            }

            @Override
            public void onError(Exception e) {
                error.setValue(ErrorUtils.friendly(e));
                loading.setValue(false);
            }
        });
    }

    public void selectDay(int year, int month, int day) {
        Calendar c = Calendar.getInstance();
        c.set(year, month, day, 0, 0, 0);
        c.set(Calendar.MILLISECOND, 0);
        selectedStart = c.getTimeInMillis();
        selectedDay.setValue(selectedStart);
        recompute();
    }

    public void showAll() {
        selectedStart = -1;
        selectedDay.setValue(-1L);
        recompute();
    }

    public void updateStatus(Task task, String newStatus) {
        taskRepo.updateStatus(task, newStatus, new RepoCallback<Void>() {
            @Override
            public void onSuccess(Void result) {
                load();
            }

            @Override
            public void onError(Exception e) {
                error.setValue(ErrorUtils.friendly(e));
            }
        });
    }

    // Decides which tasks the list shows
    private void recompute() {
        List<Task> result = new ArrayList<>();
        if (selectedStart == -1) {
            for (Task t : allTasks) {
                if (!t.isCompleted()) result.add(t);
            }
        } else {
            Calendar next = Calendar.getInstance();
            next.setTimeInMillis(selectedStart);
            next.add(Calendar.DAY_OF_MONTH, 1);
            long endMillis = next.getTimeInMillis();

            for (Task t : allTasks) {
                if (t.getDeadlineMillis() >= selectedStart && t.getDeadlineMillis() < endMillis) {
                    result.add(t);
                }
            }
        }
        TaskUtils.sortByDeadline(result);
        shown.setValue(result);
    }
}