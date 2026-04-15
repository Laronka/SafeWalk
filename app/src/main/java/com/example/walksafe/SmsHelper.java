package com.example.walksafe;

import android.content.Context;
import android.location.Location;
import android.os.Build;
import android.telephony.SmsManager;
import android.widget.Toast;

import java.util.ArrayList;

public class SmsHelper {

    public static void enviarAlerta(Context context, String telefone,
                                    String nomeContato, Location location) {

        String linkMaps = "https://maps.google.com/?q="
                + location.getLatitude() + ","
                + location.getLongitude();

        String mensagem = "SAFEWALK ALERTA: Preciso de ajuda! "
                + "Minha localizacao atual: " + linkMaps;

        // Limpa o número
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
                    Toast.LENGTH_LONG).show();

        } catch (Exception e) {
            Toast.makeText(context, "Erro: " + e.getMessage(),
                    Toast.LENGTH_LONG).show();
        }
    }
}