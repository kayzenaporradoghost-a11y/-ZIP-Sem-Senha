package br.com.zipsemsenha;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.InputType;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import net.lingala.zip4j.ZipFile;
import net.lingala.zip4j.model.ZipParameters;
import net.lingala.zip4j.model.enums.CompressionMethod;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;

public class MainActivity extends Activity {
    private static final int PICK_ZIP = 10, PICK_WORDLIST = 12, SAVE_ZIP = 11, PICK_KNOWN = 13;
    private Uri inputUri, wordlistUri, knownPlainUri;
    private EditText password, candidates;
    private TextView status, selected, wordlistLabel, knownLabel;
    private EditText entryName;
    private Button process;
    private final Handler main = new Handler(Looper.getMainLooper());

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        ScrollView scroll = new ScrollView(this);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(28, 34, 28, 28);
        root.setBackgroundColor(Color.rgb(18, 20, 25));
        scroll.addView(root);

        TextView title = new TextView(this);
        title.setText("ZIP-Sem-Senha");
        title.setTextColor(Color.WHITE);
        title.setTextSize(28);
        title.setTypeface(null, Typeface.BOLD);
        root.addView(title);

        TextView subtitle = new TextView(this);
        subtitle.setText("Recuperação de acesso e criação de uma cópia sem criptografia.");
        subtitle.setTextColor(Color.LTGRAY);
        subtitle.setTextSize(14);
        subtitle.setPadding(0, 10, 0, 22);
        root.addView(subtitle);

        Button choose = new Button(this);
        choose.setText("1. SELECIONAR ZIP");
        root.addView(choose);
        choose.setOnClickListener(v -> {
            Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            i.setType("*/*");
            i.addCategory(Intent.CATEGORY_OPENABLE);
            startActivityForResult(i, PICK_ZIP);
        });

        selected = text("Nenhum ZIP selecionado", 14, Color.WHITE);
        selected.setPadding(0, 12, 0, 18);
        root.addView(selected);

        TextView passLabel = text("Senha conhecida (opcional)", 14, Color.LTGRAY);
        root.addView(passLabel);
        password = new EditText(this);
        password.setSingleLine(true);
        password.setHint("Se souber, digite aqui");
        password.setTextColor(Color.WHITE);
        password.setHintTextColor(Color.GRAY);
        password.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        root.addView(password);

        TextView candidatesLabel = text("Senhas candidatas (uma por linha)", 14, Color.LTGRAY);
        candidatesLabel.setPadding(0, 16, 0, 4);
        root.addView(candidatesLabel);
        candidates = new EditText(this);
        candidates.setMinLines(4);
        candidates.setMaxLines(8);
        candidates.setGravity(48);
        candidates.setHint("Cole aqui possíveis senhas, uma em cada linha");
        candidates.setTextColor(Color.WHITE);
        candidates.setHintTextColor(Color.GRAY);
        candidates.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        root.addView(candidates);

        Button chooseList = new Button(this);
        chooseList.setText("OU IMPORTAR LISTA .TXT");
        root.addView(chooseList);
        chooseList.setOnClickListener(v -> {
            Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            i.setType("text/plain");
            i.addCategory(Intent.CATEGORY_OPENABLE);
            startActivityForResult(i, PICK_WORDLIST);
        });
        wordlistLabel = text("Nenhuma lista externa selecionada", 12, Color.LTGRAY);
        root.addView(wordlistLabel);

        Button chooseKnown = new Button(this);
        chooseKnown.setText("IMPORTAR ARQUIVO COM CONTEÚDO CONHECIDO");
        root.addView(chooseKnown);
        chooseKnown.setOnClickListener(v -> {
            Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            i.setType("*/*");
            i.addCategory(Intent.CATEGORY_OPENABLE);
            startActivityForResult(i, PICK_KNOWN);
        });
        knownLabel = text("Opcional: referência exata; mais simples se a entrada ZIP usar Store (sem compressão)", 12, Color.LTGRAY);
        root.addView(knownLabel);
        TextView entryLabel = text("Nome exato da entrada dentro do ZIP", 14, Color.LTGRAY);
        entryLabel.setPadding(0, 12, 0, 4);
        root.addView(entryLabel);
        entryName = new EditText(this);
        entryName.setSingleLine(true);
        entryName.setHint("Ex.: documentos/arquivo.pdf (vazio = primeira entrada criptografada)");
        entryName.setTextColor(Color.WHITE);
        entryName.setHintTextColor(Color.GRAY);
        root.addView(entryName);

        process = new Button(this);
        process.setText("2. RECUPERAR E CRIAR ZIP LIMPO");
        process.setEnabled(false);
        LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(-1, -2);
        bp.topMargin = 22;
        root.addView(process, bp);
        process.setOnClickListener(v -> {
            if (inputUri == null) return;
            Intent i = new Intent(Intent.ACTION_CREATE_DOCUMENT);
            i.setType("application/zip");
            i.addCategory(Intent.CATEGORY_OPENABLE);
            i.putExtra(Intent.EXTRA_TITLE, "arquivo-recuperado-sem-senha.zip");
            startActivityForResult(i, SAVE_ZIP);
        });

