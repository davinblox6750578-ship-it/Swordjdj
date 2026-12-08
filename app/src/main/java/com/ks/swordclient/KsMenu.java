package com.ks.swordclient;

import android.animation.ValueAnimator;
import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.graphics.PixelFormat;
import android.os.Build;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.util.DisplayMetrics;
import java.util.ArrayList;
import java.util.List;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;

import java.util.Locale;

/**
 * Menu horizontal dark/roxo (SOMENTE VISUAL): barra lateral a esquerda + cards.
 * Icone flutuante arrastavel, gruda nos cantos; toque abre o menu; FECHAR fecha.
 * Anexado ao decorView da Activity do proprio app. Nenhum controle executa funcao.
 */
public final class KsMenu {

    // ---------- Definicao dos modulos (so UI; a logica fica na .so) ----------
    private static final class Item {
        static final int TOGGLE = 0, CHOICE = 1, SLIDER = 2, TOGGLE_CHOICE = 3, TOGGLE_SLIDERS = 4, STEPS = 5, THEME = 6;
        final int type;
        final String label;
        final String[] choices;
        final float min, max, def;
        final String unit;
        final Item[] subs;
        int[] colors; // so para STEPS: cor ARGB de cada passo (bolinha ao lado do nome)

        private Item(int type, String label, String[] choices, float min, float max, float def,
                     String unit, Item[] subs) {
            this.type = type; this.label = label; this.choices = choices;
            this.min = min; this.max = max; this.def = def; this.unit = unit; this.subs = subs;
        }
        static Item toggle(String l) { return new Item(TOGGLE, l, null, 0, 1, 0, "", null); }
        /** Interruptor + engrenagem que abre uma escolha (ex.: Aimbot -> Cabeca/Peito/Pes). */
        static Item toggleChoice(String l, int def, String... c) {
            return new Item(TOGGLE_CHOICE, l, c, 0, c.length - 1, def, "", null);
        }
        /** Interruptor + engrenagem que abre sliders (ex.: Reach -> Bater / Colocar blocos). */
        static Item toggleSliders(String l, Item... subs) {
            return new Item(TOGGLE_SLIDERS, l, null, 0, 1, 0, "", subs);
        }
        /** So gear + sliders, sem interruptor (para ajustes do proprio menu, nao modulos do jogo). */
        static Item theme(String l, Item... subs) { return new Item(THEME, l, null, 0, 1, 0, "", subs); }
        /** Slider com passos nomeados; o ULTIMO passo (padrao) deve ser "Todos".. */
        static Item steps(String l, String... c) {
            return new Item(STEPS, l, c, 0, c.length - 1, c.length - 1, "", null);
        }
        /** Igual a steps(), mas cada passo tem a cor do bloco (a mesma tabela deve existir na .so). */
        static Item stepsColored(String l, String[] names, int[] colors) {
            Item it = steps(l, names);
            it.colors = colors;
            return it;
        }
        static Item choice(String l, String... c) { return new Item(CHOICE, l, c, 0, c.length - 1, 0, "", null); }
        static Item slider(String l, float min, float max, float def, String unit) {
            return new Item(SLIDER, l, null, min, max, def, unit, null);
        }
    }

