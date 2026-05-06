package com.joaopedro.walksafe;

import android.content.Intent;
import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;

public class MainActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        boolean setupDone = getSharedPreferences("safewalk", MODE_PRIVATE)
                .getBoolean("setup_done", false);

        if (!setupDone) {
            startActivity(new Intent(this, SetupActivity.class));
        } else {
            startActivity(new Intent(this, TimerActivity.class));
        }
        finish();
    }
}