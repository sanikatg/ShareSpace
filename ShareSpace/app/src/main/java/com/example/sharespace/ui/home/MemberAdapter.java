package com.example.sharespace.ui.home;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.sharespace.R;
import com.example.sharespace.databinding.ItemMemberBinding;
import com.example.sharespace.model.Membership;
import com.example.sharespace.model.User;
import com.example.sharespace.repository.AuthRepository;

import java.util.ArrayList;
import java.util.List;

public class MemberAdapter extends RecyclerView.Adapter<MemberAdapter.MemberViewHolder> {

    private List<Membership> memberships = new ArrayList<>();

    public void setMemberships(List<Membership> memberships) {
        this.memberships = memberships != null ? memberships : new ArrayList<>();
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public MemberViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemMemberBinding binding = ItemMemberBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false
        );
        return new MemberViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull MemberViewHolder holder, int position) {
        Membership membership = memberships.get(position);
        holder.bind(membership);
    }

    @Override
    public int getItemCount() {
        return memberships.size();
    }

    static class MemberViewHolder extends RecyclerView.ViewHolder {
        private final ItemMemberBinding binding;

        public MemberViewHolder(ItemMemberBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        public void bind(Membership membership) {
            Context context = itemView.getContext();
            AuthRepository authRepo = AuthRepository.getInstance(context);
            User currentUser = authRepo.getCurrentUser();

            String name;
            String email;
            String userId = membership.getUserId();

            if (currentUser != null && currentUser.getUserId() != null && currentUser.getUserId().equals(userId)) {
                name = currentUser.getName() + " (You)";
                email = currentUser.getEmail() != null ? currentUser.getEmail() : "you@sharespace.com";
            } else if ("usr_demo".equals(userId)) {
                name = "Demo User";
                email = "demo@sharespace.com";
            } else if ("usr_alice".equals(userId)) {
                name = "Alice Johnson";
                email = "alice@sharespace.com";
            } else if ("usr_bob".equals(userId)) {
                name = "Bob Smith";
                email = "bob@sharespace.com";
            } else if ("usr_charlie".equals(userId)) {
                name = "Charlie Davis";
                email = "charlie@sharespace.com";
            } else {
                name = userId != null ? "Member (" + userId + ")" : "Unknown Member";
                email = userId != null ? userId + "@sharespace.com" : "member@sharespace.com";
            }

            binding.tvMemberName.setText(name);
            binding.tvMemberEmail.setText(email);

            String initials = getInitials(name);
            binding.tvMemberAvatar.setText(initials);

            String role = membership.getRole() != null ? membership.getRole() : Membership.ROLE_MEMBER;
            binding.tvMemberRole.setText(role);

            if (Membership.ROLE_ADMIN.equalsIgnoreCase(role)) {
                binding.tvMemberRole.setBackgroundResource(R.drawable.bg_role_admin);
                binding.tvMemberRole.setTextColor(ContextCompat.getColor(context, R.color.role_admin_text));
            } else {
                binding.tvMemberRole.setBackgroundResource(R.drawable.bg_role_member);
                binding.tvMemberRole.setTextColor(ContextCompat.getColor(context, R.color.role_member_text));
            }
        }

        private String getInitials(String name) {
            if (name == null || name.trim().isEmpty()) return "U";
            String clean = name.replace("(You)", "").trim();
            String[] parts = clean.split("\\s+");
            if (parts.length >= 2 && !parts[0].isEmpty() && !parts[1].isEmpty()) {
                return (parts[0].substring(0, 1) + parts[1].substring(0, 1)).toUpperCase();
            } else if (parts.length >= 1 && parts[0].length() >= 2) {
                return parts[0].substring(0, 2).toUpperCase();
            } else if (parts.length >= 1 && !parts[0].isEmpty()) {
                return parts[0].substring(0, 1).toUpperCase();
            } else {
                return "U";
            }
        }
    }
}
