package br.com.zipsemsenha;

import android.app.Activity;
import android.app.ProgressDialog;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.graphics.Typeface;
import android.graphics.Color;
import android.os.Handler;
import android.os.Looper;

import net.lingala.zip4j.ZipFile;
import net.lingala.zip4j.model.ZipParameters;
import net.lingala.zip4j.model.enums.CompressionMethod;

import java.io.File;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.FileOutputStream;

public class MainActivity extends Activity {
    private static final int PICK_ZIP = 10, SAVE_ZIP = 11;
    private Uri inputUri;
    private EditText password;
    private TextView status, selected;
    private Button process;
    private final Handler main = new Handler(Looper.getMainLooper());

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(28, 38, 28, 28);
        root.setBackgroundColor(Color.rgb(18, 20, 25));

        TextView title = new TextView(this);
        title.setText("ZIP-Sem-Senha");
        title.setTextColor(Color.WHITE);
        title.setTextSize(28);
        title.setTypeface(null, Typeface.BOLD);
        root.addView(title);

        TextView subtitle = new TextView(this);
        subtitle.setText("Crie uma cópia desprotegida de um ZIP que você consegue abrir.");
        subtitle.setTextColor(Color.LTGRAY);
        subtitle.setTextSize(15);
        subtitle.setPadding(0, 12, 0, 24);
        root.addView(subtitle);

        Button choose = new Button(this);
        choose.setText("Selecionar arquivo ZIP");
        root.addView(choose);
        choose.setOnClickListener(v -> {
            Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            i.setType("application/zip");
            i.addCategory(Intent.CATEGORY_OPENABLE);
            startActivityForResult(i, PICK_ZIP);
        });

        selected = new TextView(this);
        selected.setText("Nenhum arquivo selecionado");
        selected.setTextColor(Color.WHITE);
        selected.setPadding(0, 14, 0, 18);
        root.addView(selected);

        TextView label = new TextView(this);
        label.setText("Senha do ZIP (deixe vazio se não tiver)");
        label.setTextColor(Color.LTGRAY);
        root.addView(label);

        password = new EditText(this);
        password.setSingleLine(true);
        password.setHint("Digite a senha que você conhece");
        password.setHintTextColor(Color.GRAY);
        password.setTextColor(Color.WHITE);
        password.setInputType(0x00000081);
        root.addView(password);

        process = new Button(this);
        process.setText("Criar ZIP sem proteção");
        process.setEnabled(false);
        LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(-1, -2);
        bp.topMargin = 22;
        root.addView(process, bp);
        process.setOnClickListener(v -> {
            if (inputUri == null) return;
            Intent i = new Intent(Intent.ACTION_CREATE_DOCUMENT);
            i.setType("application/zip");
            i.addCategory(Intent.CATEGORY_OPENABLE);
            i.putExtra(Intent.EXTRA_TITLE, "arquivo-sem-senha.zip");
            startActivityForResult(i, SAVE_ZIP);
        });

        status = new TextView(this);
        status.setTextColor(Color.rgb(160, 220, 170));
        status.setTextSize(14);
        status.setPadding(0, 22, 0, 0);
        root.addView(status);
        setContentView(root);
    }

    @Override protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode != RESULT_OK || data == null) return;
        if (requestCode == PICK_ZIP) {
            inputUri = data.getData();
            selected.setText(inputUri == null ? "Arquivo inválido" : inputUri.getLastPathSegment());
            process.setEnabled(inputUri != null);
        } else if (requestCode == SAVE_ZIP) {
            Uri outputUri = data.getData();
            if (outputUri != null) convert(outputUri);
        }
    }

    private void convert(Uri outputUri) {
        process.setEnabled(false);
        status.setText("Processando arquivo...");
        final String pass = password.getText().toString();
        new Thread(() -> {
            File work = new File(getCacheDir(), "zip-work");
            deleteRecursively(work);
            work.mkdirs();
            File source = new File(work, "source.zip");
            File unpacked = new File(work, "contents");
            File result = new File(work, "result.zip");
            try {
                try (InputStream in = getContentResolver().openInputStream(inputUri);
                     OutputStream out = new FileOutputStream(source)) {
                    if (in == null) throw new Exception("Não foi possível abrir o ZIP.");
                    byte[] buffer = new byte[8192]; int n;
                    while ((n = in.read(buffer)) != -1) out.write(buffer, 0, n);
                }

                ZipFile zip = pass.isEmpty() ? new ZipFile(source) : new ZipFile(source, pass.toCharArray());
                zip.extractAll(unpacked.getAbsolutePath());

                ZipParameters params = new ZipParameters();
                params.setCompressionMethod(CompressionMethod.DEFLATE);
                ZipFile clean = new ZipFile(result);
                clean.addFolder(unpacked, params);

                try (InputStream in = new java.io.FileInputStream(result);
                     OutputStream out = getContentResolver().openOutputStream(outputUri, "w")) {
                    if (out == null) throw new Exception("Não foi possível salvar o arquivo.");
                    byte[] buffer = new byte[8192]; int n;
                    while ((n = in.read(buffer)) != -1) out.write(buffer, 0, n);
                }
                show("Concluído! O novo ZIP foi salvo sem senha.");
            } catch (Exception e) {
                String message = e.getMessage();
                if (message == null || message.trim().isEmpty()) message = e.getClass().getSimpleName();
                if (message.toLowerCase().contains("wrong password") ||
                    message.toLowerCase().contains("password") ||
                    message.toLowerCase().contains("encrypted")) {
                    message = "Não foi possível abrir. Confira a senha informada. Este app não descobre nem quebra senhas desconhecidas.";
                } else {
                    message = "Falha ao processar: " + message;
                }
                show(message);
            } finally {
                deleteRecursively(work);
            }
        }).start();
    }

    private void show(String message) {
        main.post(() -> { status.setText(message); process.setEnabled(inputUri != null); });
    }

    private void deleteRecursively(File f) {
        if (f == null || !f.exists()) return;
        if (f.isDirectory()) {
            File[] children = f.listFiles();
            if (children != null) for (File child : children) deleteRecursively(child);
        }
        f.delete();
    }
}
