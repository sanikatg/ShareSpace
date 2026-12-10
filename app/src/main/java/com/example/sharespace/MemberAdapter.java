package com.example.sharespace;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;
import java.util.List;

public class MemberAdapter extends RecyclerView.Adapter<MemberAdapter.VH> {

    public interface OnRemoveClick {
        void onRemove(Member member);
    }

    private final List<Member> items;
    private final OnRemoveClick listener;
    private boolean isAdmin = false;
    private String myUid = "";

    public MemberAdapter(List<Member> items, OnRemoveClick listener) {
        this.items = items;
        this.listener = listener;
    }

    // Tells the adapter who is looking, so only Admins see Remove
    public void setViewer(boolean isAdmin, String myUid) {
        this.isAdmin = isAdmin;
        this.myUid = myUid;
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_member, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        Member m = items.get(position);
        Context c = h.itemView.getContext();

        h.initial.setText(m.getName().substring(0, 1).toUpperCase());
        h.name.setText(m.getUserId().equals(myUid) ? m.getName() + " (You)" : m.getName());
        h.role.setText(m.getRole());

        boolean memberIsAdmin = m.getRole().equals("Admin");
        h.role.setTextColor(ContextCompat.getColor(c,
                memberIsAdmin ? R.color.primary : R.color.text_secondary));
        h.role.getBackground().mutate().setTint(ContextCompat.getColor(c,
                memberIsAdmin ? R.color.primary_light : R.color.chip_neutral_bg));

        // Admins can remove other members, never themselves
        boolean canRemove = isAdmin && !m.getUserId().equals(myUid);
        h.remove.setVisibility(canRemove ? View.VISIBLE : View.GONE);
        h.remove.setOnClickListener(v -> listener.onRemove(m));
    }

    @Override
    public int getItemCount() { return items.size(); }

    static class VH extends RecyclerView.ViewHolder {
        TextView initial, name, role, remove;
        VH(@NonNull View itemView) {
            super(itemView);
            initial = itemView.findViewById(R.id.tvMemberInitial);
            name = itemView.findViewById(R.id.tvMemberName);
            role = itemView.findViewById(R.id.tvMemberRole);
            remove = itemView.findViewById(R.id.tvRemove);
        }
    }
}