    private static final String[] CARDS = {"COMBATE", "ESP", "RENDER", "WORLD", "MISC"};
    private static final Item[][] ITEMS = {
            { // COMBATE
                    // Killaura (logica nativa): le o cooldown de ataque; sem cooldown ataca em spam,
                    // com cooldown ataca ao atingir 90% dele.
                    Item.toggle("Killaura"),
                    // Killmob: igual ao Killaura, mas ataca mobs (hostis e passivos) dentro do alcance, nao so
                    // jogadores. Usa o mesmo Reach e a mesma Checar visibilidade do Killaura/Aimbot.
                    Item.toggle("Killmob"),
                    // Aimbot (logica nativa): a cada frame, no mesmo hook de render, le a posicao interpolada do alvo +
                    // velocidade, mira no ponto escolhido (padrao Peito) com compensacao de movimento, entao a mira
                    // acompanha o alvo andando. Alvo = mais perto da mira dentro do FOV, com histerese (nao troca
                    // a cada frame). Altura do peito: HIPOTESE, confirmar o AABB do jogador na build real.
                    Item.toggleChoice("Aimbot", 1, "Cabe\u00e7a", "Peito", "P\u00e9s"),
                    Item.slider("FOV", 1, 180, 8, "\u00b0"),
                    Item.toggle("Checar visibilidade"),
                    // ids dos sliders de Reach: 10000 + (card*100+indice)*10 + k  (k=0 Bater, k=1 Colocar blocos)
                    // Valores minimo/padrao sao PLACEHOLDERS: confirmar o alcance vanilla na build real.
                    Item.toggleSliders("Reach",
                            Item.slider("Bater", 3, 6, 3, "m"),
                            Item.slider("Colocar blocos", 4, 8, 4.5f, "m")),
                    Item.toggle("Hitbox"),
                    Item.slider("Tamanho hitbox", 0, 50, 10, "%"),
                    // Autoweb: detecta o alvo subindo no ar (pulo ou levou hit) e, enquanto ele esta caindo,
                    // coloca um bloco de teia nos pes dele (precisa de teia no inventario). So dispara nesse
                    // momento da queda, nao o tempo todo. Hipotese: confirmar deteccao de velocidade vertical
                    // do alvo na build real.
                    Item.toggle("Autoweb"),
                    // Automace: detecta VOCE caindo (velocidade vertical negativa) com um inimigo ao alcance,
                    // troca automaticamente para o slot da clava (precisa dela no hotbar) e ataca, acertando o
                    // golpe "smash" (o mesmo que a clava daria caindo manualmente). Volta ao slot anterior depois
                    // do golpe. Hipotese: confirmar deteccao de queda e slot da clava na build real.
                    Item.toggle("Automace"),
                    // Autoelytra: so age enquanto VOCE esta planando de elytra. Se estiver voando em direcao a um
                    // alvo e ele entrar no alcance, a sequencia roda no menor tempo possivel: 1) solta a elytra
                    // (equivale a tocar a tela para parar de planar) e troca para o peitoral normal, 2) troca para
                    // o slot da clava (precisa dela no hotbar), 3) ataca, acertando o smash (a queda do voo conta
                    // como queda para o golpe). Hipotese: confirmar deteccao de planeio e troca de peitoral/slot
                    // na build real; a ordem e o tempo entre os passos precisam ser medidos no jogo.
                    Item.toggle("Autoelytra"),
                    // Autocrystal: detecta VOCE colocando obsidiana com um alvo ao alcance e usa o cristal do fim
                    // automaticamente nela; enquanto o cristal quebra (no seu ataque ou no do alvo), ele coloca
                    // outro e continua usando. Se o alvo levar um hit (fica no ar) ou estiver caido no chao, o
                    // hack coloca a obsidiana sozinho e ataca, para pegar o dano maior nesses momentos.
                    // Atraso: tempo de espera entre colocar o cristal e atacar nele (clique automatico), em ms;
                    // baixo = mais dano por segundo, alto = mais seguro contra o cristal te acertar de volta.
                    // Hipotese: confirmar deteccao de obsidiana/cristal e timing de clique na build real.
                    Item.toggleSliders("Autocrystal",
                            Item.slider("Atraso", 0, 500, 120, "ms"),
                            Item.slider("Alcance", 2, 6, 4, "m")),
                    // Autoanchor: igual ao Autocrystal, mas com ancora de reaparecimento: coloca a ancora, usa a
                    // glowstone nela para carregar, troca para o slot da ancora e clica para explodir no alvo.
                    // Atraso: tempo entre carregar e clicar para explodir, em ms.
                    // Hipotese: confirmar deteccao de ancora/glowstone e timing de clique na build real.
                    Item.toggleSliders("Autoanchor",
                            Item.slider("Atraso", 0, 500, 120, "ms"),
                            Item.slider("Alcance", 2, 6, 4, "m"))},
            { // ESP
                    // Logica nativa (hook de render, mesmo frame do jogo): posicao interpolada + matriz
                    // view-projection do frame => box sem atraso. Culling por distancia (chunks) e por
                    // frustum, sem alocar por frame. Slider "Cor" = matiz (0-360). Ids: 10000+(card*100+i)*10+k.
                    Item.toggleSliders("ESPbox",
                            Item.slider("Cor", 0, 360, 270, "cor"),
                            Item.slider("Alcance", 1, 8, 3, " chunks")),
                    // ESPline (tracer): uma linha do centro-baixo da tela ate os PES de cada jogador no
                    // alcance; com N jogadores aparecem N linhas. Mesmo hook de render e mesma projecao do box.
                    Item.toggleSliders("ESPline",
                            Item.slider("Cor", 0, 360, 140, "cor"),
                            Item.slider("Alcance", 1, 8, 3, " chunks")),
                    // Filtros: arrastar a bolinha ate o FINAL = "Todos". Ids dos sliders: 10000+(card*100+i)*10+k.
                    Item.toggleSliders("Mobs",
                            Item.steps("Tipo", "Hostis", "Passivos", "Todos")),
                    Item.toggleSliders("Ba\u00fas",
                            Item.steps("Tipo", "Ba\u00fa", "Ba\u00fa do Ender", "Barril", "Shulker", "Todos")),
                    // Blocos: escaneia so chunks carregados dentro do alcance, com cache por chunk (nativo).
                    Item.toggleSliders("Blocos",
                            Item.stepsColored("Tipo",
                                    new String[]{"Spawner", "Vault", "Vault Ominoso", "Obsidiana",
                                            "Mesa de Encantamento", "Todos"},
                                    new int[]{0xFF5B7CFF, 0xFF35D0C0, 0xFFFF9F1C, 0xFFA878FF,
                                            0xFFE8334A, 0xFFFFFFFF}),
                            Item.slider("Alcance", 1, 8, 3, " chunks")),
                    Item.toggleSliders("Barra de vida",
                            Item.steps("Mostrar em", "Jogadores", "Mobs", "Todos")),
                    Item.toggleSliders("Nome",
                            Item.steps("Mostrar em", "Jogadores", "Mobs", "Todos"))},
            { // RENDER
                    // X-Ray: box ao redor de cada bloco, na cor dele (diamante = azul claro). Escaneia so chunks
                    // carregados no alcance, com cache por chunk e desenho em lote (nativo). Fim da linha = Todos.
                    Item.toggleSliders("X-Ray",
                            Item.stepsColored("Mostrar",
                                    new String[]{"Diamante", "Ouro", "Ferro", "Redstone", "L\u00e1pis",
                                            "Esmeralda", "Carv\u00e3o", "Cobre", "Detrito Antigo", "Todos"},
                                    new int[]{0xFF4FE8FF, 0xFFFFD83A, 0xFFD8B08C, 0xFFFF3B3B, 0xFF3B5BFF,
                                            0xFF2EE06A, 0xFF8A8A92, 0xFFE8873A, 0xFFB5651D, 0xFFFFFFFF}),
                            Item.slider("Alcance", 1, 8, 3, " chunks")),
                    Item.toggle("Fullbright"),
                    Item.toggle("Nofog"),
                    Item.toggle("Zoom")},
            { // WORLD
                    Item.toggle("Spamclick"),
                    Item.toggle("Scaffold"),
                    // NoWeb: anda normal mesmo com teia nos pes (nativo: zera o fator de arrasto da teia so para
                    // o jogador local, sem mudar a teia para quem ve de fora).
                    Item.toggle("NoWeb"),
                    Item.toggle("NOFALL"),
                    // Noclip: atravessa blocos (so cliente; sem suporte do servidor fica fora de sincronia).
                    Item.toggle("Noclip")},
            { // MISC
                    Item.toggleSliders("Fly", Item.slider("Velocidade", 1, 10, 5, "x")),
                    Item.toggleSliders("Speed", Item.slider("Velocidade", 1, 8, 1, "x")),
                    Item.toggle("Auto Jump"),
                    // AutoMLG: detecta a queda e coloca agua/piston/fencas no momento certo antes de bater no chao.
                    Item.toggle("AutoMLG"),
                    // Cores: so personaliza o MENU (nao e modulo do jogo). As duas linhas mudam a cor na hora.
                    Item.theme("Cores",
                            Item.slider("Fundo", 0, 360, 255, "cor"),
                            Item.slider("Cor ativa", 0, 360, 255, "cor"))},
    };

