package com.tzx;

import android.app.Activity;
import android.app.ActivityManager;
import android.app.AppOpsManager;
import android.app.NotificationManager;
import android.app.usage.UsageEvents;
import android.app.usage.UsageStatsManager;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.content.pm.ActivityInfo;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.RadialGradient;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.media.AudioFormat;
import android.media.AudioManager;
import android.media.AudioTrack;
import android.net.Uri;
import android.os.BatteryManager;
import android.os.Build;
import android.os.Environment;
import android.os.PowerManager;
import android.os.Process;
import android.os.StatFs;
import android.os.SystemClock;
import android.provider.Settings;
import android.util.DisplayMetrics;
import android.view.Display;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.Toast;

import java.io.BufferedReader;
import java.io.FileReader;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;
import java.util.Random;

/** TZX SPACE. Pakai: setContentView(new TZXSpace(this)). */
public class TZXSpace extends View {

    private static final String[] PKG = {"com.dts.freefireth", "com.dts.freefiremax"};
    private static final String[] NAMA = {"FREE FIRE", "FREE FIRE MAX"};
    private static final String SALURAN = "https://whatsapp.com/channel/0029VbEcUxH3AzNNzKivMf2i";

    private static final int HITAM = 0xFF07020F, PANEL = 0xE0120E1C, GARIS = 0x99B026FF,
            PUTIH = 0xFFF2F2F5, ABU = 0xFFBFA3DA;
    private static int UNGU = 0xFFC878FF, DARAH = 0xFFA040FF, CYAN = 0xFFE0B0FF;
    /** Tema tunggal: ungu seperti warna panel TZX (tanpa ganti tema). */
    private static final int[][] TEMA = {
            {0xFFC878FF, 0xFFA040FF, 0xFFE0B0FF}};

    private static final String[] NAV = {"BERANDA", "CROSSHAIR", "CEK", "MONITOR", "ALAT"};
    /** Tab yang tampil di navigasi (CROSSHAIR dan MONITOR sudah ada di TZX Panel). */
    private static final int[] NAV_AKTIF = {};   // tanpa bottom nav: hanya BERANDA
    private static final String[] ALAT = {"JARINGAN", "SENSI", "STATISTIK", "SENTUH", "PERANGKAT", "SALURAN"};
    private static final String[] SENSI = {"Umum", "Red Dot", "Scope 2x", "Scope 4x", "Sniper", "Free Look"};
    private static final String[] BENTUK = {"Titik", "Plus", "Lingkaran", "Plus + Titik"};
    private static final int[] WARNA_CROSS = {0xFF00FF66, 0xFFFF1744, 0xFF00F0FF, 0xFFFFEA00, 0xFFFFFFFF, 0xFFD58CFF};
    private static final String[] MON_NAMA = {"Ping", "Suhu baterai", "RAM terpakai", "Clock CPU", "Arus baterai",
            "Pengingat 1 jam"};
    private static final String[] MON_KUNCI = {"mPing", "mSuhu", "mRam", "mCpu", "mArus", "mIstirahat"};

    private static Crosshair cross;
    private static Hud hud;

