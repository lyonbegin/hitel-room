package kr.hitel.phone;

import android.content.Context;
import android.content.SharedPreferences;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.security.SecureRandom;
import org.json.JSONObject;

/** 설정값과, 서버 프로세스가 화면에 알려 주는 상태 파일. */
final class Store {
    static final String DEFAULT_RELAY = "https://hitel-relay-production.up.railway.app";

    static SharedPreferences prefs(Context c) { return c.getSharedPreferences("hitel", Context.MODE_PRIVATE); }

    static String relay(Context c) { return prefs(c).getString("relay", DEFAULT_RELAY); }

    /** 처음 한 번 만들고 계속 쓰는 비밀값. phone 값이 바뀌면 접속 주소도 바뀐다. */
    static String secret(Context c, String name) {
        String v = prefs(c).getString(name, null);
        if (v == null) {
            v = random();
            prefs(c).edit().putString(name, v).commit();
        }
        return v;
    }

    static String random() {
        byte[] b = new byte[32];
        new SecureRandom().nextBytes(b);
        StringBuilder s = new StringBuilder();
        for (byte x : b) s.append(String.format("%02x", x & 0xff));
        return s.toString();
    }

    static File log(Context c, String name) { return new File(c.getFilesDir(), name + ".log"); }

    /** 새로 켤 때 지난번 기록을 한 벌 남긴다. */
    static void rotate(Context c, String name) {
        File f = log(c, name), old = new File(c.getFilesDir(), name + ".old");
        old.delete();
        f.renameTo(old);
    }

    static synchronized void append(Context c, String name, String line) {
        File f = log(c, name);
        if (f.length() > 400000) return;
        try {
            FileOutputStream o = new FileOutputStream(f, true);
            try { o.write((line + "\n").getBytes("UTF-8")); } finally { o.close(); }
        } catch (IOException ignored) { }
    }

    static String tail(File f, int max) {
        if (!f.exists()) return "(없음)\n";
        try {
            java.io.RandomAccessFile r = new java.io.RandomAccessFile(f, "r");
            try {
                int n = (int) Math.min(max, r.length());
                r.seek(r.length() - n);
                byte[] b = new byte[n];
                r.readFully(b);
                return new String(b, "UTF-8") + "\n";
            } finally { r.close(); }
        } catch (IOException e) { return e + "\n"; }
    }

    static String report(Context c) {
        StringBuilder s = new StringBuilder("하이텔 방 서버 1.6 기록\n");
        s.append(android.os.Build.MANUFACTURER).append(' ').append(android.os.Build.MODEL).append(" / Android ")
            .append(android.os.Build.VERSION.RELEASE).append(" (").append(android.os.Build.VERSION.SDK_INT).append(") / ")
            .append(java.util.Arrays.toString(android.os.Build.SUPPORTED_ABIS)).append('\n');
        try { s.append("page ").append(android.system.Os.sysconf(android.system.OsConstants._SC_PAGESIZE)).append('\n'); } catch (Throwable ignored) { }
        if (android.os.Build.VERSION.SDK_INT >= 30) {
            try { // 안드로이드가 기록한 종료 이유
                Object am = c.getSystemService(Context.ACTIVITY_SERVICE);
                java.util.List<?> l = (java.util.List<?>) am.getClass().getMethod("getHistoricalProcessExitReasons", String.class, int.class, int.class).invoke(am, null, 0, 6);
                for (Object o : l) s.append("종료: ").append(o).append('\n');
            } catch (Throwable t) { s.append("종료 이유 조회 실패 ").append(t).append('\n'); }
        }
        for (String n : new String[] {"app", "native", "node", "engine"}) {
            s.append("\n== ").append(n).append(" (이번)\n").append(tail(log(c, n), 5000));
            s.append("== ").append(n).append(" (지난번)\n").append(tail(new File(c.getFilesDir(), n + ".old"), 5000));
        }
        return s.toString();
    }

    static File statusFile(Context c) { return new File(c.getFilesDir(), "status.json"); }

    static void writeStatus(Context c, String json) {
        File tmp = new File(c.getFilesDir(), "status.tmp");
        try {
            FileOutputStream o = new FileOutputStream(tmp);
            try { o.write(json.getBytes("UTF-8")); } finally { o.close(); }
            tmp.renameTo(statusFile(c));
        } catch (IOException ignored) { }
    }

    /** 최근 10초 안에 갱신된 상태만 돌려준다. 없으면 서버가 꺼진 것이다. */
    static JSONObject readStatus(Context c) {
        File f = statusFile(c);
        if (!f.exists() || System.currentTimeMillis() - f.lastModified() > 10000) return null;
        try {
            byte[] b = new byte[(int) f.length()];
            FileInputStream i = new FileInputStream(f);
            try { int n = 0; while (n < b.length) { int r = i.read(b, n, b.length - n); if (r < 0) break; n += r; } } finally { i.close(); }
            return new JSONObject(new String(b, "UTF-8"));
        } catch (Exception e) { return null; }
    }
}
