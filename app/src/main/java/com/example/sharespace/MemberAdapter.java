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

    private final List<Member> items;

    public MemberAdapter(List<Member> items) {
        this.items = items;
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
        h.name.setText(m.getName());
        h.role.setText(m.getRole());

        // Admin gets the brand color, Member gets a neutral chip
        boolean isAdmin = m.getRole().equals("Admin");
        h.role.setTextColor(ContextCompat.getColor(c,
                isAdmin ? R.color.primary : R.color.text_secondary));
        h.role.getBackground().mutate().setTint(ContextCompat.getColor(c,
                isAdmin ? R.color.primary_light : R.color.chip_neutral_bg));
    }

    @Override
    public int getItemCount() { return items.size(); }

    static class VH extends RecyclerView.ViewHolder {
        TextView initial, name, role;
        VH(@NonNull View itemView) {
            super(itemView);
            initial = itemView.findViewById(R.id.tvMemberInitial);
            name = itemView.findViewById(R.id.tvMemberName);
            role = itemView.findViewById(R.id.tvMemberRole);
        }
    }
}