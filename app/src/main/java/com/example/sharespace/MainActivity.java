package com.example.sharespace;

import android.os.Bundle;
import android.view.View;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.Fragment;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import android.content.Intent;
import androidx.lifecycle.ViewModelProvider;

public class MainActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // Keep content clear of the status bar and gesture bar
        View root = findViewById(R.id.main);
        ViewCompat.setOnApplyWindowInsetsListener(root, (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });

        // Top bar with notification and profile icons
        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.inflateMenu(R.menu.top_menu);
        toolbar.setOnMenuItemClickListener(item -> {
            if (item.getItemId() == R.id.action_notifications) {
                startActivity(new Intent(this, NotificationsActivity.class));
            } else if (item.getItemId() == R.id.action_profile) {
                startActivity(new Intent(this, ProfileActivity.class));
            }
            return true;
        });

        // Bottom navigation switches between the four main fragments
        BottomNavigationView bottomNav = findViewById(R.id.bottomNav);
        bottomNav.setOnItemSelectedListener(item -> {
            Fragment fragment;
            String title;
            int id = item.getItemId();

            if (id == R.id.nav_home) {
                fragment = new HomeFragment();
                title = "ShareSpace";
            } else if (id == R.id.nav_mywork) {
                fragment = new MyWorkFragment();
                title = "My Work";
            } else if (id == R.id.nav_calendar) {
                fragment = new CalendarFragment();
                title = "Calendar";
            } else {
                fragment = new AnalyticsFragment();
                title = "Analytics";
            }

            toolbar.setTitle(title);
            getSupportFragmentManager().beginTransaction()
                    .replace(R.id.fragmentContainer, fragment)
                    .commit();
            return true;
        });

        // Show Home first
        if (savedInstanceState == null) {
            bottomNav.setSelectedItemId(R.id.nav_home);
        }
    }
    @Override
    protected void onResume() {
        super.onResume();
        new ViewModelProvider(this).get(MainViewModel.class).checkReminders();
    }
}