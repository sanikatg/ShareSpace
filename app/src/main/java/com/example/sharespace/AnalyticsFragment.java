package com.example.sharespace;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import com.google.android.material.progressindicator.LinearProgressIndicator;
import com.google.android.material.textfield.MaterialAutoCompleteTextView;
import java.util.ArrayList;
import java.util.List;

public class AnalyticsFragment extends Fragment {

    private AnalyticsViewModel viewModel;
    private LayoutInflater layoutInflater;
    private final List<String> wsIds = new ArrayList<>();

    private MaterialAutoCompleteTextView actWorkspace;
    private TextView tvTotal, tvCompleted, tvPending, tvOverdue;
    private TextView tvPercent, tvProgressCaption, tvFairWork;
    private LinearProgressIndicator progressOverall;
    private LinearLayout workloadList;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_analytics, container, false);
        viewModel = new ViewModelProvider(this).get(AnalyticsViewModel.class);
        layoutInflater = inflater;

        actWorkspace = view.findViewById(R.id.actWorkspace);
        tvTotal = view.findViewById(R.id.tvTotal);
        tvCompleted = view.findViewById(R.id.tvCompleted);
        tvPending = view.findViewById(R.id.tvPending);
        tvOverdue = view.findViewById(R.id.tvOverdue);
        tvPercent = view.findViewById(R.id.tvPercent);
        tvProgressCaption = view.findViewById(R.id.tvProgressCaption);
        tvFairWork = view.findViewById(R.id.tvFairWork);
        progressOverall = view.findViewById(R.id.progressOverall);
        workloadList = view.findViewById(R.id.workloadList);
        LinearProgressIndicator progress = view.findViewById(R.id.progressAnalytics);

        actWorkspace.setOnItemClickListener((parent, v, position, id) ->
                viewModel.selectWorkspace(wsIds.get(position)));

        // The screen only observes the ViewModel
        viewModel.getWorkspaces().observe(getViewLifecycleOwner(), list -> {
            wsIds.clear();
            List<String> names = new ArrayList<>();
            for (Workspace w : list) {
                wsIds.add(w.getId());
                names.add(w.getName());
            }
            if (list.isEmpty()) {
                showNoWorkspace();
                return;
            }
            actWorkspace.setAdapter(new ArrayAdapter<>(requireContext(),
                    android.R.layout.simple_list_item_1, names));
            int selected = wsIds.indexOf(viewModel.getSelectedId());
            if (selected >= 0) actWorkspace.setText(names.get(selected), false);
        });

        viewModel.getSummary().observe(getViewLifecycleOwner(), this::render);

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
        viewModel.loadWorkspaces();
    }

    private void render(AnalyticsViewModel.Summary s) {
        tvTotal.setText(String.valueOf(s.total));
        tvCompleted.setText(String.valueOf(s.completed));
        tvPending.setText(String.valueOf(s.pending));
        tvOverdue.setText(String.valueOf(s.overdue));
        tvPercent.setText(s.percent + "%");
        progressOverall.setProgress(s.percent);
        tvProgressCaption.setText(s.completed + " of " + s.total + " tasks completed");

        int max = s.rows.isEmpty() ? 0 : s.rows.get(0).count;
        workloadList.removeAllViews();
        for (AnalyticsViewModel.Row r : s.rows) {
            View row = layoutInflater.inflate(R.layout.item_workload, workloadList, false);

            ((TextView) row.findViewById(R.id.tvName)).setText(r.name);
            ((TextView) row.findViewById(R.id.tvCount)).setText(
                    r.count + (r.count == 1 ? " open task" : " open tasks"));

            LinearProgressIndicator bar = row.findViewById(R.id.progress);
            bar.setProgress(max == 0 ? 0 : r.count * 100 / max);

            // FairWork: highlight the members with the lightest load
            if (s.uneven && r.count == s.min) {
                bar.setIndicatorColor(ContextCompat.getColor(requireContext(), R.color.accent));
            }
            workloadList.addView(row);
        }
        tvFairWork.setText(s.fairWork);
    }

    private void showNoWorkspace() {
        actWorkspace.setText("", false);
        workloadList.removeAllViews();
        tvTotal.setText("0");
        tvCompleted.setText("0");
        tvPending.setText("0");
        tvOverdue.setText("0");
        tvPercent.setText("0%");
        progressOverall.setProgress(0);
        tvProgressCaption.setText("0 of 0 tasks completed");
        tvFairWork.setText("Create or join a workspace to see analytics.");
    }
}