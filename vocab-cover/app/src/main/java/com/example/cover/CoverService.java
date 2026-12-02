package com.example.cover;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.os.IBinder;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.TextView;

public class CoverService extends Service {
    private static final int SOLID = Color.rgb(55, 71, 79);
    private static final int CLEAR = Color.argb(40, 55, 71, 79);

    private WindowManager wm;
    private FrameLayout cover;
    private WindowManager.LayoutParams lp;
    private boolean peeking;

    @Override
    public IBinder onBind(Intent intent) { return null; }

    @Override
    public void onCreate() {
        super.onCreate();
        NotificationChannel ch = new NotificationChannel("cover", "가리개", NotificationManager.IMPORTANCE_LOW);
        getSystemService(NotificationManager.class).createNotificationChannel(ch);
        startForeground(1, new Notification.Builder(this, "cover")
                .setSmallIcon(android.R.drawable.ic_menu_view)
                .setContentTitle("영단어 가리개 실행 중")
                .build());

        wm = getSystemService(WindowManager.class);
        lp = new WindowManager.LayoutParams(dp(300), dp(500),
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
                PixelFormat.TRANSLUCENT);
        lp.gravity = Gravity.TOP | Gravity.LEFT;
        lp.x = getResources().getDisplayMetrics().widthPixels - dp(320);
        lp.y = dp(120);

        cover = new FrameLayout(this);
        cover.setBackgroundColor(SOLID);
        cover.setOnTouchListener(new Drag(false));

        TextView close = button("✕");
        close.setOnClickListener(v -> stopSelf());
        cover.addView(close, new FrameLayout.LayoutParams(dp(48), dp(48), Gravity.TOP | Gravity.RIGHT));

        TextView resize = button("◢");
        resize.setOnTouchListener(new Drag(true));
        cover.addView(resize, new FrameLayout.LayoutParams(dp(48), dp(48), Gravity.BOTTOM | Gravity.RIGHT));

        wm.addView(cover, lp);
    }

    // 끌면 이동 또는 크기 조절, 짧게 톡 치면 비쳐 보기 전환
    private class Drag implements View.OnTouchListener {
        private final boolean resizing;
        private float downX, downY;
        private int startA, startB;
        private boolean moved;

        Drag(boolean resizing) { this.resizing = resizing; }

        @Override
        public boolean onTouch(View v, MotionEvent e) {
            float dx = e.getRawX() - downX, dy = e.getRawY() - downY;
            switch (e.getAction()) {
                case MotionEvent.ACTION_DOWN:
                    downX = e.getRawX();
                    downY = e.getRawY();
                    startA = resizing ? lp.width : lp.x;
                    startB = resizing ? lp.height : lp.y;
                    moved = false;
                    return true;
                case MotionEvent.ACTION_MOVE:
                    if (Math.hypot(dx, dy) > ViewConfiguration.get(v.getContext()).getScaledTouchSlop()) moved = true;
                    if (!moved) return true;
                    if (resizing) {
                        lp.width = Math.max(dp(100), startA + (int) dx);
                        lp.height = Math.max(dp(100), startB + (int) dy);
                    } else {
                        lp.x = startA + (int) dx;
                        lp.y = startB + (int) dy;
                    }
                    wm.updateViewLayout(cover, lp);
                    return true;
                case MotionEvent.ACTION_UP:
                    if (!moved && !resizing) {
                        peeking = !peeking;
                        cover.setBackgroundColor(peeking ? CLEAR : SOLID);
                    }
                    return true;
            }
            return false;
        }
    }

    private TextView button(String label) {
        TextView t = new TextView(this);
        t.setText(label);
        t.setTextSize(20);
        t.setTextColor(Color.WHITE);
        t.setBackgroundColor(Color.rgb(96, 125, 139));
        t.setGravity(Gravity.CENTER);
        return t;
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }

    @Override
    public void onDestroy() {
        if (cover != null) wm.removeView(cover);
        super.onDestroy();
    }
}
