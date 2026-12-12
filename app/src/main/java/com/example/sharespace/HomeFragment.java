package com.example.sharespace;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.google.android.material.progressindicator.LinearProgressIndicator;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

public class HomeFragment extends Fragment {

    private HomeViewModel viewModel;
    private final List<Workspace> workspaces = new ArrayList<>();
    private final List<Task> todayTasks = new ArrayList<>();
    private WorkspaceAdapter workspaceAdapter;
    private TaskAdapter taskAdapter;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_home, container, false);
        viewModel = new ViewModelProvider(this).get(HomeViewModel.class);

        // Greeting
        int hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
        String greeting = hour < 12 ? "Good morning" : hour < 17 ? "Good afternoon" : "Good evening";
        ((TextView) view.findViewById(R.id.tvGreeting))
                .setText(greeting + ", " + viewModel.getFirstName() + " 👋");

        // Lists
        RecyclerView rvWorkspaces = view.findViewById(R.id.rvWorkspaces);
        rvWorkspaces.setLayoutManager(
                new LinearLayoutManager(requireContext(), LinearLayoutManager.HORIZONTAL, false));
        workspaceAdapter = new WorkspaceAdapter(workspaces, w -> {
            Intent intent = new Intent(requireContext(), WorkspaceDetailsActivity.class);
            intent.putExtra("workspace_id", w.getId());
            intent.putExtra("workspace_name", w.getName());
            startActivity(intent);
        });
        rvWorkspaces.setAdapter(workspaceAdapter);

        RecyclerView rvTasks = view.findViewById(R.id.rvTasks);
        rvTasks.setLayoutManager(new LinearLayoutManager(requireContext()));
        taskAdapter = new TaskAdapter(todayTasks);
        // Status changes move into a repository in part 2
        taskAdapter.setOnTaskClick(t ->
                TaskUtils.chooseAction(requireActivity(), t, false,
                        status -> viewModel.updateStatus(t, status)));
        rvTasks.setAdapter(taskAdapter);

        view.findViewById(R.id.btnCreateWorkspace).setOnClickListener(v ->
                startActivity(new Intent(requireContext(), CreateWorkspaceActivity.class)));

        // The screen only observes the ViewModel
        TextView tvEmptyWorkspaces = view.findViewById(R.id.tvEmptyWorkspaces);
        TextView tvEmptyTasks = view.findViewById(R.id.tvEmptyTasks);
        LinearProgressIndicator progress = view.findViewById(R.id.progressHome);

        viewModel.getWorkspaces().observe(getViewLifecycleOwner(), list -> {
            workspaces.clear();
            workspaces.addAll(list);
            workspaceAdapter.notifyDataSetChanged();
            tvEmptyWorkspaces.setVisibility(list.isEmpty() ? View.VISIBLE : View.GONE);
        });

        viewModel.getTodayTasks().observe(getViewLifecycleOwner(), list -> {
            todayTasks.clear();
            todayTasks.addAll(list);
            taskAdapter.notifyDataSetChanged();
            tvEmptyTasks.setVisibility(list.isEmpty() ? View.VISIBLE : View.GONE);
        });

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

    // Reload whenever Home becomes visible again
    @Override
    public void onResume() {
        super.onResume();
        viewModel.load();
    }
}