package com.example.sharespace;

import android.os.Bundle;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.google.android.material.appbar.MaterialToolbar;
import java.util.ArrayList;
import java.util.List;

public class NotificationsActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_notifications);
        UiUtils.applyInsets(findViewById(R.id.main));

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());

        // Dummy notifications (later: Firestore + Firebase Cloud Messaging)
        List<AppNotification> items = new ArrayList<>();
        items.add(new AppNotification("New task assigned to you: Buy groceries", "2 min ago", "assigned"));
        items.add(new AppNotification("Task deadline tomorrow: Pay electricity bill", "1 hour ago", "deadline"));
        items.add(new AppNotification("Rahul completed: Clean kitchen", "Yesterday", "completed"));
        items.add(new AppNotification("Task overdue: Submit electricity bill", "2 days ago", "overdue"));

        RecyclerView rv = findViewById(R.id.rvNotifications);
        rv.setLayoutManager(new LinearLayoutManager(this));
        rv.setAdapter(new NotificationAdapter(items));
    }
}