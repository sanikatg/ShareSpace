package com.example.sharespace;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import java.util.List;

public class WorkspaceAdapter extends RecyclerView.Adapter<WorkspaceAdapter.VH> {

    public interface OnWorkspaceClick {
        void onClick(Workspace workspace);
    }

    private final List<Workspace> items;
    private final OnWorkspaceClick listener;

    public WorkspaceAdapter(List<Workspace> items, OnWorkspaceClick listener) {
        this.items = items;
        this.listener = listener;
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_workspace, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        Workspace w = items.get(position);
        h.initial.setText(w.getName().substring(0, 1).toUpperCase());
        h.name.setText(w.getName());
        h.info.setText(w.getMemberCount() + " Members · " + w.getTaskCount() + " Tasks");
        h.itemView.setOnClickListener(v -> listener.onClick(w));
    }

    @Override
    public int getItemCount() { return items.size(); }

    static class VH extends RecyclerView.ViewHolder {
        TextView initial, name, info;
        VH(@NonNull View itemView) {
            super(itemView);
            initial = itemView.findViewById(R.id.tvInitial);
            name = itemView.findViewById(R.id.tvWorkspaceName);
            info = itemView.findViewById(R.id.tvWorkspaceInfo);
        }
    }
}