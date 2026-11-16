package com.example.sharespace.ui.work;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.appcompat.widget.PopupMenu;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.sharespace.R;
import com.example.sharespace.databinding.ItemTaskBinding;
import com.example.sharespace.model.Task;
import com.example.sharespace.util.DateTimeUtils;
import com.example.sharespace.util.UserUtils;

import java.util.ArrayList;
import java.util.List;

public class TaskAdapter extends RecyclerView.Adapter<TaskAdapter.TaskViewHolder> {

    public interface OnStatusChangeListener {
        void onStatusChanged(Task task, String newStatus);
    }

    public interface OnTaskClickListener {
        void onTaskClick(Task task);
    }

    private List<Task> tasks = new ArrayList<>();
    private OnStatusChangeListener statusChangeListener;
    private OnTaskClickListener taskClickListener;

    public void setTasks(List<Task> tasks) {
        this.tasks = tasks != null ? tasks : new ArrayList<>();
        notifyDataSetChanged();
    }

    public void setOnStatusChangeListener(OnStatusChangeListener listener) {
        this.statusChangeListener = listener;
    }

    public void setOnTaskClickListener(OnTaskClickListener listener) {
        this.taskClickListener = listener;
    }

    @NonNull
    @Override
    public TaskViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemTaskBinding binding = ItemTaskBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false
        );
        return new TaskViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull TaskViewHolder holder, int position) {
        Task task = tasks.get(position);
        holder.bind(task);
    }

    @Override
    public int getItemCount() {
        return tasks.size();
    }

    class TaskViewHolder extends RecyclerView.ViewHolder {
        private final ItemTaskBinding binding;

        public TaskViewHolder(ItemTaskBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        public void bind(Task task) {
            Context context = itemView.getContext();

            binding.tvTaskTitle.setText(task.getTitle() != null ? task.getTitle() : "Untitled Task");

            if (task.getDescription() != null && !task.getDescription().trim().isEmpty()) {
                binding.tvTaskDescription.setVisibility(View.VISIBLE);
                binding.tvTaskDescription.setText(task.getDescription().trim());
            } else {
                binding.tvTaskDescription.setVisibility(View.GONE);
            }

            // Priority setup
            String priority = task.getPriority() != null ? task.getPriority() : Task.PRIORITY_MEDIUM;
            binding.tvPriorityBadge.setText(priority.toUpperCase());
            if (Task.PRIORITY_HIGH.equalsIgnoreCase(priority)) {
                binding.tvPriorityBadge.setBackgroundResource(R.drawable.bg_priority_high);
                binding.tvPriorityBadge.setTextColor(ContextCompat.getColor(context, R.color.priority_high_text));
            } else if (Task.PRIORITY_LOW.equalsIgnoreCase(priority)) {
                binding.tvPriorityBadge.setBackgroundResource(R.drawable.bg_priority_low);
                binding.tvPriorityBadge.setTextColor(ContextCompat.getColor(context, R.color.priority_low_text));
            } else {
                binding.tvPriorityBadge.setBackgroundResource(R.drawable.bg_priority_medium);
                binding.tvPriorityBadge.setTextColor(ContextCompat.getColor(context, R.color.priority_medium_text));
            }

            // Status setup
            String status = task.getStatus() != null ? task.getStatus() : Task.STATUS_PENDING;
            binding.tvStatusBadge.setText(status + " ▾");
            if (Task.STATUS_COMPLETED.equalsIgnoreCase(status)) {
                binding.tvStatusBadge.setBackgroundResource(R.drawable.bg_status_completed);
                binding.tvStatusBadge.setTextColor(ContextCompat.getColor(context, R.color.status_completed_text));
            } else if (Task.STATUS_IN_PROGRESS.equalsIgnoreCase(status)) {
                binding.tvStatusBadge.setBackgroundResource(R.drawable.bg_status_in_progress);
                binding.tvStatusBadge.setTextColor(ContextCompat.getColor(context, R.color.status_in_progress_text));
            } else {
                binding.tvStatusBadge.setBackgroundResource(R.drawable.bg_status_pending);
                binding.tvStatusBadge.setTextColor(ContextCompat.getColor(context, R.color.status_pending_text));
            }

            // Status Popup Menu
            binding.tvStatusBadge.setOnClickListener(v -> showStatusMenu(context, v, task));

            // Assignee Info
            String assignedTo = task.getAssignedTo();
            String name = UserUtils.getUserDisplayName(context, assignedTo);
            String email = UserUtils.getUserEmail(context, assignedTo);
            String initials = UserUtils.getUserInitials(name);

            binding.tvAssigneeName.setText(name);
            binding.tvAssigneeEmail.setText(email);
            binding.tvAssigneeAvatar.setText(initials);

            // Deadline
            String deadlineStr = DateTimeUtils.formatDate(task.getDeadline());
            binding.tvTaskDeadline.setText("Due: " + deadlineStr);

            itemView.setOnClickListener(v -> {
                if (taskClickListener != null) {
                    taskClickListener.onTaskClick(task);
                }
            });
        }

        private void showStatusMenu(Context context, View anchor, Task task) {
            PopupMenu popupMenu = new PopupMenu(context, anchor);
            popupMenu.getMenu().add(Task.STATUS_PENDING);
            popupMenu.getMenu().add(Task.STATUS_IN_PROGRESS);
            popupMenu.getMenu().add(Task.STATUS_COMPLETED);

            popupMenu.setOnMenuItemClickListener(item -> {
                String newStatus = item.getTitle().toString();
                if (!newStatus.equals(task.getStatus())) {
                    if (statusChangeListener != null) {
                        statusChangeListener.onStatusChanged(task, newStatus);
                    }
                }
                return true;
            });

            popupMenu.show();
        }
    }
}
