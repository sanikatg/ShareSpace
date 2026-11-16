package com.example.sharespace.ui.work;

import android.app.DatePickerDialog;
import android.app.Dialog;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.DialogFragment;

import com.example.sharespace.databinding.DialogCreateTaskBinding;
import com.example.sharespace.model.Membership;
import com.example.sharespace.model.NotificationItem;
import com.example.sharespace.model.Task;
import com.example.sharespace.model.User;
import com.example.sharespace.repository.AuthRepository;
import com.example.sharespace.repository.DataCallback;
import com.example.sharespace.repository.NotificationRepository;
import com.example.sharespace.repository.PreferenceManager;
import com.example.sharespace.repository.TaskRepository;
import com.example.sharespace.repository.WorkspaceRepository;
import com.example.sharespace.util.DateTimeUtils;
import com.example.sharespace.util.UserUtils;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

public class CreateTaskDialogFragment extends DialogFragment {

    public interface OnTaskCreatedListener {
        void onTaskCreated(Task task);
    }

    private DialogCreateTaskBinding binding;
    private OnTaskCreatedListener listener;

    private String workspaceId;
    private String workspaceName;
    private String userRole = Membership.ROLE_MEMBER;
    private User currentUser;

    private final List<Membership> memberList = new ArrayList<>();
    private final List<String> assigneeUserIds = new ArrayList<>();
    private final List<String> assigneeDisplayNames = new ArrayList<>();

    private long selectedDeadlineTimestamp = 0;

    public static CreateTaskDialogFragment newInstance(String workspaceId, String workspaceName) {
        CreateTaskDialogFragment fragment = new CreateTaskDialogFragment();
        Bundle args = new Bundle();
        args.putString("workspaceId", workspaceId);
        args.putString("workspaceName", workspaceName);
        fragment.setArguments(args);
        return fragment;
    }

    public void setOnTaskCreatedListener(OnTaskCreatedListener listener) {
        this.listener = listener;
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setStyle(DialogFragment.STYLE_NORMAL, com.google.android.material.R.style.Theme_MaterialComponents_DayNight_Dialog_MinWidth);

        if (getArguments() != null) {
            workspaceId = getArguments().getString("workspaceId", "ws_default");
            workspaceName = getArguments().getString("workspaceName", "Workspace");
        }
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = DialogCreateTaskBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        currentUser = AuthRepository.getInstance(requireContext()).getCurrentUser();

        if (workspaceId == null || workspaceId.isEmpty()) {
            workspaceId = PreferenceManager.getInstance(requireContext()).getActiveWorkspaceId();
            if (workspaceId == null || workspaceId.isEmpty()) {
                workspaceId = "ws_default";
            }
        }

        binding.tvWorkspaceName.setText("Workspace: " + (workspaceName != null ? workspaceName : workspaceId));

        setupPrioritySpinner();

        // Default deadline: 3 days from now
        Calendar cal = Calendar.getInstance();
        cal.add(Calendar.DAY_OF_YEAR, 3);
        selectedDeadlineTimestamp = cal.getTimeInMillis();
        binding.tvSelectedDeadline.setText(DateTimeUtils.formatDate(selectedDeadlineTimestamp));

        View.OnClickListener pickDateListener = v -> showDatePickerDialog();
        binding.btnPickDeadline.setOnClickListener(pickDateListener);
        binding.tvSelectedDeadline.setOnClickListener(pickDateListener);

        binding.btnCancel.setOnClickListener(v -> dismiss());
        binding.btnCreateTask.setOnClickListener(v -> attemptCreateTask());

        loadWorkspaceMembers();
    }

    private void setupPrioritySpinner() {
        String[] priorities = new String[]{Task.PRIORITY_LOW, Task.PRIORITY_MEDIUM, Task.PRIORITY_HIGH};
        ArrayAdapter<String> adapter = new ArrayAdapter<>(requireContext(), android.R.layout.simple_spinner_dropdown_item, priorities);
        binding.spinnerPriority.setAdapter(adapter);
        binding.spinnerPriority.setSelection(1); // Default Medium
    }

    private void loadWorkspaceMembers() {
        String currentUserId = currentUser != null ? currentUser.getUserId() : "usr_demo";

        WorkspaceRepository.getInstance(requireContext()).getMembershipsForWorkspace(workspaceId, new DataCallback<List<Membership>>() {
            @Override
            public void onSuccess(List<Membership> memberships) {
                if (!isAdded()) return;

                memberList.clear();
                if (memberships != null) {
                    memberList.addAll(memberships);
                }

                userRole = Membership.ROLE_MEMBER;
                for (Membership m : memberList) {
                    if (currentUserId.equals(m.getUserId())) {
                        userRole = m.getRole();
                        break;
                    }
                }

                setupAssigneeSpinner(currentUserId);
            }

            @Override
            public void onError(Exception e) {
                if (!isAdded()) return;
                setupAssigneeSpinner(currentUserId);
            }
        });
    }

