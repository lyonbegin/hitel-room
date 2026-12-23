package kr.hitel.phone;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.PowerManager;
import android.provider.Settings;
import android.text.InputType;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import org.json.JSONObject;

public class MainActivity extends Activity {
    private final Handler handler = new Handler();
    private EditText relay;
    private Button power, copy, share, open, battery;
    private TextView state, detail, link;
    private boolean running;
    private long pendingUntil;

    private final Runnable tick = new Runnable() { public void run() { refresh(); handler.postDelayed(this, 1000); } };

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout v = new LinearLayout(this);
        v.setOrientation(LinearLayout.VERTICAL);
        int pad = dp(20);
        v.setPadding(pad, dp(28), pad, pad);
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(Color.rgb(245, 246, 251));
        scroll.addView(v);

        v.addView(text("하이텔 방 서버", 24, true));
        state = text("", 18, true);
        v.addView(state);
        detail = text("", 15, false);
        v.addView(detail);

        v.addView(text("연결 서버(Railway) 주소", 14, true));
        relay = new EditText(this);
        relay.setHint("https://내앱.up.railway.app");
        relay.setSingleLine(true);
        relay.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI);
        relay.setText(Store.relay(this));
        v.addView(relay);
        power = button("서버 켜기", new View.OnClickListener() { public void onClick(View x) { toggle(); } });
        v.addView(power);

        v.addView(text("접속 주소", 14, true));
        link = text("서버를 켜면 여기에 주소가 나옵니다.", 16, false);
        link.setTextIsSelectable(true);
        v.addView(link);
        copy = button("주소 복사", new View.OnClickListener() { public void onClick(View x) {
            ((ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE)).setPrimaryClip(ClipData.newPlainText("주소", link.getText()));
            toast("복사했습니다.");
        } });
        share = button("주소 보내기", new View.OnClickListener() { public void onClick(View x) {
            startActivity(Intent.createChooser(new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, link.getText().toString()), "주소 보내기"));
        } });
        open = button("이 폰의 브라우저로 열기", new View.OnClickListener() { public void onClick(View x) {
            try { startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(link.getText().toString()))); } catch (Exception e) { toast("브라우저를 열 수 없습니다."); }
        } });
        v.addView(copy); v.addView(share); v.addView(open);
        battery = button("화면이 꺼져도 계속 실행하도록 허용", new View.OnClickListener() { public void onClick(View x) {
            try { startActivity(new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:" + getPackageName()))); }
            catch (Exception e) { startActivity(new Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)); }
        } });
        v.addView(battery);
        v.addView(button("문제 기록 복사", new View.OnClickListener() { public void onClick(View x) {
            ((ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE)).setPrimaryClip(ClipData.newPlainText("기록", Store.report(MainActivity.this)));
            toast("기록을 복사했습니다. 붙여넣어 보내 주세요.");
        } }));
        v.addView(button("문제 기록 보내기", new View.OnClickListener() { public void onClick(View x) {
            startActivity(Intent.createChooser(new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, Store.report(MainActivity.this)), "문제 기록 보내기"));
        } }));
        setContentView(scroll);
    }

    @Override protected void onResume() { super.onResume(); handler.post(tick); }
    @Override protected void onPause() { handler.removeCallbacks(tick); super.onPause(); }

    private void toggle() {
        Intent i = new Intent(this, ServerService.class);
        if (running) {
            stopService(i);
            Store.prefs(this).edit().putBoolean("on", false).commit();
            pendingUntil = 0;
            Store.statusFile(this).delete();
            refresh();
            return;
        }
        String url = relay.getText().toString().trim().replaceAll("/+$", "");
        if (url.isEmpty()) { toast("연결 서버 주소를 입력해 주세요."); return; }
        if (!url.contains("://")) url = "https://" + url;
        Uri u = Uri.parse(url);
        if (!"https".equals(u.getScheme()) || u.getHost() == null) { toast("https:// 로 시작하는 주소를 입력해 주세요."); return; }
        relay.setText(url);
        Store.prefs(this).edit().putString("relay", url).putBoolean("on", true).commit();
        Store.statusFile(this).delete();
        pendingUntil = System.currentTimeMillis() + 20000;
        try {
            if (Build.VERSION.SDK_INT >= 26) Context.class.getMethod("startForegroundService", Intent.class).invoke(this, i);
            else startService(i);
        } catch (Exception e) { toast("서버를 시작하지 못했습니다: " + e.getMessage()); pendingUntil = 0; }
        refresh();
    }

    private void refresh() {
        JSONObject s = Store.readStatus(this);
        boolean pending = s == null && System.currentTimeMillis() < pendingUntil;
        running = s != null || pending;
        power.setText(running ? "서버 끄기" : "서버 켜기");
        relay.setEnabled(!running);
        boolean ready = false;
        if (pending) set("켜는 중입니다", "처음 켤 때는 조금 더 걸립니다.", Color.rgb(150, 95, 0));
        else if (s == null && Store.prefs(this).getBoolean("on", false)) set("서버가 멈췄습니다", "아래 '문제 기록 복사'를 눌러 내용을 보내 주세요.", Color.rgb(180, 35, 40));
        else if (s == null) set("꺼져 있습니다", "", Color.rgb(86, 96, 127));
        else if (s.has("error")) set("문제가 생겨 다시 시작합니다", s.optString("error"), Color.rgb(180, 35, 40));
        else {
            boolean node = "ok".equals(s.optString("node")), up = "connected".equals(s.optString("relay"));
            ready = node && up;
            if (ready && !s.optString("warn").isEmpty()) set("켜졌지만 접속을 받지 못합니다", s.optString("warn"), Color.rgb(180, 35, 40));
            else if (ready) set("접속을 받고 있습니다", "연결된 브라우저 " + s.optInt("peers") + "개", Color.rgb(20, 120, 70));
            else set("준비 중입니다", !node ? "폰 안의 서버를 시작하고 있습니다." : "연결 서버에 접속하고 있습니다. 계속되면 주소와 인터넷 연결을 확인해 주세요.", Color.rgb(150, 95, 0));
            link.setText(s.optString("url"));
        }
        if (s == null) link.setText("서버를 켜면 여기에 주소가 나옵니다.");
        copy.setEnabled(ready); share.setEnabled(ready); open.setEnabled(ready);
        PowerManager pm = (PowerManager) getSystemService(POWER_SERVICE);
        battery.setVisibility(pm.isIgnoringBatteryOptimizations(getPackageName()) ? View.GONE : View.VISIBLE);
    }

    private void set(String title, String msg, int color) {
        state.setText(title); state.setTextColor(color);
        detail.setText(msg); detail.setVisibility(msg.isEmpty() ? View.GONE : View.VISIBLE);
    }

    private TextView text(String s, int sp, boolean bold) {
        TextView t = new TextView(this);
        t.setText(s); t.setTextSize(sp); t.setTextColor(Color.rgb(29, 36, 64));
        if (bold) t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setPadding(0, dp(10), 0, dp(4));
        return t;
    }

    private Button button(String s, View.OnClickListener l) {
        Button b = new Button(this);
        b.setText(s); b.setAllCaps(false); b.setTextSize(16); b.setMinHeight(dp(52)); b.setOnClickListener(l);
        return b;
    }

    private int dp(int v) { return Math.round(v * getResources().getDisplayMetrics().density); }
    private void toast(String s) { Toast.makeText(this, s, Toast.LENGTH_LONG).show(); }
}