    // ---------- Tema ----------
    private static int C_ACCENT = Color.rgb(124, 77, 255);
    private static int C_ACCENT_L = Color.rgb(170, 140, 255);
    private static final int C_TEXT = Color.rgb(225, 225, 232);
    private static final int C_DIM = Color.rgb(135, 135, 148);
    private static final int C_LINE = Color.argb(60, 255, 255, 255);

    private static final int ICON_DP = 52, MARGIN_DP = 8, TAP_SLOP_DP = 8;

    private static int withAlpha(int color, int alpha) {
        return Color.argb(alpha, Color.red(color), Color.green(color), Color.blue(color));
    }

    // ---------- Persistencia local dos controles visuais ----------
    // Estes valores configuram somente a interface; nao controlam nem modificam o Minecraft.
    private SharedPreferences optionPrefs;

    private void callToggle(int id, boolean on) {
        optionPrefs.edit().putBoolean("toggle_" + id, on).apply();
    }
    private void callValue(int id, float v) {
        optionPrefs.edit().putFloat("value_" + id, v).apply();
    }
    private void callChoice(int id, int i) {
        optionPrefs.edit().putInt("choice_" + id, i).apply();
    }

    // ---------- Estado ----------
    private static KsMenu INSTANCE;

    private final Context act;
    private final FrameLayout root;
    private final ImageView icon; // null no modo overlay
    private final boolean overlay;
    private WindowManager wm;
    private int pw, ph;
    private final LinearLayout panel;
    private final FrameLayout content; // mostra so o card da aba escolhida
    private final LinearLayout sideBox;
    private LinearLayout sidePanel;
    private int currentTab = 0;
    private final float dp;
    private final int iconPx, marginPx, slopPx;
    private final float[][] val = new float[CARDS.length][];
    private final int[][] pick = new int[CARDS.length][];
    private final float[][][] subVal = new float[CARDS.length][][];

    private float bgHue = 255f; // matiz do fundo do menu (separado da cor de ativado)
    private final List<Switch> allSwitches = new ArrayList<>();
    private final List<SeekBar> allSeekBars = new ArrayList<>();
    private final List<TextView> allGears = new ArrayList<>();
    private final List<TextView> allAccentTexts = new ArrayList<>(); // titulos/nome (cor de destaque)
    private final List<GradientDrawable> allAccentLines = new ArrayList<>(); // separadores do tema
    private boolean pointerWasCaptured;
    private float downRawX, downRawY, startX, startY;
    private boolean dragging;

    public static void attach(Activity a) {
        a.runOnUiThread(() -> {
            if (INSTANCE != null) {
                if (INSTANCE.act == a && !INSTANCE.overlay) return;
                detach();
            }
            new KsMenu(a);
        });
    }

    /** Mostra o menu por cima de outros apps (exige a permissao "Sobrepor a outros apps"). */
    public static void showOverlay(Context ctx) {
        if (INSTANCE != null && INSTANCE.overlay) return;
        detach();
        FrameLayout host = new FrameLayout(ctx);
        KsMenu m = new KsMenu(ctx, host, true);
        m.wm = (WindowManager) ctx.getSystemService(Context.WINDOW_SERVICE);
        int type = Build.VERSION.SDK_INT >= 26
                ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                : WindowManager.LayoutParams.TYPE_PHONE;
        WindowManager.LayoutParams p = new WindowManager.LayoutParams(m.pw, m.ph, type,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT);
        p.gravity = Gravity.CENTER;
        try {
            m.wm.addView(host, p);
        } catch (Exception e) {
            INSTANCE = null;
        }
    }

    public static void detach() {
        KsMenu m = INSTANCE;
        if (m == null) return;
        INSTANCE = null;
        if (m.overlay) {
            try { m.wm.removeView(m.root); } catch (Exception ignored) { }
        } else {
            m.root.removeView(m.icon);
            m.root.removeView(m.panel);
        }
    }

    private KsMenu(Activity a) {
        this(a, (FrameLayout) a.getWindow().getDecorView(), false);
    }

