package com.example.sharespace;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CalendarView;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import java.util.Calendar;

public class CalendarFragment extends Fragment {

    // Dummy deadlines for November 2026 (later: tasks from Firestore)
    private final int[] days = {18, 20, 22};
    private final String[] titles = {"Buy groceries", "Pay electricity bill", "Clean apartment"};
    private final String[] priorities = {"High", "High", "Medium"};

    private LinearLayout list;
    private TextView tvListTitle, tvEmpty;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_calendar, container, false);

        list = view.findViewById(R.id.listDeadlines);
        tvListTitle = view.findViewById(R.id.tvListTitle);
        tvEmpty = view.findViewById(R.id.tvEmpty);

        // Open the calendar on 16 Nov 2026 so the demo matches the sample data
        CalendarView calendarView = view.findViewById(R.id.calendarView);
        Calendar start = Calendar.getInstance();
        start.set(2026, Calendar.NOVEMBER, 16);
        calendarView.setDate(start.getTimeInMillis());

        showDeadlines(-1); // -1 means show all

        // Tapping a date filters the list
        calendarView.setOnDateChangeListener((cv, year, month, day) -> {
            if (year == 2026 && month == Calendar.NOVEMBER) {
                showDeadlines(day);
            } else {
                showDeadlines(0); // a day with no deadlines
            }
        });

        return view;
    }

    private void showDeadlines(int selectedDay) {
        list.removeAllViews();
        int shown = 0;

        for (int i = 0; i < days.length; i++) {
            if (selectedDay != -1 && days[i] != selectedDay) continue;

            View card = LayoutInflater.from(requireContext())
                    .inflate(R.layout.item_deadline, list, false);

            ((TextView) card.findViewById(R.id.tvDate)).setText(days[i] + "\nNov");
            ((TextView) card.findViewById(R.id.tvTitle)).setText(titles[i]);

            TextView chip = card.findViewById(R.id.tvPriority);
            chip.setText(priorities[i]);
            boolean high = priorities[i].equals("High");
            chip.setTextColor(ContextCompat.getColor(requireContext(),
                    high ? R.color.priority_high : R.color.priority_medium));
            chip.getBackground().mutate().setTint(ContextCompat.getColor(requireContext(),
                    high ? R.color.priority_high_bg : R.color.priority_medium_bg));

            list.addView(card);
            shown++;
        }

        tvListTitle.setText(selectedDay == -1 ? "Upcoming deadlines" : "Deadlines on selected day");
        tvEmpty.setVisibility(shown == 0 ? View.VISIBLE : View.GONE);
    }
}