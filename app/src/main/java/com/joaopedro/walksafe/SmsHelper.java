package com.joaopedro.walksafe;

import android.content.Context;
import android.content.SharedPreferences;
import android.location.Location;
import android.os.Build;
import android.telephony.SmsManager;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;

public class SmsHelper {

    // ─── Envia para um contato específico ─────────────────────────

    public static void enviarAlerta(Context context, String telefone,
                                    String nomeContato, Location location) {

        String linkMaps = "https://maps.google.com/?q="
                + location.getLatitude() + ","
                + location.getLongitude();

        String mensagem = "SAFEWALK ALERTA: Preciso de ajuda! "
                + "Minha localizacao atual: " + linkMaps;

        String numeroLimpo = telefone.replaceAll("[^+0-9]", "");

        try {
            SmsManager smsManager;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                smsManager = context.getSystemService(SmsManager.class);
            } else {
                smsManager = SmsManager.getDefault();
            }

            ArrayList<String> partes = smsManager.divideMessage(mensagem);
            smsManager.sendMultipartTextMessage(
                    numeroLimpo, null, partes, null, null);

            Toast.makeText(context, "✓ Alerta enviado para " + nomeContato,
                    Toast.LENGTH_SHORT).show();

        } catch (Exception e) {
            Toast.makeText(context, "Erro: " + e.getMessage(),
                    Toast.LENGTH_LONG).show();
        }
    }

    // ─── Envia para todos os contatos cadastrados ─────────────────

    public static void enviarParaTodos(Context context, Location location) {
        SharedPreferences prefs = context.getSharedPreferences("safewalk", Context.MODE_PRIVATE);
        String json = prefs.getString("contatos_json", "[]");

        try {
            JSONArray array = new JSONArray(json);

            if (array.length() == 0) {
                Toast.makeText(context, "Nenhum contato cadastrado!",
                        Toast.LENGTH_LONG).show();
                return;
            }

            for (int i = 0; i < array.length(); i++) {
                JSONObject obj = array.getJSONObject(i);
                String nome = obj.getString("nome");
                String tel  = obj.getString("telefone");
                enviarAlerta(context, tel, nome, location);
            }

        } catch (Exception e) {
            Toast.makeText(context, "Erro ao carregar contatos: " + e.getMessage(),
                    Toast.LENGTH_LONG).show();
        }
    }
}