    private KsMenu(Context a, FrameLayout host, boolean ov) {
        act = a;
        optionPrefs = a.getSharedPreferences("ks_menu_options", Context.MODE_PRIVATE);
        bgHue = optionPrefs.getFloat("value_14040", 255f);
        float savedAccentHue = optionPrefs.getFloat("value_14041", 255f);
        C_ACCENT = Color.HSVToColor(new float[]{savedAccentHue, 0.55f, 0.95f});
        C_ACCENT_L = Color.HSVToColor(new float[]{savedAccentHue, 0.35f, 1f});
        overlay = ov;
        INSTANCE = this;
        root = host;
        DisplayMetrics dm = a.getResources().getDisplayMetrics();
        dp = dm.density;
        iconPx = (int) (ICON_DP * dp);
        marginPx = (int) (MARGIN_DP * dp);
        slopPx = (int) (TAP_SLOP_DP * dp);
        for (int c = 0; c < CARDS.length; c++) {
            val[c] = new float[ITEMS[c].length];
            pick[c] = new int[ITEMS[c].length];
            subVal[c] = new float[ITEMS[c].length][];
            for (int i = 0; i < val[c].length; i++) {
                Item it = ITEMS[c][i];
                val[c][i] = (it.type == Item.SLIDER || it.type == Item.STEPS) ? it.def : 0f;
                if (it.type == Item.TOGGLE_CHOICE) pick[c][i] = (int) it.def;
                int optionId = c * 100 + i;
                if (it.type == Item.TOGGLE || it.type == Item.TOGGLE_CHOICE || it.type == Item.TOGGLE_SLIDERS) {
                    val[c][i] = optionPrefs.getBoolean("toggle_" + optionId, false) ? 1f : 0f;
                } else if (it.type == Item.CHOICE) {
                    val[c][i] = optionPrefs.getInt("choice_" + optionId, (int) val[c][i]);
                } else if (it.type == Item.SLIDER) {
                    val[c][i] = optionPrefs.getFloat("value_" + optionId, val[c][i]);
                } else if (it.type == Item.STEPS) {
                    val[c][i] = optionPrefs.getInt("choice_" + optionId, (int) val[c][i]);
                    val[c][i] = Math.max(0, Math.min(it.choices.length - 1, (int) val[c][i]));
                }
                if (it.type == Item.TOGGLE_CHOICE) {
                    pick[c][i] = optionPrefs.getInt("choice_" + optionId, pick[c][i]);
                    pick[c][i] = Math.max(0, Math.min(it.choices.length - 1, pick[c][i]));
                }
                if (it.subs != null) {
                    subVal[c][i] = new float[it.subs.length];
                    for (int k = 0; k < it.subs.length; k++) {
                        int subId = 10000 + (optionId * 10) + k;
                        subVal[c][i][k] = optionPrefs.getFloat("value_" + subId, it.subs[k].def);
                    }
                }
            }
        }

        // Icone flutuante (so no modo Activity)
        if (ov) {
            icon = null;
        } else {
            icon = new ImageView(a);
            icon.setImageResource(a.getResources().getIdentifier("ks_icon", "drawable", a.getPackageName()));
            icon.setScaleType(ImageView.ScaleType.CENTER_CROP);
            icon.setElevation(12 * dp);
            icon.setAlpha(0.92f);
        }

        // Painel principal (horizontal)
        panel = new LinearLayout(a);
        panel.setOrientation(LinearLayout.HORIZONTAL);
        panel.setElevation(10 * dp);
        panel.setClickable(true);
        panel.setBackground(panelBgDrawable());
        int pad = (int) (8 * dp);
        panel.setPadding(pad, pad, pad, pad);

        sideBox = new LinearLayout(a);
        sideBox.setOrientation(LinearLayout.VERTICAL);
        sidePanel = buildSidebar();
        panel.addView(sidePanel, new LinearLayout.LayoutParams((int) (112 * dp), ViewGroup.LayoutParams.MATCH_PARENT));

        content = new FrameLayout(a);
        for (int c = 0; c < CARDS.length; c++) {
            View card = buildCard(c);
            card.setVisibility(View.GONE);
            content.addView(card, new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        }
        LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f);
        cp.setMargins((int) (8 * dp), 0, 0, 0);
        panel.addView(content, cp);

        selectCard(0, false);
        panel.setVisibility(ov ? View.VISIBLE : View.GONE);

        pw = (int) Math.min(780 * dp, dm.widthPixels - 2 * marginPx);
        ph = (int) Math.min(320 * dp, dm.heightPixels - 2 * marginPx);
        if (!ov) root.addView(icon, new FrameLayout.LayoutParams(iconPx, iconPx));
        root.addView(panel, new FrameLayout.LayoutParams(pw, ph, Gravity.CENTER));
        if (!ov) {
            icon.setX(marginPx);
            icon.setY(marginPx * 6);
            icon.setOnTouchListener(this::onIconTouch);
        }
    }

    // ---------- Construcao da UI ----------

    private GradientDrawable grad(int from, int to, GradientDrawable.Orientation o,
                                  float radiusDp, int stroke, int strokeDp) {
        GradientDrawable d = new GradientDrawable(o, new int[]{from, to});
        d.setCornerRadius(radiusDp * dp);
        if (strokeDp > 0) d.setStroke((int) (strokeDp * dp), stroke);
        return d;
    }

    private GradientDrawable panelBgDrawable() {
        int top = Color.HSVToColor(new float[]{bgHue, 0.45f, 0.067f});
        int bot = Color.HSVToColor(new float[]{bgHue, 0.40f, 0.020f});
        return grad(top, bot, GradientDrawable.Orientation.TOP_BOTTOM, 16, withAlpha(C_ACCENT, 120), 1);
    }

    private GradientDrawable sideBgDrawable() {
        int top = Color.HSVToColor(new float[]{bgHue, 0.40f, 0.051f});
        int bot = Color.HSVToColor(new float[]{bgHue, 0.35f, 0.027f});
        return grad(top, bot, GradientDrawable.Orientation.TOP_BOTTOM, 12, withAlpha(C_ACCENT_L, 34), 1);
    }

    private GradientDrawable cardBg() {
        int top = Color.HSVToColor(new float[]{bgHue, 0.40f, 0.080f});
        int bot = Color.HSVToColor(new float[]{bgHue, 0.35f, 0.035f});
        return grad(top, bot, GradientDrawable.Orientation.TOP_BOTTOM, 12, withAlpha(C_ACCENT_L, 34), 1);
    }

    /** Aplica a nova cor de fundo do menu: painel, barra lateral e todos os cards ja criados. */
    private void applyBgHue(float hue) {
        bgHue = hue;
        refreshBackgrounds();
    }

    private void refreshBackgrounds() {
        panel.setBackground(panelBgDrawable());
        if (sidePanel != null) sidePanel.setBackground(sideBgDrawable());
        for (int k = 0; k < content.getChildCount(); k++) content.getChildAt(k).setBackground(cardBg());
    }

    /**
     * Aplica a nova cor "ativada" do menu: interruptores ligados, sliders, engrenagens e titulos ja criados.
     * Linhas finas (separadores) e opcoes de mira ja abertas (chips) pegam a cor nova so na proxima vez que
     * forem reconstruidas (reabrir a engrenagem, trocar de aba); e uma limitacao conhecida, nao um erro.
     */
    private void applyAccentHue(float hue) {
        C_ACCENT = Color.HSVToColor(new float[]{hue, 0.55f, 0.95f});
        C_ACCENT_L = Color.HSVToColor(new float[]{hue, 0.35f, 1f});
        int[][] st = {{android.R.attr.state_checked}, {}};
        for (Switch sw : allSwitches) sw.setTrackTintList(new ColorStateList(st, new int[]{C_ACCENT, Color.rgb(45, 43, 55)}));
        for (SeekBar sb : allSeekBars) {
            sb.setProgressTintList(ColorStateList.valueOf(C_ACCENT));
            sb.setThumbTintList(ColorStateList.valueOf(C_ACCENT_L));
        }
        for (TextView g : allGears) {
            g.setTextColor(C_ACCENT_L);
            g.setBackground(rounded(Color.rgb(22, 18, 36), 8, withAlpha(C_ACCENT, 150), 1));
        }
        for (TextView t : allAccentTexts) t.setTextColor(C_ACCENT_L);
        for (GradientDrawable line : allAccentLines) {
            line.setColors(new int[]{C_ACCENT, Color.TRANSPARENT});
        }
        selectCard(currentTab, false); // reaplica a cor na aba selecionada da barra lateral
        refreshBackgrounds(); // atualiza bordas do painel/card com a cor de destaque
    }

