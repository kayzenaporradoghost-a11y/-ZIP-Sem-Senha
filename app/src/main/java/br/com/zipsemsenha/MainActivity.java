package br.com.zipsemsenha;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.inputmethod.EditorInfo;
import android.view.View;
import android.view.WindowManager;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends Activity {
    private static final String API_URL = "http://38.226.23.251:8080/v1/chat/completions";
    private static final String MODEL = "venice";
    // Chave solicitada pelo proprietário para o APK de teste. Este repositório é público.
    private static final String DEFAULT_API_KEY = "0c6a87400c5b1b861ebd90b46bc7ef3fa8d2276e7c72892b39634e72f6a287bd";
    private static final String PREFS = "venice_settings";
    private static final String KEY_PREF = "api_key";

    private final Handler main = new Handler(Looper.getMainLooper());
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final JSONArray history = new JSONArray();
    private LinearLayout root, messages;
    private ScrollView chatScroll;
    private EditText composer;
    private TextView connection;
    private TextView sendButton;
    private boolean waiting = false;

    private int bg = Color.rgb(9, 11, 17);
    private int panel = Color.rgb(18, 22, 32);
    private int accent = Color.rgb(111, 92, 255);
    private int text = Color.rgb(242, 244, 250);
    private int muted = Color.rgb(143, 151, 170);

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(bg);
        getWindow().setNavigationBarColor(bg);
        getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        buildUi();
        addWelcome();
        if (getApiKey().isEmpty()) main.postDelayed(this::showKeyDialog, 350);
    }

    private void buildUi() {
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(bg);
        root.setPadding(dp(16), dp(12), dp(16), dp(10));

        LinearLayout header = new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(0, dp(6), 0, dp(14));

        TextView logo = new TextView(this);
        logo.setText("V");
        logo.setTextSize(22);
        logo.setTypeface(Typeface.DEFAULT_BOLD);
        logo.setTextColor(Color.WHITE);
        logo.setGravity(Gravity.CENTER);
        logo.setBackground(round(accent, 16));
        header.addView(logo, new LinearLayout.LayoutParams(dp(44), dp(44)));

        LinearLayout titles = new LinearLayout(this);
        titles.setOrientation(LinearLayout.VERTICAL);
        titles.setPadding(dp(11), 0, 0, 0);
        TextView name = label("VENICE", 18, text, true);
        TextView sub = label("SUA INTELIGÊNCIA ARTIFICIAL", 9, muted, true);
        titles.addView(name);
        titles.addView(sub);
        header.addView(titles, new LinearLayout.LayoutParams(0, -2, 1));

        TextView settings = label("⚙", 23, text, true);
        settings.setGravity(Gravity.CENTER);
        settings.setBackground(round(panel, 14));
        settings.setOnClickListener(v -> showKeyDialog());
        header.addView(settings, new LinearLayout.LayoutParams(dp(46), dp(44)));
        root.addView(header);

        LinearLayout statusBar = new LinearLayout(this);
        statusBar.setGravity(Gravity.CENTER_VERTICAL);
        statusBar.setPadding(dp(12), dp(9), dp(12), dp(9));
        statusBar.setBackground(round(panel, 12));
        TextView dot = label("●", 10, Color.rgb(70, 215, 151), true);
        statusBar.addView(dot);
        connection = label("  VENICE 24B  •  API CONECTADA", 10, muted, true);
        statusBar.addView(connection);
        root.addView(statusBar);

        chatScroll = new ScrollView(this);
        chatScroll.setFillViewport(true);
        chatScroll.setClipToPadding(false);
        LinearLayout.LayoutParams chatParams = new LinearLayout.LayoutParams(-1, 0, 1);
        chatParams.topMargin = dp(14);
        chatParams.bottomMargin = dp(12);
        root.addView(chatScroll, chatParams);

        messages = new LinearLayout(this);
        messages.setOrientation(LinearLayout.VERTICAL);
        messages.setPadding(0, dp(6), 0, dp(12));
        chatScroll.addView(messages);

        LinearLayout bottom = new LinearLayout(this);
        bottom.setGravity(Gravity.BOTTOM);
        bottom.setPadding(dp(10), dp(7), dp(7), dp(7));
        bottom.setBackground(round(panel, 20));
        composer = new EditText(this);
        composer.setTextColor(text);
        composer.setHintTextColor(muted);
        composer.setHint("Pergunte qualquer coisa à Venice...");
        composer.setTextSize(15);
        composer.setPadding(dp(8), dp(8), dp(8), dp(8));
        composer.setBackgroundColor(Color.TRANSPARENT);
        composer.setMinHeight(dp(46));
        composer.setMaxLines(5);
        composer.setSingleLine(false);
        composer.setImeOptions(EditorInfo.IME_ACTION_SEND);
        composer.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEND) { sendMessage(); return true; }
            return false;
        });
        bottom.addView(composer, new LinearLayout.LayoutParams(0, -2, 1));

        sendButton = label("➤", 22, Color.WHITE, true);
        sendButton.setGravity(Gravity.CENTER);
        sendButton.setBackground(round(accent, 16));
        sendButton.setOnClickListener(v -> sendMessage());
        bottom.addView(sendButton, new LinearLayout.LayoutParams(dp(48), dp(46)));
        root.addView(bottom);

        TextView footer = label("RESPOSTAS EM TEMPO REAL  •  MODELO PRÓPRIO NA SUA VPS", 9, muted, false);
        footer.setGravity(Gravity.CENTER);
        footer.setPadding(0, dp(10), 0, 0);
        root.addView(footer);
        setContentView(root);
    }

    private void addWelcome() {
        addMessage(false, "Olá! Eu sou a Venice, sua inteligência artificial particular. Estou conectada ao modelo hospedado na sua VPS. Pode mandar sua primeira pergunta.");
    }

    private void sendMessage() {
        if (waiting) return;
        String prompt = composer.getText().toString().trim();
        if (prompt.isEmpty()) return;
        if (getApiKey().isEmpty()) { showKeyDialog(); return; }
        composer.setText("");
        addMessage(true, prompt);
        try { history.put(new JSONObject().put("role", "user").put("content", prompt)); }
        catch (Exception ignored) {}
        TextView answer = addMessage(false, "");
        waiting = true;
        sendButton.setText("…");
        connection.setText("  GERANDO RESPOSTA...");
        executor.execute(() -> streamAnswer(answer));
    }

    private void streamAnswer(TextView answer) {
        HttpURLConnection conn = null;
        StringBuilder full = new StringBuilder();
        try {
            URL url = new URL(API_URL);
            conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("POST");
            conn.setConnectTimeout(20000);
            conn.setReadTimeout(180000);
            conn.setDoOutput(true);
            conn.setRequestProperty("Authorization", "Bearer " + getApiKey());
            conn.setRequestProperty("Content-Type", "application/json; charset=utf-8");
            conn.setRequestProperty("Accept", "text/event-stream");

            JSONObject body = new JSONObject();
            body.put("model", MODEL);
            body.put("messages", history);
            body.put("temperature", 0.62);
            body.put("max_tokens", 512);
            body.put("stream", true);
            byte[] payload = body.toString().getBytes(StandardCharsets.UTF_8);
            conn.setFixedLengthStreamingMode(payload.length);
            try (OutputStream out = conn.getOutputStream()) { out.write(payload); }

            int code = conn.getResponseCode();
            if (code < 200 || code >= 300) {
                InputStream err = conn.getErrorStream();
                String detail = err == null ? ("HTTP " + code) : readAll(err);
                throw new Exception("Erro da API (" + code + "): " + detail);
            }

            try (BufferedReader reader = new BufferedReader(new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    if (!line.startsWith("data:")) continue;
                    String data = line.substring(5).trim();
                    if ("[DONE]".equals(data)) break;
                    if (data.isEmpty()) continue;
                    try {
                        JSONObject chunk = new JSONObject(data);
                        JSONArray choices = chunk.optJSONArray("choices");
                        if (choices == null || choices.length() == 0) continue;
                        JSONObject delta = choices.getJSONObject(0).optJSONObject("delta");
                        if (delta == null) continue;
                        // Ignore JSON null values: JSONObject.optString() can turn them into the literal "null".
                        Object contentValue = delta.opt("content");
                        if (contentValue == null || contentValue == JSONObject.NULL) continue;
                        String piece = String.valueOf(contentValue);
                        if (piece.isEmpty() || "null".equalsIgnoreCase(piece)) continue;
                        if (!piece.isEmpty()) {
                            full.append(piece);
                            String current = full.toString();
                            main.post(() -> { answer.setText(current); scrollToBottom(); });
                        }
                    } catch (Exception ignored) {}
                }
            }
            if (full.length() == 0) throw new Exception("A API respondeu, mas não enviou texto.");
            history.put(new JSONObject().put("role", "assistant").put("content", full.toString()));
            main.post(() -> connection.setText("  VENICE 24B  •  RESPOSTA CONCLUÍDA"));
        } catch (Exception e) {
            String error = e.getMessage() == null ? "Falha de conexão." : e.getMessage();
            main.post(() -> {
                answer.setText("Não consegui responder: " + error + "\n\nConfira a conexão e a chave API nas configurações.");
                connection.setText("  FALHA NA CONEXÃO COM A API");
            });
        } finally {
            if (conn != null) conn.disconnect();
            main.post(() -> { waiting = false; sendButton.setText("➤"); });
        }
    }

    private TextView addMessage(boolean user, String value) {
        LinearLayout line = new LinearLayout(this);
        line.setOrientation(LinearLayout.VERTICAL);
        line.setGravity(user ? Gravity.RIGHT : Gravity.LEFT);
        line.setPadding(0, dp(5), 0, dp(9));

        TextView tag = label(user ? "VOCÊ" : "VENICE", 9, user ? accent : Color.rgb(91, 205, 163), true);
        tag.setPadding(dp(5), 0, dp(5), dp(5));
        line.addView(tag);

        TextView bubble = label(value, 15, text, false);
        bubble.setTextIsSelectable(true);
        bubble.setPadding(dp(14), dp(12), dp(14), dp(12));
        bubble.setBackground(round(user ? Color.rgb(45, 42, 83) : panel, 16));
        LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(user ? dp(300) : dp(330), -2);
        bp.gravity = user ? Gravity.RIGHT : Gravity.LEFT;
        line.addView(bubble, bp);
        if (!user) {
            bubble.setOnLongClickListener(v -> {
                ClipboardManager clipboard = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
                clipboard.setPrimaryClip(ClipData.newPlainText("Venice", bubble.getText()));
                Toast.makeText(this, "Resposta copiada", Toast.LENGTH_SHORT).show();
                return true;
            });
        }
        messages.addView(line);
        scrollToBottom();
        return bubble;
    }

    private void showKeyDialog() {
        EditText keyInput = new EditText(this);
        keyInput.setSingleLine(true);
        keyInput.setTextColor(Color.WHITE);
        keyInput.setHintTextColor(muted);
        keyInput.setHint("Cole sua chave API existente");
        keyInput.setInputType( android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD);
        keyInput.setText(getApiKey());
        LinearLayout box = new LinearLayout(this);
        box.setPadding(dp(20), dp(8), dp(20), dp(4));
        box.addView(keyInput, new LinearLayout.LayoutParams(-1, -2));
        new AlertDialog.Builder(this)
                .setTitle("Conectar sua Venice")
                .setMessage("A URL e o modelo já estão configurados. Cole sua chave API original uma única vez. Ela fica salva somente neste aparelho.")
                .setView(box)
                .setNegativeButton("Cancelar", (d, w) -> {})
                .setPositiveButton("Salvar e conectar", (d, w) -> {
                    String key = keyInput.getText().toString().trim();
                    if (key.length() < 20) {
                        Toast.makeText(this, "Confira a chave API.", Toast.LENGTH_LONG).show();
                        return;
                    }
                    getSharedPreferences(PREFS, MODE_PRIVATE).edit().putString(KEY_PREF, key).apply();
                    connection.setText("  CHAVE SALVA  •  PRONTA PARA CONVERSAR");
                    Toast.makeText(this, "API configurada!", Toast.LENGTH_SHORT).show();
                }).show();
    }

    private String getApiKey() {
        return getSharedPreferences(PREFS, MODE_PRIVATE).getString(KEY_PREF, DEFAULT_API_KEY);
    }

    private void scrollToBottom() {
        if (chatScroll != null) chatScroll.post(() -> chatScroll.fullScroll(View.FOCUS_DOWN));
    }

    private TextView label(String value, int size, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(value);
        t.setTextSize(size);
        t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        return t;
    }

    private GradientDrawable round(int color, int radius) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(radius));
        return d;
    }

    private int dp(int value) { return (int) (value * getResources().getDisplayMetrics().density + 0.5f); }

    private String readAll(InputStream in) throws Exception {
        StringBuilder out = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) out.append(line);
        }
        return out.toString();
    }

    @Override protected void onDestroy() {
        super.onDestroy();
        executor.shutdownNow();
    }
}
