package com.example.sharespace;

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
import java.util.List;

public class MyWorkFragment extends Fragment {

    private MyWorkViewModel viewModel;
    private final List<Task> todo = new ArrayList<>();
    private final List<Task> inProgress = new ArrayList<>();
    private final List<Task> done = new ArrayList<>();
    private TaskAdapter todoAdapter, progressAdapter, doneAdapter;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_my_work, container, false);
        viewModel = new ViewModelProvider(this).get(MyWorkViewModel.class);

        TextView tvTodo = view.findViewById(R.id.tvTodoHeading);
        TextView tvProgress = view.findViewById(R.id.tvProgressHeading);
        TextView tvDone = view.findViewById(R.id.tvDoneHeading);
        TextView tvEmptyWork = view.findViewById(R.id.tvEmptyWork);
        LinearProgressIndicator progress = view.findViewById(R.id.progressWork);

        todoAdapter = setupList(view, R.id.rvTodo, todo);
        progressAdapter = setupList(view, R.id.rvProgress, inProgress);
        doneAdapter = setupList(view, R.id.rvDone, done);

        // The screen only observes the ViewModel
        viewModel.getGroups().observe(getViewLifecycleOwner(), g -> {
            replace(todo, g.todo);
            replace(inProgress, g.inProgress);
            replace(done, g.done);
            todoAdapter.notifyDataSetChanged();
            progressAdapter.notifyDataSetChanged();
            doneAdapter.notifyDataSetChanged();

            tvTodo.setText("TO DO · " + todo.size());
            tvProgress.setText("IN PROGRESS · " + inProgress.size());
            tvDone.setText("COMPLETED · " + done.size());
            tvEmptyWork.setVisibility(
                    todo.isEmpty() && inProgress.isEmpty() && done.isEmpty()
                            ? View.VISIBLE : View.GONE);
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

    private TaskAdapter setupList(View view, int recyclerId, List<Task> tasks) {
        RecyclerView rv = view.findViewById(recyclerId);
        rv.setLayoutManager(new LinearLayoutManager(requireContext()));
        TaskAdapter adapter = new TaskAdapter(tasks);
        // Tap a task to change its status
        adapter.setOnTaskClick(t ->
                TaskUtils.chooseAction(requireActivity(), t, false,
                        status -> viewModel.updateStatus(t, status)));
        rv.setAdapter(adapter);
        return adapter;
    }

    private void replace(List<Task> target, List<Task> source) {
        target.clear();
        target.addAll(source);
    }

    @Override
    public void onResume() {
        super.onResume();
        viewModel.load();
    }
}