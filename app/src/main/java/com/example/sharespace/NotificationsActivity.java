package com.example.sharespace;

import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.progressindicator.LinearProgressIndicator;
import java.util.ArrayList;
import java.util.List;

public class NotificationsActivity extends AppCompatActivity {

    private final List<AppNotification> items = new ArrayList<>();
    private NotificationAdapter adapter;
    private NotificationsViewModel viewModel;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_notifications);
        UiUtils.applyInsets(findViewById(R.id.main));

        viewModel = new ViewModelProvider(this).get(NotificationsViewModel.class);

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());
        toolbar.inflateMenu(R.menu.notifications_menu);
        toolbar.setOnMenuItemClickListener(item -> {
            if (item.getItemId() == R.id.action_mark_all_read) markAllRead();
            return true;
        });

        TextView tvEmpty = findViewById(R.id.tvEmpty);
        LinearProgressIndicator progress = findViewById(R.id.progressNotifications);

        RecyclerView rv = findViewById(R.id.rvNotifications);
        rv.setLayoutManager(new LinearLayoutManager(this));
        adapter = new NotificationAdapter(items, (n, position) -> {
            if (!n.isRead()) {
                n.setRead(true); // update the screen right away
                adapter.notifyItemChanged(position);
                viewModel.markRead(n.getId());
            }
        });
        rv.setAdapter(adapter);

        // The screen only observes the ViewModel
        viewModel.getItems().observe(this, list -> {
            items.clear();
            items.addAll(list);
            adapter.notifyDataSetChanged();

            boolean empty = items.isEmpty();
            tvEmpty.setVisibility(empty ? View.VISIBLE : View.GONE);
            rv.setVisibility(empty ? View.GONE : View.VISIBLE);
        });

        viewModel.isLoading().observe(this, loading ->
                progress.setVisibility(loading ? View.VISIBLE : View.GONE));

        viewModel.getError().observe(this, message -> {
            if (message != null) {
                Toast.makeText(this, message, Toast.LENGTH_LONG).show();
                viewModel.clearError();
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        viewModel.load();
    }

    private void markAllRead() {
        List<String> ids = new ArrayList<>();
        for (AppNotification n : items) {
            if (!n.isRead()) {
                ids.add(n.getId());
                n.setRead(true);
            }
        }
        if (ids.isEmpty()) {
            Toast.makeText(this, "Nothing unread", Toast.LENGTH_SHORT).show();
            return;
        }
        adapter.notifyDataSetChanged();
        viewModel.markAllRead(ids);
    }
}