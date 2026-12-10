package com.example.sharespace;

import android.content.Context;
import android.graphics.Paint;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;
import java.util.List;

public class TaskAdapter extends RecyclerView.Adapter<TaskAdapter.VH> {

    public interface OnTaskClick {
        void onClick(Task task);
    }

    private final List<Task> items;
    private OnTaskClick listener;
    private boolean showAssignee = false;

    public TaskAdapter(List<Task> items) {
        this.items = items;
    }

    public void setOnTaskClick(OnTaskClick listener) { this.listener = listener; }

    public void setShowAssignee(boolean show) { this.showAssignee = show; }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_task, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        Task t = items.get(position);
        Context c = h.itemView.getContext();

        h.title.setText(t.getTitle());

        String line = t.isCompleted() ? "Completed" : "Deadline: " + t.getDeadline();
        if (showAssignee && !t.getAssignedToName().isEmpty()) {
            line += " · " + t.getAssignedToName();
        }
        h.deadline.setText(line);
        h.deadline.setTextColor(ContextCompat.getColor(c,
                t.isOverdue() ? R.color.priority_high : R.color.text_secondary));

        if (t.isCompleted()) {
            h.title.setPaintFlags(h.title.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG);
        } else {
            h.title.setPaintFlags(h.title.getPaintFlags() & ~Paint.STRIKE_THRU_TEXT_FLAG);
        }

        h.priority.setText(t.getPriority());
        int textColor, bgColor;
        switch (t.getPriority()) {
            case "High":
                textColor = R.color.priority_high;
                bgColor = R.color.priority_high_bg;
                break;
            case "Medium":
                textColor = R.color.priority_medium;
                bgColor = R.color.priority_medium_bg;
                break;
            default:
                textColor = R.color.priority_low;
                bgColor = R.color.priority_low_bg;
                break;
        }
        h.priority.setTextColor(ContextCompat.getColor(c, textColor));
        h.priority.getBackground().mutate().setTint(ContextCompat.getColor(c, bgColor));

        if (listener != null) {
            h.itemView.setOnClickListener(v -> listener.onClick(t));
        } else {
            h.itemView.setOnClickListener(null);
        }
    }

    @Override
    public int getItemCount() { return items.size(); }

    static class VH extends RecyclerView.ViewHolder {
        TextView title, deadline, priority;
        VH(@NonNull View itemView) {
            super(itemView);
            title = itemView.findViewById(R.id.tvTaskTitle);
            deadline = itemView.findViewById(R.id.tvTaskDeadline);
            priority = itemView.findViewById(R.id.tvPriority);
        }
    }
}