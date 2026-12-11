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
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import java.util.ArrayList;
import java.util.List;

public class MyWorkFragment extends Fragment {

    private final List<Task> todo = new ArrayList<>();
    private final List<Task> inProgress = new ArrayList<>();
    private final List<Task> done = new ArrayList<>();
    private TaskAdapter todoAdapter, progressAdapter, doneAdapter;
    private TextView tvTodo, tvProgress, tvDone;
    private TextView tvEmptyWork;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_my_work, container, false);

        tvTodo = view.findViewById(R.id.tvTodoHeading);
        tvProgress = view.findViewById(R.id.tvProgressHeading);
        tvDone = view.findViewById(R.id.tvDoneHeading);
        tvEmptyWork = view.findViewById(R.id.tvEmptyWork);

        todoAdapter = setupList(view, R.id.rvTodo, todo);
        progressAdapter = setupList(view, R.id.rvProgress, inProgress);
        doneAdapter = setupList(view, R.id.rvDone, done);
        return view;
    }

    private TaskAdapter setupList(View view, int recyclerId, List<Task> tasks) {
        RecyclerView rv = view.findViewById(recyclerId);
        rv.setLayoutManager(new LinearLayoutManager(requireContext()));
        TaskAdapter adapter = new TaskAdapter(tasks);
        // Tap a task to change its status
        adapter.setOnTaskClick(t -> TaskUtils.showActions(requireActivity(), t, false, this::loadTasks));
        rv.setAdapter(adapter);
        return adapter;
    }

    @Override
    public void onResume() {
        super.onResume();
        loadTasks();
    }

    // Tasks assigned to the logged-in user, across all workspaces
    private void loadTasks() {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) return;

        FirebaseFirestore.getInstance().collection("tasks")
                .whereEqualTo("assignedTo", user.getUid()).get()
                .addOnSuccessListener(snap -> {
                    if (!isAdded()) return;
                    todo.clear();
                    inProgress.clear();
                    done.clear();

                    for (DocumentSnapshot d : snap.getDocuments()) {
                        Task t = TaskUtils.fromDoc(d);
                        if (t.getStatus().equals("Completed")) done.add(t);
                        else if (t.getStatus().equals("In Progress")) inProgress.add(t);
                        else todo.add(t);
                    }
                    TaskUtils.sortByDeadline(todo);
                    TaskUtils.sortByDeadline(inProgress);
                    TaskUtils.sortByDeadline(done);

                    todoAdapter.notifyDataSetChanged();
                    progressAdapter.notifyDataSetChanged();
                    doneAdapter.notifyDataSetChanged();

                    tvTodo.setText("TO DO · " + todo.size());
                    tvProgress.setText("IN PROGRESS · " + inProgress.size());
                    tvDone.setText("COMPLETED · " + done.size());
                    tvEmptyWork.setVisibility(
                            todo.isEmpty() && inProgress.isEmpty() && done.isEmpty() ? View.VISIBLE : View.GONE);
                })
                .addOnFailureListener(e -> {
                    if (isAdded()) {
                        Toast.makeText(requireContext(), "Could not load tasks: " + e.getMessage(),
                                Toast.LENGTH_LONG).show();
                    }
                });
    }
}