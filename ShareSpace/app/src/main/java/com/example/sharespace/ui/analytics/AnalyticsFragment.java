package com.example.sharespace.ui.analytics;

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

import com.example.sharespace.databinding.FragmentAnalyticsBinding;

public class AnalyticsFragment extends Fragment {

    private FragmentAnalyticsBinding binding;
    private AnalyticsViewModel viewModel;
    private AnalyticsAdapter analyticsAdapter;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentAnalyticsBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(this).get(AnalyticsViewModel.class);

        setupRecyclerView();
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
        analyticsAdapter = new AnalyticsAdapter();
        binding.rvMemberWorkload.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvMemberWorkload.setAdapter(analyticsAdapter);
    }

    private void observeViewModel() {
        viewModel.getActiveWorkspaceLiveData().observe(getViewLifecycleOwner(), workspace -> {
            if (workspace != null) {
                binding.tvWorkspaceSubtitle.setText("Workspace: " + workspace.getWorkspaceName() + " • Productivity and workload fairness.");
            } else {
                binding.tvWorkspaceSubtitle.setText("No active workspace selected.");
            }
        });

        viewModel.getTotalTasksLiveData().observe(getViewLifecycleOwner(), total -> {
            binding.tvTotalTasksValue.setText(String.valueOf(total != null ? total : 0));
        });

        viewModel.getCompletedTasksLiveData().observe(getViewLifecycleOwner(), completed -> {
            binding.tvCompletedTasksValue.setText(String.valueOf(completed != null ? completed : 0));
        });

        viewModel.getPendingTasksLiveData().observe(getViewLifecycleOwner(), pending -> {
            binding.tvPendingTasksValue.setText(String.valueOf(pending != null ? pending : 0));
        });

        viewModel.getOverdueTasksLiveData().observe(getViewLifecycleOwner(), overdue -> {
            binding.tvOverdueTasksValue.setText(String.valueOf(overdue != null ? overdue : 0));
        });

        viewModel.getCompletionRateLiveData().observe(getViewLifecycleOwner(), rate -> {
            float r = rate != null ? rate : 0f;
            int progress = Math.round(r);
            binding.tvCompletionRateValue.setText(progress + "%");
            binding.progressBarCompletion.setProgress(progress);
        });

        viewModel.getFairWorkInsightLiveData().observe(getViewLifecycleOwner(), insight -> {
            if (insight != null) {
                binding.tvFairWorkInsight.setText(insight);
            }
        });

        viewModel.getMemberWorkloadsLiveData().observe(getViewLifecycleOwner(), workloads -> {
            if (workloads != null) {
                analyticsAdapter.setWorkloads(workloads);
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
