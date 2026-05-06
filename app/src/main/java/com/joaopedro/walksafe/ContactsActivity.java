package com.joaopedro.walksafe;

import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

public class ContactsActivity extends AppCompatActivity {

    private LinearLayout layoutContatos;
    private Button btnAdicionarContato;
    private TextView tvLimite;

    private List<Contact> listaContatos = new ArrayList<>();
    private static final int MAX_CONTATOS = 3;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_contacts);

        layoutContatos      = findViewById(R.id.layoutContatos);
        btnAdicionarContato = findViewById(R.id.btnAdicionarContato);
        tvLimite            = findViewById(R.id.tvLimite);

        // Migra contato do setup para a lista JSON se necessário
        migrarContatoInicial();

        carregarContatos();
        atualizarLista();

        btnAdicionarContato.setOnClickListener(v -> abrirDialogAdicionar());
    }
    private void migrarContatoInicial() {
        SharedPreferences prefs = getSharedPreferences("safewalk", MODE_PRIVATE);

        String nomeAntigo = prefs.getString("contact_name", "");
        String telAntigo  = prefs.getString("contact_phone", "");
        boolean jaMigrou  = prefs.getBoolean("contato_migrado", false);

        // Se tem contato antigo e ainda não migrou
        if (!nomeAntigo.isEmpty() && !telAntigo.isEmpty() && !jaMigrou) {
            String json = prefs.getString("contatos_json", "[]");

            try {
                JSONArray array = new JSONArray(json);

                // Verifica se já não está na lista
                boolean jaExiste = false;
                for (int i = 0; i < array.length(); i++) {
                    if (array.getJSONObject(i)
                            .getString("telefone").equals(telAntigo)) {
                        jaExiste = true;
                        break;
                    }
                }

                if (!jaExiste) {
                    JSONObject obj = new JSONObject();
                    obj.put("nome", nomeAntigo);
                    obj.put("telefone", telAntigo);
                    array.put(obj);

                    prefs.edit()
                            .putString("contatos_json", array.toString())
                            .putBoolean("contato_migrado", true)
                            .apply();
                }

            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    }
    // ─── Carregar e salvar ────────────────────────────────────────

    private void carregarContatos() {
        listaContatos.clear();
        SharedPreferences prefs = getSharedPreferences("safewalk", MODE_PRIVATE);
        String json = prefs.getString("contatos_json", "[]");

        try {
            JSONArray array = new JSONArray(json);
            for (int i = 0; i < array.length(); i++) {
                JSONObject obj = array.getJSONObject(i);
                listaContatos.add(new Contact(
                        obj.getString("nome"),
                        obj.getString("telefone")));
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void salvarContatos() {
        try {
            JSONArray array = new JSONArray();
            for (Contact c : listaContatos) {
                JSONObject obj = new JSONObject();
                obj.put("nome", c.nome);
                obj.put("telefone", c.telefone);
                array.put(obj);
            }
            getSharedPreferences("safewalk", MODE_PRIVATE)
                    .edit()
                    .putString("contatos_json", array.toString())
                    .apply();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    // ─── Atualizar lista visual ───────────────────────────────────

    private void atualizarLista() {
        layoutContatos.removeAllViews();

        for (int i = 0; i < listaContatos.size(); i++) {
            Contact contato = listaContatos.get(i);
            final int index = i;

            View item = LayoutInflater.from(this)
                    .inflate(R.layout.item_contato, layoutContatos, false);

            TextView tvAvatar = item.findViewById(R.id.tvAvatar);
            TextView tvNome   = item.findViewById(R.id.tvNomeItem);
            TextView tvTel    = item.findViewById(R.id.tvTelItem);
            Button btnExcluir = item.findViewById(R.id.btnExcluir);

            tvAvatar.setText(contato.nome.substring(0, 2).toUpperCase());
            tvNome.setText(contato.nome);
            tvTel.setText(contato.telefone);

            btnExcluir.setOnClickListener(v -> confirmarExclusao(index));

            layoutContatos.addView(item);
        }

        // Atualiza botão e label de limite
        boolean limiteAtingido = listaContatos.size() >= MAX_CONTATOS;
        btnAdicionarContato.setEnabled(!limiteAtingido);
        btnAdicionarContato.setAlpha(limiteAtingido ? 0.4f : 1f);
        tvLimite.setText(listaContatos.size() + "/" + MAX_CONTATOS + " contatos");
    }

    // ─── Adicionar contato ────────────────────────────────────────

    private void abrirDialogAdicionar() {
        View dialogView = LayoutInflater.from(this)
                .inflate(R.layout.dialog_add_contact, null);

        TextInputLayout tilNome     = dialogView.findViewById(R.id.tilNomeDialog);
        TextInputLayout tilTelefone = dialogView.findViewById(R.id.tilTelefoneDialog);
        TextInputEditText etNome    = dialogView.findViewById(R.id.etNomeDialog);
        TextInputEditText etTel     = dialogView.findViewById(R.id.etTelDialog);

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("Novo contato")
                .setView(dialogView)
                .setPositiveButton("Salvar", null)
                .setNegativeButton("Cancelar", null)
                .create();

        dialog.show();

        // Override do botão salvar para validar antes de fechar
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String nome = etNome.getText() != null
                    ? etNome.getText().toString().trim() : "";
            String tel  = etTel.getText() != null
                    ? etTel.getText().toString().trim() : "";

            boolean nomeValido = validarNome(nome, tilNome);
            boolean telValido  = validarTelefone(tel, tilTelefone);

            if (nomeValido && telValido) {
                listaContatos.add(new Contact(nome, tel));
                salvarContatos();
                atualizarLista();
                dialog.dismiss();
                Toast.makeText(this, "Contato adicionado!", Toast.LENGTH_SHORT).show();
            }
        });
    }

    // ─── Excluir contato ──────────────────────────────────────────

    private void confirmarExclusao(int index) {
        new AlertDialog.Builder(this)
                .setTitle("Excluir contato")
                .setMessage("Deseja excluir " + listaContatos.get(index).nome + "?")
                .setPositiveButton("Excluir", (dialog, which) -> {
                    listaContatos.remove(index);
                    salvarContatos();
                    atualizarLista();
                    Toast.makeText(this, "Contato excluído!", Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton("Cancelar", null)
                .show();
    }

    // ─── Validações ───────────────────────────────────────────────

    private boolean validarNome(String nome, TextInputLayout til) {
        if (nome.length() < 3) {
            til.setError("Digite o nome completo");
            return false;
        }
        til.setError(null);
        return true;
    }

    private boolean validarTelefone(String tel, TextInputLayout til) {
        String apenasNumeros = tel.replaceAll("[^0-9]", "");

        if (apenasNumeros.length() < 10 || apenasNumeros.length() > 11) {
            til.setError("Digite um número com DDD\nEx: (51) 9 9999-0000");
            return false;
        }

        int ddd = Integer.parseInt(apenasNumeros.substring(0, 2));
        if (ddd < 11 || ddd > 99) {
            til.setError("DDD inválido");
            return false;
        }

        if (apenasNumeros.length() == 11 && apenasNumeros.charAt(2) != '9') {
            til.setError("Celular deve começar com 9 após o DDD");
            return false;
        }

        til.setError(null);
        return true;
    }
}