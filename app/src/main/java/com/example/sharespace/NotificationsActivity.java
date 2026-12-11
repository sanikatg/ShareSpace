package com.example.sharespace;

import android.os.Bundle;
import android.text.format.DateUtils;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.firebase.Timestamp;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.WriteBatch;
import java.util.ArrayList;
import java.util.List;

public class NotificationsActivity extends AppCompatActivity {

    private final List<AppNotification> items = new ArrayList<>();
    private NotificationAdapter adapter;
    private RecyclerView rv;
    private TextView tvEmpty;
    private FirebaseFirestore db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_notifications);
        UiUtils.applyInsets(findViewById(R.id.main));

        db = FirebaseFirestore.getInstance();

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());
        toolbar.inflateMenu(R.menu.notifications_menu);
        toolbar.setOnMenuItemClickListener(item -> {
            if (item.getItemId() == R.id.action_mark_all_read) markAllRead();
            return true;
        });

        tvEmpty = findViewById(R.id.tvEmpty);
        rv = findViewById(R.id.rvNotifications);
        rv.setLayoutManager(new LinearLayoutManager(this));
        adapter = new NotificationAdapter(items, (n, position) -> {
            if (!n.isRead()) {
                n.setRead(true);
                adapter.notifyItemChanged(position);
                db.collection("notifications").document(n.getId()).update("isRead", true);
            }
        });
        rv.setAdapter(adapter);
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Create any missing deadline or overdue reminders first, then show the list
        ReminderUtils.generate(this::loadNotifications);
    }

    private void loadNotifications() {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) return;

        db.collection("notifications").whereEqualTo("userId", user.getUid()).get()
                .addOnSuccessListener(snap -> {
                    List<DocumentSnapshot> docs = new ArrayList<>(snap.getDocuments());

                    // Newest first (a just-written server timestamp can still be null)
                    docs.sort((a, b) -> Long.compare(millis(b), millis(a)));

                    items.clear();
                    long now = System.currentTimeMillis();
                    for (DocumentSnapshot d : docs) {
                        String message = d.getString("message");
                        if (message == null) continue;
                        Boolean isRead = d.getBoolean("isRead");

                        String time = d.getTimestamp("createdAt") == null ? "Just now"
                                : DateUtils.getRelativeTimeSpanString(millis(d), now,
                                DateUtils.MINUTE_IN_MILLIS).toString();

                        items.add(new AppNotification(d.getId(), message, time,
                                typeOf(message), Boolean.TRUE.equals(isRead)));
                    }
                    adapter.notifyDataSetChanged();

                    boolean empty = items.isEmpty();
                    tvEmpty.setVisibility(empty ? View.VISIBLE : View.GONE);
                    rv.setVisibility(empty ? View.GONE : View.VISIBLE);
                })
                .addOnFailureListener(e -> Toast.makeText(this,
                        "Could not load notifications: " + e.getMessage(), Toast.LENGTH_LONG).show());
    }

    private long millis(DocumentSnapshot d) {
        Timestamp t = d.getTimestamp("createdAt");
        return t == null ? Long.MAX_VALUE : t.toDate().getTime();
    }

    // The notification type is worked out from the message text
    private String typeOf(String message) {
        if (message.startsWith("Task overdue")) return "overdue";
        if (message.startsWith("Task deadline")) return "deadline";
        if (message.contains(" completed: ")) return "completed";
        return "assigned";
    }

    private void markAllRead() {
        WriteBatch batch = db.batch();
        int count = 0;
        for (AppNotification n : items) {
            if (!n.isRead()) {
                batch.update(db.collection("notifications").document(n.getId()), "isRead", true);
                n.setRead(true);
                count++;
            }
        }
        if (count == 0) {
            Toast.makeText(this, "Nothing unread", Toast.LENGTH_SHORT).show();
            return;
        }
        adapter.notifyDataSetChanged();
        batch.commit().addOnFailureListener(e -> Toast.makeText(this,
                "Failed: " + e.getMessage(), Toast.LENGTH_LONG).show());
    }
}