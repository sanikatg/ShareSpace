package com.example.sharespace;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import java.util.ArrayList;
import java.util.List;

public class MyWorkFragment extends Fragment {

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_my_work, container, false);

        // Dummy data (later: tasks where assignedTo == current user)
        List<Task> todo = new ArrayList<>();
        todo.add(new Task("Buy groceries", "Today", "High", "To Do"));
        todo.add(new Task("Pay electricity bill", "20 Nov", "High", "To Do"));

        List<Task> inProgress = new ArrayList<>();
        inProgress.add(new Task("Clean kitchen", "Tomorrow", "Medium", "In Progress"));

        List<Task> done = new ArrayList<>();
        done.add(new Task("Take out garbage", "Completed yesterday", "Low", "Completed"));
        done.add(new Task("Water the plants", "Completed 2 days ago", "Low", "Completed"));

        setupList(view, R.id.rvTodo, todo);
        setupList(view, R.id.rvProgress, inProgress);
        setupList(view, R.id.rvDone, done);

        ((TextView) view.findViewById(R.id.tvTodoHeading)).setText("TO DO · " + todo.size());
        ((TextView) view.findViewById(R.id.tvProgressHeading)).setText("IN PROGRESS · " + inProgress.size());
        ((TextView) view.findViewById(R.id.tvDoneHeading)).setText("COMPLETED · " + done.size());

        return view;
    }

    // Same TaskAdapter and card used on Home, reused here
    private void setupList(View view, int recyclerId, List<Task> tasks) {
        RecyclerView rv = view.findViewById(recyclerId);
        rv.setLayoutManager(new LinearLayoutManager(requireContext()));
        rv.setAdapter(new TaskAdapter(tasks));
    }
}