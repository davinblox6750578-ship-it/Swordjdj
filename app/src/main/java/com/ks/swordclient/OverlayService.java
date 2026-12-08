package com.ks.swordclient;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.IBinder;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.TextView;

public class OverlayService extends Service {
    private static final String CHANNEL = "sword_overlay";
    private WindowManager wm;
    private View root;
    private boolean expanded = false;

    @Override public void onCreate() {
        super.onCreate();
        createChannel();
        Notification notification = new Notification.Builder(this, CHANNEL)
            .setContentTitle("Sword Client")
            .setContentText("Menu flutuante ativo")
            .setSmallIcon(android.R.drawable.ic_menu_view)
            .setOngoing(true).build();
        startForeground(7, notification);
        showOverlay();
    }

    private void showOverlay() {
        wm = (WindowManager)getSystemService(WINDOW_SERVICE);
        int type = Build.VERSION.SDK_INT >= 26
            ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            : WindowManager.LayoutParams.TYPE_PHONE;

        LinearLayout container = new LinearLayout(this);
        container.setOrientation(LinearLayout.VERTICAL);
        container.setPadding(dp(10), dp(8), dp(10), dp(8));
        container.setBackground(bg(0xEE17171F, 16));

        TextView toggle = label("⚔  SWORD", 13, Color.WHITE, true);
        toggle.setPadding(dp(10), dp(8), dp(10), dp(8));
        container.addView(toggle);
        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setVisibility(View.GONE);
        String[] options = {"Menu KS (visual)", "Menu principal", "Configurações visuais", "Fechar menu"};
        for (String option : options) {
            TextView row = label(option, 12, 0xFFE7E2F5, false);
            row.setPadding(dp(10), dp(9), dp(10), dp(9));
            panel.addView(row);
            row.setOnClickListener(v -> {
                if ("Fechar menu".equals(option)) stopSelf();
                else if ("Menu KS (visual)".equals(option)) KsMenu.showOverlay(OverlayService.this);
                else row.setText(option + " • selecionado");
            });
        }
        container.addView(panel);
        toggle.setOnClickListener(v -> {
            expanded = !expanded;
            panel.setVisibility(expanded ? View.VISIBLE : View.GONE);
        });

        WindowManager.LayoutParams params = new WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            type,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT);
        params.gravity = Gravity.TOP | Gravity.START;
        params.x = dp(14); params.y = dp(120);
        container.setOnTouchListener(new View.OnTouchListener() {
            int startX, startY; float touchX, touchY;
            @Override public boolean onTouch(View v, MotionEvent e) {
                if (e.getAction() == MotionEvent.ACTION_DOWN) {
                    startX = params.x; startY = params.y;
                    touchX = e.getRawX(); touchY = e.getRawY(); return false;
                }
                if (e.getAction() == MotionEvent.ACTION_MOVE) {
                    params.x = startX + (int)(e.getRawX() - touchX);
                    params.y = startY + (int)(e.getRawY() - touchY);
                    wm.updateViewLayout(container, params); return true;
                }
                return false;
            }
        });
        root = container;
        wm.addView(root, params);
    }

    private TextView label(String s, int size, int color, boolean bold) {
        TextView t = new TextView(this); t.setText(s); t.setTextSize(size); t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        return t;
    }
    private GradientDrawable bg(int color, int radius) {
        GradientDrawable d = new GradientDrawable(); d.setColor(color); d.setCornerRadius(dp(radius)); return d;
    }
    private int dp(int v) { return (int)(v * getResources().getDisplayMetrics().density + .5f); }

    private void createChannel() {
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationChannel channel = new NotificationChannel(CHANNEL, "Sword Client", NotificationManager.IMPORTANCE_LOW);
            getSystemService(NotificationManager.class).createNotificationChannel(channel);
        }
    }

    @Override public int onStartCommand(Intent intent, int flags, int startId) { return START_NOT_STICKY; }
    @Override public void onDestroy() {
        KsMenu.detach();
        if (wm != null && root != null) try { wm.removeView(root); } catch (Exception ignored) {}
        super.onDestroy();
    }
    @Override public IBinder onBind(Intent intent) { return null; }
}
