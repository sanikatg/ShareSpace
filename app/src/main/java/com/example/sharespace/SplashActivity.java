package com.example.sharespace;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import androidx.appcompat.app.AppCompatActivity;

public class SplashActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_splash);

        AuthRepository authRepo = new AuthRepository();

        // Wait 2 seconds, then open Home if already logged in, otherwise Login
        new Handler(Looper.getMainLooper()).postDelayed(() -> {
            Class<?> next = authRepo.isLoggedIn() ? MainActivity.class : LoginActivity.class;
            startActivity(new Intent(SplashActivity.this, next));
            finish();
        }, 2000);
    }
}