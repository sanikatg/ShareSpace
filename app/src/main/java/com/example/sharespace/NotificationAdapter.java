package com.example.sharespace;

import android.content.Context;
import android.graphics.Typeface;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;
import java.util.List;

public class NotificationAdapter extends RecyclerView.Adapter<NotificationAdapter.VH> {

    public interface OnNotificationClick {
        void onClick(AppNotification notification, int position);
    }

    private final List<AppNotification> items;
    private final OnNotificationClick listener;

    public NotificationAdapter(List<AppNotification> items, OnNotificationClick listener) {
        this.items = items;
        this.listener = listener;
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_notification, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        AppNotification n = items.get(position);
        Context c = h.itemView.getContext();

        h.message.setText(n.getMessage());
        h.time.setText(n.getTime());

        // Unread: bold text and a dot
        h.message.setTypeface(null, n.isRead() ? Typeface.NORMAL : Typeface.BOLD);
        h.dot.setVisibility(n.isRead() ? View.GONE : View.VISIBLE);

        int icon, color, bg;
        switch (n.getType()) {
            case "deadline":
                icon = R.drawable.ic_clock;
                color = R.color.priority_medium;
                bg = R.color.priority_medium_bg;
                break;
            case "completed":
                icon = R.drawable.ic_work;
                color = R.color.priority_low;
                bg = R.color.priority_low_bg;
                break;
            case "overdue":
                icon = R.drawable.ic_warning;
                color = R.color.priority_high;
                bg = R.color.priority_high_bg;
                break;
            default:
                icon = R.drawable.ic_add_task;
                color = R.color.primary;
                bg = R.color.primary_light;
                break;
        }
        h.icon.setImageResource(icon);
        h.icon.setColorFilter(ContextCompat.getColor(c, color));
        h.icon.getBackground().mutate().setTint(ContextCompat.getColor(c, bg));

        h.itemView.setOnClickListener(v -> {
            int pos = h.getBindingAdapterPosition();
            if (pos != RecyclerView.NO_POSITION) listener.onClick(items.get(pos), pos);
        });
    }

    @Override
    public int getItemCount() { return items.size(); }

    static class VH extends RecyclerView.ViewHolder {
        ImageView icon;
        TextView message, time;
        View dot;
        VH(@NonNull View itemView) {
            super(itemView);
            icon = itemView.findViewById(R.id.ivIcon);
            message = itemView.findViewById(R.id.tvMessage);
            time = itemView.findViewById(R.id.tvTime);
            dot = itemView.findViewById(R.id.vUnread);
        }
    }
}