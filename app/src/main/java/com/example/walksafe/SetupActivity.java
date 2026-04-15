package com.example.walksafe;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.widget.Button;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import com.example.walksafe.MainActivity;
import com.example.walksafe.R;
import com.google.android.material.textfield.TextInputEditText;

public class SetupActivity extends AppCompatActivity {

    private static final int REQUEST_PERMISSIONS = 100;

    private TextView tvGpsStatus, tvSmsStatus;
    private Button btnGrantPermissions, btnComecar;
    private TextInputEditText etNome, etTelefone;

    private boolean gpsGranted = false;
    private boolean smsGranted = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_setup);

        tvGpsStatus         = findViewById(R.id.tvGpsStatus);
        tvSmsStatus         = findViewById(R.id.tvSmsStatus);
        btnGrantPermissions = findViewById(R.id.btnGrantPermissions);
        btnComecar          = findViewById(R.id.btnComecar);
        etNome              = findViewById(R.id.etNome);
        etTelefone          = findViewById(R.id.etTelefone);

        checkCurrentPermissions();

        btnGrantPermissions.setOnClickListener(v -> requestNeededPermissions());

        TextWatcher watcher = new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override public void afterTextChanged(Editable s) { checkFormReady(); }
        };

        etNome.addTextChangedListener(watcher);
        etTelefone.addTextChangedListener(watcher);

        btnComecar.setOnClickListener(v -> saveAndProceed());
    }

    // ─── Permissões ───────────────────────────────────────────────

    private void checkCurrentPermissions() {
        gpsGranted = ContextCompat.checkSelfPermission(this,
                Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED;

        smsGranted = ContextCompat.checkSelfPermission(this,
                Manifest.permission.SEND_SMS) == PackageManager.PERMISSION_GRANTED;

        updatePermissionUI();
    }

    private void requestNeededPermissions() {
        ActivityCompat.requestPermissions(this, new String[]{
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.SEND_SMS
        }, REQUEST_PERMISSIONS);
    }

    @Override
    public void onRequestPermissionsResult(int requestCode,
                                           String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);

        if (requestCode == REQUEST_PERMISSIONS) {
            for (int i = 0; i < permissions.length; i++) {
                if (permissions[i].equals(Manifest.permission.ACCESS_FINE_LOCATION)) {
                    gpsGranted = grantResults[i] == PackageManager.PERMISSION_GRANTED;
                }
                if (permissions[i].equals(Manifest.permission.SEND_SMS)) {
                    smsGranted = grantResults[i] == PackageManager.PERMISSION_GRANTED;
                }
            }
            updatePermissionUI();
        }
    }

    private void updatePermissionUI() {
        setPermissionBadge(tvGpsStatus, gpsGranted);
        setPermissionBadge(tvSmsStatus, smsGranted);
        checkFormReady();
    }

    private void setPermissionBadge(TextView tv, boolean granted) {
        if (granted) {
            tv.setText("Concedido");
            tv.setTextColor(Color.parseColor("#4CAF50"));
        } else {
            tv.setText("Pendente");
            tv.setTextColor(Color.parseColor("#F57C00"));
        }
    }

    // ─── Formulário ───────────────────────────────────────────────

    private void checkFormReady() {
        boolean nomeOk = etNome.getText() != null
                && etNome.getText().toString().trim().length() > 2;

        boolean telOk = etTelefone.getText() != null
                && etTelefone.getText().toString().trim().length() >= 10;

        btnComecar.setEnabled(gpsGranted && smsGranted && nomeOk && telOk);
    }

    // ─── Salvar e avançar ─────────────────────────────────────────

    private void saveAndProceed() {
        String nome = etNome.getText().toString().trim();
        String tel  = etTelefone.getText().toString().trim();

        getSharedPreferences("safewalk", MODE_PRIVATE)
                .edit()
                .putString("contact_name", nome)
                .putString("contact_phone", tel)
                .putBoolean("setup_done", true)
                .apply();

        startActivity(new Intent(this, TimerActivity.class));
        finish();
    }
}