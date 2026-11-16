package com.example.sharespace.ui.work;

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
import com.example.sharespace.databinding.FragmentMyWorkBinding;
import com.example.sharespace.model.Workspace;

public class MyWorkFragment extends Fragment {

    private FragmentMyWorkBinding binding;
    private MyWorkViewModel viewModel;
    private TaskAdapter taskAdapter;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentMyWorkBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        viewModel = new ViewModelProvider(this).get(MyWorkViewModel.class);

        setupRecyclerView();
        setupFilterChips();
        setupFab();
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
        taskAdapter = new TaskAdapter();
        binding.rvTasks.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvTasks.setAdapter(taskAdapter);

        taskAdapter.setOnStatusChangeListener((task, newStatus) -> {
            viewModel.updateTaskStatus(task, newStatus);
        });
    }

    private void setupFilterChips() {
        binding.chipGroupFilter.setOnCheckedChangeListener((group, checkedId) -> {
            if (checkedId == R.id.chipFilterAll) {
                viewModel.setFilter(MyWorkViewModel.FILTER_ALL);
            } else if (checkedId == R.id.chipFilterPending) {
                viewModel.setFilter(MyWorkViewModel.FILTER_PENDING);
            } else if (checkedId == R.id.chipFilterInProgress) {
                viewModel.setFilter(MyWorkViewModel.FILTER_IN_PROGRESS);
            } else if (checkedId == R.id.chipFilterCompleted) {
                viewModel.setFilter(MyWorkViewModel.FILTER_COMPLETED);
            }
        });
    }

    private void setupFab() {
        binding.fabAddTask.setOnClickListener(v -> {
            Workspace activeWs = viewModel.getActiveWorkspaceLiveData().getValue();
            String wsId = activeWs != null ? activeWs.getWorkspaceId() : "ws_default";
            String wsName = activeWs != null ? activeWs.getWorkspaceName() : "Workspace";

            CreateTaskDialogFragment dialog = CreateTaskDialogFragment.newInstance(wsId, wsName);
            dialog.setOnTaskCreatedListener(createdTask -> viewModel.refresh());
            dialog.show(requireActivity().getSupportFragmentManager(), "CreateTaskDialogFragment");
        });
    }

    private void observeViewModel() {
        viewModel.getFilteredTasksLiveData().observe(getViewLifecycleOwner(), tasks -> {
            if (tasks == null || tasks.isEmpty()) {
                binding.rvTasks.setVisibility(View.GONE);
                binding.layoutEmptyState.setVisibility(View.VISIBLE);
            } else {
                binding.layoutEmptyState.setVisibility(View.GONE);
                binding.rvTasks.setVisibility(View.VISIBLE);
                taskAdapter.setTasks(tasks);
            }
        });

        viewModel.getActiveWorkspaceLiveData().observe(getViewLifecycleOwner(), workspace -> {
            if (workspace != null) {
                binding.tvActiveWorkspaceSubtitle.setText("Workspace: " + workspace.getWorkspaceName() + " • Assigned tasks and action items.");
            } else {
                binding.tvActiveWorkspaceSubtitle.setText("No active workspace selected.");
            }
        });

        viewModel.getStatusMessageLiveData().observe(getViewLifecycleOwner(), message -> {
            if (message != null && !message.isEmpty()) {
                Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show();
            }
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
