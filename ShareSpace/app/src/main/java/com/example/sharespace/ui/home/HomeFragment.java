package com.example.sharespace.ui.home;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.sharespace.R;
import com.example.sharespace.databinding.DialogCreateWorkspaceBinding;
import com.example.sharespace.databinding.DialogJoinWorkspaceBinding;
import com.example.sharespace.databinding.FragmentHomeBinding;
import com.example.sharespace.model.Membership;
import com.example.sharespace.model.Workspace;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.List;

public class HomeFragment extends Fragment {

    private FragmentHomeBinding binding;
    private HomeViewModel viewModel;
    private MemberAdapter memberAdapter;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentHomeBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        viewModel = new ViewModelProvider(this).get(HomeViewModel.class);
        setupRecyclerView();
        setupObservers();
        setupListeners();
    }

    private void setupRecyclerView() {
        memberAdapter = new MemberAdapter();
        binding.rvMembers.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvMembers.setAdapter(memberAdapter);
    }

    private void setupObservers() {
        viewModel.getActiveWorkspace().observe(getViewLifecycleOwner(), workspace -> {
            if (workspace != null) {
                binding.tvActiveWorkspaceSelectorName.setText(workspace.getWorkspaceName());
                binding.tvInfoWorkspaceName.setText(workspace.getWorkspaceName());

                String desc = workspace.getDescription();
                if (desc != null && !desc.trim().isEmpty()) {
                    binding.tvWorkspaceDescription.setText(desc);
                } else {
                    binding.tvWorkspaceDescription.setText("No workspace description provided.");
                }

                String type = workspace.getWorkspaceType();
                binding.tvWorkspaceTypeTag.setText(type != null ? type : "General");
                binding.tvWorkspaceCode.setText(workspace.getWorkspaceId());
            } else {
                binding.tvActiveWorkspaceSelectorName.setText("No Workspace Selected");
                binding.tvInfoWorkspaceName.setText("No Active Workspace");
                binding.tvWorkspaceDescription.setText("Create or join a workspace to get started.");
                binding.tvWorkspaceTypeTag.setText("None");
                binding.tvWorkspaceCode.setText("-");
            }
        });

        viewModel.getUserRole().observe(getViewLifecycleOwner(), role -> {
            String displayRole = role != null ? role : Membership.ROLE_MEMBER;
            binding.tvUserRoleTag.setText(displayRole);
            if (Membership.ROLE_ADMIN.equalsIgnoreCase(displayRole)) {
                binding.tvUserRoleTag.setBackgroundResource(R.drawable.bg_role_admin);
                binding.tvUserRoleTag.setTextColor(ContextCompat.getColor(requireContext(), R.color.role_admin_text));
            } else {
                binding.tvUserRoleTag.setBackgroundResource(R.drawable.bg_role_member);
                binding.tvUserRoleTag.setTextColor(ContextCompat.getColor(requireContext(), R.color.role_member_text));
            }
        });

        viewModel.getActiveMembers().observe(getViewLifecycleOwner(), members -> {
            memberAdapter.setMemberships(members);
            int count = members != null ? members.size() : 0;
            binding.tvMembersSectionHeader.setText("Workspace Members (" + count + ")");
        });

        viewModel.getStatusMessage().observe(getViewLifecycleOwner(), message -> {
            if (message != null && !message.isEmpty()) {
                Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void setupListeners() {
        binding.layoutWorkspaceSelector.setOnClickListener(v -> showWorkspaceSelectionDialog());

        binding.btnCreateWorkspace.setOnClickListener(v -> showCreateWorkspaceDialog());

        binding.btnJoinWorkspace.setOnClickListener(v -> showJoinWorkspaceDialog());

        binding.btnCopyCode.setOnClickListener(v -> {
            String code = binding.tvWorkspaceCode.getText().toString();
            if (!code.isEmpty() && !code.equals("-")) {
                ClipboardManager clipboard = (ClipboardManager) requireContext().getSystemService(Context.CLIPBOARD_SERVICE);
                ClipData clip = ClipData.newPlainText("Workspace ID", code);
                if (clipboard != null) {
                    clipboard.setPrimaryClip(clip);
                    Toast.makeText(requireContext(), "Workspace ID copied to clipboard", Toast.LENGTH_SHORT).show();
                }
            }
        });
    }

    private void showWorkspaceSelectionDialog() {
        List<Workspace> workspaceList = viewModel.getWorkspaces().getValue();
        if (workspaceList == null || workspaceList.isEmpty()) {
            Toast.makeText(requireContext(), "No workspaces available. Create one!", Toast.LENGTH_SHORT).show();
            return;
        }

        CharSequence[] names = new CharSequence[workspaceList.size()];
        int selectedIndex = -1;
        Workspace active = viewModel.getActiveWorkspace().getValue();

        for (int i = 0; i < workspaceList.size(); i++) {
            names[i] = workspaceList.get(i).getWorkspaceName();
            if (active != null && workspaceList.get(i).getWorkspaceId().equals(active.getWorkspaceId())) {
                selectedIndex = i;
            }
        }

        new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Select Workspace")
                .setSingleChoiceItems(names, selectedIndex, (dialog, which) -> {
                    viewModel.setActiveWorkspace(workspaceList.get(which));
                    dialog.dismiss();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void showCreateWorkspaceDialog() {
        DialogCreateWorkspaceBinding dialogBinding = DialogCreateWorkspaceBinding.inflate(getLayoutInflater());
        AlertDialog dialog = new MaterialAlertDialogBuilder(requireContext())
                .setView(dialogBinding.getRoot())
                .create();

        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
        }

        String[] types = new String[]{"Family", "Shared Apartment", "Caregiving", "Engineering", "General"};
        ArrayAdapter<String> adapter = new ArrayAdapter<>(requireContext(), android.R.layout.simple_spinner_item, types);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        dialogBinding.spinnerWorkspaceType.setAdapter(adapter);

        dialogBinding.btnCancel.setOnClickListener(v -> dialog.dismiss());
        dialogBinding.btnCreate.setOnClickListener(v -> {
            String name = dialogBinding.etWorkspaceName.getText() != null ? dialogBinding.etWorkspaceName.getText().toString().trim() : "";
            String desc = dialogBinding.etWorkspaceDescription.getText() != null ? dialogBinding.etWorkspaceDescription.getText().toString().trim() : "";
            String type = dialogBinding.spinnerWorkspaceType.getSelectedItem() != null ? dialogBinding.spinnerWorkspaceType.getSelectedItem().toString() : "General";

            if (name.isEmpty()) {
                dialogBinding.etWorkspaceName.setError("Workspace name is required");
                return;
            }

            viewModel.createWorkspace(name, desc, type);
            dialog.dismiss();
        });

        dialog.show();
    }

    private void showJoinWorkspaceDialog() {
        DialogJoinWorkspaceBinding dialogBinding = DialogJoinWorkspaceBinding.inflate(getLayoutInflater());
        AlertDialog dialog = new MaterialAlertDialogBuilder(requireContext())
                .setView(dialogBinding.getRoot())
                .create();

        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
        }

        dialogBinding.btnCancel.setOnClickListener(v -> dialog.dismiss());
        dialogBinding.btnJoin.setOnClickListener(v -> {
            String code = dialogBinding.etJoinCode.getText() != null ? dialogBinding.etJoinCode.getText().toString().trim() : "";
            if (code.isEmpty()) {
                dialogBinding.etJoinCode.setError("Workspace ID or join code is required");
                return;
            }

            viewModel.joinWorkspaceByCode(code);
            dialog.dismiss();
        });

        dialog.show();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