    private GradientDrawable accentLine() {
        GradientDrawable line = grad(C_ACCENT, Color.TRANSPARENT,
                GradientDrawable.Orientation.LEFT_RIGHT, 0, 0, 0);
        allAccentLines.add(line);
        return line;
    }

    private GradientDrawable rounded(int fill, float radiusDp, int stroke, int strokeDp) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(fill);
        d.setCornerRadius(radiusDp * dp);
        if (strokeDp > 0) d.setStroke((int) (strokeDp * dp), stroke);
        return d;
    }

    private LinearLayout buildSidebar() {
        LinearLayout side = new LinearLayout(act);
        side.setOrientation(LinearLayout.VERTICAL);
        side.setBackground(sideBgDrawable());
        int p = (int) (6 * dp);
        side.setPadding(p, p, p, p);

        // Cabecalho: kanji + nome
        LinearLayout head = new LinearLayout(act);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);
        ImageView logo = new ImageView(act);
        logo.setImageResource(act.getResources().getIdentifier("ks_icon", "drawable", act.getPackageName()));
        head.addView(logo, new LinearLayout.LayoutParams((int) (28 * dp), (int) (28 * dp)));
        TextView name = new TextView(act);
        name.setText("KS NEXUS");
        name.setTextColor(C_ACCENT_L);
        allAccentTexts.add(name);
        name.setTextSize(12);
        name.setTypeface(null, Typeface.BOLD);
        name.setPadding((int) (6 * dp), 0, 0, 0);
        head.addView(name);
        side.addView(head);

        View sep = new View(act);
        sep.setBackground(accentLine());
        LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, (int) dp);
        sp.setMargins(0, (int) (6 * dp), 0, (int) (6 * dp));
        side.addView(sep, sp);

        ScrollView sv = new ScrollView(act);
        sv.setVerticalScrollBarEnabled(false);
        for (int c = 0; c < CARDS.length; c++) {
            final int idx = c;
            TextView t = new TextView(act);
            t.setText(CARDS[c]);
            t.setTextSize(12.5f);
            t.setTypeface(null, Typeface.BOLD);
            t.setGravity(Gravity.CENTER_VERTICAL);
            t.setPadding((int) (10 * dp), 0, (int) (6 * dp), 0);
            t.setOnClickListener(v -> selectCard(idx, true));
            sideBox.addView(t, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, (int) (36 * dp)));
        }
        sv.addView(sideBox);
        side.addView(sv, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        // Botao X
        TextView close = new TextView(act);
        close.setText("\u2715  FECHAR");
        close.setTextColor(Color.WHITE);
        close.setTextSize(12);
        close.setTypeface(null, Typeface.BOLD);
        close.setGravity(Gravity.CENTER);
        close.setBackground(grad(Color.rgb(70, 20, 42), Color.rgb(32, 10, 22), GradientDrawable.Orientation.LEFT_RIGHT, 8, 0, 0));
        close.setOnClickListener(v -> setOpen(false));
        side.addView(close, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, (int) (34 * dp)));
        return side;
    }

    private void selectCard(int idx, boolean scroll) {
        currentTab = idx;
        for (int i = 0; i < sideBox.getChildCount(); i++) {
            TextView t = (TextView) sideBox.getChildAt(i);
            boolean on = i == idx;
            t.setTextColor(on ? C_ACCENT_L : C_DIM);
            t.setBackground(on ? grad(Color.rgb(46, 30, 92), Color.rgb(14, 10, 28), GradientDrawable.Orientation.LEFT_RIGHT, 8, C_ACCENT, 1) : null);
        }
        for (int i = 0; i < content.getChildCount(); i++) {
            content.getChildAt(i).setVisibility(i == idx ? View.VISIBLE : View.GONE);
        }
    }

    private LinearLayout buildCard(final int c) {
        LinearLayout card = new LinearLayout(act);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(cardBg());
        int p = (int) (10 * dp);
        card.setPadding(p, p, p, p);

        TextView title = new TextView(act);
        title.setText(CARDS[c]);
        title.setTextColor(C_ACCENT_L);
        allAccentTexts.add(title);
        title.setTextSize(14);
        title.setTypeface(null, Typeface.BOLD);
        title.setLetterSpacing(0.08f);
        card.addView(title);

        View sep = new View(act);
        sep.setBackground(accentLine());
        LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, (int) dp);
        sp.setMargins(0, (int) (6 * dp), 0, (int) (4 * dp));
        card.addView(sep, sp);

        ScrollView sv = new ScrollView(act);
        sv.setVerticalScrollBarEnabled(false);
        LinearLayout box = new LinearLayout(act);
        box.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout[] cols = new LinearLayout[2];
        for (int k = 0; k < 2; k++) {
            cols[k] = new LinearLayout(act);
            cols[k].setOrientation(LinearLayout.VERTICAL);
            LinearLayout.LayoutParams cl = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            if (k == 0) cl.setMargins(0, 0, (int) (8 * dp), 0);
            else cl.setMargins((int) (8 * dp), 0, 0, 0);
            box.addView(cols[k], cl);
        }
        int half = (ITEMS[c].length + 1) / 2;
        for (int i = 0; i < ITEMS[c].length; i++) {
            Item it = ITEMS[c][i];
            LinearLayout col = cols[i < half ? 0 : 1];
            if (it.type == Item.TOGGLE) col.addView(toggleRow(c, i, it));
            else if (it.type == Item.TOGGLE_CHOICE) col.addView(toggleChoiceRow(c, i, it));
            else if (it.type == Item.TOGGLE_SLIDERS) col.addView(toggleSlidersRow(c, i, it));
            else if (it.type == Item.THEME) col.addView(themeRow(c, i, it));
            else if (it.type == Item.CHOICE) col.addView(choiceRow(c, i, it));
            else col.addView(sliderRow(val[c], i, c * 100 + i, it));
        }
        sv.addView(box);
        card.addView(sv, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        return card;
    }

    private View toggleRow(final int c, final int i, Item it) {
        Switch sw = new Switch(act);
        sw.setText(it.label);
        sw.setTextColor(C_TEXT);
        sw.setTextSize(12.5f);
        sw.setPadding(0, (int) (7 * dp), 0, (int) (7 * dp));
        int[][] st = {{android.R.attr.state_checked}, {}};
        sw.setThumbTintList(new ColorStateList(st, new int[]{Color.WHITE, Color.rgb(110, 110, 120)}));
        sw.setTrackTintList(new ColorStateList(st, new int[]{C_ACCENT, Color.rgb(45, 43, 55)}));
        sw.setChecked(val[c][i] > 0.5f);
        sw.setOnCheckedChangeListener((b, on) -> {
            val[c][i] = on ? 1f : 0f;
            callToggle(c * 100 + i, on);
        });
        allSwitches.add(sw);
        return sw;
    }

    /**
     * Linha: Nome  [engrenagem]  [interruptor].
     * Tocar na engrenagem expande, logo abaixo, as opcoes de ponto de mira (Cabeca/Peito/Pes).
     */
    private View toggleChoiceRow(final int c, final int i, final Item it) {
        LinearLayout wrap = new LinearLayout(act);
        wrap.setOrientation(LinearLayout.VERTICAL);

        LinearLayout row = new LinearLayout(act);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, (int) (4 * dp), 0, (int) (4 * dp));

        TextView label = new TextView(act);
        label.setText(it.label);
        label.setTextColor(C_TEXT);
        label.setTextSize(12.5f);
        row.addView(label, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        // Engrenagem (simbolo de configuracao); o seletor U+FE0E forca a versao em texto, sem emoji colorido.
        final TextView gear = new TextView(act);
        gear.setText("\u2699\ufe0e");
        gear.setTextColor(C_ACCENT_L);
        gear.setTextSize(11);
        gear.setGravity(Gravity.CENTER);
        gear.setBackground(rounded(Color.rgb(22, 18, 36), 8, withAlpha(C_ACCENT, 150), 1));
        LinearLayout.LayoutParams gp = new LinearLayout.LayoutParams((int) (18 * dp), (int) (18 * dp));
        gp.setMargins(0, 0, (int) (8 * dp), 0);
        row.addView(gear, gp);
        allGears.add(gear);

        Switch sw = new Switch(act);
        int[][] st = {{android.R.attr.state_checked}, {}};
        sw.setThumbTintList(new ColorStateList(st, new int[]{Color.WHITE, Color.rgb(110, 110, 120)}));
        sw.setTrackTintList(new ColorStateList(st, new int[]{C_ACCENT, Color.rgb(45, 43, 55)}));
        sw.setChecked(val[c][i] > 0.5f);
        sw.setOnCheckedChangeListener((b, on) -> {
            val[c][i] = on ? 1f : 0f;
            callToggle(c * 100 + i, on);
        });
        row.addView(sw);
        allSwitches.add(sw);
        wrap.addView(row);

        // Opcoes de mira (escondidas ate tocar na engrenagem)
        final LinearLayout opts = new LinearLayout(act);
        opts.setOrientation(LinearLayout.HORIZONTAL);
        opts.setPadding(0, (int) (2 * dp), 0, (int) (6 * dp));
        opts.setVisibility(View.GONE);
        final TextView[] chips = new TextView[it.choices.length];
        for (int k = 0; k < chips.length; k++) {
            final int idx = k;
            TextView ch = new TextView(act);
            ch.setText(it.choices[k]);
            ch.setTextSize(11);
            ch.setGravity(Gravity.CENTER);
            ch.setPadding(0, (int) (6 * dp), 0, (int) (6 * dp));
            ch.setOnClickListener(v -> {
                pick[c][i] = idx;
                styleChips(chips, idx);
                callChoice(c * 100 + i, idx);
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            lp.setMargins(0, 0, k < chips.length - 1 ? (int) (4 * dp) : 0, 0);
            opts.addView(ch, lp);
            chips[k] = ch;
        }
        styleChips(chips, pick[c][i]);
        wrap.addView(opts);

        gear.setOnClickListener(v -> {
            boolean show = opts.getVisibility() != View.VISIBLE;
            opts.setVisibility(show ? View.VISIBLE : View.GONE);
            gear.setBackground(rounded(show ? C_ACCENT : Color.rgb(22, 18, 36), 8, withAlpha(C_ACCENT, 150), 1));
        });
        return wrap;
    }

    /** Linha: Nome [engrenagem] [interruptor]. A engrenagem expande os sliders (linha + bolinha). */
    private View toggleSlidersRow(final int c, final int i, final Item it) {
        LinearLayout wrap = new LinearLayout(act);
        wrap.setOrientation(LinearLayout.VERTICAL);

        LinearLayout row = new LinearLayout(act);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, (int) (4 * dp), 0, (int) (4 * dp));

        TextView label = new TextView(act);
        label.setText(it.label);
        label.setTextColor(C_TEXT);
        label.setTextSize(12.5f);
        row.addView(label, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        final TextView gear = new TextView(act);
        gear.setText("\u2699\ufe0e");
        gear.setTextColor(C_ACCENT_L);
        gear.setTextSize(11);
        gear.setGravity(Gravity.CENTER);
        gear.setBackground(rounded(Color.rgb(22, 18, 36), 8, withAlpha(C_ACCENT, 150), 1));
        LinearLayout.LayoutParams gp = new LinearLayout.LayoutParams((int) (18 * dp), (int) (18 * dp));
        gp.setMargins(0, 0, (int) (8 * dp), 0);
        row.addView(gear, gp);
        allGears.add(gear);

        Switch sw = new Switch(act);
        int[][] st = {{android.R.attr.state_checked}, {}};
        sw.setThumbTintList(new ColorStateList(st, new int[]{Color.WHITE, Color.rgb(110, 110, 120)}));
        sw.setTrackTintList(new ColorStateList(st, new int[]{C_ACCENT, Color.rgb(45, 43, 55)}));
        sw.setChecked(val[c][i] > 0.5f);
        sw.setOnCheckedChangeListener((b, on) -> {
            val[c][i] = on ? 1f : 0f;
            callToggle(c * 100 + i, on);
        });
        row.addView(sw);
        allSwitches.add(sw);
        wrap.addView(row);

        final LinearLayout opts = new LinearLayout(act);
        opts.setOrientation(LinearLayout.VERTICAL);
        opts.setPadding(0, 0, 0, (int) (4 * dp));
        opts.setVisibility(View.GONE);
        for (int k = 0; k < it.subs.length; k++) {
            opts.addView(sliderRow(subVal[c][i], k, 10000 + (c * 100 + i) * 10 + k, it.subs[k]));
        }
        wrap.addView(opts);

        gear.setOnClickListener(v -> {
            boolean show = opts.getVisibility() != View.VISIBLE;
            opts.setVisibility(show ? View.VISIBLE : View.GONE);
            gear.setBackground(rounded(show ? C_ACCENT : Color.rgb(22, 18, 36), 8, withAlpha(C_ACCENT, 150), 1));
        });
        return wrap;
    }

    /** Linha: Nome [engrenagem]. So personaliza o menu (sem interruptor, nao e um modulo do jogo). */
    private View themeRow(final int c, final int i, final Item it) {
        LinearLayout wrap = new LinearLayout(act);
        wrap.setOrientation(LinearLayout.VERTICAL);

        LinearLayout row = new LinearLayout(act);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, (int) (4 * dp), 0, (int) (4 * dp));

        TextView label = new TextView(act);
        label.setText(it.label + "  •  TEMA DO MENU");
        label.setTextColor(C_TEXT);
        label.setTextSize(12.5f);
        row.addView(label, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        final TextView gear = new TextView(act);
        gear.setText("⌄");
        gear.setTextColor(C_ACCENT_L);
        gear.setTextSize(18);
        gear.setGravity(Gravity.CENTER);
        gear.setContentDescription("Recolher ou expandir opções de cores");
        gear.setBackground(rounded(Color.rgb(22, 18, 36), 8, withAlpha(C_ACCENT, 150), 1));
        LinearLayout.LayoutParams gp = new LinearLayout.LayoutParams((int) (30 * dp), (int) (30 * dp));
        row.addView(gear, gp);
        allGears.add(gear);
        wrap.addView(row);

        final LinearLayout opts = new LinearLayout(act);
        opts.setOrientation(LinearLayout.VERTICAL);
        opts.setPadding(0, (int) (2 * dp), 0, (int) (6 * dp));
        // Exibe os controles imediatamente ao abrir MISC > Cores.
        opts.setVisibility(View.VISIBLE);
        for (int k = 0; k < it.subs.length; k++) {
            opts.addView(sliderRow(subVal[c][i], k, 10000 + (c * 100 + i) * 10 + k, it.subs[k]));
        }
        wrap.addView(opts);

        gear.setOnClickListener(v -> {
            boolean show = opts.getVisibility() != View.VISIBLE;
            opts.setVisibility(show ? View.VISIBLE : View.GONE);
            gear.setText(show ? "⌄" : "›");
            gear.setBackground(rounded(show ? C_ACCENT : Color.rgb(22, 18, 36), 8, withAlpha(C_ACCENT, 150), 1));
        });
        return wrap;
    }

    private void styleChips(TextView[] chips, int sel) {
        for (int k = 0; k < chips.length; k++) {
            boolean on = k == sel;
            chips[k].setTextColor(on ? Color.WHITE : C_DIM);
            chips[k].setBackground(rounded(on ? C_ACCENT : Color.rgb(26, 24, 36), 6, C_LINE, on ? 0 : 1));
        }
    }

    private View choiceRow(final int c, final int i, final Item it) {
        LinearLayout row = new LinearLayout(act);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, (int) (5 * dp), 0, (int) (5 * dp));

        TextView label = new TextView(act);
        label.setText(it.label);
        label.setTextColor(C_TEXT);
        label.setTextSize(12.5f);
        row.addView(label, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        final TextView box = new TextView(act);
        box.setText(it.choices[(int) val[c][i]]);
        box.setTextColor(C_ACCENT_L);
        box.setTextSize(12);
        box.setGravity(Gravity.CENTER);
        box.setPadding((int) (10 * dp), (int) (5 * dp), (int) (10 * dp), (int) (5 * dp));
        box.setBackground(rounded(Color.rgb(26, 24, 36), 6, C_LINE, 1));
        box.setOnClickListener(v -> {
            int n = ((int) val[c][i] + 1) % it.choices.length;
            val[c][i] = n;
            box.setText(it.choices[n]);
            callChoice(c * 100 + i, n);
        });
        row.addView(box);
        return row;
    }

    private View sliderRow(final float[] st, final int si, final int id, final Item it) {
        LinearLayout col = new LinearLayout(act);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(0, (int) (5 * dp), 0, (int) (5 * dp));

        LinearLayout top = new LinearLayout(act);
        top.setOrientation(LinearLayout.HORIZONTAL);
        TextView label = new TextView(act);
        label.setText(it.label);
        label.setTextColor(C_TEXT);
        label.setTextSize(12.5f);
        top.addView(label, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        final TextView value = new TextView(act);
        boolean isColor = "cor".equals(it.unit);
        value.setTextColor(isColor ? hueColor(st[si]) : C_DIM);
        value.setTextSize(isColor ? 16 : 12);
        value.setText(valueText(it, st[si]));
        top.addView(value);
        col.addView(top);

        SeekBar sb = new SeekBar(act);
        allSeekBars.add(sb);
        final boolean stepped = it.type == Item.STEPS;
        sb.setMax(stepped ? it.choices.length - 1 : 1000);
        sb.setProgress(stepped ? Math.round(st[si]) : Math.round((st[si] - it.min) / (it.max - it.min) * 1000f));
        sb.setProgressTintList(ColorStateList.valueOf(C_ACCENT));
        sb.setThumbTintList(ColorStateList.valueOf(C_ACCENT_L));
        sb.setProgressBackgroundTintList(ColorStateList.valueOf(Color.rgb(45, 43, 55)));
        sb.setOnTouchListener((v, e) -> {
            // evita que o scroll horizontal/vertical roube o arrasto do slider
            if (e.getActionMasked() == MotionEvent.ACTION_DOWN) v.getParent().requestDisallowInterceptTouchEvent(true);
            return false;
        });
        sb.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar s, int p, boolean fromUser) {
                float v = stepped ? p : it.min + (it.max - it.min) * (p / 1000f);
                st[si] = v;
                value.setText(valueText(it, v));
                if ("cor".equals(it.unit)) value.setTextColor(hueColor(v));
                if (fromUser) {
                    if ("Fundo".equals(it.label)) { applyBgHue(v); callValue(id, v); }
                    else if ("Cor ativa".equals(it.label)) { applyAccentHue(v); callValue(id, v); }
                    else if (stepped) callChoice(id, p);
                    else callValue(id, v);
                }
            }
            @Override public void onStartTrackingTouch(SeekBar s) { }
            @Override public void onStopTrackingTouch(SeekBar s) { }
        });
        col.addView(sb);
        return col;
    }

    private static CharSequence valueText(Item it, float v) {
        String t = fmt(it, v);
        if (it.type == Item.STEPS && it.colors != null) {
            int idx = Math.max(0, Math.min(it.colors.length - 1, Math.round(v)));
            SpannableString sp = new SpannableString("\u25CF " + t);
            sp.setSpan(new ForegroundColorSpan(it.colors[idx]), 0, 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            return sp;
        }
        return t;
    }

    private static int hueColor(float hue) {
        return Color.HSVToColor(new float[]{hue, 0.75f, 1f});
    }

    private static String fmt(Item it, float v) {
        if (it.type == Item.STEPS) return it.choices[Math.max(0, Math.min(it.choices.length - 1, Math.round(v)))];
        if ("cor".equals(it.unit)) return "\u25CF " + String.format(Locale.US, "%.0f°", v);
        if (it.unit.equals(" chunks")) return String.format(Locale.US, "%.0f%s", v, it.unit);
        return (it.max - it.min >= 20f)
                ? String.format(Locale.US, "%.0f%s", v, it.unit)
                : String.format(Locale.US, "%.1f%s", v, it.unit);
    }

    // ---------- Icone: arrastar / snap / abrir ----------

    private boolean onIconTouch(View v, MotionEvent e) {
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                downRawX = e.getRawX();
                downRawY = e.getRawY();
                startX = v.getX();
                startY = v.getY();
                dragging = false;
                return true;
            case MotionEvent.ACTION_MOVE: {
                float dx = e.getRawX() - downRawX, dy = e.getRawY() - downRawY;
                if (!dragging && Math.hypot(dx, dy) > slopPx) dragging = true;
                if (dragging) {
                    v.setX(Math.max(0, Math.min(startX + dx, root.getWidth() - iconPx)));
                    v.setY(Math.max(0, Math.min(startY + dy, root.getHeight() - iconPx)));
                }
                return true;
            }
            case MotionEvent.ACTION_UP:
                if (dragging) snapToCorner();
                else setOpen(true);
                return true;
        }
        return false;
    }

    private void snapToCorner() {
        final float w = root.getWidth(), h = root.getHeight();
        float cx = icon.getX() + iconPx / 2f, cy = icon.getY() + iconPx / 2f;
        final float tx = cx < w / 2f ? marginPx : w - iconPx - marginPx;
        final float ty = cy < h / 2f ? marginPx : h - iconPx - marginPx;
        final float sx = icon.getX(), sy = icon.getY();
        ValueAnimator va = ValueAnimator.ofFloat(0f, 1f);
        va.setDuration(180);
        va.addUpdateListener(an -> {
            float t = (float) an.getAnimatedValue();
            icon.setX(sx + (tx - sx) * t);
            icon.setY(sy + (ty - sy) * t);
        });
        va.start();
    }

    private void setOpen(boolean open) {
        if (overlay) { // no overlay o menu so existe aberto; fechar remove a janela
            if (!open) detach();
            return;
        }
        if (open) {
            icon.setVisibility(View.GONE);
            panel.setVisibility(View.VISIBLE);
            panel.bringToFront();
            // Com mouse o jogo captura o cursor: solta para o clique funcionar no menu.
            if (Build.VERSION.SDK_INT >= 26) {
                pointerWasCaptured = root.hasPointerCapture();
                if (pointerWasCaptured) root.releasePointerCapture();
            }
        } else {
            panel.setVisibility(View.GONE);
            icon.setVisibility(View.VISIBLE);
            if (Build.VERSION.SDK_INT >= 26 && pointerWasCaptured) {
                root.requestPointerCapture();
                pointerWasCaptured = false;
            }
        }
    }

    /** Teclado: INSERT / RIGHT SHIFT alterna; ESC fecha. */
    public static boolean onKey(KeyEvent e) {
        KsMenu m = INSTANCE;
        if (m == null || e.getAction() != KeyEvent.ACTION_DOWN || e.getRepeatCount() > 0) return false;
        int k = e.getKeyCode();
        boolean open = m.panel.getVisibility() == View.VISIBLE;
        if (k == KeyEvent.KEYCODE_INSERT || k == KeyEvent.KEYCODE_SHIFT_RIGHT) {
            m.setOpen(!open);
            return true;
        }
        if (k == KeyEvent.KEYCODE_ESCAPE && open) {
            m.setOpen(false);
            return true;
        }
        return false;
    }
}
