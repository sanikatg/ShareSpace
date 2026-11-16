package com.example.sharespace.ui.calendar;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.appcompat.widget.PopupMenu;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.sharespace.R;
import com.example.sharespace.databinding.ItemCalendarTaskBinding;
import com.example.sharespace.model.Task;
import com.example.sharespace.util.DateTimeUtils;
import com.example.sharespace.util.UserUtils;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

public class CalendarTaskAdapter extends RecyclerView.Adapter<CalendarTaskAdapter.CalendarTaskViewHolder> {

    public interface OnStatusChangeListener {
        void onStatusChanged(Task task, String newStatus);
    }

    private List<Task> tasks = new ArrayList<>();
    private Calendar selectedCalendar = Calendar.getInstance();
    private OnStatusChangeListener statusChangeListener;

    public void setTasks(List<Task> tasks, Calendar selectedCalendar) {
        this.tasks = tasks != null ? tasks : new ArrayList<>();
        if (selectedCalendar != null) {
            this.selectedCalendar = selectedCalendar;
        }
        notifyDataSetChanged();
    }

    public void setOnStatusChangeListener(OnStatusChangeListener listener) {
        this.statusChangeListener = listener;
    }

    @NonNull
    @Override
    public CalendarTaskViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemCalendarTaskBinding binding = ItemCalendarTaskBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false
        );
        return new CalendarTaskViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull CalendarTaskViewHolder holder, int position) {
        Task task = tasks.get(position);
        holder.bind(task);
    }

    @Override
    public int getItemCount() {
        return tasks.size();
    }

    class CalendarTaskViewHolder extends RecyclerView.ViewHolder {
        private final ItemCalendarTaskBinding binding;

        public CalendarTaskViewHolder(ItemCalendarTaskBinding binding) {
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

            // Category Badge setup
            bindCategoryBadge(context, task);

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

            binding.tvStatusBadge.setOnClickListener(v -> showStatusMenu(context, v, task));

            // Assignee & Deadline Info
            String assigneeName = UserUtils.getUserDisplayName(context, task.getAssignedTo());
            String deadlineStr = DateTimeUtils.formatDate(task.getDeadline());
            binding.tvAssigneeName.setText("Assigned: " + assigneeName + " • Due: " + deadlineStr);
        }

        private void bindCategoryBadge(Context context, Task task) {
            long deadline = task.getDeadline();
            long startOfSelected = DateTimeUtils.getStartOfDay(selectedCalendar);
            long endOfSelected = DateTimeUtils.getEndOfDay(selectedCalendar);
            boolean isTodaySelected = DateTimeUtils.isSameDay(selectedCalendar, Calendar.getInstance());

            if (Task.STATUS_COMPLETED.equalsIgnoreCase(task.getStatus())) {
                binding.tvCategoryBadge.setText("COMPLETED");
                binding.tvCategoryBadge.setBackgroundResource(R.drawable.bg_status_completed);
                binding.tvCategoryBadge.setTextColor(ContextCompat.getColor(context, R.color.status_completed_text));
            } else if (DateTimeUtils.isSameDay(deadline, selectedCalendar)) {
                String badgeText = isTodaySelected ? "DUE TODAY" : "DUE SELECTED DATE";
                binding.tvCategoryBadge.setText(badgeText);
                binding.tvCategoryBadge.setBackgroundResource(R.drawable.bg_badge_due_today);
                binding.tvCategoryBadge.setTextColor(ContextCompat.getColor(context, R.color.badge_due_today_text));
            } else if (deadline < startOfSelected) {
                binding.tvCategoryBadge.setText("OVERDUE");
                binding.tvCategoryBadge.setBackgroundResource(R.drawable.bg_badge_overdue);
                binding.tvCategoryBadge.setTextColor(ContextCompat.getColor(context, R.color.badge_overdue_text));
            } else {
                binding.tvCategoryBadge.setText("UPCOMING");
                binding.tvCategoryBadge.setBackgroundResource(R.drawable.bg_badge_upcoming);
                binding.tvCategoryBadge.setTextColor(ContextCompat.getColor(context, R.color.badge_upcoming_text));
            }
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
