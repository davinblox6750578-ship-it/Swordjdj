package com.ks.swordclient;

import android.app.Activity;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.os.Bundle;
import android.content.SharedPreferences;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * Laboratorio visual local: desenha entidades e blocos ficticios.
 * Nao le dados do Minecraft nem interage com outros aplicativos.
 */
public final class PreviewActivity extends Activity {
    private DemoView demo;
    private int mode = 0;
    private int boxColor;
    private int colorIndex;
    private static final int[] BOX_COLORS = {
        0xFF8F6BFF, 0xFF35D07F, 0xFF35BFFF, 0xFFFFC247,
        0xFFFF5C6C, 0xFFFFFFFF
    };
    private static final String[] COLOR_NAMES = {
        "ROXO", "VERDE", "CIANO", "AMARELO", "VERMELHO", "BRANCO"
    };
    private static final String[] MODES = {"ESP BOX", "ESP LINE", "ESP NAME", "X-RAY DEMO"};

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(dp(16), dp(18), dp(16), dp(16));
        page.setBackgroundColor(Color.rgb(10, 10, 13));

        TextView title = new TextView(this);
        title.setText("SWORD CLIENT • LABORATÓRIO");
        title.setTextColor(Color.WHITE);
        title.setTextSize(19);
        title.setGravity(Gravity.CENTER_VERTICAL);
        page.addView(title, new LinearLayout.LayoutParams(-1, dp(48)));

        TextView note = new TextView(this);
        note.setText("DEMONSTRAÇÃO LOCAL — alvos e minérios fictícios. Não representa dados do Minecraft.");
        note.setTextColor(0xFFB8B2C7);
        note.setTextSize(12);
        note.setPadding(0, dp(6), 0, dp(12));
        page.addView(note);

        SharedPreferences prefs = getSharedPreferences("ks_preview", MODE_PRIVATE);
        colorIndex = prefs.getInt("box_color_index", 0);
        boxColor = BOX_COLORS[colorIndex];

        demo = new DemoView();
        page.addView(demo, new LinearLayout.LayoutParams(-1, 0, 1));

        Button change = new Button(this);
        change.setAllCaps(false);
        change.setTextColor(Color.WHITE);
        change.setText(MODES[mode] + " • trocar modo");
        change.setBackgroundColor(0xFF292333);
        change.setOnClickListener(v -> {
            mode = (mode + 1) % MODES.length;
            change.setText(MODES[mode] + " • trocar modo");
            demo.invalidate();
        });
        LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(-1, dp(52));
        bp.topMargin = dp(12);
        page.addView(change, bp);

        Button color = new Button(this);
        color.setAllCaps(false);
        color.setTextColor(Color.WHITE);
        color.setBackgroundColor(0xFF292333);
        color.setText("COR DA ESP BOX: " + COLOR_NAMES[colorIndex]);
        color.setOnClickListener(v -> {
            colorIndex = (colorIndex + 1) % BOX_COLORS.length;
            boxColor = BOX_COLORS[colorIndex];
            prefs.edit().putInt("box_color_index", colorIndex).apply();
            color.setText("COR DA ESP BOX: " + COLOR_NAMES[colorIndex]);
            demo.invalidate();
        });
        LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(-1, dp(50));
        cp.topMargin = dp(8);
        page.addView(color, cp);

        Button close = new Button(this);
        close.setText("VOLTAR");
        close.setAllCaps(false);
        close.setOnClickListener(v -> finish());
        page.addView(close, new LinearLayout.LayoutParams(-1, dp(48)));
        setContentView(page);
    }

    private final class DemoView extends View {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        DemoView() { super(PreviewActivity.this); setBackgroundColor(0xFF14141B); }

        @Override protected void onDraw(Canvas c) {
            super.onDraw(c);
            float w = getWidth(), h = getHeight();
            p.setStrokeWidth(dp(2));
            p.setStyle(Paint.Style.STROKE);
            p.setColor(0xFF6D42D8);
            c.drawRect(dp(8), dp(8), w-dp(8), h-dp(8), p);

            if (mode == 3) {
                drawOre(c, w*.25f, h*.30f, "DIAMANTE", 0xFF4FE8FF);
                drawOre(c, w*.68f, h*.48f, "OURO", 0xFFFFD83A);
                drawOre(c, w*.43f, h*.72f, "FERRO", 0xFFD8B08C);
                return;
            }

            float[][] targets = {{w*.30f,h*.38f},{w*.68f,h*.58f},{w*.48f,h*.76f}};
            String[] names = {"ALVO A", "ALVO B", "ALVO C"};

            // Origem fictícia na altura da barriga do jogador local simulado.
            float playerX = w * .50f;
            float playerBellyY = h * .84f;

            // Seleciona o alvo mais próximo da origem, recalculando a cada desenho.
            int nearest = 0;
            float nearestDistance = Float.MAX_VALUE;
            for (int i=0;i<targets.length;i++) {
                float dx = targets[i][0] - playerX;
                float dy = targets[i][1] - playerBellyY;
                float distanceSquared = dx*dx + dy*dy;
                if (distanceSquared < nearestDistance) {
                    nearestDistance = distanceSquared;
                    nearest = i;
                }
            }

            for (int i=0;i<targets.length;i++) {
                float x=targets[i][0], y=targets[i][1];
                p.setColor(boxColor);
                p.setStyle(Paint.Style.STROKE);
                if (mode == 0) {
                    // Limites do personagem fictício na cena de demonstração.
                    c.drawRect(x-dp(22), y-dp(42), x+dp(22), y+dp(42), p);
                }
                if (mode == 1 && i == nearest) {
                    // Linha imediata da barriga simulada até o alvo fictício mais próximo.
                    p.setStrokeWidth(dp(2));
                    c.drawLine(playerX, playerBellyY, x, y, p);
                }
                if (mode == 2) {
                    p.setStyle(Paint.Style.FILL);
                    p.setTextSize(dp(13));
                    c.drawText(names[i], x-dp(25), y-dp(55), p);
                }
                p.setStyle(Paint.Style.FILL);
                p.setColor(0xFFB8A3FF);
                c.drawCircle(x, y, dp(5), p);
            }

            // Marcador do jogador local fictício usado como origem da linha.
            p.setStyle(Paint.Style.FILL);
            p.setColor(Color.WHITE);
            c.drawCircle(playerX, playerBellyY, dp(6), p);
            p.setColor(Color.WHITE);
            p.setTextSize(dp(12));
            p.setStyle(Paint.Style.FILL);
            c.drawText("CENA SIMULADA • SEM CONEXÃO AO JOGO", dp(18), h-dp(20), p);
        }

        private void drawOre(Canvas c, float x, float y, String name, int color) {
            p.setStyle(Paint.Style.FILL);
            p.setColor(0xFF30303A);
            c.drawRect(x-dp(34),y-dp(28),x+dp(34),y+dp(28),p);
            p.setColor(color);
            c.drawRect(x-dp(18),y-dp(12),x+dp(18),y+dp(12),p);
            p.setColor(Color.WHITE);
            p.setTextSize(dp(11));
            c.drawText(name,x-dp(30),y+dp(45),p);
        }
    }

    private int dp(int v) {
        return (int)(v * getResources().getDisplayMetrics().density + .5f);
    }
}