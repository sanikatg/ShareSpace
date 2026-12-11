package com.example.sharespace;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CalendarView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class CalendarFragment extends Fragment {

    private final List<Task> allTasks = new ArrayList<>();
    private LinearLayout list;
    private TextView tvListTitle, tvEmpty, tvShowAll;

    // Start of the tapped day, or -1 to show every upcoming (open) task
    private long selectedStart = -1;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_calendar, container, false);

        list = view.findViewById(R.id.listDeadlines);
        tvListTitle = view.findViewById(R.id.tvListTitle);
        tvEmpty = view.findViewById(R.id.tvEmpty);
        tvShowAll = view.findViewById(R.id.tvShowAll);

        // Tapping a date filters the list to that day
        CalendarView calendarView = view.findViewById(R.id.calendarView);
        calendarView.setOnDateChangeListener((cv, year, month, day) -> {
            Calendar c = Calendar.getInstance();
            c.set(year, month, day, 0, 0, 0);
            c.set(Calendar.MILLISECOND, 0);
            selectedStart = c.getTimeInMillis();
            render();
        });

        tvShowAll.setOnClickListener(v -> {
            selectedStart = -1;
            render();
        });

        return view;
    }

    @Override
    public void onResume() {
        super.onResume();
        loadTasks();
    }

    // My tasks, across all workspaces
    private void loadTasks() {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) return;

        FirebaseFirestore.getInstance().collection("tasks")
                .whereEqualTo("assignedTo", user.getUid()).get()
                .addOnSuccessListener(snap -> {
                    allTasks.clear();
                    for (DocumentSnapshot d : snap.getDocuments()) allTasks.add(TaskUtils.fromDoc(d));
                    render();
                })
                .addOnFailureListener(e -> {
                    if (isAdded()) {
                        Toast.makeText(requireContext(), "Could not load tasks: " + e.getMessage(),
                                Toast.LENGTH_LONG).show();
                    }
                });
    }

    private void render() {
        if (!isAdded()) return;

        List<Task> shown = new ArrayList<>();
        if (selectedStart == -1) {
            for (Task t : allTasks) {
                if (!t.isCompleted()) shown.add(t);
            }
            tvListTitle.setText("Upcoming deadlines");
            tvShowAll.setVisibility(View.GONE);
            tvEmpty.setText("No upcoming deadlines 🎉");
        } else {
            Calendar next = Calendar.getInstance();
            next.setTimeInMillis(selectedStart);
            next.add(Calendar.DAY_OF_MONTH, 1);
            long endMillis = next.getTimeInMillis();

            for (Task t : allTasks) {
                if (t.getDeadlineMillis() >= selectedStart && t.getDeadlineMillis() < endMillis) {
                    shown.add(t);
                }
            }
            String date = new SimpleDateFormat("d MMM yyyy", Locale.getDefault())
                    .format(new Date(selectedStart));
            tvListTitle.setText("Deadlines on " + date);
            tvShowAll.setVisibility(View.VISIBLE);
            tvEmpty.setText("No deadlines on this day 🎉");
        }
        TaskUtils.sortByDeadline(shown);

        list.removeAllViews();
        SimpleDateFormat dayFormat = new SimpleDateFormat("d", Locale.getDefault());
        SimpleDateFormat monthFormat = new SimpleDateFormat("MMM", Locale.getDefault());

        for (Task t : shown) {
            View card = LayoutInflater.from(requireContext()).inflate(R.layout.item_deadline, list, false);
            Date deadline = new Date(t.getDeadlineMillis());

            TextView tvDate = card.findViewById(R.id.tvDate);
            tvDate.setText(dayFormat.format(deadline) + "\n" + monthFormat.format(deadline));
            tvDate.setTextColor(ContextCompat.getColor(requireContext(),
                    t.isOverdue() ? R.color.priority_high : R.color.primary));

            ((TextView) card.findViewById(R.id.tvTitle)).setText(t.getTitle());

            TextView chip = card.findViewById(R.id.tvPriority);
            chip.setText(t.getPriority());
            int textColor, bgColor;
            switch (t.getPriority()) {
                case "High":
                    textColor = R.color.priority_high;
                    bgColor = R.color.priority_high_bg;
                    break;
                case "Medium":
                    textColor = R.color.priority_medium;
                    bgColor = R.color.priority_medium_bg;
                    break;
                default:
                    textColor = R.color.priority_low;
                    bgColor = R.color.priority_low_bg;
                    break;
            }
            chip.setTextColor(ContextCompat.getColor(requireContext(), textColor));
            chip.getBackground().mutate().setTint(ContextCompat.getColor(requireContext(), bgColor));

            // Finished tasks are dimmed
            card.setAlpha(t.isCompleted() ? 0.5f : 1f);

            // Tap to update status (assignee only here)
            card.setOnClickListener(v ->
                    TaskUtils.showActions(requireActivity(), t, false, this::loadTasks));

            list.addView(card);
        }

        tvEmpty.setVisibility(shown.isEmpty() ? View.VISIBLE : View.GONE);
    }
}