package com.joaopedro.walksafe;

import android.Manifest;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.location.Location;
import android.os.Bundle;
import android.os.Looper;
import android.widget.Button;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationCallback;
import com.google.android.gms.location.LocationRequest;
import com.google.android.gms.location.LocationResult;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.location.Priority;

public class PanicActivity extends AppCompatActivity {

    private FusedLocationProviderClient fusedLocationClient;
    private TextView tvStatus;
    private Button btnEnviarAlerta, btnVoltar;

    private String contatoNome;
    private String contatoTelefone;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_panic);

        tvStatus        = findViewById(R.id.tvStatus);
        btnEnviarAlerta = findViewById(R.id.btnEnviarAlerta);
        btnVoltar       = findViewById(R.id.btnVoltar);

        SharedPreferences prefs = getSharedPreferences("safewalk", Context.MODE_PRIVATE);
        contatoNome     = prefs.getString("contact_name", "Contato");
        contatoTelefone = prefs.getString("contact_phone", "");

        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this);

        btnEnviarAlerta.setOnClickListener(v -> obterLocalizacaoEEnviar());
        btnVoltar.setOnClickListener(v -> finish());
    }

    // ─── Obtém localização e envia ────────────────────────────────

    private void obterLocalizacaoEEnviar() {
        if (ActivityCompat.checkSelfPermission(this,
                Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            tvStatus.setText("Permissão de GPS negada.");
            return;
        }

        tvStatus.setText("Obtendo localização...");
        btnEnviarAlerta.setEnabled(false);

        fusedLocationClient.getLastLocation().addOnSuccessListener(location -> {
            if (location != null) {
                enviarSms(location);
            } else {
                solicitarLocalizacaoAtual();
            }
        });
    }

    private void solicitarLocalizacaoAtual() {
        if (ActivityCompat.checkSelfPermission(this,
                Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            return;
        }

        LocationRequest request = new LocationRequest.Builder(
                Priority.PRIORITY_HIGH_ACCURACY, 5000)
                .setMaxUpdates(1)
                .build();

        fusedLocationClient.requestLocationUpdates(request,
                new LocationCallback() {
                    @Override
                    public void onLocationResult(LocationResult result) {
                        Location location = result.getLastLocation();
                        if (location != null) {
                            enviarSms(location);
                        } else {
                            tvStatus.setText("Não foi possível obter localização.");
                            btnEnviarAlerta.setEnabled(true);
                        }
                        fusedLocationClient.removeLocationUpdates(this);
                    }
                },
                Looper.getMainLooper());
    }

    // ─── Envia SMS ────────────────────────────────────────────────

    private void enviarSms(Location location) {
        SmsHelper.enviarAlerta(this, contatoTelefone, contatoNome, location);
        tvStatus.setText("✓ Alerta enviado para " + contatoNome + "!");
        btnEnviarAlerta.setEnabled(true);
    }
}