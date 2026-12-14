package com.example.sharespace;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.lifecycle.ViewModelProvider;
import com.google.android.material.appbar.MaterialToolbar;

public class ProfileActivity extends AppCompatActivity {

    private ProfileViewModel viewModel;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_profile);
        UiUtils.applyInsets(findViewById(R.id.main));

        viewModel = new ViewModelProvider(this).get(ProfileViewModel.class);

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());

        String name = viewModel.getName();
        ((TextView) findViewById(R.id.tvProfileName)).setText(name);
        ((TextView) findViewById(R.id.tvProfileEmail)).setText(viewModel.getEmail());
        ((TextView) findViewById(R.id.tvAvatar)).setText(name.substring(0, 1).toUpperCase());

        String[] labels = {"Edit Profile", "Notifications", "Theme", "Help", "Logout"};
        int[] icons = {R.drawable.ic_edit, R.drawable.ic_notifications,
                R.drawable.ic_theme, R.drawable.ic_help, R.drawable.ic_logout};

        LinearLayout list = findViewById(R.id.settingsList);
        for (int i = 0; i < labels.length; i++) {
            View row = LayoutInflater.from(this).inflate(R.layout.item_setting, list, false);
            TextView label = row.findViewById(R.id.tvLabel);
            ImageView icon = row.findViewById(R.id.ivIcon);

            label.setText(labels[i]);
            icon.setImageResource(icons[i]);

            boolean isLogout = labels[i].equals("Logout");
            int color = ContextCompat.getColor(this,
                    isLogout ? R.color.priority_high : R.color.primary);
            icon.setColorFilter(color);
            if (isLogout) label.setTextColor(color);

            final String item = labels[i];
            row.setOnClickListener(v -> onSettingClicked(item));
            list.addView(row);
        }
    }

    private void onSettingClicked(String item) {
        switch (item) {
            case "Notifications":
                startActivity(new Intent(this, NotificationsActivity.class));
                break;
            case "Logout":
                viewModel.logout();
                // Back to Login, clearing every screen behind it
                Intent intent = new Intent(this, LoginActivity.class);
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                startActivity(intent);
                break;
            default:
                Toast.makeText(this, item + " coming soon", Toast.LENGTH_SHORT).show();
                break;
        }
    }
}