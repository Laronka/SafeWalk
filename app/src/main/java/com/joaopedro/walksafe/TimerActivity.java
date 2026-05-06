package com.joaopedro.walksafe;

import android.Manifest;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.location.Location;
import android.media.RingtoneManager;
import android.net.Uri;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.os.Looper;
import android.view.KeyEvent;
import android.view.View;
import android.view.inputmethod.InputMethodManager;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationCallback;
import com.google.android.gms.location.LocationRequest;
import com.google.android.gms.location.LocationResult;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.location.Priority;
import com.google.android.material.textfield.TextInputEditText;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

public class TimerActivity extends AppCompatActivity {

    private TextView tvTimer, tvTimerSub, tvStatus, tvNomeContato, tvAvatarContato;
    private TextView tvContatosSelecionados;
    private Button btnIniciar, btnSelecionarContatos;
    private TextInputEditText etMinutos;
    private LinearLayout layoutBotoes;

    private CountDownTimer countDownTimer;
    private FusedLocationProviderClient fusedLocation;
    private int selectedMinutes = 0;
    private boolean timerRodando = false;

    private List<Contact> todosContatos = new ArrayList<>();
    private boolean[] contatosSelecionados;

    private long volumeUpPressTime = 0;
    private long volumeDownPressTime = 0;
    private static final long HOLD_TIME = 3000;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_timer);

        tvTimer                  = findViewById(R.id.tvTimer);
        tvTimerSub               = findViewById(R.id.tvTimerSub);
        tvStatus                 = findViewById(R.id.tvStatus);
        tvNomeContato            = findViewById(R.id.tvNomeContato);
        tvAvatarContato          = findViewById(R.id.tvAvatarContato);
        tvContatosSelecionados   = findViewById(R.id.tvContatosSelecionados);
        btnIniciar               = findViewById(R.id.btnIniciar);
        btnSelecionarContatos    = findViewById(R.id.btnSelecionarContatos);
        layoutBotoes             = findViewById(R.id.layoutBotoes);
        etMinutos                = findViewById(R.id.etMinutos);

        Button btnGerenciarContatos = findViewById(R.id.btnGerenciarContatos);
        btnGerenciarContatos.setOnClickListener(v ->
                startActivity(new Intent(this, ContactsActivity.class))
        );

        fusedLocation = LocationServices.getFusedLocationProviderClient(this);

        btnIniciar.setOnClickListener(v -> iniciarTimer());
        btnSelecionarContatos.setOnClickListener(v -> abrirSeletorContatos());

        aquecerGps();
    }

    // ─── onResume — recarrega contatos ────────────────────────────

    @Override
    protected void onResume() {
        super.onResume();
        carregarContatos();
    }

    private void carregarContatos() {
        todosContatos.clear();
        SharedPreferences prefs = getSharedPreferences("safewalk", Context.MODE_PRIVATE);
        String json = prefs.getString("contatos_json", "[]");

        try {
            JSONArray array = new JSONArray(json);
            for (int i = 0; i < array.length(); i++) {
                JSONObject obj = array.getJSONObject(i);
                todosContatos.add(new Contact(
                        obj.getString("nome"),
                        obj.getString("telefone")));
            }
        } catch (Exception e) {
            e.printStackTrace();
        }

        // Inicializa seleção — primeiro contato selecionado por padrão
        contatosSelecionados = new boolean[todosContatos.size()];
        if (todosContatos.size() > 0) {
            contatosSelecionados[0] = true;
        }

        atualizarCardContato();
    }

    private void atualizarCardContato() {
        if (todosContatos.isEmpty()) {
            tvNomeContato.setText("Sem contato");
            tvAvatarContato.setText("?");
            tvContatosSelecionados.setText("Cadastre um contato");
            return;
        }

        // Conta selecionados
        List<String> nomesSelecionados = new ArrayList<>();
        for (int i = 0; i < todosContatos.size(); i++) {
            if (contatosSelecionados[i]) {
                nomesSelecionados.add(todosContatos.get(i).nome);
            }
        }

        if (nomesSelecionados.isEmpty()) {
            tvNomeContato.setText("Nenhum selecionado");
            tvAvatarContato.setText("?");
            tvContatosSelecionados.setText("Toque em Alterar para selecionar");
        } else if (nomesSelecionados.size() == 1) {
            tvNomeContato.setText(nomesSelecionados.get(0));
            tvAvatarContato.setText(nomesSelecionados.get(0).substring(0, 2).toUpperCase());
            tvContatosSelecionados.setText("1 contato selecionado");
        } else {
            tvNomeContato.setText(nomesSelecionados.get(0) + " e outros");
            tvAvatarContato.setText(nomesSelecionados.get(0).substring(0, 2).toUpperCase());
            tvContatosSelecionados.setText(nomesSelecionados.size() + " contatos selecionados");
        }
    }

    // ─── Popup seletor de contatos ────────────────────────────────

    private void abrirSeletorContatos() {
        if (todosContatos.isEmpty()) {
            new AlertDialog.Builder(this)
                    .setTitle("Sem contatos")
                    .setMessage("Cadastre um contato de emergência primeiro.")
                    .setPositiveButton("OK", null)
                    .show();
            return;
        }

        String[] nomes = new String[todosContatos.size()];
        for (int i = 0; i < todosContatos.size(); i++) {
            nomes[i] = todosContatos.get(i).nome
                    + "\n" + todosContatos.get(i).telefone;
        }

        boolean[] selecaoTemp = contatosSelecionados.clone();

        new AlertDialog.Builder(this)
                .setTitle("Selecionar contatos")
                .setMultiChoiceItems(nomes, selecaoTemp,
                        (dialog, which, isChecked) -> selecaoTemp[which] = isChecked)
                .setPositiveButton("Confirmar", (dialog, which) -> {
                    contatosSelecionados = selecaoTemp;
                    atualizarCardContato();
                })
                .setNegativeButton("Cancelar", null)
                .show();
    }

    // ─── Aquece o GPS ─────────────────────────────────────────────

    private void aquecerGps() {
        if (ActivityCompat.checkSelfPermission(this,
                Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            return;
        }

        LocationRequest request = new LocationRequest.Builder(
                Priority.PRIORITY_HIGH_ACCURACY, 5000)
                .build();

        fusedLocation.requestLocationUpdates(request,
                new LocationCallback() {
                    @Override
                    public void onLocationResult(LocationResult result) {
                        // Mantém GPS aquecido
                    }
                }, Looper.getMainLooper());
    }

    // ─── Timer ────────────────────────────────────────────────────

    private void iniciarTimer() {
        // Verifica se tem contato selecionado
        boolean temSelecionado = false;
        for (boolean sel : contatosSelecionados) {
            if (sel) { temSelecionado = true; break; }
        }

        if (!temSelecionado) {
            tvStatus.setText("Selecione ao menos um contato!");
            tvStatus.setTextColor(0xFFF57C00);
            return;
        }

        String input = etMinutos.getText() != null
                ? etMinutos.getText().toString().trim() : "";

        if (input.isEmpty()) {
            tvStatus.setText("Digite o tempo em minutos!");
            tvStatus.setTextColor(0xFFF57C00);
            return;
        }

        selectedMinutes = Integer.parseInt(input);

        if (selectedMinutes <= 0 || selectedMinutes > 999) {
            tvStatus.setText("Digite um tempo entre 1 e 999 minutos!");
            tvStatus.setTextColor(0xFFF57C00);
            return;
        }

        InputMethodManager imm = (InputMethodManager)
                getSystemService(Context.INPUT_METHOD_SERVICE);
        imm.hideSoftInputFromWindow(etMinutos.getWindowToken(), 0);

        timerRodando = true;
        btnIniciar.setVisibility(View.GONE);
        layoutBotoes.setVisibility(View.VISIBLE);
        tvTimerSub.setText("restantes");
        tvStatus.setText("Trajeto em andamento...");
        tvStatus.setTextColor(0xFF4FC3F7);

        long totalMs = selectedMinutes * 60 * 1000L;

        countDownTimer = new CountDownTimer(totalMs, 1000) {
            @Override
            public void onTick(long millisUntilFinished) {
                long segundos = millisUntilFinished / 1000;
                long min = segundos / 60;
                long seg = segundos % 60;
                tvTimer.setText(String.format("%02d:%02d", min, seg));

                if (segundos <= 60) {
                    tvTimer.setTextColor(0xFFEF5350);
                    tvStatus.setText("Atenção! Menos de 1 minuto!");
                    tvStatus.setTextColor(0xFFEF5350);
                }
            }

            @Override
            public void onFinish() {
                tvTimer.setText("00:00");
                tvTimerSub.setText("tempo esgotado!");
                tvStatus.setText("🔔 Notificação disparada!");
                tvStatus.setTextColor(0xFFEF5350);
                dispararNotificacaoSonora();
                timerRodando = false;
            }
        }.start();
    }

    private void chegueiEmCasa() {
        if (countDownTimer != null) countDownTimer.cancel();
        timerRodando = false;
        btnIniciar.setVisibility(View.VISIBLE);
        layoutBotoes.setVisibility(View.GONE);
        tvTimer.setText("00:00");
        tvTimer.setTextColor(0xFF4FC3F7);
        tvTimerSub.setText("aguardando");
        tvStatus.setText("Chegou em segurança! ✓");
        tvStatus.setTextColor(0xFF4CAF50);
        etMinutos.setText("");
    }

    private void enviarAlerta() {
        if (countDownTimer != null) countDownTimer.cancel();
        timerRodando = false;
        tvStatus.setText("🚨 Obtendo localização...");
        tvStatus.setTextColor(0xFFEF5350);

        if (ActivityCompat.checkSelfPermission(this,
                Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            tvStatus.setText("Permissão de GPS negada.");
            return;
        }

        fusedLocation.getLastLocation().addOnSuccessListener(location -> {
            if (location != null) {
                enviarParaSelecionados(location);
                resetarTela();
            } else {
                tvStatus.setText("🚨 Aguardando GPS...");
                LocationRequest request = new LocationRequest.Builder(
                        Priority.PRIORITY_HIGH_ACCURACY, 3000)
                        .setMaxUpdates(1)
                        .build();

                fusedLocation.requestLocationUpdates(request,
                        new LocationCallback() {
                            @Override
                            public void onLocationResult(LocationResult result) {
                                fusedLocation.removeLocationUpdates(this);
                                Location loc = result.getLastLocation();
                                if (loc != null) {
                                    enviarParaSelecionados(loc);
                                    resetarTela();
                                } else {
                                    tvStatus.setText("Não foi possível obter GPS.");
                                }
                            }
                        }, Looper.getMainLooper());
            }
        });
    }

    private void enviarParaSelecionados(Location location) {
        for (int i = 0; i < todosContatos.size(); i++) {
            if (contatosSelecionados[i]) {
                SmsHelper.enviarAlerta(this,
                        todosContatos.get(i).telefone,
                        todosContatos.get(i).nome,
                        location);
            }
        }
    }

    private void resetarTela() {
        btnIniciar.setVisibility(View.VISIBLE);
        layoutBotoes.setVisibility(View.GONE);
        tvTimer.setText("00:00");
        tvTimer.setTextColor(0xFF4FC3F7);
        tvTimerSub.setText("aguardando");
        tvStatus.setText("✓ Alerta enviado!");
        tvStatus.setTextColor(0xFF4CAF50);
        etMinutos.setText("");
    }

    // ─── Notificação sonora ───────────────────────────────────────

    private void dispararNotificacaoSonora() {
        try {
            Uri som = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION);
            RingtoneManager.getRingtone(this, som).play();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (countDownTimer != null) countDownTimer.cancel();
    }

    // ─── Botões de volume ─────────────────────────────────────────

    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        if (keyCode == KeyEvent.KEYCODE_VOLUME_UP) {
            if (event.getAction() == KeyEvent.ACTION_DOWN
                    && event.getRepeatCount() == 0) {
                volumeUpPressTime = System.currentTimeMillis();
                if (timerRodando) {
                    tvStatus.setText("Segure para confirmar chegada...");
                    tvStatus.setTextColor(0xFF4CAF50);
                }
            }
            return true;

        } else if (keyCode == KeyEvent.KEYCODE_VOLUME_DOWN) {
            if (event.getAction() == KeyEvent.ACTION_DOWN
                    && event.getRepeatCount() == 0) {
                volumeDownPressTime = System.currentTimeMillis();
                if (timerRodando) {
                    tvStatus.setText("Segure para enviar alerta...");
                    tvStatus.setTextColor(0xFFEF5350);
                }
            }
            return true;
        }

        return super.onKeyDown(keyCode, event);
    }

    @Override
    public boolean onKeyUp(int keyCode, KeyEvent event) {
        if (keyCode == KeyEvent.KEYCODE_VOLUME_UP && timerRodando) {
            long tempoSegurando = System.currentTimeMillis() - volumeUpPressTime;
            if (tempoSegurando >= HOLD_TIME) {
                chegueiEmCasa();
            } else {
                tvStatus.setText("Trajeto em andamento...");
                tvStatus.setTextColor(0xFF4FC3F7);
            }
            return true;

        } else if (keyCode == KeyEvent.KEYCODE_VOLUME_DOWN && timerRodando) {
            long tempoSegurando = System.currentTimeMillis() - volumeDownPressTime;
            if (tempoSegurando >= HOLD_TIME) {
                enviarAlerta();
            } else {
                tvStatus.setText("Trajeto em andamento...");
                tvStatus.setTextColor(0xFF4FC3F7);
            }
            return true;
        }

        return super.onKeyUp(keyCode, event);
    }
}