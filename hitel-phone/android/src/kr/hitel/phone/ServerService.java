package kr.hitel.phone;

import android.app.Notification;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.net.wifi.WifiManager;
import android.os.Build;
import android.os.IBinder;
import android.os.PowerManager;
import android.system.Os;
import android.util.Log;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.util.Map;

/** 폰을 서버로 만드는 부분. 기존 Node 서버는 이 프로세스 안에서, Pion 엔진은 자식 프로세스로 돈다. */
public class ServerService extends Service {
    private static final String TAG = "hitel";
    private static final String CHANNEL = "server";
    private boolean started;
    private volatile Process engine;
    private PowerManager.WakeLock wake;
    private WifiManager.WifiLock wifi;

    @Override public IBinder onBind(Intent i) { return null; }

    @Override public int onStartCommand(Intent intent, int flags, int id) {
        startForeground(1, notification());
        if (!started) {
            started = true;
            hold();
            new Thread(new Runnable() { public void run() { launch(); } }, "launch").start();
        }
        return START_STICKY;
    }

    private void hold() {
        PowerManager pm = (PowerManager) getSystemService(Context.POWER_SERVICE);
        wake = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "hitel:server");
        wake.acquire();
        WifiManager wm = (WifiManager) getApplicationContext().getSystemService(Context.WIFI_SERVICE);
        wifi = wm.createWifiLock(WifiManager.WIFI_MODE_FULL_HIGH_PERF, "hitel:server");
        wifi.acquire();
    }

    private void launch() {
        try {
            for (String n : new String[] {"app", "native", "node", "engine"}) Store.rotate(this, n);
            Store.append(this, "app", new java.util.Date() + " 시작");
            String[] ports = freePorts();
            String enginePort = ports[0], nodePort = ports[1];
            String engineSecret = Store.random(), loginKey = Store.random();
            copyAsset("server.js");
            File script = copyAsset("boot.js");

            ProcessBuilder pb = new ProcessBuilder(getApplicationInfo().nativeLibraryDir + "/libhitelengine.so");
            Map<String, String> e = pb.environment();
            e.put("ENGINE_PORT", enginePort);
            e.put("ENGINE_SECRET", engineSecret);
            e.put("PORT", nodePort);
            e.put("TEST_LOGIN_KEY", loginKey);
            e.put("HITEL_PHONE_SECRET", Store.secret(this, "phone"));
            e.put("HITEL_RELAY_URL", Store.relay(this));
            e.put("HITEL_DATA_DIR", getFilesDir().getPath());
            e.put("HITEL_EXIT_WITH_PARENT", "1");
            pb.redirectErrorStream(true);
            engine = pb.start();
            new Thread(new Runnable() { public void run() { watchEngine(); } }, "engine").start();

            String[][] env = {
                {"NODE_ENV", "production"}, {"HOST", "127.0.0.1"}, {"PORT", nodePort},
                {"ENGINE_PORT", enginePort}, {"ENGINE_SECRET", engineSecret},
                {"JWT_SECRET", Store.secret(this, "jwt")}, {"CORS_ORIGINS", "http://127.0.0.1"},
                {"TEST_LOGIN_ENABLED", "true"}, {"TEST_LOGIN_KEY", loginKey},
                {"MEDIASOUP_ANNOUNCED_ADDRESS", "127.0.0.1"}, {"MEDIASOUP_WORKERS", "1"},
                {"HOME", getFilesDir().getPath()}, {"TMPDIR", getCacheDir().getPath()}, {"NO_COLOR", "1"},
                {"HITEL_NODE_LOG", Store.log(this, "node").getPath()},
            };
            for (String[] kv : env) Os.setenv(kv[0], kv[1], true);
            final String[] args = {"node", "--max-old-space-size=256", script.getPath()};
            // Node 본체가 표준 오류로 내는 메시지까지 기록에 남긴다.
            FileOutputStream err = new FileOutputStream(Store.log(this, "native"), true);
            Os.dup2(err.getFD(), 1);
            Os.dup2(err.getFD(), 2);
            new Thread(null, new Runnable() { public void run() {
                String why;
                try { why = "기존 서버가 종료되었습니다 (" + NodeBridge.start(args) + ")"; }
                catch (Throwable t) { why = "기존 서버를 시작하지 못했습니다: " + t; }
                fail(why);
            } }, "node", 8 * 1024 * 1024).start();
        } catch (Throwable t) {
            Log.e(TAG, "launch", t);
            fail(String.valueOf(t));
        }
    }

    private void watchEngine() {
        try {
            BufferedReader r = new BufferedReader(new InputStreamReader(engine.getInputStream(), "UTF-8"));
            String line, last = "";
            while ((line = r.readLine()) != null) {
                if (line.startsWith("STATUS ")) Store.writeStatus(this, line.substring(7));
                else { last = line; Log.i(TAG, line); Store.append(this, "engine", line); }
            }
            int code = engine.waitFor();
            fail("영상 엔진이 종료되었습니다 (" + code + "). " + last);
        } catch (Exception e) {
            fail("영상 엔진 오류: " + e);
        }
    }

    /** 한 쪽이 죽으면 이유를 남기고 프로세스를 통째로 다시 시작한다(START_STICKY). */
    private void fail(String why) {
        Log.e(TAG, why);
        Store.append(this, "app", new java.util.Date() + " " + why);
        try { Store.writeStatus(this, new org.json.JSONObject().put("error", why).toString()); } catch (Exception ignored) { }
        try { Thread.sleep(3000); } catch (InterruptedException ignored) { }
        die();
    }

    private void die() {
        Process p = engine;
        if (p != null) p.destroy();
        android.os.Process.killProcess(android.os.Process.myPid());
    }

    @Override public void onDestroy() {
        Store.statusFile(this).delete();
        if (wake != null) wake.release();
        if (wifi != null) wifi.release();
        stopForeground(true);
        super.onDestroy();
        // Node 는 한 프로세스에서 한 번만 시작할 수 있으므로 프로세스를 끝낸다.
        die();
    }

    private static String[] freePorts() throws Exception {
        InetAddress lo = InetAddress.getByName("127.0.0.1");
        ServerSocket a = new ServerSocket(0, 1, lo), b = new ServerSocket(0, 1, lo); // 같이 열어 두어 서로 다른 번호를 받는다
        try { return new String[] {String.valueOf(a.getLocalPort()), String.valueOf(b.getLocalPort())}; } finally { a.close(); b.close(); }
    }

    private File copyAsset(String name) throws Exception {
        File f = new File(getFilesDir(), name);
        InputStream in = getAssets().open(name);
        try {
            FileOutputStream out = new FileOutputStream(f);
            try { byte[] b = new byte[65536]; int n; while ((n = in.read(b)) > 0) out.write(b, 0, n); } finally { out.close(); }
        } finally { in.close(); }
        return f;
    }

    private Notification notification() {
        int flags = PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE;
        PendingIntent open = PendingIntent.getActivity(this, 0, new Intent(this, MainActivity.class), flags);
        Notification.Builder b = new Notification.Builder(this)
            .setContentTitle("하이텔 방 서버 실행 중").setContentText("이 폰이 영상 대화방 서버로 동작하고 있습니다.")
            .setSmallIcon(R.drawable.ic_stat).setContentIntent(open).setOngoing(true);
        if (Build.VERSION.SDK_INT >= 26) {
            try { // 알림 채널은 API 26 부터라 리플렉션으로 부른다
                Class<?> ch = Class.forName("android.app.NotificationChannel");
                Object c = ch.getConstructor(String.class, CharSequence.class, int.class).newInstance(CHANNEL, "서버 상태", 2);
                NotificationManager.class.getMethod("createNotificationChannel", ch).invoke(getSystemService(NOTIFICATION_SERVICE), c);
                Notification.Builder.class.getMethod("setChannelId", String.class).invoke(b, CHANNEL);
            } catch (Exception e) { Log.e(TAG, "channel", e); }
        }
        return b.build();
    }
}
