package com.example.sharespace.ui.calendar;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.sharespace.R;
import com.example.sharespace.databinding.FragmentCalendarBinding;
import com.example.sharespace.util.DateTimeUtils;

public class CalendarFragment extends Fragment {

    private FragmentCalendarBinding binding;
    private CalendarViewModel viewModel;
    private CalendarTaskAdapter calendarTaskAdapter;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentCalendarBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        viewModel = new ViewModelProvider(this).get(CalendarViewModel.class);

        setupRecyclerView();
        setupCalendarWidget();
        setupCategoryChips();
        observeViewModel();
    }

    @Override
    public void onResume() {
        super.onResume();
        if (viewModel != null) {
            viewModel.refresh();
        }
    }

    private void setupRecyclerView() {
        calendarTaskAdapter = new CalendarTaskAdapter();
        binding.rvCalendarTasks.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvCalendarTasks.setAdapter(calendarTaskAdapter);

        calendarTaskAdapter.setOnStatusChangeListener((task, newStatus) -> {
            viewModel.updateTaskStatus(task, newStatus);
        });
    }

    private void setupCalendarWidget() {
        binding.calendarView.setOnDateChangeListener((view, year, month, dayOfMonth) -> {
            viewModel.setSelectedDate(year, month, dayOfMonth);
        });
    }

    private void setupCategoryChips() {
        binding.chipGroupCategory.setOnCheckedChangeListener((group, checkedId) -> {
            if (checkedId == R.id.chipCategorySelected) {
                viewModel.setCategoryFilter(CalendarViewModel.CAT_SELECTED_DATE);
            } else if (checkedId == R.id.chipCategoryUpcoming) {
                viewModel.setCategoryFilter(CalendarViewModel.CAT_UPCOMING);
            } else if (checkedId == R.id.chipCategoryOverdue) {
                viewModel.setCategoryFilter(CalendarViewModel.CAT_OVERDUE);
            } else if (checkedId == R.id.chipCategoryAll) {
                viewModel.setCategoryFilter(CalendarViewModel.CAT_ALL);
            }
        });
    }

    private void observeViewModel() {
        viewModel.getDisplayTasksLiveData().observe(getViewLifecycleOwner(), tasks -> {
            if (tasks == null || tasks.isEmpty()) {
                binding.rvCalendarTasks.setVisibility(View.GONE);
                binding.layoutEmptyState.setVisibility(View.VISIBLE);
            } else {
                binding.layoutEmptyState.setVisibility(View.GONE);
                binding.rvCalendarTasks.setVisibility(View.VISIBLE);
                calendarTaskAdapter.setTasks(tasks, viewModel.getSelectedCalendar());
            }
        });

        viewModel.getSelectedDateCountLiveData().observe(getViewLifecycleOwner(), count -> {
            binding.chipCategorySelected.setText("Selected Date (" + (count != null ? count : 0) + ")");
        });

        viewModel.getUpcomingCountLiveData().observe(getViewLifecycleOwner(), count -> {
            binding.chipCategoryUpcoming.setText("Upcoming (" + (count != null ? count : 0) + ")");
        });

        viewModel.getOverdueCountLiveData().observe(getViewLifecycleOwner(), count -> {
            binding.chipCategoryOverdue.setText("Overdue (" + (count != null ? count : 0) + ")");
        });

        viewModel.getAllCountLiveData().observe(getViewLifecycleOwner(), count -> {
            binding.chipCategoryAll.setText("All Deadlines (" + (count != null ? count : 0) + ")");
        });

        viewModel.getActiveWorkspaceLiveData().observe(getViewLifecycleOwner(), workspace -> {
            if (workspace != null) {
                binding.tvCalendarSubtitle.setText("Workspace: " + workspace.getWorkspaceName() + " • Select a date to visualize deadlines.");
            } else {
                binding.tvCalendarSubtitle.setText("No active workspace selected.");
            }
        });

        viewModel.getStatusMessageLiveData().observe(getViewLifecycleOwner(), message -> {
            if (message != null && !message.isEmpty()) {
                Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show();
            }
        });

        // Set initial header text
        updateDateHeader();
    }

    private void updateDateHeader() {
        if (viewModel != null && viewModel.getSelectedCalendar() != null) {
            String dateStr = DateTimeUtils.formatDate(viewModel.getSelectedCalendar().getTimeInMillis());
            binding.tvSelectedDateHeader.setText("Tasks Due on " + dateStr);
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