        status = text("Pronto. Se o ZIP estiver protegido, forneça senhas candidatas ou uma lista .txt.", 14, Color.rgb(160, 220, 170));
        status.setPadding(0, 20, 0, 0);
        root.addView(status);
        TextView note = text("BKCrack: funciona apenas com ZipCrypto e exige pelo menos 12 bytes exatos de conteúdo conhecido (8 consecutivos); é mais simples quando a entrada usa Store, sem compressão. Em Deflate, a referência precisa corresponder aos bytes comprimidos. AES não é suportado por esse ataque. A recuperação por senha continua disponível.", 12, Color.LTGRAY);
        note.setPadding(0, 18, 0, 0);
        root.addView(note);
        setContentView(scroll);
    }

    private TextView text(String value, int size, int color) {
        TextView t = new TextView(this);
        t.setText(value);
        t.setTextSize(size);
        t.setTextColor(color);
        return t;
    }

    @Override protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode != RESULT_OK || data == null || data.getData() == null) return;
        if (requestCode == PICK_ZIP) {
            inputUri = data.getData();
            selected.setText("ZIP selecionado: " + inputUri.getLastPathSegment());
            process.setEnabled(true);
        } else if (requestCode == PICK_WORDLIST) {
            wordlistUri = data.getData();
            wordlistLabel.setText("Lista importada: " + wordlistUri.getLastPathSegment());
        } else if (requestCode == PICK_KNOWN) {
            knownPlainUri = data.getData();
            knownLabel.setText("Arquivo de referência selecionado: " + knownPlainUri.getLastPathSegment());
        } else if (requestCode == SAVE_ZIP) {
            Uri outputUri = data.getData();
            if (outputUri != null) convert(outputUri);
        }
    }

    private void convert(Uri outputUri) {
        process.setEnabled(false);
        status.setText("Preparando recuperação...");
        final Uri sourceUri = inputUri;
        final Uri listUri = wordlistUri;
        final Uri plainUri = knownPlainUri;
        final String zipEntryName = entryName.getText().toString().trim();
        final String known = password.getText().toString();
        final String pasted = candidates.getText().toString();
        new Thread(() -> {
            File work = new File(getCacheDir(), "zip-recovery-work");
            deleteRecursively(work);
            work.mkdirs();
            File source = new File(work, "source.zip");
            File unpacked = new File(work, "contents");
            File result = new File(work, "result.zip");
            try {
                copyUri(sourceUri, source);

                // BKCrack known-plaintext recovery for traditional PKWARE/ZipCrypto entries.
                String targetEntry = zipEntryName;
                if (plainUri != null && targetEntry.isEmpty()) {
                    try {
                        for (net.lingala.zip4j.model.FileHeader header : new ZipFile(source).getFileHeaders()) {
                            if (header.isEncrypted()) { targetEntry = header.getFileName(); break; }
                        }
                    } catch (Exception ignored) { }
                }
                if (plainUri != null && !targetEntry.isEmpty()) {
                    show("Executando ataque de texto conhecido para ZipCrypto: " + targetEntry);
                    File plainFile = new File(work, "known-plaintext.bin");
                    File decryptedZip = new File(work, "decrypted-without-password.zip");
                    copyUri(plainUri, plainFile);
                    File engine = new File(getCacheDir(), "bkcrack-engine");
                    try (InputStream asset = getAssets().open("bkcrack");
                         OutputStream out = new FileOutputStream(engine)) {
                        byte[] b = new byte[16384]; int n;
                        while ((n = asset.read(b)) != -1) out.write(b, 0, n);
                    }
                    if (!engine.setExecutable(true, true)) {
                        try { Runtime.getRuntime().exec(new String[]{"chmod", "700", engine.getAbsolutePath()}).waitFor(); }
                        catch (Exception ignored) { }
                    }
                    Process attack = new ProcessBuilder(
                            engine.getAbsolutePath(), "-C", source.getAbsolutePath(),
                            "-c", targetEntry, "-p", plainFile.getAbsolutePath(),
                            "-D", decryptedZip.getAbsolutePath()
                    ).redirectErrorStream(true).start();
                    StringBuilder attackLog = new StringBuilder();
                    try (InputStream log = attack.getInputStream()) {
                        byte[] b = new byte[4096]; int n;
                        while ((n = log.read(b)) != -1) {
                            if (attackLog.length() < 12000) attackLog.append(new String(b, 0, n, StandardCharsets.UTF_8));
                        }
                    }
                    int exit = attack.waitFor();
                    if (exit == 0 && decryptedZip.isFile() && decryptedZip.length() > 0) {
                        ZipFile check = new ZipFile(decryptedZip);
                        if (!check.isValidZipFile()) throw new Exception("BKCrack gerou um ZIP inválido.");
                        check.extractAll(unpacked.getAbsolutePath());
                        try (InputStream in = new FileInputStream(decryptedZip);
                             OutputStream out = getContentResolver().openOutputStream(outputUri, "w")) {
                            if (out == null) throw new Exception("Não foi possível salvar o ZIP recuperado.");
                            byte[] b = new byte[16384]; int n;
                            while ((n = in.read(b)) != -1) out.write(b, 0, n);
                            out.flush();
                        }
                        show("RECUPERAÇÃO BKCRACK CONCLUÍDA: ZIP sem senha salvo. Método: ZipCrypto com texto conhecido.");
                        return;
                    }
                    show("BKCrack não encontrou as chaves para essa referência. Tentando as senhas fornecidas...");
                }

                LinkedHashSet<String> attempts = new LinkedHashSet<>();
                if (!known.isEmpty()) attempts.add(known);
                for (String line : pasted.split("\\r?\\n")) {
                    String candidate = line.trim();
                    if (!candidate.isEmpty()) attempts.add(candidate);
                }
                if (listUri != null) {
                    try (InputStream in = getContentResolver().openInputStream(listUri)) {
                        if (in == null) throw new Exception("Não foi possível ler a lista .txt.");
                        byte[] bytes = readAll(in);
                        String content = new String(bytes, StandardCharsets.UTF_8);
                        for (String line : content.split("\\r?\\n")) {
                            String candidate = line.trim();
                            if (!candidate.isEmpty()) attempts.add(candidate);
                        }
                    }
                }
                if (attempts.isEmpty()) attempts.add("");
                int index = 0;
                String lastError = "Senha não encontrada na lista fornecida.";
                boolean extracted = false;
                for (String candidate : attempts) {
                    index++;
                    deleteRecursively(unpacked);
                    unpacked.mkdirs();
                    final int current = index, total = attempts.size();
                    show("Testando candidato " + current + " de " + total + "...");
                    try {
                        ZipFile zip = candidate.isEmpty()
                                ? new ZipFile(source)
                                : new ZipFile(source, candidate.toCharArray());
                        zip.extractAll(unpacked.getAbsolutePath());
                        extracted = true;
                        break;
                    } catch (Exception e) {
                        lastError = e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
                    }
                }
                if (!extracted) {
                    throw new Exception("Não foi possível recuperar com as senhas fornecidas (" +
                            attempts.size() + " tentativas). Último erro: " + lastError);
                }

                ZipFile clean = new ZipFile(result);
                ZipParameters params = new ZipParameters();
                params.setCompressionMethod(CompressionMethod.DEFLATE);
                File[] entries = unpacked.listFiles();
                if (entries == null || entries.length == 0) throw new Exception("O ZIP não contém arquivos extraídos.");
                for (File entry : entries) {
                    if (entry.isDirectory()) clean.addFolder(entry, params);
                    else clean.addFile(entry, params);
                }
                if (!result.isFile() || result.length() == 0) throw new Exception("O ZIP de saída ficou vazio.");
                try (InputStream in = new FileInputStream(result);
                     OutputStream out = getContentResolver().openOutputStream(outputUri, "w")) {
                    if (out == null) throw new Exception("Não foi possível salvar o arquivo de saída.");
                    byte[] buffer = new byte[16384]; int n;
                    while ((n = in.read(buffer)) != -1) out.write(buffer, 0, n);
                    out.flush();
                }
                show("RECUPERAÇÃO CONCLUÍDA. ZIP sem criptografia salvo. Tentativas: " + index + ".");
            } catch (Exception e) {
                String message = e.getMessage();
                if (message == null || message.trim().isEmpty()) message = e.getClass().getSimpleName();
                show("Não recuperado: " + message);
            } finally {
                deleteRecursively(work);
            }
        }).start();
    }

    private void copyUri(Uri uri, File target) throws Exception {
        try (InputStream in = getContentResolver().openInputStream(uri);
             OutputStream out = new FileOutputStream(target)) {
            if (in == null) throw new Exception("Não foi possível abrir o ZIP selecionado.");
            byte[] buffer = new byte[16384]; int n;
            while ((n = in.read(buffer)) != -1) out.write(buffer, 0, n);
        }
    }

    private byte[] readAll(InputStream in) throws Exception {
        java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream();
        byte[] buffer = new byte[8192]; int n;
        while ((n = in.read(buffer)) != -1) out.write(buffer, 0, n);
        return out.toByteArray();
    }

    private void show(String message) {
        main.post(() -> {
            status.setText(message);
            process.setEnabled(inputUri != null);
        });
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