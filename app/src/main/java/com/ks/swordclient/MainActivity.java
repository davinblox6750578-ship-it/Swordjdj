package com.ks.swordclient;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.*;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

public class MainActivity extends Activity {
    private static final int REQ_OVERLAY = 501;
    private static final int REQ_SKIN = 502;
    private static final int REQ_MIC = 503;
    private int accentColor = 0xFF6D42D8;
    private Uri selectedSkinUri;
    private SharedPreferences prefs;
    private String selectedPackage = "";
    private String selectedName = "";
    private TextView selectedApp;
    private EditText ipInput, portInput;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        prefs = getSharedPreferences("sword_client", MODE_PRIVATE);
        selectedPackage = prefs.getString("app_package", "");
        selectedName = prefs.getString("app_name", "");
        int[] colors = {0xFF6D42D8, 0xFF2878D0, 0xFF23865B, 0xFFB83D50};
        int savedAccent = prefs.getInt("accent", 0);
        accentColor = colors[Math.max(0, Math.min(savedAccent, colors.length - 1))];
        buildScreen();
    }

    private void buildScreen() {
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(dp(20), dp(22), dp(20), dp(20));
        page.setBackgroundColor(Color.rgb(10, 10, 13));

        TextView title = new TextView(this);
        title.setText("⚔  SWORD CLIENT");
        title.setTextColor(Color.WHITE);
        title.setTextSize(27);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        page.addView(title);

        TextView subtitle = text("CENTRAL DE INICIALIZAÇÃO", 11, 150, true);
        subtitle.setPadding(2, dp(5), 0, dp(20));
        page.addView(subtitle);

        LinearLayout tabs = new LinearLayout(this);
        tabs.setOrientation(LinearLayout.VERTICAL);
        String[] tabNames = {"INICIA", "SKIN", "PERSONALIZA", "MIC"};
        for (String tab : tabNames) {
            TextView item = text(tab, 13, Color.WHITE, true);
            item.setGravity(Gravity.CENTER_VERTICAL);
            item.setPadding(dp(15), 0, 0, 0);
            item.setBackground(round(Color.rgb(27, 27, 34), 14));
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, dp(44));
            p.bottomMargin = dp(7);
            tabs.addView(item, p);
            item.setOnClickListener(v -> {
                switch (tab) {
                    case "INICIA": buildScreen(); break;
                    case "SKIN": chooseSkin(); break;
                    case "PERSONALIZA": showPersonalize(); break;
                    case "MIC": showMicSettings(); break;
                }
            });
        }
        page.addView(tabs);

        TextView section = text("APLICATIVO", 12, 0xFFB9A3FF, true);
        section.setPadding(0, dp(18), 0, dp(8));
        page.addView(section);

        selectedApp = text(selectedName.isEmpty() ? "Selecionar aplicativo" : "✓  " + selectedName, 15, Color.WHITE, true);
        selectedApp.setGravity(Gravity.CENTER_VERTICAL);
        selectedApp.setPadding(dp(15), 0, dp(12), 0);
        selectedApp.setBackground(round(0xFF202027, 13));
        page.addView(selectedApp, new LinearLayout.LayoutParams(-1, dp(52)));
        selectedApp.setOnClickListener(v -> showAppPicker());

        TextView serverTitle = text("SERVIDOR", 12, 0xFFB9A3FF, true);
        serverTitle.setPadding(0, dp(18), 0, dp(8));
        page.addView(serverTitle);

        ipInput = field("IP ou endereço do servidor");
        portInput = field("Porta (ex.: 19132)");
        ipInput.setText(prefs.getString("server_ip", ""));
        portInput.setText(prefs.getString("server_port", "19132"));
        page.addView(ipInput);
        LinearLayout.LayoutParams portParams = new LinearLayout.LayoutParams(-1, dp(50));
        portParams.topMargin = dp(9);
        page.addView(portInput, portParams);

        TextView note = text("O endereço e a porta ficam salvos neste aparelho. A conexão é concluída dentro do Minecraft.", 11, 0xFF9696A0, false);
        note.setPadding(2, dp(8), 2, dp(12));
        page.addView(note);

        Button start = new Button(this);
        start.setText("INICIAR");
        start.setTextColor(Color.WHITE);
        start.setAllCaps(false);
        start.setTextSize(15);
        start.setTypeface(Typeface.DEFAULT_BOLD);
        start.setBackground(round(accentColor, 15));
        page.addView(start, new LinearLayout.LayoutParams(-1, dp(52)));
        start.setOnClickListener(v -> startClient());

        Button menuBtn = new Button(this);
        menuBtn.setText("ABRIR MENU (VISUAL)");
        menuBtn.setTextColor(Color.WHITE);
        menuBtn.setAllCaps(false);
        menuBtn.setTextSize(14);
        menuBtn.setTypeface(Typeface.DEFAULT_BOLD);
        menuBtn.setBackground(round(0xFF202027, 15));
        LinearLayout.LayoutParams mp = new LinearLayout.LayoutParams(-1, dp(48));
        mp.topMargin = dp(10);
        page.addView(menuBtn, mp);
        menuBtn.setOnClickListener(v -> {
            KsMenu.attach(this);
            Toast.makeText(this, "Menu visual: os controles não executam nenhuma função.", Toast.LENGTH_LONG).show();
        });

        Button demoBtn = new Button(this);
        demoBtn.setText("LABORATÓRIO VISUAL (DEMO)");
        demoBtn.setTextColor(Color.WHITE);
        demoBtn.setAllCaps(false);
        demoBtn.setBackground(round(0xFF292333, 15));
        LinearLayout.LayoutParams demoParams = new LinearLayout.LayoutParams(-1, dp(48));
        demoParams.topMargin = dp(8);
        page.addView(demoBtn, demoParams);
        demoBtn.setOnClickListener(v -> startActivity(new Intent(this, PreviewActivity.class)));

        TextView footer = text("SWORD CLIENT  •  BUILD 1.0", 10, 0xFF686873, true);
        footer.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams fp = new LinearLayout.LayoutParams(-1, -2);
        fp.topMargin = dp(18);
        page.addView(footer, fp);

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(Color.rgb(10, 10, 13));
        scroll.addView(page);
        setContentView(scroll);
    }


    @Override protected void onDestroy() {
        KsMenu.detach();
        super.onDestroy();
    }

    private void chooseSkin() {
        Intent pick = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        pick.addCategory(Intent.CATEGORY_OPENABLE);
        pick.setType("image/*");
        startActivityForResult(pick, REQ_SKIN);
    }

    private void showPersonalize() {
        String[] choices = {"Roxo (padrão)", "Azul", "Verde", "Vermelho"};
        int current = prefs.getInt("accent", 0);
        new AlertDialog.Builder(this)
            .setTitle("Personalizar aparência")
            .setSingleChoiceItems(choices, current, (dialog, which) -> {
                int[] colors = {0xFF6D42D8, 0xFF2878D0, 0xFF23865B, 0xFFB83D50};
                accentColor = colors[which];
                prefs.edit().putInt("accent", which).apply();
                dialog.dismiss();
                buildScreen();
                Toast.makeText(this, "Tema atualizado.", Toast.LENGTH_SHORT).show();
            })
            .setNegativeButton("Cancelar", null)
            .show();
    }

    private void showMicSettings() {
        boolean granted = Build.VERSION.SDK_INT < 23 ||
            checkSelfPermission(android.Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED;
        String message = granted
            ? "Permissão de microfone concedida. O aplicativo ainda não grava nem processa áudio."
            : "O Sword Client pode solicitar permissão para usar o microfone. Nesta versão, a permissão é apenas demonstrativa; não há gravação de áudio.";
        AlertDialog.Builder dialog = new AlertDialog.Builder(this)
            .setTitle("MIC")
            .setMessage(message)
            .setNegativeButton("Fechar", null);
        if (!granted) {
            dialog.setPositiveButton("Solicitar permissão", (d, w) -> {
                if (Build.VERSION.SDK_INT >= 23)
                    requestPermissions(new String[]{android.Manifest.permission.RECORD_AUDIO}, REQ_MIC);
            });
        }
        dialog.show();
    }

    @Override protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQ_SKIN && resultCode == RESULT_OK && data != null && data.getData() != null) {
            selectedSkinUri = data.getData();
            try {
                getContentResolver().takePersistableUriPermission(
                    selectedSkinUri, Intent.FLAG_GRANT_READ_URI_PERMISSION);
            } catch (Exception ignored) {}
            prefs.edit().putString("skin_uri", selectedSkinUri.toString()).apply();
            new AlertDialog.Builder(this)
                .setTitle("Imagem selecionada")
                .setMessage("Arquivo escolhido com sucesso. A imagem está salva como referência no Sword Client, mas ainda não é importada automaticamente para o Minecraft.")
                .setPositiveButton("OK", null).show();
        }
        if (requestCode == REQ_OVERLAY && Settings.canDrawOverlays(this)) {
            Toast.makeText(this, "Permissão concedida. Toque em INICIAR novamente.", Toast.LENGTH_LONG).show();
        }
    }

    @Override public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] results) {
        super.onRequestPermissionsResult(requestCode, permissions, results);
        if (requestCode == REQ_MIC) {
            boolean ok = results.length > 0 && results[0] == PackageManager.PERMISSION_GRANTED;
            Toast.makeText(this, ok ? "Permissão de microfone concedida." : "Permissão não concedida.", Toast.LENGTH_SHORT).show();
        }
    }

    private void showAppPicker() {
        Intent query = new Intent(Intent.ACTION_MAIN, null);
        query.addCategory(Intent.CATEGORY_LAUNCHER);
        PackageManager pm = getPackageManager();
        List<ResolveInfo> apps = pm.queryIntentActivities(query, 0);
        Collections.sort(apps, Comparator.comparing(a -> a.loadLabel(pm).toString().toLowerCase()));

        List<ResolveInfo> usable = new ArrayList<>();
        List<String> labels = new ArrayList<>();
        for (ResolveInfo info : apps) {
            if (info.activityInfo == null || getPackageName().equals(info.activityInfo.packageName)) continue;
            usable.add(info);
            labels.add(info.loadLabel(pm).toString());
        }
        if (usable.isEmpty()) {
            new AlertDialog.Builder(this).setMessage("Nenhum aplicativo disponível foi encontrado.")
                .setPositiveButton("OK", null).show();
            return;
        }
        String[] names = labels.toArray(new String[0]);
        new AlertDialog.Builder(this).setTitle("Escolher aplicativo")
            .setItems(names, (dialog, which) -> {
                ResolveInfo chosen = usable.get(which);
                selectedPackage = chosen.activityInfo.packageName;
                selectedName = chosen.loadLabel(pm).toString();
                prefs.edit().putString("app_package", selectedPackage)
                    .putString("app_name", selectedName).apply();
                selectedApp.setText("✓  " + selectedName);
            }).setNegativeButton("Cancelar", null).show();
    }

    private void startClient() {
        if (selectedPackage.isEmpty()) {
            Toast.makeText(this, "Escolha um aplicativo primeiro.", Toast.LENGTH_SHORT).show();
            showAppPicker();
            return;
        }
        String ip = ipInput.getText().toString().trim();
        String port = portInput.getText().toString().trim();
        if (ip.isEmpty() || port.isEmpty()) {
            Toast.makeText(this, "Preencha o IP e a porta.", Toast.LENGTH_SHORT).show();
            return;
        }
        try {
            int value = Integer.parseInt(port);
            if (value < 1 || value > 65535) throw new NumberFormatException();
        } catch (NumberFormatException ex) {
            portInput.setError("Porta inválida (1–65535)");
            return;
        }
        prefs.edit().putString("server_ip", ip).putString("server_port", port).apply();

        if (!Settings.canDrawOverlays(this)) {
            Intent permission = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:" + getPackageName()));
            startActivityForResult(permission, REQ_OVERLAY);
            Toast.makeText(this, "Autorize 'Sobrepor a outros apps' e toque em INICIAR novamente.", Toast.LENGTH_LONG).show();
            return;
        }
        Intent overlay = new Intent(this, OverlayService.class);
        if (Build.VERSION.SDK_INT >= 26) startForegroundService(overlay);
        else startService(overlay);
        launchSelectedApp();
    }

    private void launchSelectedApp() {
        Intent launch = getPackageManager().getLaunchIntentForPackage(selectedPackage);
        if (launch == null) {
            Toast.makeText(this, "Não foi possível abrir esse aplicativo.", Toast.LENGTH_LONG).show();
            return;
        }
        launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        startActivity(launch);
    }

    private EditText field(String hint) {
        EditText e = new EditText(this);
        e.setSingleLine(true);
        e.setTextColor(Color.WHITE);
        e.setHintTextColor(0xFF85858F);
        e.setHint(hint);
        e.setTextSize(14);
        e.setPadding(dp(14), 0, dp(14), 0);
        e.setBackground(round(0xFF202027, 13));
        return e;
    }

    private TextView text(String value, int size, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(value); t.setTextSize(size); t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        return t;
    }

    private GradientDrawable round(int color, int radius) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color); d.setCornerRadius(dp(radius));
        return d;
    }

    private int dp(int value) { return (int)(value * getResources().getDisplayMetrics().density + 0.5f); }
}