    private final Activity activity;
    private final SharedPreferences prefs;
    private final NotificationManager notif;
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG
            | Paint.SUBPIXEL_TEXT_FLAG | Paint.LINEAR_TEXT_FLAG);
    private final Typeface tebal = Typeface.create("sans-serif-condensed", Typeface.BOLD_ITALIC);
    private final SimpleDateFormat jam = new SimpleDateFormat("HH:mm", Locale.US);
    private final Bunyi bunyi = new Bunyi();
    private final float[][] bara = acakBara();
    private final Path heks = new Path();

    private final Drawable[] ikon = new Drawable[2];
    private final boolean[] terpasang = new boolean[2];
    private int tab, sub, pilih;
    private float simpanBebas;
    private boolean dicas, hemat;
    private float geser, turunX, turunY, awalGeser;
    private boolean diseret, geserCross;
    private long mulaiTab;

    private static final float REL = 0, GESER_Y = 5;   // tanpa bar navigasi, offset isi
    private float u = 1, W = 166, penuh = 180;
    private int ping = -1, baterai, voltase, sehat;
    private boolean sedangPing, sedangTes;
    private float suhu, ramBebas;
    private int ramPersen;
    private float cpuGhz = -1, arusMa;
    private final ArrayList<Integer> riwayat = new ArrayList<Integer>();
    private final ArrayList<Integer> grafikPing = new ArrayList<Integer>();
    private final long[] mainHariIni = new long[2], mainKemarin = new long[2];
    private final float[] jariX = new float[10], jariY = new float[10];
    private int jumlahJari, maksJari;

    private long mulaiBuka;
    private static final long LAMA_BUKA = 2400;
    private int gameDibuka;
    private Intent niatBuka;
    private long sesiMulai;
    private boolean ffPernahDepan, ffDepan, sesiAktif, overlayTampil;
    private long cekRecents;
    /** Penjaga overlay hidup di luar view, jadi tetap jalan walau TZX SPACE sudah ditutup dari layar. */
    private static final android.os.Handler jaga = new android.os.Handler(android.os.Looper.getMainLooper());
    private final Runnable jagaFF = new Runnable() {
        @Override
        public void run() {
            if (!sesiAktif || TzxService.sudahBersih()) return;
            long kini = System.currentTimeMillis();
            // FF di-swipe dari recent apps: sesi berakhir, panel ikut hilang
            if (overlayTampil && kini - sesiMulai > 8000 && kini - cekRecents > 2000) {
                cekRecents = kini;
                String recents = TZXPanel.shizukuOutput("dumpsys activity recents");
                if (recents != null && !recents.contains(PKG[0]) && !recents.contains(PKG[1])) {
                    sesiAktif = false;
                    cabutSemua();
                    jaga.postDelayed(this, 1000);
                    return;
                }
            }
            if (!diTZX && izinStatistik()) {
                boolean depan = ffSedangDepan(kini);
                if (depan) ffPernahDepan = true;
                if (depan && !overlayTampil) pasangSemua();
                else if (!depan && overlayTampil && (ffPernahDepan || kini - sesiMulai > 20000)) cabutSemua();
            }
            jaga.postDelayed(this, 1000);
        }
    };

    /** Overlay muncul lagi saat FF di depan, selama sesi belum dihapus dari daftar aplikasi. */
    private void pasangSemua() {
        if (overlayTampil) return;
        overlayTampil = true;
        if (bolehMelayang()) {
    TZXPanel.pasang(this, activity.getApplicationContext(), prefs, UNGU, DARAH);
}
        TzxService.segar(activity, false);
    }

    private void cabutSemua() {
        overlayTampil = false;
        TZXPanel.lepas();
        lepasHud();
        lepasCross();
        TzxService.segar(activity, true);
    }

    /** Yang dihitung: app terakhir yang pindah ke depan. Overlay hanya tampil kalau itu FF, selain itu disembunyikan. */
    private boolean ffSedangDepan(long kini) {
        UsageStatsManager um = (UsageStatsManager) activity.getSystemService("usagestats");
        if (um == null) return ffDepan;
        UsageEvents ev = um.queryEvents(kini - 180000, kini);
        UsageEvents.Event e = new UsageEvents.Event();
        String depanPkg = null;
        while (ev != null && ev.hasNextEvent()) {
            ev.getNextEvent(e);
            int t = e.getEventType();
            if (t != 1 && t != 2) continue;             // 1 = pindah ke depan, 2 = pindah ke belakang
            if (t == 1) depanPkg = e.getPackageName();
            else if (depanPkg != null && depanPkg.equals(e.getPackageName())) depanPkg = null;
        }
        if (depanPkg != null) ffDepan = depanPkg.equals(PKG[0]) || depanPkg.equals(PKG[1]);
        return ffDepan;
    }

    private boolean diTZX = true;   // true = TZX SPACE di depan, overlay tidak boleh muncul

    private final Runnable luncurkan = new Runnable() {
        @Override
        public void run() {
            if (niatBuka == null) return;
            Intent in = niatBuka;
            niatBuka = null;
            try {
                siapkanSesi();
                activity.startActivity(in);
                activity.overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
                postDelayed(pulihkan, 2500);
            } catch (Exception e) {
                akhiriSesi();
                mulaiBuka = 0;
                pesan("Game tidak bisa dibuka");
            }
        }
    };

    private final Runnable pulihkan = new Runnable() {
        @Override
        public void run() {
            mulaiBuka = 0;
            invalidate();
        }
    };

    private final Runnable tik = new Runnable() {
        @Override
        public void run() {
            bacaStat();
            cekPing();
            invalidate();
            postDelayed(this, 3000);
        }
    };

    public TZXSpace(Activity a) {
        super(a);
        activity = a;
        prefs = a.getSharedPreferences("tzxspace", Context.MODE_PRIVATE);
        notif = (NotificationManager) a.getSystemService(Context.NOTIFICATION_SERVICE);
        rapikanData();
        bunyi.aktif = prefs.getBoolean("sound", true);
        terapkanTema();
        pilih = prefs.getInt("pilih", 0) == 1 ? 1 : 0;
        geser = pilih;
        a.setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE);
    }

    /** Setelan dari versi lama bisa beda tipe (bikin crash saat dibaca): perbaiki sekali saat dibuka. */
    private void rapikanData() {
        SharedPreferences.Editor ed = prefs.edit();
        for (java.util.Map.Entry<String, ?> e : prefs.getAll().entrySet()) {
            String k = e.getKey();
            Object v = e.getValue();
            if (k.matches("c(Bentuk|Warna|Ukuran|X|Y)|hudX|hudY|monX|monY|tacX|tacY|gaya|pilih|rekor|tema|sensi\\d")) {
                if (!(v instanceof Integer)) {
                    if (v instanceof Number) ed.putInt(k, ((Number) v).intValue());
                    else ed.remove(k);
                } else {
                    int n = (Integer) v;
                    if (k.equals("cBentuk") && (n < 0 || n >= BENTUK.length)) ed.remove(k);
                    else if (k.equals("cWarna") && (n < 0 || n >= WARNA_CROSS.length)) ed.remove(k);
                    else if (k.equals("cUkuran") && (n < 3 || n > 30)) ed.remove(k);
                    else if (k.equals("tema") && n < 0) ed.remove(k);
                }
            } else if (k.matches("hud|cross|panel|sudahTanya|tacKanan|sound|fokusMain|fokusKami|mPing|mSuhu|mRam|mCpu|mArus|mIstirahat")) {
                if (!(v instanceof Boolean)) ed.remove(k);
            }
        }
        ed.commit();
    }

    // ================= SIKLUS =================
    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        segarkan();
    }

    @Override
    protected void onDetachedFromWindow() {
        removeCallbacks(tik);
        removeCallbacks(luncurkan);
        removeCallbacks(pulihkan);
        diTZX = false;   // TZX SPACE tidak lagi di depan
        bunyi.lepas();
        super.onDetachedFromWindow();
    }

    @Override
    public void onWindowFocusChanged(boolean fokus) {
        super.onWindowFocusChanged(fokus);
        if (fokus) segarkan();
        else {
            removeCallbacks(tik);
            removeCallbacks(luncurkan);
        }
    }

    private void segarkan() {
        diTZX = true;
        removeCallbacks(luncurkan);
        removeCallbacks(pulihkan);
        niatBuka = null;
        mulaiBuka = 0;
        akhiriSesi();
        activity.getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
                | WindowManager.LayoutParams.FLAG_FULLSCREEN);
        setSystemUiVisibility(View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                | View.SYSTEM_UI_FLAG_FULLSCREEN
                | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);
        for (int i = 0; i < 2; i++) {
            terpasang[i] = activity.getPackageManager().getLaunchIntentForPackage(PKG[i]) != null;
            ikon[i] = activity.getPackageManager().getDefaultActivityIcon();
            if (terpasang[i]) {
                try {
                    ikon[i] = activity.getPackageManager().getApplicationIcon(PKG[i]);
                } catch (Exception e) {
                    terpasang[i] = false;
                }
            }
        }
        jumlahJari = 0;
        if (tab == 4 && sub == 2) bacaStatistik();
        removeCallbacks(tik);
        post(tik);
    }

    @Override
    protected void onSizeChanged(int w, int h, int ow, int oh) {
        u = Math.min(h / 100f, w / 178f);
        penuh = w / u;
        W = penuh - REL;
        heks.reset();
        float r = 5f, lebar = r * 1.732f;
        int baris = 0;
        for (float y = 0; y < h / u + r; y += r * 1.5f) {
            for (float x = baris % 2 * lebar / 2; x < penuh + lebar; x += lebar) {
                heks.addPath(segiEnam(x, y, r, 30));
            }
            baris++;
        }
    }

    private static float[][] acakBara() {
        float[][] b = new float[36][3];
        Random r = new Random(7);
        for (float[] x : b) {
            x[0] = r.nextFloat();
            x[1] = r.nextFloat();
            x[2] = r.nextFloat();
        }
        return b;
    }

    private float offY() {
        return tab == 0 ? 0 : GESER_Y;
    }

    private float tinggi() {
        return getHeight() / u;
    }

    private void terapkanTema() {
        int[] t = TEMA[prefs.getInt("tema", 0) % TEMA.length];
        UNGU = t[0];
        DARAH = t[1];
        CYAN = t[2];
    }

    private void pesan(String s) {
        Toast.makeText(activity, s, Toast.LENGTH_SHORT).show();
    }

    // ================= DATA NYATA =================
    private void bacaStat() {
        Intent b = activity.registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        if (b != null) {
            int sk = b.getIntExtra(BatteryManager.EXTRA_SCALE, 100);
            if (sk > 0) baterai = b.getIntExtra(BatteryManager.EXTRA_LEVEL, 0) * 100 / sk;
            suhu = b.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) / 10f;
            voltase = b.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 0);
            sehat = b.getIntExtra(BatteryManager.EXTRA_HEALTH, 0);
        }
        ActivityManager am = (ActivityManager) activity.getSystemService(Context.ACTIVITY_SERVICE);
        ActivityManager.MemoryInfo m = new ActivityManager.MemoryInfo();
        am.getMemoryInfo(m);
        ramBebas = m.availMem / 1073741824f;
        simpanBebas = new StatFs(Environment.getDataDirectory().getPath()).getAvailableBytes() / 1073741824f;
        dicas = b != null && b.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) != 0;
        PowerManager pm = (PowerManager) activity.getSystemService(Context.POWER_SERVICE);
        hemat = Build.VERSION.SDK_INT >= 21 && pm.isPowerSaveMode();
        cpuGhz = Hud.clockCpu();
        arusMa = Hud.arus(activity);
        if (m.totalMem > 0) ramPersen = (int) (100 - m.availMem * 100 / m.totalMem);
    }

    static int ukurPing() {
        String[] tujuan = {"1.1.1.1", "8.8.8.8", "142.250.4.100"};   // cadangan kalau satu tujuan diblokir
        for (String t : tujuan) {
            Socket s = new Socket();
            try {
                long awal = SystemClock.elapsedRealtime();
                s.connect(new InetSocketAddress(t, 443), 2500);
                return (int) (SystemClock.elapsedRealtime() - awal);
            } catch (Exception e) {
                // coba tujuan berikutnya
            } finally {
                try {
                    s.close();
                } catch (Exception ignored) {
                }
            }
        }
        return -1;
    }

    private void cekPing() {
        if (sedangPing) return;
        sedangPing = true;
        new Thread(new Runnable() {
            @Override
            public void run() {
                final int nilai = ukurPing();
                post(new Runnable() {
                    @Override
                    public void run() {
                        ping = nilai;
                        sedangPing = false;
                        grafikPing.add(nilai);
                        if (grafikPing.size() > 30) grafikPing.remove(0);
                        invalidate();
                    }
                });
            }
        }).start();
    }

    private void tesPing() {
        if (sedangTes) return;
        sedangTes = true;
        riwayat.clear();
        new Thread(new Runnable() {
            @Override
            public void run() {
                for (int i = 0; i < 10; i++) {
                    final int nilai = ukurPing();
                    post(new Runnable() {
                        @Override
                        public void run() {
                            riwayat.add(nilai);
                            if (riwayat.size() >= 10) sedangTes = false;
                            invalidate();
                        }
                    });
                    SystemClock.sleep(300);
                }
            }
        }).start();
    }

    private boolean izinStatistik() {
        if (Build.VERSION.SDK_INT < 21) return false;
        AppOpsManager ops = (AppOpsManager) activity.getSystemService(Context.APP_OPS_SERVICE);
        return ops.checkOpNoThrow("android:get_usage_stats", Process.myUid(),
                activity.getPackageName()) == AppOpsManager.MODE_ALLOWED;
    }

    private long lamaMain(String pkg, long awal, long akhir) {
        UsageStatsManager um = (UsageStatsManager) activity.getSystemService("usagestats");
        UsageEvents ev = um.queryEvents(awal, akhir);
        UsageEvents.Event e = new UsageEvents.Event();
        long mulai = 0, total = 0;
        while (ev != null && ev.hasNextEvent()) {
            ev.getNextEvent(e);
            if (!pkg.equals(e.getPackageName())) continue;
            if (e.getEventType() == 1) {
                if (mulai == 0) mulai = e.getTimeStamp();
            } else if (e.getEventType() == 2 && mulai != 0) {
                total += e.getTimeStamp() - mulai;
                mulai = 0;
            }
        }
        if (mulai != 0) total += akhir - mulai;
        return total;
    }

    private void bacaStatistik() {
        if (!izinStatistik()) return;
        Calendar k = Calendar.getInstance();
        k.set(Calendar.HOUR_OF_DAY, 0);
        k.set(Calendar.MINUTE, 0);
        k.set(Calendar.SECOND, 0);
        k.set(Calendar.MILLISECOND, 0);
        long hariIni = k.getTimeInMillis();
        k.add(Calendar.DAY_OF_MONTH, -1);
        for (int i = 0; i < 2; i++) {
            mainHariIni[i] = lamaMain(PKG[i], hariIni, System.currentTimeMillis());
            mainKemarin[i] = lamaMain(PKG[i], k.getTimeInMillis(), hariIni);
        }
    }

    private static String durasi(long ms) {
        long menit = ms / 60000;
        return (menit / 60) + " jam " + (menit % 60) + " mnt";
    }

    // ================= IZIN & SESI GAME =================
    private void buka(Intent i, String isiPesan) {
        Toast.makeText(activity, isiPesan, Toast.LENGTH_LONG).show();
        try {
            activity.startActivity(i);
        } catch (Exception e) {
            pesan("Menu tidak ada di HP ini");
        }
    }

    private boolean bolehMelayang() {
        return Build.VERSION.SDK_INT >= 23 && Settings.canDrawOverlays(activity);
    }

    private boolean aktif(String kunci) {
        return prefs.getBoolean(kunci, false) && bolehMelayang();
    }

    private void ubahOverlay(String kunci) {
        if (!bolehMelayang()) {
            prefs.edit().putBoolean(kunci, true).apply();
            if (Build.VERSION.SDK_INT >= 23) {
                buka(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                Uri.parse("package:" + activity.getPackageName())),
                        "Izinkan tampil di atas aplikasi lain, lalu kembali");
            }
            return;
        }
        prefs.edit().putBoolean(kunci, !prefs.getBoolean(kunci, false)).apply();
        bunyi.main(Bunyi.TEBAS);
    }

    private void ubahFokusMain() {
        if (Build.VERSION.SDK_INT < 23) return;
        if (!notif.isNotificationPolicyAccessGranted()) {
            buka(new Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS),
                    "Izinkan akses Jangan Ganggu, lalu kembali dan tekan lagi");
            return;
        }
        prefs.edit().putBoolean("fokusMain", !prefs.getBoolean("fokusMain", false)).apply();
        bunyi.main(Bunyi.TEBAS);
    }

    private void siapkanSesi() {
        diTZX = false;
        if (prefs.getBoolean("fokusMain", false) && Build.VERSION.SDK_INT >= 23
                && notif.isNotificationPolicyAccessGranted()
                && notif.getCurrentInterruptionFilter() == NotificationManager.INTERRUPTION_FILTER_ALL) {
            notif.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_PRIORITY);
            prefs.edit().putBoolean("fokusKami", true).apply();
        }
        sesiAktif = true;
        sesiMulai = System.currentTimeMillis();
        ffPernahDepan = false;
        ffDepan = false;
        TZXPanel.tandaLogin();
        pasangSemua();
        jaga.removeCallbacks(jagaFF);
        jaga.postDelayed(jagaFF, 1000);
        Intent svc = new Intent(activity, TzxService.class);
        activity.startService(svc);
    }

    // dipakai tombol di panel TACTICAL ZONE X
    void segarCross() {
        if (aktif("cross") && !diTZX) pasangCross();
        else lepasCross();
    }

    void segarMonitor() {
        if (aktif("hud") && !diTZX) pasangHud();
        else lepasHud();
    }

    boolean monitorTampil() {
        return hud != null && hud.terbuka;
    }

    private void akhiriSesi() {
        cabutSemua();
        if (prefs.getBoolean("fokusKami", false) && Build.VERSION.SDK_INT >= 23
                && notif.isNotificationPolicyAccessGranted()) {
            notif.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_ALL);
            prefs.edit().putBoolean("fokusKami", false).apply();
        }
    }

    private void pasangHud() {
        lepasHud();
        Context app = activity.getApplicationContext();
        WindowManager wm = (WindowManager) app.getSystemService(Context.WINDOW_SERVICE);
        WindowManager.LayoutParams lp = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT, WindowManager.LayoutParams.WRAP_CONTENT,
                Build.VERSION.SDK_INT >= 26 ? 2038 : WindowManager.LayoutParams.TYPE_PHONE,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE, PixelFormat.TRANSLUCENT);
        lp.gravity = Gravity.TOP | Gravity.LEFT;
        DisplayMetrics dm = layarAsli();
        int lebarBar = (int) (Hud.lebarDp(prefs) * dm.density);
        lp.x = prefs.getInt("monX", Math.max(0, (dm.widthPixels - lebarBar) / 2));
        lp.y = prefs.getInt("monY", (int) (4 * dm.density));
        try {
            Hud baru = new Hud(app, wm, lp, prefs);
            wm.addView(baru, lp);
            hud = baru;
        } catch (Exception e) {
            pesan("Monitor tidak bisa ditampilkan");
        }
    }

    private static void lepasHud() {
        if (hud != null) {
            hud.tutup();
            hud = null;
        }
    }

    private void pasangCross() {
        lepasCross();
        Context app = activity.getApplicationContext();
        WindowManager wm = (WindowManager) app.getSystemService(Context.WINDOW_SERVICE);
        float dp = app.getResources().getDisplayMetrics().density;
        int sisi = (int) ((prefs.getInt("cUkuran", 8) * 2 + 8) * dp);
        WindowManager.LayoutParams lp = new WindowManager.LayoutParams(sisi, sisi,
                Build.VERSION.SDK_INT >= 26 ? 2038 : WindowManager.LayoutParams.TYPE_PHONE,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                        | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
                        | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
                        | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                PixelFormat.TRANSLUCENT);
        lp.gravity = Gravity.CENTER;
        lp.x = (int) (prefs.getInt("cX", 0) * dp);
        lp.y = (int) (prefs.getInt("cY", 0) * dp);
        lp.alpha = 0.8f;   // Android 12+ memblokir sentuhan tembus jika lebih pekat
        if (Build.VERSION.SDK_INT >= 28) {
            lp.layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
        }
        try {
            Crosshair baru = new Crosshair(app, prefs.getInt("cBentuk", 3),
                    WARNA_CROSS[prefs.getInt("cWarna", 0)], prefs.getInt("cUkuran", 8));
            wm.addView(baru, lp);
            cross = baru;
        } catch (Exception e) {
            pesan("Crosshair tidak bisa ditampilkan");
        }
    }

    private static void lepasCross() {
        if (cross != null) {
            try {
                ((WindowManager) cross.getContext().getSystemService(Context.WINDOW_SERVICE)).removeView(cross);
            } catch (Exception ignored) {
            }
            cross = null;
        }
    }

    /** Tanda bidik diam di tengah layar, tidak menerima sentuhan. */
    static final class Crosshair extends View {
        private final Paint q = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG | Paint.LINEAR_TEXT_FLAG);
        private final int bentuk, warna;
        private final float ukuran;

        Crosshair(Context c, int bentuk, int warna, float ukuran) {
            super(c);
            this.bentuk = bentuk;
            this.warna = warna;
            this.ukuran = ukuran;
        }

        /** Menggambar di titik (0,0); dipakai juga untuk pratinjau. */
        static void lukis(Canvas c, Paint q, int bentuk, int warna, float r) {
            q.setShader(null);
            for (int lapis = 0; lapis < 2; lapis++) {   // tepi hitam dulu agar jelas
                q.setColor(lapis == 0 ? Color.BLACK : warna);
                float tebal = lapis == 0 ? 3.2f : 1.6f;
                q.setStrokeWidth(tebal);
                q.setStyle(Paint.Style.STROKE);
                if (bentuk == 1 || bentuk == 3) {
                    float celah = r * 0.35f;
                    c.drawLine(-r, 0, -celah, 0, q);
                    c.drawLine(celah, 0, r, 0, q);
                    c.drawLine(0, -r, 0, -celah, q);
                    c.drawLine(0, celah, 0, r, q);
                }
                if (bentuk == 2) c.drawCircle(0, 0, r * 0.8f, q);
                if (bentuk != 1) {
                    q.setStyle(Paint.Style.FILL);
                    c.drawCircle(0, 0, tebal, q);
                }
            }
        }

        @Override
        protected void onDraw(Canvas c) {
            float dp = getResources().getDisplayMetrics().density;
            c.translate(getWidth() / 2f, getHeight() / 2f);
            c.scale(dp, dp);
            lukis(c, q, bentuk, warna, ukuran);
        }
    }

    /** Monitor melayang: panel miring bergaya gaming. Ketuk = kecilkan, tahan = tutup. */
    static final class Hud extends View {
        static final float TINGGI = 26, TAB = 30, SEL = 40;
        private final WindowManager wm;
        private final WindowManager.LayoutParams lp;
        private final SharedPreferences prefs;
        private final Paint q = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG | Paint.LINEAR_TEXT_FLAG);
        private final float[] data = {-1, 0, 0, -1, 0, 0};
        private final float dp;
        private final long awal = SystemClock.elapsedRealtime();
        private boolean kecil, terbuka = true, digeser, sibuk;
        private float sentuhX, sentuhY;
        private int asalX, asalY;

        private final Runnable detak = new Runnable() {
            @Override
            public void run() {
                if (!terbuka) return;
                baca();
                invalidate();
                postDelayed(this, 2000);
            }
        };

        private final Runnable tahan = new Runnable() {
            @Override
            public void run() {
                if (!digeser) {
                    performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
                    tutup();
                }
            }
        };

        Hud(Context c, WindowManager wm, WindowManager.LayoutParams lp, SharedPreferences prefs) {
            super(c);
            this.wm = wm;
            this.lp = lp;
            this.prefs = prefs;
            dp = c.getResources().getDisplayMetrics().density;
            android.util.DisplayMetrics dm = c.getResources().getDisplayMetrics();
            infoLayar = Math.min(dm.widthPixels, dm.heightPixels) + "x" + Math.max(dm.widthPixels, dm.heightPixels);
            infoHz = "" + (int) wm.getDefaultDisplay().getRefreshRate();
            post(detak);
        }

        void tutup() {
            if (!terbuka) return;
            terbuka = false;
            removeCallbacks(detak);
            removeCallbacks(tahan);
            try {
                wm.removeView(this);
            } catch (Exception ignored) {
            }
        }

        /** Clock inti tercepat saat ini (GHz), -1 jika HP tidak mengizinkan dibaca. */
        static float clockCpu() {
            float maks = -1;
            for (int i = 0; i < Runtime.getRuntime().availableProcessors(); i++) {
                try {
                    BufferedReader r = new BufferedReader(new FileReader(
                            "/sys/devices/system/cpu/cpu" + i + "/cpufreq/scaling_cur_freq"));
                    try {
                        maks = Math.max(maks, Float.parseFloat(r.readLine()) / 1000000f);
                    } finally {
                        r.close();
                    }
                } catch (Exception ignored) {
                }
            }
            return maks;
        }

        /** Arus baterai dalam mA (perkiraan; satuan tiap merek bisa berbeda). */
        static float arus(Context c) {
            if (Build.VERSION.SDK_INT < 21) return 0;
            BatteryManager b = (BatteryManager) c.getSystemService(Context.BATTERY_SERVICE);
            long v = Math.abs((long) b.getIntProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW));
            if (v >= Integer.MAX_VALUE) return 0;
            return v > 20000 ? v / 1000f : v;
        }

        private void baca() {
            Intent b = getContext().registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
            if (b != null) {
                int sk = b.getIntExtra(BatteryManager.EXTRA_SCALE, 100);
                if (sk > 0) data[5] = b.getIntExtra(BatteryManager.EXTRA_LEVEL, 0) * 100 / sk;
                data[1] = b.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) / 10f;
            }
            ActivityManager am = (ActivityManager) getContext().getSystemService(Context.ACTIVITY_SERVICE);
            ActivityManager.MemoryInfo m = new ActivityManager.MemoryInfo();
            am.getMemoryInfo(m);
            if (m.totalMem > 0) data[2] = 100 - m.availMem * 100 / m.totalMem;
            ramMb = (m.totalMem - m.availMem) / 1048576L;
            data[3] = clockCpu();
            data[4] = arus(getContext());
            if (sibuk || !prefs.getBoolean("mPing", true)) return;
            sibuk = true;
            new Thread(new Runnable() {
                @Override
                public void run() {
                    final int nilai = ukurPing();
                    post(new Runnable() {
                        @Override
                        public void run() {
                            data[0] = nilai;
                            sibuk = false;
                            invalidate();
                        }
                    });
                }
            }).start();
        }

        static String infoLayar = "--", infoHz = "--";
        static long ramMb;

        static float lebarDp(SharedPreferences pr) {
            int n = 1;   // BAT selalu tampil
            if (pr.getBoolean("mPing", true)) n++;
            if (pr.getBoolean("mSuhu", true)) n++;
            if (pr.getBoolean("mRam", true)) n++;
            if (pr.getBoolean("mCpu", true)) n++;
            if (pr.getBoolean("mArus", true)) n++;
            return TAB + n * SEL + 8;
        }

        static void lukis(Canvas c, Paint q, SharedPreferences pr, float[] d, long detik) {
            float w = lebarDp(pr), h = TINGGI;
            boolean panas = d[1] >= 42;
            boolean lama = pr.getBoolean("mIstirahat", true) && detik >= 3600;
            int aksen = panas || lama ? 0xFFFF2D55 : DARAH;

            Path b = new Path();
            b.moveTo(8, 0);
            b.lineTo(w, 0);
            b.lineTo(w - 8, h);
            b.lineTo(0, h);
            b.close();
            q.setShader(null);
            q.setStyle(Paint.Style.FILL);
            q.setColor(0xD908080C);
            c.drawPath(b, q);
            q.setStyle(Paint.Style.STROKE);
            q.setStrokeWidth(0.8f);
            q.setColor(alfa(aksen, 0.75f));
            c.drawPath(b, q);

            // lidah kiri warna aksen
            Path l = new Path();
            l.moveTo(8, 0);
            l.lineTo(TAB, 0);
            l.lineTo(TAB - 8, h);
            l.lineTo(0, h);
            l.close();
            q.setStyle(Paint.Style.FILL);
            q.setColor(aksen);
            c.drawPath(l, q);
            q.setTypeface(Typeface.create("sans-serif-condensed", Typeface.BOLD_ITALIC));
            q.setTextAlign(Paint.Align.CENTER);
            q.setTextSize(11);
            q.setColor(Color.WHITE);
            c.drawText("TZX", TAB / 2, 17, q);

            float x = TAB - 2;
            if (pr.getBoolean("mPing", true)) {
                int warna = d[0] < 0 ? 0xFF8B8B9A : d[0] >= 180 ? 0xFFFF4D67 : d[0] >= 90 ? 0xFFFFC233 : 0xFF4DFF9A;
                sel(c, q, x, "PING", d[0] < 0 ? "--" : (int) d[0] + "ms", warna, d[0] / 200f, aksen);
                x += SEL;
            }
            if (pr.getBoolean("mSuhu", true)) {
                sel(c, q, x, "TEMP", String.format(Locale.US, "%.0f\u00B0C", d[1]),
                        panas ? 0xFFFF4D67 : Color.WHITE, d[1] / 50f, aksen);
                x += SEL;
            }
            if (pr.getBoolean("mRam", true)) {
                sel(c, q, x, "RAM", (int) d[2] + "%", Color.WHITE, d[2] / 100f, aksen);
                x += SEL;
            }
            if (pr.getBoolean("mCpu", true)) {
                sel(c, q, x, "CPU GHz", d[3] < 0 ? "--" : String.format(Locale.US, "%.2f", d[3]),
                        Color.WHITE, d[3] / 3.3f, aksen);
                x += SEL;
            }
            if (pr.getBoolean("mArus", true)) {
                sel(c, q, x, "mA", "" + (int) d[4], Color.WHITE, d[4] / 2000f, aksen);
                x += SEL;
            }
            sel(c, q, x, lama ? "REHAT!" : "BAT", (int) d[5] + "%",
                    lama ? 0xFFFF4D67 : Color.WHITE, d[5] / 100f, aksen);
            q.setTypeface(Typeface.DEFAULT);
        }

        private static void sel(Canvas c, Paint q, float x, String nama, String nilai, int warna,
                                float isi, int aksen) {
            q.setStyle(Paint.Style.FILL);
            q.setTypeface(Typeface.create("sans-serif-condensed", Typeface.BOLD));
            q.setTextAlign(Paint.Align.CENTER);
            q.setColor(0xFF8B8B9A);
            q.setTextSize(6.5f);
            c.drawText(nama, x + SEL / 2, 8, q);
            q.setColor(warna);
            q.setTextSize(11);
            c.drawText(nilai, x + SEL / 2, 19, q);
            float a = x + 8, z = x + SEL - 8;
            q.setColor(0x30FFFFFF);
            c.drawRect(a, 22, z, 23.5f, q);
            q.setColor(aksen);
            c.drawRect(a, 22, a + (z - a) * Math.max(0, Math.min(1, isi)), 23.5f, q);
        }

        @Override
        protected void onMeasure(int w, int h) {
            float lebar = kecil ? TAB + SEL + 8 : lebarDp(prefs);
            setMeasuredDimension((int) (lebar * dp), (int) (TINGGI * dp));
        }

        @Override
        protected void onDraw(Canvas c) {
            c.save();
            c.scale(dp, dp);
            if (kecil) {
                q.setShader(null);
                q.setStyle(Paint.Style.FILL);
                q.setColor(0xD908080C);
                c.drawRect(0, 0, TAB + SEL, TINGGI, q);
                q.setColor(DARAH);
                c.drawRect(0, 0, 3, TINGGI, q);
                q.setTypeface(Typeface.create("sans-serif-condensed", Typeface.BOLD));
                q.setTextAlign(Paint.Align.CENTER);
                q.setTextSize(11);
                q.setColor(Color.WHITE);
                c.drawText("TZX  " + (data[0] < 0 ? "--" : (int) data[0] + "ms"), (TAB + SEL) / 2, 17, q);
            } else {
                lukis(c, q, prefs, data, (SystemClock.elapsedRealtime() - awal) / 1000);
            }
            c.restore();
        }

        @Override
        public boolean onTouchEvent(MotionEvent e) {
            switch (e.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    sentuhX = e.getRawX();
                    sentuhY = e.getRawY();
                    asalX = lp.x;
                    asalY = lp.y;
                    digeser = false;
                    postDelayed(tahan, 800);
                    break;
                case MotionEvent.ACTION_MOVE:
                    float dx = e.getRawX() - sentuhX, dy = e.getRawY() - sentuhY;
                    if (Math.abs(dx) > 8 * dp || Math.abs(dy) > 8 * dp) digeser = true;
                    if (digeser && terbuka) {
                        removeCallbacks(tahan);
                        lp.x = asalX + (int) dx;
                        lp.y = asalY + (int) dy;
                        wm.updateViewLayout(this, lp);
                    }
                    break;
                case MotionEvent.ACTION_UP:
                    removeCallbacks(tahan);
                    if (digeser) {
                        prefs.edit().putInt("monX", lp.x).putInt("monY", lp.y).apply();
                    } else if (terbuka) {
                        kecil = !kecil;
                        requestLayout();
                        invalidate();
                    }
                    break;
                case MotionEvent.ACTION_CANCEL:
                    removeCallbacks(tahan);
                    break;
            }
            return true;
        }
    }

    // ================= ALAT GAMBAR =================
    private void isi(int warna) {
        p.setShader(null);
        p.setStyle(Paint.Style.FILL);
        p.setColor(warna);
    }

    private void garis(int warna, float t) {
        p.setShader(null);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(t);
        p.setColor(warna);
    }

    private static int alfa(int warna, float a) {
        int v = (int) (255 * Math.max(0, Math.min(1, a)));
        return (v << 24) | (warna & 0xFFFFFF);
    }

    private void tulis(Canvas c, String s, float x, float y, float ukuran, int warna, Paint.Align rata) {
        isi(warna);
        p.setTypeface(tebal);
        p.setTextSize(ukuran);
        p.setTextAlign(rata);
        c.drawText(s, x, y, p);
    }

    private void teks(Canvas c, String s, float x, float y, float ukuran, int warna) {
        tulis(c, s, x, y, ukuran, warna, Paint.Align.CENTER);
    }

    private void kiri(Canvas c, String s, float x, float y, float ukuran, int warna) {
        tulis(c, s, x, y, ukuran, warna, Paint.Align.LEFT);
    }

    private void kanan(Canvas c, String s, float x, float y, float ukuran, int warna) {
        tulis(c, s, x, y, ukuran, warna, Paint.Align.RIGHT);
    }

    private void pendar(Canvas c, float x, float y, float r, int warna, float a) {
        isi(Color.WHITE);
        p.setShader(new RadialGradient(x, y, r, alfa(warna, a), alfa(warna, 0), Shader.TileMode.CLAMP));
        c.drawCircle(x, y, r, p);
        p.setShader(null);
    }

    /** Segi delapan bersudut potong. */
    private Path potong(RectF r, float n) {
        Path q = new Path();
        q.moveTo(r.left + n, r.top);
        q.lineTo(r.right - n, r.top);
        q.lineTo(r.right, r.top + n);
        q.lineTo(r.right, r.bottom - n);
        q.lineTo(r.right - n, r.bottom);
        q.lineTo(r.left + n, r.bottom);
        q.lineTo(r.left, r.bottom - n);
        q.lineTo(r.left, r.top + n);
        q.close();
        return q;
    }

    private void gradasi(RectF r, int a, int b) {
        isi(Color.WHITE);
        p.setShader(new LinearGradient(r.left, r.top, r.right, r.bottom, a, b, Shader.TileMode.CLAMP));
    }

    private void kotak(Canvas c, RectF r, String t) {
        isi(0xE0120E1C);
        c.drawRoundRect(r, 2, 2, p);
        garis(UNGU, 0.5f);
        c.drawRoundRect(r, 2, 2, p);
        teks(c, t, r.centerX(), r.centerY() + 1.5f, 4, CYAN);
    }

    private void panel(Canvas c, RectF r) {
        isi(PANEL);
        c.drawPath(potong(r, 3), p);
        garis(GARIS, 0.3f);
        c.drawPath(potong(r, 3), p);
    }

    private void tombol(Canvas c, RectF r, String s, boolean nyala) {
        Path q = potong(r, 2);
        if (nyala) gradasi(r, alfa(UNGU, 0.85f), alfa(DARAH, 0.75f));
        else isi(0xC8150828);
        c.drawPath(q, p);
        garis(nyala ? CYAN : alfa(UNGU, 0.8f), 0.4f);
        c.drawPath(q, p);
        teks(c, s, r.centerX(), r.centerY() + 1.4f, 3.8f, Color.WHITE);
    }

    /** Baris dengan sakelar geser. */
    private void sakelar(Canvas c, RectF r, String s, boolean nyala) {
        panel(c, r);
        kiri(c, s, r.left + 3, r.centerY() + 1.4f, 3.8f, PUTIH);
        RectF j = new RectF(r.right - 12, r.centerY() - 2.4f, r.right - 3, r.centerY() + 2.4f);
        isi(nyala ? UNGU : 0xFF30303C);
        c.drawRoundRect(j, 2.4f, 2.4f, p);
        isi(Color.WHITE);
        c.drawCircle(nyala ? j.right - 2.4f : j.left + 2.4f, j.centerY(), 1.8f, p);
    }

    // ================= LAYAR UTAMA =================
    @Override
    protected void onDraw(Canvas c) {
        c.save();
        c.scale(u, u);
        float H = tinggi();
        {
            latar(c, H);
            float m = halus((SystemClock.uptimeMillis() - mulaiTab) / 220f);
            c.save();
            c.translate(0, offY() + (1 - m) * 4);
            if (tab == 0) beranda(c);
            else if (tab == 2) halCek(c);
            else halAlat(c);
            c.restore();
            atas(c);
        }
        W = penuh;
        transisi(c, H);
        W = penuh - REL;
        c.restore();
        postInvalidateOnAnimation();
    }

    private void latar(Canvas c, float H) {
        float t = (SystemClock.uptimeMillis() % 3600000) / 1000f;
        c.drawColor(HITAM);
        pendar(c, W / 2, H * 0.48f, H * 0.95f, UNGU, 0.3f);
        pendar(c, 0, H, H * 0.8f, UNGU, 0.3f);
        pendar(c, W, 0, H * 0.8f, UNGU, 0.25f);
        garis(alfa(UNGU, 0.2f), 0.3f);
        c.drawPath(heks, p);
        for (float[] b : bara) {
            float naik = (b[1] + t * (0.02f + b[2] * 0.05f)) % 1f;
            isi(alfa(CYAN, (1 - naik) * 0.5f));
            c.drawCircle(b[0] * W, H * (1 - naik), 0.2f + b[2] * 0.4f, p);
        }
    }

    private RectF rKembali() {
        return new RectF(5, 4, 27, 13);
    }

    private RectF rTema() {
        return new RectF(W - 27, 4, W - 5, 13);
    }

    private void atas(Canvas c) {
        Path q = new Path();
        q.moveTo(W / 2 - 25, 0);
        q.lineTo(W / 2 + 25, 0);
        q.lineTo(W / 2 + 19, 11);
        q.lineTo(W / 2 - 19, 11);
        q.close();
        isi(0xF0120E1C);
        c.drawPath(q, p);
        garis(UNGU, 0.6f);
        c.drawPath(q, p);
        teks(c, "TZX SPACE", W / 2, 8, 6, Color.WHITE);
        kotak(c, rKembali(), "\u2039 BACK");
    }

    private RectF rNav(int i) {
        float tinggiSel = 22;
        float awal = (tinggi() - tinggiSel * NAV_AKTIF.length) / 2;
        return new RectF(penuh - REL, awal + i * tinggiSel, penuh, awal + (i + 1) * tinggiSel);
    }

    private void navigasi(Canvas c, float H) {
        if (NAV_AKTIF.length == 0) return;
        isi(0xF507020F);
        c.drawRect(penuh - REL, 0, penuh, H, p);
        garis(UNGU, 0.5f);
        c.drawLine(penuh - REL, 0, penuh - REL, H, p);
        for (int k = 0; k < NAV_AKTIF.length; k++) {
            int i = NAV_AKTIF[k];
            RectF r = rNav(k);
            float x = r.centerX(), y = r.top + 6.5f;
            int warna = i == tab ? Color.WHITE : ABU;
            if (i == tab) {
                gradasi(r, alfa(UNGU, 0.55f), alfa(DARAH, 0.35f));
                c.drawPath(potong(r, 2.5f), p);
                isi(DARAH);
                c.drawRect(r.right - 1, r.top + 2, r.right, r.bottom - 2, p);
            }
            garis(warna, 0.6f);
            if (i == 0) {              // rumah
                Path q = new Path();
                q.moveTo(x - 3, y);
                q.lineTo(x, y - 2.8f);
                q.lineTo(x + 3, y);
                q.moveTo(x - 2.2f, y - 0.6f);
                q.lineTo(x - 2.2f, y + 2.8f);
                q.lineTo(x + 2.2f, y + 2.8f);
                q.lineTo(x + 2.2f, y - 0.6f);
                c.drawPath(q, p);
            } else if (i == 1) {       // bidik
                c.drawCircle(x, y, 2.4f, p);
                c.drawLine(x - 3.6f, y, x - 1.2f, y, p);
                c.drawLine(x + 1.2f, y, x + 3.6f, y, p);
                c.drawLine(x, y - 3.6f, x, y - 1.2f, p);
                c.drawLine(x, y + 1.2f, x, y + 3.6f, p);
            } else if (i == 2) {       // perisai centang
                Path q = new Path();
                q.moveTo(x, y - 3.4f);
                q.lineTo(x + 3, y - 2.2f);
                q.lineTo(x + 2.4f, y + 1.4f);
                q.lineTo(x, y + 3.4f);
                q.lineTo(x - 2.4f, y + 1.4f);
                q.lineTo(x - 3, y - 2.2f);
                q.close();
                q.moveTo(x - 1.4f, y);
                q.lineTo(x - 0.2f, y + 1.2f);
                q.lineTo(x + 1.6f, y - 1.2f);
                c.drawPath(q, p);
            } else if (i == 3) {       // grafik
                c.drawLine(x - 3, y + 2.8f, x - 3, y + 0.5f, p);
                c.drawLine(x, y + 2.8f, x, y - 2.8f, p);
                c.drawLine(x + 3, y + 2.8f, x + 3, y - 1, p);
            } else {                   // kisi
                for (int a = 0; a < 2; a++) {
                    for (int b = 0; b < 2; b++) {
                        c.drawRect(x - 3 + a * 3.6f, y - 3 + b * 3.6f, x - 0.6f + a * 3.6f, y - 0.6f + b * 3.6f, p);
                    }
                }
            }
            teks(c, NAV[i], x, r.top + 13.8f, 2.2f, warna);
        }
    }

    // ================= BERANDA =================
    private float lebarKartu() {
        return Math.min(84, W * 0.4f);
    }

    private RectF rLuncur() {
        return new RectF(W / 2 - 32, 87, W / 2 + 32, 99);
    }

    private RectF tombolKartu(float w, int i) {
        float lebar = (w - 8 - 4) / 3;
        return new RectF(4 + i * (lebar + 2), 35, 4 + i * (lebar + 2) + lebar, 42);
    }

    private void beranda(Canvas c) {
        float t = (SystemClock.uptimeMillis() % 3600000) / 1000f;
        float denyut = (float) Math.sin(t * 3);
        pendar(c, W / 2, 48, 42, DARAH, 0.22f);
        garis(UNGU, 1.2f);
        c.drawPath(segiEnam(W / 2, 48, 32 + denyut * 0.5f, 30), p);
        garis(alfa(DARAH, 0.6f), 0.5f);
        c.drawPath(segiEnam(W / 2, 48, 27, 30), p);

        if (!diseret) geser += (pilih - geser) * 0.18f;
        kartu(c, 1 - pilih, t);
        kartu(c, pilih, t);

        RectF l = rLuncur();
        Path b = new Path();
        b.moveTo(l.left + 11, l.top);
        b.lineTo(l.right - 11, l.top);
        b.lineTo(l.right, l.bottom);
        b.lineTo(l.left, l.bottom);
        b.close();
        if (terpasang[pilih]) gradasi(l, UNGU, DARAH);
        else isi(0xFF3A3048);
        c.drawPath(b, p);
        garis(alfa(CYAN, 0.6f + 0.4f * denyut), 0.6f);
        c.drawPath(b, p);
        teks(c, "LUNCURKAN", W / 2, 95.5f, 7, Color.WHITE);

        kiri(c, "BAT: " + baterai + "%  |  " + jam.format(new Date()), 5, 96, 4, Color.WHITE);
        kanan(c, "RAM: " + ramPersen + "%  |  PING: " + (ping < 0 ? "--" : "" + ping), W - 5, 96, 4, Color.WHITE);
    }

    /** Kartu game dengan perspektif: makin ke samping makin miring. */
    private void kartu(Canvas c, int i, float t) {
        float d = i - geser;
        float k = Math.min(1, Math.abs(d));
        float w = lebarKartu(), h = 46;
        float skala = 1 - 0.18f * k;
        float cx = W / 2 + d * (w * 0.93f), cy = 48;
        float hw = w * skala / 2, hh = h * skala / 2;
        float miring = 4 * k;
        float a = d < 0 ? miring : 0, b = d > 0 ? miring : 0;
        float[] asal = {0, 0, w, 0, w, h, 0, h};
        float[] tujuan = {cx - hw, cy - hh + a, cx + hw, cy - hh + b, cx + hw, cy + hh - b, cx - hw, cy + hh - a};
        Matrix mx = new Matrix();
        mx.setPolyToPoly(asal, 0, tujuan, 0, 4);
        boolean tengahan = k < 0.5f;

        c.save();
        c.concat(mx);
        RectF r = new RectF(0, 0, w, h);
        Path q = potong(r, 6);
        gradasi(r, tengahan ? 0xF0251440 : 0xE0171220, 0xF00D0916);
        c.drawPath(q, p);
        garis(tengahan ? DARAH : alfa(UNGU, 0.6f), tengahan ? 0.7f : 0.4f);
        c.drawPath(q, p);
        if (tengahan) {          // garis pindai berjalan
            float y = (t * 18) % h;
            isi(alfa(CYAN, 0.12f));
            c.drawRect(2, y, w - 2, Math.min(h, y + 2), p);
        }
        gambarIkon(c, i, 16, 20, 11, 0, terpasang[i] ? 255 : 130);
        kiri(c, NAMA[i], 31, 19, Math.min(6, w / 14), Color.WHITE);
        kiri(c, terpasang[i] ? "SIAP DIMAINKAN" : "GAME BELUM DIINSTALL", 31, 26, 3.4f,
                terpasang[i] ? CYAN : 0xFFFF8A9B);

        c.restore();
    }

    // ================= CROSSHAIR =================
    private float lebarPanel() {
        return Math.max(56, W * 0.33f);
    }

    /** Area preview: rasio mengikuti layar HP. */
    private RectF rPreview() {
        float rasio = getWidth() / (float) Math.max(1, getHeight());
        float kiriX = lebarPanel() + 8;
        float w = Math.min(W - 4 - kiriX, 68 * rasio);
        float h = w / rasio;
        float x = kiriX + (W - 4 - kiriX - w) / 2, y = 15 + (68 - h) / 2;
        return new RectF(x, y, x + w, y + h);
    }

    private DisplayMetrics layarAsli() {
        DisplayMetrics dm = new DisplayMetrics();
        activity.getWindowManager().getDefaultDisplay().getRealMetrics(dm);
        return dm;
    }

    private void gambarLatarGame(Canvas c, RectF tujuan) {
        isi(0xFF0A0610);
        c.drawRect(tujuan, p);
    }

    private RectF rBentuk(int i) {
        float w = (lebarPanel() - 3) / 4;
        return new RectF(4 + i * (w + 1), 23, 4 + i * (w + 1) + w, 34);
    }

    private RectF rWarna(int i) {
        float w = lebarPanel() / 6;
        return new RectF(4 + i * w, 39, 4 + (i + 1) * w, 48);
    }

    private RectF rUkuran(int i) {
        return i == 0 ? new RectF(4, 52, 16, 61) : new RectF(lebarPanel() - 8, 52, lebarPanel() + 4, 61);
    }

    private RectF rArah(int i) {   // kiri, kanan, atas, bawah, tengah
        float w = (lebarPanel() - 4) / 5;
        return new RectF(4 + i * (w + 1), 63.5f, 4 + i * (w + 1) + w, 75);
    }

    private RectF rSakelarCross() {
        return new RectF(4, 77, 4 + lebarPanel(), 85);
    }

    private void halCross(Canvas c) {
        int bentuk = prefs.getInt("cBentuk", 3), warna = prefs.getInt("cWarna", 0);
        int ukuran = prefs.getInt("cUkuran", 8), geserX = prefs.getInt("cX", 0), geserY = prefs.getInt("cY", 0);
        kiri(c, "BENTUK & WARNA", 4, 20, 3.2f, ABU);
        for (int i = 0; i < 4; i++) {
            RectF r = rBentuk(i);
            tombol(c, r, "", i == bentuk);
            c.save();
            c.translate(r.centerX(), r.centerY());
            c.scale(0.45f, 0.45f);
            Crosshair.lukis(c, p, i, WARNA_CROSS[warna], 9);
            c.restore();
        }
        for (int i = 0; i < 6; i++) {
            RectF r = rWarna(i);
            isi(WARNA_CROSS[i]);
            c.drawCircle(r.centerX(), r.centerY(), 2.8f, p);
            if (i == warna) {
                garis(Color.WHITE, 0.5f);
                c.drawCircle(r.centerX(), r.centerY(), 4, p);
            }
        }
        tombol(c, rUkuran(0), "-", false);
        teks(c, "Ukuran " + ukuran, 4 + lebarPanel() / 2, 58, 3.8f, PUTIH);
        tombol(c, rUkuran(1), "+", false);
        String[] arah = {"\u25C0", "\u25B6", "\u25B2", "\u25BC", "\u25CF"};
        String[] namaArah = {"KIRI", "KANAN", "ATAS", "BAWAH", "TENGAH"};
        for (int i = 0; i < 5; i++) {
            RectF r = rArah(i);
            tombol(c, r, "", false);
            teks(c, arah[i], r.centerX(), r.top + 5.6f, 4, Color.WHITE);
            teks(c, namaArah[i], r.centerX(), r.bottom - 2, 2.5f, CYAN);
        }
        sakelar(c, rSakelarCross(), "Tampil saat main", aktif("cross"));

        RectF v = rPreview();
        DisplayMetrics dm = layarAsli();
        float perPiksel = v.width() / dm.widthPixels;       // unit preview per piksel layar asli
        float x = v.centerX() + geserX * dm.density * perPiksel;
        float y = v.centerY() + geserY * dm.density * perPiksel;
        gambarLatarGame(c, v);
        garis(UNGU, 0.5f);
        c.drawRect(v, p);
        c.save();
        c.clipRect(v);
        c.translate(x, y);
        c.scale(dm.density * perPiksel, dm.density * perPiksel);
        Crosshair.lukis(c, p, bentuk, WARNA_CROSS[warna], ukuran);
        c.restore();

        kiri(c, "Geser di preview atau pakai tombol arah  |  X " + geserX + "  Y " + geserY, v.left, v.bottom + 4, 3.2f, ABU);
    }

    private void pindahCross(float x, float y) {
        RectF v = rPreview();
        DisplayMetrics dm = layarAsli();
        float unitPerDp = v.width() / dm.widthPixels * dm.density;
        int bx = Math.round(Math.max(-v.width() / 2, Math.min(v.width() / 2, x - v.centerX())) / unitPerDp);
        int by = Math.round(Math.max(-v.height() / 2, Math.min(v.height() / 2, y - v.centerY())) / unitPerDp);
        prefs.edit().putInt("cX", bx).putInt("cY", by).apply();
    }

    private void ketukCross(float x, float y) {
        SharedPreferences.Editor ed = prefs.edit();
        boolean ubah = false;
        for (int i = 0; i < 4; i++) {
            if (rBentuk(i).contains(x, y)) {
                ed.putInt("cBentuk", i);
                ubah = true;
            }
        }
        for (int i = 0; i < 6; i++) {
            if (rWarna(i).contains(x, y)) {
                ed.putInt("cWarna", i);
                ubah = true;
            }
        }
        for (int i = 0; i < 2; i++) {
            if (rUkuran(i).contains(x, y)) {
                ed.putInt("cUkuran", Math.max(3, Math.min(30, prefs.getInt("cUkuran", 8) + (i == 0 ? -1 : 1))));
                ubah = true;
            }
        }
        for (int i = 0; i < 5; i++) {
            if (!rArah(i).contains(x, y)) continue;
            if (i == 4) ed.putInt("cX", 0).putInt("cY", 0);
            else if (i < 2) ed.putInt("cX", prefs.getInt("cX", 0) + (i == 0 ? -1 : 1));
            else ed.putInt("cY", prefs.getInt("cY", 0) + (i == 2 ? -1 : 1));
            ubah = true;
        }
        if (ubah) {
            ed.apply();
            bunyi.main(Bunyi.TULANG);
        } else if (rSakelarCross().contains(x, y)) {
            ubahOverlay("cross");
        }
    }

    // ================= CEK SIAP MAIN =================
    private static final String[] CEK = {"Baterai", "Suhu", "RAM kosong", "Ping", "Penyimpanan", "Hemat baterai",
            "Jangan Ganggu"};

    private boolean cekAman(int i) {
        if (i == 0) return dicas || baterai >= 30;
        if (i == 1) return suhu < 40;
        if (i == 2) return ramBebas >= 1;
        if (i == 3) return ping >= 0 && ping < 100;
        if (i == 4) return simpanBebas >= 2;
        if (i == 5) return !hemat;
        return prefs.getBoolean("fokusMain", false);
    }

    private String cekNilai(int i) {
        if (i == 0) return baterai + "%" + (dicas ? " (dicas)" : "");
        if (i == 1) return String.format(Locale.US, "%.1f\u00B0C", suhu);
        if (i == 2) return String.format(Locale.US, "%.1f GB", ramBebas);
        if (i == 3) return ping < 0 ? "belum terbaca" : ping + " ms";
        if (i == 4) return String.format(Locale.US, "%.1f GB kosong", simpanBebas);
        if (i == 5) return hemat ? "Menyala" : "Mati";
        return cekAman(6) ? "Aktif saat main" : "Mati";
    }

    /** Tombol perbaikan untuk baris yang bermasalah; null kalau hanya bisa ditunggu. */
    private String cekAksi(int i) {
        if (i == 0) return null;
        if (i == 1) return null;
        String[] aksi = {null, null, "TUTUP APP", "WIFI", "BERSIHKAN", "MATIKAN", "NYALAKAN"};
        return aksi[i];
    }

    private RectF rCek(int i) {
        float y = 15 + i * 10.2f;
        return new RectF(lebarPanel() + 8, y, W - 4, y + 9.4f);
    }

    private RectF rPerbaiki(int i) {
        RectF r = rCek(i);
        return new RectF(r.right - 23, r.top + 1.4f, r.right - 2, r.bottom - 1.4f);
    }

    private RectF rMainCek() {
        return new RectF(4, 74, 4 + lebarPanel(), 85);
    }

    private void halCek(Canvas c) {
        int aman = 0;
        for (int i = 0; i < CEK.length; i++) {
            if (cekAman(i)) aman++;
        }
        int warna = aman == CEK.length ? 0xFF4DFF9A : aman >= 5 ? 0xFFFFC233 : 0xFFFF4D67;

        RectF kiriR = new RectF(4, 15, 4 + lebarPanel(), 71);
        panel(c, kiriR);
        float cx = kiriR.centerX();
        teks(c, "CEK SIAP MAIN", cx, 22, 3.8f, ABU);
        garis(alfa(UNGU, 0.35f), 2.4f);
        RectF cincin = new RectF(cx - 16, 27, cx + 16, 59);
        c.drawArc(cincin, 0, 360, false, p);
        garis(warna, 2.4f);
        c.drawArc(cincin, -90, 360f * aman / CEK.length, false, p);
        teks(c, aman + "/" + CEK.length, cx, 46.5f, 11, Color.WHITE);
        teks(c, aman == CEK.length ? "SIAP MAIN" : aman >= 5 ? "HAMPIR SIAP" : "CEK DULU", cx, 67, 5, warna);
        tombol(c, rMainCek(), "MAIN " + NAMA[pilih], true);

        for (int i = 0; i < CEK.length; i++) {
            RectF r = rCek(i);
            boolean ok = cekAman(i);
            panel(c, r);
            isi(ok ? 0xFF4DFF9A : 0xFFFF4D67);
            c.drawRect(r.left + 2.5f, r.top + 2, r.left + 3.7f, r.bottom - 2, p);
            kiri(c, CEK[i], r.left + 6, r.centerY() + 1.4f, 3.8f, Color.WHITE);
            boolean adaTombol = !ok && cekAksi(i) != null;
            kanan(c, cekNilai(i), r.right - (adaTombol ? 26 : 4), r.centerY() + 1.4f, 3.6f, ok ? PUTIH : 0xFFFF8A9B);
            if (adaTombol) tombol(c, rPerbaiki(i), cekAksi(i), true);
        }
    }

    private void ketukCek(float x, float y) {
        if (rMainCek().contains(x, y)) {
            main(pilih);
            return;
        }
        for (int i = 0; i < CEK.length; i++) {
            if (!rCek(i).contains(x, y)) continue;
            if (i == 6) {
                ubahFokusMain();
            } else if (!cekAman(i) && cekAksi(i) != null && rPerbaiki(i).contains(x, y)) {
                if (i == 2) buka(new Intent(Settings.ACTION_MANAGE_APPLICATIONS_SETTINGS), "Pilih aplikasi yang mau ditutup");
                else if (i == 3) buka(new Intent(Settings.ACTION_WIFI_SETTINGS), "Membuka WiFi");
                else if (i == 4) buka(new Intent(Settings.ACTION_INTERNAL_STORAGE_SETTINGS), "Membuka penyimpanan");
                else buka(new Intent(Settings.ACTION_BATTERY_SAVER_SETTINGS), "Matikan penghemat baterai");
            }
        }
    }

    // ================= MONITOR =================
    private RectF rMon(int i) {
        float w = lebarPanel() + 6;
        return new RectF(4, 15 + i * 8.7f, 4 + w, 22.8f + i * 8.7f);
    }

    private void halMonitor(Canvas c) {
        sakelar(c, rMon(0), "Monitor melayang", aktif("hud"));
        for (int i = 0; i < 6; i++) {
            sakelar(c, rMon(i + 1), MON_NAMA[i], prefs.getBoolean(MON_KUNCI[i], true));
        }
        float x = lebarPanel() + 14;
        RectF v = new RectF(x, 15, W - 4, 74);
        gambarLatarGame(c, v);
        isi(0x55000000);
        c.drawRect(v, p);
        float[] data = {ping, suhu, ramPersen, cpuGhz, arusMa, baterai};
        // bar di atas tengah seperti saat main, plus versi diperbesar supaya terbaca
        float lebarBar = Hud.lebarDp(prefs);
        DisplayMetrics dm = layarAsli();
        float asli = v.width() / (dm.widthPixels / dm.density);
        lukisBar(c, data, v.centerX() - lebarBar * asli / 2, v.top + 1.5f, asli);
        float besar = (v.width() - 6) / lebarBar;
        lukisBar(c, data, v.centerX() - lebarBar * besar / 2, v.bottom - Hud.TINGGI * besar - 4, besar);
        teks(c, "Diperbesar", v.centerX(), v.bottom - Hud.TINGGI * besar - 6, 3, Color.WHITE);
        sakelar(c, rMon(7), "Panel Tactical Zone X", prefs.getBoolean("panel", true));
        sakelar(c, new RectF(x, 76, W - 4, 84), "Jangan Ganggu selama main", prefs.getBoolean("fokusMain", false));
    }

    /** Monitor juga tampil di dalam app: di atas tombol LUNCURKAN, atau di bagian bawah halaman lain. */
    private RectF rMonApp() {
        float tinggiBar = 8.2f;
        float lebar = Hud.lebarDp(prefs) * tinggiBar / Hud.TINGGI;
        float y = tab == 0 ? 75.5f : 91.3f;
        return new RectF(W / 2 - lebar / 2, y, W / 2 + lebar / 2, y + tinggiBar);
    }

    private void monitorApp(Canvas c) {
        RectF r = rMonApp();
        float[] data = {ping, suhu, ramPersen, cpuGhz, arusMa, baterai};
        lukisBar(c, data, r.left, r.top, r.height() / Hud.TINGGI);
    }

    private void lukisBar(Canvas c, float[] data, float x, float y, float skala) {
        c.save();
        c.translate(x, y);
        c.scale(skala, skala);
        Hud.lukis(c, p, prefs, data, 0);
        c.restore();
    }

    private void ketukMonitor(float x, float y) {
        if (rMon(7).contains(x, y)) {
            if (!prefs.getBoolean("panel", true) || bolehMelayang()) {
                prefs.edit().putBoolean("panel", !prefs.getBoolean("panel", true)).apply();
                bunyi.main(Bunyi.TEBAS);
            } else {
                buka(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                Uri.parse("package:" + activity.getPackageName())),
                        "Izinkan tampil di atas aplikasi lain, lalu kembali");
            }
        } else if (rMon(0).contains(x, y)) {
            ubahOverlay("hud");
        } else if (y >= 76 && y <= 84 && x > lebarPanel() + 14) {
            ubahFokusMain();
        } else {
            for (int i = 0; i < 6; i++) {
                if (rMon(i + 1).contains(x, y)) {
                    prefs.edit().putBoolean(MON_KUNCI[i], !prefs.getBoolean(MON_KUNCI[i], true)).apply();
                    bunyi.main(Bunyi.TEBAS);
                }
            }
        }
    }

    // ================= ALAT =================
    private RectF rSub(int i) {
        float w = (W - 8 - 5) / 6;
        return new RectF(4 + i * (w + 1), 15, 4 + i * (w + 1) + w, 23);
    }

    private RectF rIsi() {
        return new RectF(4, 26, W - 4, 84);
    }

    private RectF rAksi(int i) {
        float w = (W - 20) / 2;
        return new RectF(8 + i * (w + 4), 72, 8 + i * (w + 4) + w, 81);
    }

    private void halAlat(Canvas c) {
        for (int i = 0; i < ALAT.length; i++) tombol(c, rSub(i), ALAT[i], i == sub);
        panel(c, rIsi());
        if (sub == 0) halJaringan(c);
        else if (sub == 1) halSensi(c);
        else if (sub == 2) halStatistik(c);
        else if (sub == 3) halSentuh(c);
        else if (sub == 4) halPerangkat(c);
        else halSaluran(c);
    }

    private void halJaringan(Canvas c) {
        int n = riwayat.size(), ok = 0, total = 0, beda = 0, lalu = -1;
        float lebar = (W - 24) / 10;
        for (int i = 0; i < n; i++) {
            int v = riwayat.get(i);
            float x = 12 + i * lebar;
            float t = v < 0 ? 24 : Math.max(2, Math.min(24, v / 8f));
            isi(v < 0 || v >= 180 ? 0xFFFF4D67 : (v >= 90 ? 0xFFFFC233 : UNGU));
            c.drawRect(x + 1, 54 - t, x + lebar - 1, 54, p);
            teks(c, v < 0 ? "x" : "" + v, x + lebar / 2, 59, 3.2f, PUTIH);
            if (v < 0) continue;
            ok++;
            total += v;
            if (lalu >= 0) beda += Math.abs(v - lalu);
            lalu = v;
        }
        String s = n == 0 ? "10 kali tes ke server internet umum, bukan server game"
                : ok == 0 ? (sedangTes ? "Mengetes..." : "Tidak ada koneksi")
                : "Rata-rata " + (total / ok) + " ms    Jitter " + (ok > 1 ? beda / (ok - 1) : 0)
                + " ms    Gagal " + (n - ok);
        teks(c, s, W / 2, 67, 3.8f, PUTIH);
        tombol(c, rAksi(0), sedangTes ? "MENGETES..." : "MULAI TES", true);
        tombol(c, rAksi(1), "BUKA WIFI", false);
    }

    private void halSensi(Canvas c) {
        for (int i = 0; i < SENSI.length; i++) {
            float y = 29 + i * 8.5f;
            int v = prefs.getInt("sensi" + i, 100);
            kiri(c, SENSI[i], 9, y + 5, 3.8f, PUTIH);
            isi(GARIS);
            c.drawRect(40, y + 3, W - 48, y + 4.2f, p);
            isi(UNGU);
            c.drawRect(40, y + 3, 40 + (W - 88) * v / 200f, y + 4.2f, p);
            tombol(c, new RectF(W - 42, y, W - 32, y + 7.5f), "-", false);
            teks(c, "" + v, W - 25, y + 5, 4, PUTIH);
            tombol(c, new RectF(W - 18, y, W - 8, y + 7.5f), "+", false);
        }
        teks(c, "Catatan pribadi, tidak mengubah setelan di game", W / 2, 82.5f, 2.8f, ABU);
    }

    private void halStatistik(Canvas c) {
        if (!izinStatistik()) {
            teks(c, "Perlu izin Akses Penggunaan untuk menghitung waktu main", W / 2, 50, 4, PUTIH);
            tombol(c, rAksi(0), "BERI IZIN", true);
            return;
        }
        for (int i = 0; i < 2; i++) {
            float x = 10 + i * (W - 12) / 2;
            kiri(c, NAMA[i], x, 37, 4.5f, CYAN);
            kiri(c, durasi(mainHariIni[i]), x, 50, 8, PUTIH);
            kiri(c, "hari ini", x, 56, 3.2f, ABU);
            kiri(c, "Kemarin " + durasi(mainKemarin[i]), x, 64, 3.6f, ABU);
        }
        tombol(c, rAksi(0), "PERBARUI", true);
    }

    private void halSentuh(Canvas c) {
        teks(c, "Tempelkan beberapa jari di kotak ini", W / 2, 33, 3.6f, ABU);
        teks(c, "Sekarang " + jumlahJari + "    Maksimum " + maksJari, W / 2, 41, 5, PUTIH);
        for (int i = 0; i < jumlahJari; i++) {
            garis(DARAH, 0.8f);
            c.drawCircle(jariX[i], jariY[i], 8, p);
            teks(c, "" + (i + 1), jariX[i], jariY[i] + 2, 5, Color.WHITE);
        }
    }

    private void halPerangkat(Canvas c) {
        StatFs f = new StatFs(Environment.getDataDirectory().getPath());
        Display d = activity.getWindowManager().getDefaultDisplay();
        DisplayMetrics dm = layarAsli();
        String[][] data = {
                {"Perangkat", Build.MANUFACTURER + " " + Build.MODEL},
                {"Android", Build.VERSION.RELEASE},
                {"Layar", dm.widthPixels + " x " + dm.heightPixels + " / " + Math.round(d.getRefreshRate()) + " Hz"},
                {"RAM kosong", String.format(Locale.US, "%.1f GB", ramBebas)},
                {"Memori kosong", String.format(Locale.US, "%.1f GB", f.getAvailableBytes() / 1073741824f)},
                {"Baterai", String.format(Locale.US, "%.1f\u00B0C / %.2f V / %s", suhu, voltase / 1000f,
                        sehat == 2 ? "kondisi baik" : "cek kondisi")}};
        for (int i = 0; i < data.length; i++) {
            kiri(c, data[i][0], 9, 33 + i * 6.8f, 3.6f, ABU);
            kanan(c, data[i][1], W - 9, 33 + i * 6.8f, 3.8f, PUTIH);
        }
        tombol(c, rAksi(0), "PENGHEMAT BATERAI", false);
        tombol(c, rAksi(1), "PENYIMPANAN", false);
    }

    private RectF rSaluran() {
        return new RectF(W / 2 - 36, 58, W / 2 + 36, 70);
    }

    private void halSaluran(Canvas c) {
        teks(c, "SALURAN TZX SPACE", W / 2, 42, 7, PUTIH);
        teks(c, "Info dan pembaruan lewat WhatsApp", W / 2, 50, 4, ABU);
        isi(0xFF25D366);
        c.drawPath(potong(rSaluran(), 3), p);
        teks(c, "GABUNG SALURAN", W / 2, 65.8f, 4.6f, 0xFF04210F);
    }

    private void ketukAlat(float x, float y) {
        for (int i = 0; i < ALAT.length; i++) {
            if (rSub(i).contains(x, y)) {
                sub = i;
                jumlahJari = 0;
                maksJari = 0;
                if (i == 2) bacaStatistik();
                bunyi.main(Bunyi.TEBAS);
                return;
            }
        }
        if (sub == 0) {
            if (rAksi(0).contains(x, y)) {
                bunyi.main(Bunyi.TEBAS);
                tesPing();
            } else if (rAksi(1).contains(x, y)) {
                buka(new Intent(Settings.ACTION_WIFI_SETTINGS), "Membuka WiFi");
            }
        } else if (sub == 1) {
            for (int i = 0; i < SENSI.length; i++) {
                float by = 29 + i * 8.5f;
                if (y < by - 0.5f || y > by + 8) continue;
                int v = prefs.getInt("sensi" + i, 100);
                if (x >= W - 45 && x <= W - 30) v = Math.max(0, v - 5);
                else if (x >= W - 20) v = Math.min(200, v + 5);
                else continue;
                prefs.edit().putInt("sensi" + i, v).apply();
                bunyi.main(Bunyi.TULANG);
            }
        } else if (sub == 2) {
            if (rAksi(0).contains(x, y)) {
                if (izinStatistik()) bacaStatistik();
                else buka(new Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS),
                        "Aktifkan akses penggunaan untuk TZX SPACE, lalu kembali");
            }
        } else if (sub == 4) {
            if (rAksi(0).contains(x, y)) {
                buka(new Intent(Settings.ACTION_BATTERY_SAVER_SETTINGS), "Membuka penghemat baterai");
            } else if (rAksi(1).contains(x, y)) {
                buka(new Intent(Settings.ACTION_INTERNAL_STORAGE_SETTINGS), "Membuka penyimpanan");
            }
        } else if (sub == 5 && rSaluran().contains(x, y)) {
            buka(new Intent(Intent.ACTION_VIEW, Uri.parse(SALURAN)), "Membuka saluran WhatsApp");
        }
    }

    // ================= SENTUH =================
    @Override
    public boolean onTouchEvent(MotionEvent e) {
        if (mulaiBuka > 0) return true;
        int aksi = e.getActionMasked();
        float x = e.getX() / u, yAsli = e.getY() / u, y = yAsli - offY();   // isi halaman digambar turun

        if (tab == 4 && sub == 3) {       // tes sentuh
            boolean lepas = aksi == MotionEvent.ACTION_UP || aksi == MotionEvent.ACTION_CANCEL;
            jumlahJari = 0;
            for (int i = 0; i < e.getPointerCount() && jumlahJari < 10 && !lepas; i++) {
                if (aksi == MotionEvent.ACTION_POINTER_UP && i == e.getActionIndex()) continue;
                float jx = e.getX(i) / u, jy = e.getY(i) / u - offY();
                if (!rIsi().contains(jx, jy)) continue;
                jariX[jumlahJari] = jx;
                jariY[jumlahJari] = jy;
                jumlahJari++;
            }
            maksJari = Math.max(maksJari, jumlahJari);
        }

        if (aksi == MotionEvent.ACTION_DOWN) {
            turunX = x;
            turunY = y;
            awalGeser = geser;
            diseret = false;
            geserCross = tab == 1 && rPreview().contains(x, y);
            if (geserCross) pindahCross(x, y);
        } else if (aksi == MotionEvent.ACTION_MOVE) {
            if (geserCross) {
                pindahCross(x, y);
            } else if (tab == 0 && (diseret || Math.abs(x - turunX) > 4)) {
                diseret = true;
                geser = Math.max(0, Math.min(1, awalGeser - (x - turunX) / lebarKartu()));
            }
        } else if (aksi == MotionEvent.ACTION_CANCEL) {
            diseret = false;
            geserCross = false;
        }
        invalidate();
        if (aksi != MotionEvent.ACTION_UP) return true;
        if (geserCross) {
            geserCross = false;
            return true;
        }
        if (diseret) {
            diseret = false;
            if (x - turunX < -10) pilihGame(1);
            else if (x - turunX > 10) pilihGame(0);
            return true;
        }

        int suaraSebelum = bunyi.hitung;
        ketuk(x, y, yAsli);
        if (bunyi.hitung == suaraSebelum) bunyi.main(Bunyi.TULANG);   // tiap klik ada suara
        return true;
    }

    private void ketuk(float x, float y, float yAsli) {
        if (x >= penuh - REL) {
            for (int k = 0; k < NAV_AKTIF.length; k++) {
                int i = NAV_AKTIF[k];
                if (rNav(k).contains(x, yAsli) && i != tab) {
                    tab = i;
                    mulaiTab = SystemClock.uptimeMillis();
                    jumlahJari = 0;
                    maksJari = 0;
                    if (i == 4 && sub == 2) bacaStatistik();
                    bunyi.main(Bunyi.BUKA);
                }
            }
        } else if (rKembali().contains(x, yAsli)) {
            bunyi.main(Bunyi.TUTUP);
            activity.startActivity(new Intent(activity, MainActivity.class)
                    .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP));
            activity.overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
            activity.finish();
        } else if (tab == 0) {
            ketukBeranda(x, y);
        } else if (tab == 1) {
            ketukCross(x, y);
        } else if (tab == 2) {
            ketukCek(x, y);
        } else if (tab == 3) {
            ketukMonitor(x, y);
        } else {
            ketukAlat(x, y);
        }
    }

    private void pilihGame(int i) {
        if (i != pilih) bunyi.main(Bunyi.TEBAS);
        pilih = i;
        prefs.edit().putInt("pilih", i).apply();
    }

    private void ketukBeranda(float x, float y) {
        if (rLuncur().contains(x, y)) {
            main(pilih);
            return;
        }
        float w = lebarKartu();
        float lx = x - (W / 2 - w / 2), ly = y - 25;
        if (ly < 0 || ly > 46) return;
        if (lx < 0) pilihGame(0);
        else if (lx > w) pilihGame(1);
        else main(pilih);
    }

    private void main(int i) {
        final Intent in = activity.getPackageManager().getLaunchIntentForPackage(PKG[i]);
        if (in == null) {
            bunyi.main(Bunyi.TULANG);
            pesan(NAMA[i] + ": game belum diinstall");
            return;
        }
        // sekali saja: minta izin tampil di atas game supaya panel bisa muncul otomatis
        if (prefs.getBoolean("panel", true) && Build.VERSION.SDK_INT >= 23 && !bolehMelayang()
                && !prefs.getBoolean("sudahTanya", false)) {
            prefs.edit().putBoolean("sudahTanya", true).apply();
            buka(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                            Uri.parse("package:" + activity.getPackageName())),
                    "Izinkan tampil di atas aplikasi lain untuk panel TACTICAL ZONE X");
            return;
        }
        performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
        bunyi.main(Bunyi.INTRO);
        gameDibuka = i;
        niatBuka = in;
        mulaiBuka = SystemClock.uptimeMillis();
        postDelayed(luncurkan, LAMA_BUKA);
    }

    // ================= ANIMASI BUKA GAME =================
    private static float batas(float v) {
        return v < 0 ? 0 : (v > 1 ? 1 : v);
    }

    private static float halus(float v) {
        v = batas(v);
        return v * v * (3 - 2 * v);
    }

    private Path segiEnam(float cx, float cy, float r, float putar) {
        Path q = new Path();
        for (int i = 0; i < 6; i++) {
            double a = Math.toRadians(i * 60 + putar);
            float x = cx + (float) Math.cos(a) * r, y = cy + (float) Math.sin(a) * r;
            if (i == 0) q.moveTo(x, y);
            else q.lineTo(x, y);
        }
        q.close();
        return q;
    }

    private void gambarIkon(Canvas c, int i, float cx, float cy, float r, float putar, int tembus) {
        Drawable d = ikon[i];
        if (d == null) return;
        c.save();
        c.translate(cx, cy);
        c.rotate(putar);
        c.scale(r * 2 / 256f, r * 2 / 256f);
        c.translate(-128, -128);
        d.setBounds(0, 0, 256, 256);
        d.setAlpha(tembus);
        d.draw(c);
        d.setAlpha(255);
        c.restore();
    }

    private void transisi(Canvas c, float H) {
        if (mulaiBuka == 0) return;
        float dt = (SystemClock.uptimeMillis() - mulaiBuka) / 1000f;
        float cx = W / 2, cy = H * 0.45f;
        float terbang = halus(dt / 0.45f);       // 0 - 0.45 dtk: ikon melesat ke tengah
        float isiDaya = batas((dt - 0.45f) / 1.05f); // 0.45 - 1.5 dtk: mengisi daya
        float ledak = batas((dt - 1.5f) / 0.9f); // 1.5 - 2.4 dtk: meledak
        int warna = gameDibuka == 0 ? DARAH : UNGU;

        isi(alfa(HITAM, terbang * 0.97f));
        c.drawRect(0, 0, W, H, p);

        c.save();
        // layar bergetar, makin kuat menjelang ledakan
        float getar = dt < 1.5f ? isiDaya * isiDaya * 1.3f : (1 - batas((dt - 1.5f) * 2.5f)) * 3.5f;
        c.translate((float) Math.sin(dt * 97) * getar, (float) Math.cos(dt * 131) * getar);

        pendar(c, cx, cy, 30 + isiDaya * 45, warna, 0.75f * terbang);

        if (ledak == 0) {
            // partikel tersedot ke ikon
            Random r = new Random(21);
            for (int i = 0; i < 90; i++) {
                float fase = (r.nextFloat() + dt * (0.8f + isiDaya)) % 1f;
                double a = r.nextFloat() * Math.PI * 2 + fase * 2.5f;
                float j = 14 + (1 - fase) * W * 0.55f;
                float x = cx + (float) Math.cos(a) * j, y = cy + (float) Math.sin(a) * j;
                garis(alfa(i % 2 == 0 ? CYAN : warna, fase * terbang), 0.5f);
                c.drawLine(x, y, x + (float) Math.cos(a) * 4 * fase, y + (float) Math.sin(a) * 4 * fase, p);
            }
            // cincin segi enam mengunci target
            for (int i = 0; i < 4; i++) {
                float k = halus(isiDaya * 1.6f - i * 0.2f);
                if (k <= 0) continue;
                float rad = 24 + i * 7 + (1 - k) * 60;
                garis(alfa(i % 2 == 0 ? CYAN : warna, k), 1.1f - i * 0.2f);
                c.drawPath(segiEnam(cx, cy, rad, dt * (i % 2 == 0 ? 90 : -130) + i * 15), p);
            }
            // petir di sekeliling ikon
            Random acak = new Random((long) (dt * 18));
            for (int i = 0; i < (int) (isiDaya * 7); i++) {
                double a = acak.nextFloat() * Math.PI * 2;
                Path q = new Path();
                float j = 14;
                q.moveTo(cx + (float) Math.cos(a) * j, cy + (float) Math.sin(a) * j);
                for (int k = 0; k < 4; k++) {
                    j += 5;
                    double b = a + (acak.nextFloat() - 0.5f) * 0.5f;
                    q.lineTo(cx + (float) Math.cos(b) * j, cy + (float) Math.sin(b) * j);
                }
                garis(alfa(CYAN, 0.45f), 1.4f);
                c.drawPath(q, p);
                garis(Color.WHITE, 0.4f);
                c.drawPath(q, p);
            }
        }

        // ikon: terbang sambil berputar, lalu membesar menembus layar
        float asalX = (penuh - REL) / 2 - Math.min(84, (penuh - REL) * 0.4f) / 2 + 16, asalY = 45;
        float x = asalX + (cx - asalX) * terbang, y = asalY + (cy - asalY) * terbang;
        float ukuran = 14 + 2 * terbang + 2.5f * isiDaya + ledak * ledak * 70;
        int tembus = (int) (255 * (1 - halus((ledak - 0.25f) / 0.6f)));
        if (dt < 0.45f) {       // bayangan jejak
            for (int i = 4; i >= 1; i--) {
                float k = halus((dt - i * 0.04f) / 0.45f);
                gambarIkon(c, gameDibuka, asalX + (cx - asalX) * k, asalY + (cy - asalY) * k,
                        14 + 2 * k, k * 360, 90 - i * 18);
            }
        }
        gambarIkon(c, gameDibuka, x, y, ukuran, terbang * 360, tembus);

        if (ledak > 0) {
            // gelombang kejut
            for (int i = 0; i < 3; i++) {
                float k = batas(ledak * 1.5f - i * 0.18f);
                if (k <= 0 || k >= 1) continue;
                garis(alfa(i == 1 ? warna : CYAN, 1 - k), 4 * (1 - k) + 0.3f);
                c.drawCircle(cx, cy, 10 + k * W * 0.75f, p);
            }
            // lorong warp
            Random r = new Random(4);
            for (int i = 0; i < 110; i++) {
                double a = r.nextFloat() * Math.PI * 2;
                float fase = (r.nextFloat() + ledak * 1.8f) % 1f;
                float j = 8 + fase * fase * W * 0.7f, panjang = 3 + fase * 28;
                garis(alfa(i % 3 == 0 ? Color.WHITE : (i % 3 == 1 ? CYAN : warna), fase), 0.3f + fase);
                c.drawLine(cx + (float) Math.cos(a) * j, cy + (float) Math.sin(a) * j,
                        cx + (float) Math.cos(a) * (j + panjang), cy + (float) Math.sin(a) * (j + panjang), p);
            }
            // pecahan kaca beterbangan
            for (int i = 0; i < 26; i++) {
                double a = r.nextFloat() * Math.PI * 2;
                float j = 8 + ledak * (30 + r.nextFloat() * W * 0.6f);
                float px = cx + (float) Math.cos(a) * j, py = cy + (float) Math.sin(a) * j;
                float u2 = 1.5f + r.nextFloat() * 4;
                c.save();
                c.rotate(ledak * 500 * (r.nextFloat() - 0.5f), px, py);
                Path q = new Path();
                q.moveTo(px, py - u2);
                q.lineTo(px + u2 * 0.7f, py + u2 * 0.6f);
                q.lineTo(px - u2 * 0.5f, py + u2 * 0.3f);
                q.close();
                isi(alfa(i % 2 == 0 ? warna : CYAN, 1 - ledak));
                c.drawPath(q, p);
                c.restore();
            }
            // tulisan menghantam layar
            float k = halus((dt - 1.6f) / 0.25f);
            if (k > 0) {
                c.save();
                c.scale(3 - 2 * k, 3 - 2 * k, cx, cy);
                float g = (1 - batas((dt - 1.85f) * 4)) * 2 + 0.6f;
                teks(c, "TZX SPACE", cx - g, cy + 5, 17, alfa(CYAN, k));
                teks(c, "TZX SPACE", cx + g, cy + 5, 17, alfa(DARAH, k));
                teks(c, "TZX SPACE", cx, cy + 5, 17, alfa(Color.WHITE, k));
                c.restore();
            }
        }
        c.restore();

        // nama game diketik + bar daya
        if (dt > 0.45f && dt < 1.5f) {
            String n = NAMA[gameDibuka];
            int huruf = Math.min(n.length(), (int) ((dt - 0.45f) * 22));
            teks(c, n.substring(0, huruf), cx, H - 17, 8, Color.WHITE);
            int nyala = (int) (isiDaya * 30);
            for (int i = 0; i < 30; i++) {
                float bx = cx - 45 + i * 3;
                isi(i < nyala ? (i < 20 ? CYAN : DARAH) : 0x33FFFFFF);
                c.drawRect(bx, H - 12, bx + 2.2f, H - 8, p);
            }
        }

        // bilah sinema atas-bawah
        isi(0xFF000000);
        c.drawRect(0, 0, W, 6 * terbang, p);
        c.drawRect(0, H - 6 * terbang, W, H, p);

        // kilatan putih saat meledak, lalu gelap sebelum game muncul
        if (dt >= 1.5f && dt < 1.75f) {
            isi(alfa(Color.WHITE, 1 - (dt - 1.5f) * 4));
            c.drawRect(0, 0, W, H, p);
        }
        if (dt > 2.15f) {
            isi(alfa(0xFF000000, (dt - 2.15f) * 5));
            c.drawRect(0, 0, W, H, p);
        }
    }

    // ================= SUARA (disintesis sendiri) =================
    static final class Bunyi {
        static final int TULANG = 0, TEBAS = 1, BUKA = 2, TUTUP = 3, LONCENG = 4, GERBANG = 5, INTRO = 6;
        private static final int R = 22050;
        private final AudioTrack[] trek = new AudioTrack[7];
        boolean aktif = true;
        int hitung;

        void main(int id) {
            if (!aktif) return;
            hitung++;
            try {
                AudioTrack t = trek[id];
                if (t == null) {
                    short[] s = buat(id);
                    t = trek[id] = new AudioTrack(AudioManager.STREAM_MUSIC, R, AudioFormat.CHANNEL_OUT_MONO,
                            AudioFormat.ENCODING_PCM_16BIT, s.length * 2, AudioTrack.MODE_STATIC);
                    t.write(s, 0, s.length);
                } else {
                    t.stop();
                    t.reloadStaticData();
                }
                t.play();
            } catch (IllegalStateException e) {
                trek[id] = null;
            }
        }

        void lepas() {
            for (int i = 0; i < trek.length; i++) {
                if (trek[i] != null) trek[i].release();
                trek[i] = null;
            }
        }

        private short[] buat(int id) {
            float[] lama = {.13f, .2f, .45f, .25f, .9f, 1.1f, 2.4f};
            float[] b = new float[(int) (lama[id] * R)];
            Random r = new Random(id);
            double f1 = 0, f2 = 0, f3 = 0;
            float halus = 0;
            for (int i = 0; i < b.length; i++) {
                float t = i / (float) R, k = i / (float) b.length;
                float acak = r.nextFloat() * 2 - 1;
                halus += (acak - halus) * 0.08f;
                float v;
                if (id == TULANG) {            // retakan tulang
                    f1 += 2 * Math.PI * (1500 - 900 * k) / R;
                    f2 += 2 * Math.PI * 180 / R;
                    v = (float) Math.sin(f1) * 0.55f * (float) Math.exp(-t * 35)
                            + (float) Math.sin(f2) * 0.6f * (float) Math.exp(-t * 30)
                            + acak * 0.6f * (float) Math.exp(-t * 180);
                } else if (id == TEBAS) {      // tebasan logam
                    f1 += 2 * Math.PI * (2100 - 1500 * k) / R;
                    f2 += 2 * Math.PI * 133 / R;
                    v = ((float) Math.sin(f1 + 3 * Math.sin(f2 * 7)) * 0.3f + acak * 0.25f * (1 - k))
                            * (float) Math.exp(-t * 16)
                            + (float) Math.sin(f2) * 0.6f * (float) Math.exp(-t * 14);
                } else if (id == BUKA || id == TUTUP) {   // hembusan gelap
                    float arah = id == BUKA ? k : 1 - k;
                    f1 += 2 * Math.PI * (70 + 260 * arah) / R;
                    v = ((float) Math.sin(f1) * 0.45f + halus * 1.6f * arah) * (float) Math.sin(Math.PI * k);
                } else if (id == LONCENG) {    // lonceng kematian
                    f1 += 2 * Math.PI * 220 / R;
                    f2 += 2 * Math.PI * 311 / R;
                    f3 += 2 * Math.PI * 587 / R;
                    v = (float) (Math.sin(f1) * 0.4 + Math.sin(f2) * 0.3 + Math.sin(f3) * 0.2)
                            * (float) Math.exp(-t * 4);
                } else if (id == INTRO) {      // desing naik lalu dentuman, pas dengan animasi
                    if (t < 1.5f) {
                        float n = t / 1.5f;
                        f1 += 2 * Math.PI * (80 + 900 * n * n) / R;
                        f2 += 2 * Math.PI * (6 + 30 * n) / R;
                        v = ((float) Math.sin(f1) * 0.3f + halus * n * 1.5f) * n
                                * (0.65f + 0.35f * (float) Math.sin(f2));
                    } else {
                        float m = t - 1.5f;
                        f3 += 2 * Math.PI * (35 + 130 * Math.exp(-m * 9)) / R;
                        v = (float) Math.sin(f3) * (float) Math.exp(-m * 3)
                                + acak * 0.5f * (float) Math.exp(-m * 12)
                                + halus * 1.2f * (float) Math.exp(-m * 4);
                    }
                } else {                       // gerbang: dentuman dan geraman
                    f1 += 2 * Math.PI * (40 + 90 * Math.exp(-t * 6)) / R;
                    f2 += 2 * Math.PI * (55 + 60 * k) / R;
                    float geram = (float) ((f2 / (2 * Math.PI)) % 1.0) * 2 - 1;
                    v = (float) Math.sin(f1) * (float) Math.exp(-t * 3) * 0.9f
                            + (geram * 0.3f + halus) * k * (1 - k) * 2
                            * (0.7f + 0.3f * (float) Math.sin(t * 90));
                }
                b[i] = v * Math.min(1, i / 40f) * Math.min(1, (b.length - i) / 200f);
            }
            short[] s = new short[b.length];
            for (int i = 0; i < b.length; i++) s[i] = (short) (Math.max(-1, Math.min(1, b[i])) * 30000);
            return s;
        }
    }
}