    private void setupAssigneeSpinner(String currentUserId) {
        assigneeUserIds.clear();
        assigneeDisplayNames.clear();

        boolean isAdmin = Membership.ROLE_ADMIN.equalsIgnoreCase(userRole);

        if (isAdmin) {
            binding.tvAdminRoleNotice.setText("Role: Admin (Can assign tasks to any workspace member)");
            if (!memberList.isEmpty()) {
                for (Membership m : memberList) {
                    String uid = m.getUserId();
                    String name = UserUtils.getUserDisplayName(requireContext(), uid);
                    assigneeUserIds.add(uid);
                    assigneeDisplayNames.add(name);
                }
            } else {
                assigneeUserIds.add(currentUserId);
                assigneeDisplayNames.add(UserUtils.getUserDisplayName(requireContext(), currentUserId));
            }
            binding.spinnerAssignee.setEnabled(true);
        } else {
            binding.tvAdminRoleNotice.setText("Role: Member (Tasks assigned to yourself)");
            assigneeUserIds.add(currentUserId);
            assigneeDisplayNames.add(UserUtils.getUserDisplayName(requireContext(), currentUserId));
            binding.spinnerAssignee.setEnabled(false);
        }

        ArrayAdapter<String> adapter = new ArrayAdapter<>(requireContext(), android.R.layout.simple_spinner_dropdown_item, assigneeDisplayNames);
        binding.spinnerAssignee.setAdapter(adapter);
        binding.spinnerAssignee.setSelection(0);
    }

    private void showDatePickerDialog() {
        Calendar cal = Calendar.getInstance();
        if (selectedDeadlineTimestamp > 0) {
            cal.setTimeInMillis(selectedDeadlineTimestamp);
        }
        int year = cal.get(Calendar.YEAR);
        int month = cal.get(Calendar.MONTH);
        int day = cal.get(Calendar.DAY_OF_MONTH);

        DatePickerDialog dialog = new DatePickerDialog(requireContext(), (view, selectedYear, selectedMonth, selectedDay) -> {
            Calendar newCal = Calendar.getInstance();
            newCal.set(Calendar.YEAR, selectedYear);
            newCal.set(Calendar.MONTH, selectedMonth);
            newCal.set(Calendar.DAY_OF_MONTH, selectedDay);
            newCal.set(Calendar.HOUR_OF_DAY, 23);
            newCal.set(Calendar.MINUTE, 59);
            newCal.set(Calendar.SECOND, 59);

            selectedDeadlineTimestamp = newCal.getTimeInMillis();
            binding.tvSelectedDeadline.setText(DateTimeUtils.formatDate(selectedDeadlineTimestamp));
        }, year, month, day);

        dialog.show();
    }

    private void attemptCreateTask() {
        binding.tilTitle.setError(null);

        String title = binding.etTitle.getText() != null ? binding.etTitle.getText().toString().trim() : "";
        String description = binding.etDescription.getText() != null ? binding.etDescription.getText().toString().trim() : "";

        if (title.isEmpty()) {
            binding.tilTitle.setError("Title is required");
            return;
        }

        int selectedAssigneeIndex = binding.spinnerAssignee.getSelectedItemPosition();
        String assignedToUserId = (selectedAssigneeIndex >= 0 && selectedAssigneeIndex < assigneeUserIds.size())
                ? assigneeUserIds.get(selectedAssigneeIndex)
                : (currentUser != null ? currentUser.getUserId() : "usr_demo");

        boolean isAdmin = Membership.ROLE_ADMIN.equalsIgnoreCase(userRole);
        String currentUserId = currentUser != null ? currentUser.getUserId() : "usr_demo";

        if (!isAdmin && !assignedToUserId.equals(currentUserId)) {
            Toast.makeText(requireContext(), "Only workspace admins can assign tasks to others.", Toast.LENGTH_SHORT).show();
            return;
        }

        String priority = Task.PRIORITY_MEDIUM;
        if (binding.spinnerPriority.getSelectedItem() != null) {
            priority = binding.spinnerPriority.getSelectedItem().toString();
        }

        long now = System.currentTimeMillis();
        long deadline = selectedDeadlineTimestamp > 0 ? selectedDeadlineTimestamp : now + 86400000L * 3;

        Task task = new Task(
                "task_" + now,
                workspaceId,
                title,
                description,
                assignedToUserId,
                currentUserId,
                now,
                deadline,
                priority,
                Task.STATUS_PENDING,
                now,
                0
        );

        TaskRepository.getInstance(requireContext()).createTask(task, new DataCallback<Task>() {
            @Override
            public void onSuccess(Task createdTask) {
                if (!isAdded()) return;

                if (!assignedToUserId.equals(currentUserId)) {
                    NotificationItem notification = new NotificationItem(
                            "notif_" + System.currentTimeMillis(),
                            assignedToUserId,
                            workspaceId,
                            createdTask.getTaskId(),
                            "New task assigned: " + title,
                            false,
                            System.currentTimeMillis()
                    );
                    NotificationRepository.getInstance(requireContext()).createNotification(notification, null);
                }

                Toast.makeText(requireContext(), "Task created successfully!", Toast.LENGTH_SHORT).show();
                if (listener != null) {
                    listener.onTaskCreated(createdTask);
                }
                dismiss();
            }

            @Override
            public void onError(Exception e) {
                if (!isAdded()) return;
                Toast.makeText(requireContext(), "Failed to create task: " + e.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
