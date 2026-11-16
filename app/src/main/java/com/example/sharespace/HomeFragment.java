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
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

public class HomeFragment extends Fragment {

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_home, container, false);

        // Greeting changes with the time of day
        int hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
        String greeting = hour < 12 ? "Good morning" : hour < 17 ? "Good afternoon" : "Good evening";
        ((TextView) view.findViewById(R.id.tvGreeting)).setText(greeting + ", Sanika 👋");

        // Dummy workspaces (later: loaded from Firestore)
        List<Workspace> workspaces = new ArrayList<>();
        workspaces.add(new Workspace("My Home", 4, 12));
        workspaces.add(new Workspace("Apartment 204", 5, 18));
        workspaces.add(new Workspace("College Team", 6, 9));

        RecyclerView rvWorkspaces = view.findViewById(R.id.rvWorkspaces);
        rvWorkspaces.setLayoutManager(
                new LinearLayoutManager(requireContext(), LinearLayoutManager.HORIZONTAL, false));
        rvWorkspaces.setAdapter(new WorkspaceAdapter(workspaces, w -> {
            Intent intent = new Intent(requireContext(), WorkspaceDetailsActivity.class);
            intent.putExtra("workspace_name", w.getName());
            startActivity(intent);
        }));

        // Dummy tasks for today
        List<Task> tasks = new ArrayList<>();
        tasks.add(new Task("Buy groceries", "Today", "High", "To Do"));
        tasks.add(new Task("Clean kitchen", "Today", "Medium", "In Progress"));
        tasks.add(new Task("Pay electricity bill", "Today", "High", "To Do"));

        RecyclerView rvTasks = view.findViewById(R.id.rvTasks);
        rvTasks.setLayoutManager(new LinearLayoutManager(requireContext()));
        rvTasks.setAdapter(new TaskAdapter(tasks));

        view.findViewById(R.id.btnCreateWorkspace).setOnClickListener(v ->
                startActivity(new Intent(requireContext(), CreateWorkspaceActivity.class)));

        return view;
    }
}