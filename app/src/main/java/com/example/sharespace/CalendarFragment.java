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
import androidx.lifecycle.ViewModelProvider;
import com.google.android.material.progressindicator.LinearProgressIndicator;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class CalendarFragment extends Fragment {

    private CalendarViewModel viewModel;
    private LinearLayout list;
    private TextView tvEmpty;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_calendar, container, false);
        viewModel = new ViewModelProvider(this).get(CalendarViewModel.class);

        list = view.findViewById(R.id.listDeadlines);
        tvEmpty = view.findViewById(R.id.tvEmpty);
        TextView tvListTitle = view.findViewById(R.id.tvListTitle);
        TextView tvShowAll = view.findViewById(R.id.tvShowAll);
        LinearProgressIndicator progress = view.findViewById(R.id.progressCalendar);

        // Clicks go to the ViewModel
        CalendarView calendarView = view.findViewById(R.id.calendarView);
        calendarView.setOnDateChangeListener((cv, year, month, day) ->
                viewModel.selectDay(year, month, day));
        tvShowAll.setOnClickListener(v -> viewModel.showAll());

        // The screen only observes the ViewModel
        viewModel.getSelectedDay().observe(getViewLifecycleOwner(), start -> {
            if (start == -1L) {
                tvListTitle.setText("Upcoming deadlines");
                tvShowAll.setVisibility(View.GONE);
                tvEmpty.setText("No upcoming deadlines 🎉");
            } else {
                String date = new SimpleDateFormat("d MMM yyyy", Locale.getDefault())
                        .format(new Date(start));
                tvListTitle.setText("Deadlines on " + date);
                tvShowAll.setVisibility(View.VISIBLE);
                tvEmpty.setText("No deadlines on this day 🎉");
            }
        });

        viewModel.getShown().observe(getViewLifecycleOwner(), this::renderList);

        viewModel.isLoading().observe(getViewLifecycleOwner(), loading ->
                progress.setVisibility(loading ? View.VISIBLE : View.GONE));

        viewModel.getError().observe(getViewLifecycleOwner(), message -> {
            if (message != null) {
                Toast.makeText(requireContext(), message, Toast.LENGTH_LONG).show();
                viewModel.clearError();
            }
        });

        return view;
    }

    @Override
    public void onResume() {
        super.onResume();
        viewModel.load();
    }

    private void renderList(List<Task> shown) {
        list.removeAllViews();
        SimpleDateFormat dayFormat = new SimpleDateFormat("d", Locale.getDefault());
        SimpleDateFormat monthFormat = new SimpleDateFormat("MMM", Locale.getDefault());

        for (Task t : shown) {
            View card = LayoutInflater.from(requireContext())
                    .inflate(R.layout.item_deadline, list, false);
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

            card.setAlpha(t.isCompleted() ? 0.5f : 1f); // finished tasks are dimmed

            card.setOnClickListener(v ->
                    TaskUtils.chooseAction(requireActivity(), t, false,
                            status -> viewModel.updateStatus(t, status)));

            list.addView(card);
        }

        tvEmpty.setVisibility(shown.isEmpty() ? View.VISIBLE : View.GONE);
    }
}