package com.example.sharespace.ui.analytics;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.sharespace.databinding.ItemMemberWorkloadBinding;
import com.example.sharespace.model.MemberWorkload;
import com.example.sharespace.util.UserUtils;

import java.util.ArrayList;
import java.util.List;

public class AnalyticsAdapter extends RecyclerView.Adapter<AnalyticsAdapter.WorkloadViewHolder> {

    private List<MemberWorkload> workloads = new ArrayList<>();

    public void setWorkloads(List<MemberWorkload> workloads) {
        this.workloads = workloads != null ? workloads : new ArrayList<>();
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public WorkloadViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemMemberWorkloadBinding binding = ItemMemberWorkloadBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false
        );
        return new WorkloadViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull WorkloadViewHolder holder, int position) {
        MemberWorkload workload = workloads.get(position);
        holder.bind(workload);
    }

    @Override
    public int getItemCount() {
        return workloads.size();
    }

    static class WorkloadViewHolder extends RecyclerView.ViewHolder {
        private final ItemMemberWorkloadBinding binding;

        public WorkloadViewHolder(ItemMemberWorkloadBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        public void bind(MemberWorkload workload) {
            Context context = itemView.getContext();

            binding.tvMemberName.setText(workload.getName());
            binding.tvMemberEmail.setText(workload.getEmail());

            String initials = UserUtils.getUserInitials(workload.getName());
            binding.tvMemberAvatar.setText(initials);

            binding.tvTaskCountBadge.setText(workload.getTaskCount() + " Tasks");
            binding.tvCompletedCount.setText("Completed: " + workload.getCompletedCount());
            binding.tvPendingCount.setText("Pending: " + workload.getPendingCount());
            binding.tvOverdueCount.setText("Overdue: " + workload.getOverdueCount());
        }
    }
}
