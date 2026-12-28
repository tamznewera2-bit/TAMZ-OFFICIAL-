package com.tzx;

import android.app.ActivityManager;
import android.app.NotificationManager;
import android.content.ContentResolver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.text.Editable;
import android.text.InputFilter;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.hardware.camera2.CameraManager;
import android.media.AudioManager;
import android.net.Uri;
import android.os.BatteryManager;
import android.os.Build;
import android.os.SystemClock;
import android.provider.Settings;
import android.util.DisplayMetrics;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.Toast;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.lang.reflect.Method;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * Panel melayang TACTICAL ZONE X, gaya panel merah: badan hitam, tepi merah menyala,
 * 12 tombol bulat (6 kiri, 6 kanan), bar kecerahan/volume bersegmen, dan tab stick saat disembunyikan.
 */
public class TZXPanel extends View {

    // ---- ukuran unit panel (sama seperti versi sebelumnya) ----
    private static final float LEBAR = 620, TINGGI = 210, GESER_X = 30, TAB_W = 4, TAB_H = 58, LOGO_DP = 58;
    private static final long OTOMATIS_SEMBUNYI = 8000;

    // ---- warna (tema ungu TZX SPACE) ----
    private static final int UNGU = 0xFFC878FF, UNGU_GELAP = 0xFF4A1F7A, UNGU_TUA = 0xFF1E0C36;
    private static final int PINK = 0xFFFF3CC8;
    private static final int HITAM = 0xFF060408, ABU = 0xFFD2D2D2, PUTIH = 0xFFFFFFFF, REDUP = 0xFF8A8A92;
    private static final int[] WARNA_X = {0xFF00FF66, 0xFFFF1744, 0xFF00F0FF, 0xFFFFEA00, 0xFFFFFFFF, 0xFFD58CFF};

    // ---- 12 tombol: 0-5 kiri, 6-11 kanan ----
    private static final String[] UBIN = {"CROSSHAIR", "GAYA", "MONITOR", "FOKUS", "BOOST", "SMART DPI",
            "SALURAN", "MATIKAN", "ROTASI", "MUTE", "KOORDINAT", "KETUKAN"};
    private static final int[][] GAYA = {{3, 0}, {0, 1}, {2, 2}, {1, 4}, {3, 3}};   // {bentuk, warna}

    private static final String LINK_SALURAN = "https://whatsapp.com/channel/0029VbEVFLXHgZWdz1CniJ27";

    private static TZXPanel aktif;
    private static boolean senterNyala;
    /** true = awal login TZX SPACE: tampil logo lingkaran sampai pertama kali dibuka. */
    private static boolean logoAktif;
    private static Bitmap logoBmp;
    private static boolean logoGagal;

    private final TZXSpace pusat;
    private String dpiKetik = "";
    private static final int DPI_MIN = 300, DPI_MAX = 900;
    private EditText dpiEdit;
    private WindowManager.LayoutParams dpiEditLp;
    private final SharedPreferences prefs;
    private final WindowManager wm;
    private final WindowManager.LayoutParams lp;
    private final AudioManager audio;
    private final NotificationManager notif;
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
    private final Typeface huruf = Typeface.create("sans-serif-condensed", Typeface.BOLD);
    private final SimpleDateFormat jam = new SimpleDateFormat("HH:mm", Locale.US);
    private final long awal = SystemClock.elapsedRealtime();
    private final float skala;

    private boolean kecil, digeser, sibuk, diingatkan;
    private int halaman;               // 0 = panel utama, 1 = menu crosshair
    private int baterai, ram, ping = -1, bateraiAwal = -1, suhuX10;
    private float suhu, sentuhX, sentuhY, muncul;
    private int asalY, seret;          // seret: 1 = kecerahan, 2 = volume
    private long waktuMuncul;

    private final RectF kotakKurang = new RectF(372, 118, 392, 138);
    private final RectF kotakTambah = new RectF(468, 118, 488, 138);
    private final RectF kotakNyala = new RectF(150, 152, 270, 170);
    private final RectF kotakKembali = new RectF(290, 152, 410, 170);

    private final Runnable detak = new Runnable() {
        @Override
        public void run() {
            baca();
            invalidate();
            postDelayed(this, 2000);
        }
    };

    private final Runnable sembunyi = new Runnable() {
        @Override
        public void run() {
            if (halaman != 0) return;   // menu crosshair / SMART DPI tetap terbuka
            setKecil(true);
        }
    };

    // ================= PASANG / LEPAS (dipanggil TZXSpace) =================
    static void pasang(TZXSpace pusat, Context app, SharedPreferences prefs, int garisWarna, int aksen) {
        lepas();
        WindowManager wm = (WindowManager) app.getSystemService(Context.WINDOW_SERVICE);
        WindowManager.LayoutParams lp = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT, WindowManager.LayoutParams.WRAP_CONTENT,
                Build.VERSION.SDK_INT >= 26 ? 2038 : WindowManager.LayoutParams.TYPE_PHONE,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE, PixelFormat.TRANSLUCENT);
        lp.gravity = Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL;   // panel menempel di bawah
        lp.y = offsetBawah(app);
        if (Build.VERSION.SDK_INT >= 28) {
            lp.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
        }
        TZXPanel v = new TZXPanel(app, pusat, wm, lp, prefs);
        if (logoAktif) v.setKecil(true);
        try {
            wm.addView(v, lp);
            aktif = v;
            v.post(v.detak);
            v.waktuMuncul = SystemClock.uptimeMillis();
            v.jadwalSembunyi();
        } catch (Exception e) {
            Toast.makeText(app, "Panel tidak bisa ditampilkan", Toast.LENGTH_SHORT).show();
        }
    }

    static void lepas() {
        if (aktif == null) return;
        Context c = aktif.getContext();
        aktif.removeCallbacks(aktif.detak);
        aktif.removeCallbacks(aktif.sembunyi);
        aktif.tutupKeyboardDpi();
        try {
            aktif.wm.removeView(aktif);
        } catch (Exception ignored) {
        }
        aktif = null;
        if (senterNyala) setSenter(c, false);   // senter jangan tertinggal nyala
    }

    /** Dipanggil saat login TZX SPACE: panel awal berupa logo lingkaran. */
    static void tandaLogin() {
        logoAktif = true;
    }

    private TZXPanel(Context c, TZXSpace pusat, WindowManager wm, WindowManager.LayoutParams lp,
                     SharedPreferences prefs) {
        super(c);
        this.pusat = pusat;
        this.wm = wm;
        this.lp = lp;
        this.prefs = prefs;
        audio = (AudioManager) c.getSystemService(Context.AUDIO_SERVICE);
        notif = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        DisplayMetrics dm = c.getResources().getDisplayMetrics();
        float panjang = Math.max(dm.widthPixels, dm.heightPixels);
        skala = Math.min(dm.density * 1.2f, panjang * 0.74f / LEBAR);   // ukuran panel
    }

    /** Panel selalu mengecil sendiri setelah 8 detik tanpa disentuh. */
    /** Panel menempel di bawah layar. */
    private static int offsetBawah(Context c) {
        return 0;
    }

    private boolean autoHide() {
        return true;
    }

    /** Jadwalkan sembunyi otomatis hanya jika fitur AUTO-HIDE aktif. */
    private void jadwalSembunyi() {
        removeCallbacks(sembunyi);
        if (autoHide() && !kecil) postDelayed(sembunyi, OTOMATIS_SEMBUNYI);
    }

    // ================= DATA =================
    private void baca() {
        Intent b = getContext().registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        if (b != null) {
            int maks = b.getIntExtra(BatteryManager.EXTRA_SCALE, 100);
            if (maks > 0) baterai = b.getIntExtra(BatteryManager.EXTRA_LEVEL, 0) * 100 / maks;
            suhu = b.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) / 10f;
            suhuX10 = Math.round(suhu);
            if (b.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) != 0) bateraiAwal = -1;
            else if (bateraiAwal < 0) bateraiAwal = baterai;
        }
        ActivityManager am = (ActivityManager) getContext().getSystemService(Context.ACTIVITY_SERVICE);
        ActivityManager.MemoryInfo m = new ActivityManager.MemoryInfo();
        am.getMemoryInfo(m);
        if (m.totalMem > 0) ram = (int) (100 - m.availMem * 100 / m.totalMem);
        if (!diingatkan && menitMain() >= 60) {
            diingatkan = true;
            Toast.makeText(getContext(), "Sudah 1 jam main, istirahat sebentar", Toast.LENGTH_LONG).show();
        }
        if (sibuk) return;
        sibuk = true;
        new Thread(new Runnable() {
            @Override
            public void run() {
                final int nilai = TZXSpace.ukurPing();
                post(new Runnable() {
                    @Override
                    public void run() {
                        ping = nilai;
                        sibuk = false;
                        invalidate();
                    }
                });
            }
        }).start();
    }

    private long menitMain() {
        return (SystemClock.elapsedRealtime() - awal) / 60000;
    }

    /** Perkiraan sisa waktu baterai dari laju turunnya sejak main. */
    private String sisaBaterai() {
        if (bateraiAwal < 0) return "DICAS";
        int turun = bateraiAwal - baterai;
        if (turun < 1) return "MENGHITUNG";
        long menit = baterai * menitMain() / turun;
        return menit / 60 + "j " + menit % 60 + "m";
    }

    // ================= SHOW / HIDE =================
    private boolean diKanan() {
        return prefs.getBoolean("tacKanan", false);
    }

    private void setKecil(boolean k) {
        kecil = k;
        removeCallbacks(sembunyi);
        if (!k) {
            waktuMuncul = SystemClock.uptimeMillis();
            jadwalSembunyi();
        }
        if (k) {
            lp.gravity = Gravity.BOTTOM | (diKanan() ? Gravity.RIGHT : Gravity.LEFT);
            lp.x = 0;
            lp.y = prefs.getInt("tacY", 0);   // posisi garis ramping, dihitung dari bawah
            lp.flags |= WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN;
        } else {
            lp.gravity = Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL;
            lp.x = 0;
            lp.y = offsetBawah(getContext());
            lp.flags &= ~WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN;
        }
        requestLayout();
        invalidate();
        try {
            wm.updateViewLayout(this, lp);
        } catch (Exception ignored) {
        }
    }

    @Override
    protected void onMeasure(int w, int h) {
        float dp = getResources().getDisplayMetrics().density;
        if (logoMode()) {
            int d = (int) (LOGO_DP * dp);
            setMeasuredDimension(d, d);
        } else if (kecil) setMeasuredDimension((int) (TAB_W * dp), (int) (TAB_H * dp));
        else setMeasuredDimension((int) (LEBAR * skala), (int) (TINGGI * skala));
    }

    /** Tab saat disembunyikan: garis ramping pink-ungu yang menempel di tepi layar. */
    private void gambarGaris(Canvas c) {
        float dp = getResources().getDisplayMetrics().density;
        float w = getWidth(), h = getHeight();
        c.save();
        if (diKanan()) c.scale(-1, 1, w / 2, 0);
        RectF garis = new RectF(0, 0, w, h);
        p.setStyle(Paint.Style.FILL);
        p.setShader(new LinearGradient(0, 0, 0, h, PINK, UNGU, Shader.TileMode.CLAMP));
        c.drawRoundRect(garis, w / 2, w / 2, p);
        p.setShader(null);
        c.restore();
    }

    private boolean logoMode() {
        return kecil && logoAktif;
    }

    private Bitmap muatLogo() {
        if (logoBmp == null && !logoGagal) {
            try {
                InputStream in = getContext().getAssets().open("tzx_logo.png");
                logoBmp = BitmapFactory.decodeStream(in);
                in.close();
            } catch (Exception e) {
                logoGagal = true;
            }
        }
        return logoBmp;
    }

    /** Tombol logo lingkaran (hanya di awal login). Ketuk untuk membuka panel. */
    private void gambarLogo(Canvas c) {
        float w = getWidth(), h = getHeight();
        float cx = w / 2, cy = h / 2, r = Math.min(w, h) / 2 - 2;
        p.setShader(null);
        p.setStyle(Paint.Style.FILL);
        p.setColor(HITAM);
        c.drawCircle(cx, cy, r, p);
        p.setStyle(Paint.Style.STROKE);
        p.setColor(UNGU);
        p.setAlpha(70);
        p.setStrokeWidth(r * 0.14f);
        c.drawCircle(cx, cy, r - r * 0.07f, p);
        p.setAlpha(255);
        p.setStrokeWidth(2);
        c.drawCircle(cx, cy, r, p);
        p.setStyle(Paint.Style.FILL);
        Bitmap b = muatLogo();
        if (b != null) {
            float lebar = r * 1.3f, tinggi = lebar * b.getHeight() / (float) b.getWidth();
            c.drawBitmap(b, null, new RectF(cx - lebar / 2, cy - tinggi / 2, cx + lebar / 2, cy + tinggi / 2), p);
        } else {
            teks(c, "TZX", cx, cy + r * 0.25f, r * 0.7f, PUTIH);
        }
    }

    // ================= GAMBAR DASAR =================
    private Path bentuk(float... t) {
        Path q = new Path();
        q.moveTo(t[0], t[1]);
        for (int i = 2; i < t.length; i += 2) q.lineTo(t[i], t[i + 1]);
        q.close();
        return q;
    }

    private void teks(Canvas c, String s, float x, float y, float ukuran, int warna) {
        teks(c, s, x, y, ukuran, warna, true);
    }

    private void teks(Canvas c, String s, float x, float y, float ukuran, int warna, boolean tebal) {
        p.setStyle(Paint.Style.FILL);
        p.setShader(null);
        p.setTypeface(tebal ? huruf : Typeface.DEFAULT);
        p.setTextAlign(Paint.Align.CENTER);
        p.setTextSize(ukuran);
        p.setColor(warna);
        c.drawText(s, x, y, p);
    }

    /** Badan hitam dengan tepi merah bercahaya, sama seperti referensi merah. */
    private void gambarBadan(Canvas c, Path badan) {
        p.setShader(null);
        p.setStyle(Paint.Style.FILL);
        p.setColor(HITAM);
        c.drawPath(badan, p);
        p.setStyle(Paint.Style.STROKE);
        p.setColor(UNGU);
        p.setStrokeWidth(5);
        p.setAlpha(60);
        c.drawPath(badan, p);
        p.setStrokeWidth(1.4f);
        p.setAlpha(255);
        c.drawPath(badan, p);
    }

    /** Garis merah gelap di sisi luar, seperti lipatan pada referensi. */
    private void gambarLipatan(Canvas c) {
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(3);
        p.setColor(0xFF2A0E40);
        for (int k = 0; k < 5; k++) {
            float y = 118 + k * 12;
            c.drawLine(24, y, 38, y - 4, p);
            c.drawLine(536, y, 522, y - 4, p);
        }
        p.setStyle(Paint.Style.FILL);
    }

    /** Tombol bulat dengan ikon dan label di bawahnya. */
    private void tombol(Canvas c, int i, boolean on) {
        float cx = pusatX(i), cy = pusatY(i);
        p.setStyle(Paint.Style.FILL);
        p.setShader(null);
        p.setColor(on ? 0xFF3A1464 : 0xFF0F0818);
        c.drawCircle(cx, cy, 13, p);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(on ? 2.4f : 1.3f);
        p.setColor(on ? UNGU : PUTIH);
        c.drawCircle(cx, cy, 13, p);
        c.save();
        c.translate(cx, cy);
        c.scale(1.35f, 1.35f);
        ikon(c, i, 0, 0);
        c.restore();
        teks(c, UBIN[i], cx, cy + 26, UBIN[i].length() > 7 ? 4.3f : 5.4f, on ? PUTIH : ABU);
    }

    private float pusatX(int i) {
        if (i < 6) return 130 + (i % 3) * 28;
        return 430 - ((i - 6) % 3) * 28;
    }

    private float pusatY(int i) {
        return (i % 6) < 3 ? 118 : 162;
    }

    private RectF ubin(int i) {
        float cx = pusatX(i), cy = pusatY(i);
        return new RectF(cx - 14, cy - 14, cx + 14, cy + 26);
    }

    private boolean dndAktif() {
        return Build.VERSION.SDK_INT >= 23
                && notif.getCurrentInterruptionFilter() != NotificationManager.INTERRUPTION_FILTER_ALL;
    }

    private boolean rotasiOtomatis() {
        return Settings.System.getInt(getContext().getContentResolver(),
                Settings.System.ACCELEROMETER_ROTATION, 1) == 1;
    }

    private boolean menyala(int i) {
        switch (i) {
            case 0: return prefs.getBoolean("cross", false);
            case 2: return pusat.monitorTampil();
            case 3: return dndAktif();
            case 8: return rotasiOtomatis();
            case 9: return Build.VERSION.SDK_INT >= 23 && audio.isStreamMute(AudioManager.STREAM_MUSIC);
            case 10: return Settings.System.getInt(getContext().getContentResolver(), "pointer_location", 0) == 1;
            case 11: return Settings.System.getInt(getContext().getContentResolver(), "show_touches", 0) == 1;
            default: return false;
        }
    }

    /** Ikon kecil di dalam tombol bulat, tiap fitur punya warnanya sendiri. */
    private void ikon(Canvas c, int i, float x, float y) {
        p.setShader(null);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(1.6f);
        switch (i) {
            case 0:   // crosshair: pink
                p.setColor(PINK);
                c.drawCircle(x, y, 3.5f, p);
                c.drawLine(x - 6, y, x - 2.5f, y, p);
                c.drawLine(x + 2.5f, y, x + 6, y, p);
                c.drawLine(x, y - 6, x, y - 2.5f, p);
                c.drawLine(x, y + 2.5f, x, y + 6, p);
                break;
            case 1:   // gaya: cyan belah ketupat
                p.setColor(0xFF7FE8FF);
                c.drawPath(bentuk(x, y - 5, x + 5, y, x, y + 5, x - 5, y), p);
                break;
            case 2:   // monitor: batang cyan, ungu, pink
                p.setStyle(Paint.Style.FILL);
                p.setColor(0xFF7FE8FF);
                c.drawRect(x - 5, y + 1, x - 2.5f, y + 5, p);
                p.setColor(UNGU);
                c.drawRect(x - 1, y - 2, x + 1, y + 5, p);
                p.setColor(PINK);
                c.drawRect(x + 2.5f, y - 4, x + 5, y + 5, p);
                break;
            case 3:   // jangan ganggu: bulan sabit lilac dengan bintang kecil
                p.setStrokeWidth(2.4f);
                p.setColor(UNGU);
                c.drawArc(new RectF(x - 5, y - 5, x + 5, y + 5), 60, 240, false, p);
                p.setStyle(Paint.Style.FILL);
                p.setColor(0xFFF2E6FF);
                c.drawCircle(x + 4, y - 4, 1.1f, p);
                break;
            case 4:   // boost: petir kuning
                p.setStyle(Paint.Style.FILL);
                p.setColor(0xFFFFEA00);
                c.drawPath(bentuk(x + 1.5f, y - 6, x - 3.5f, y + 1, x, y + 1, x - 1.5f, y + 6, x + 3.5f, y - 1, x, y - 1), p);
                break;
            case 5:   // smart dpi: layar dengan panah kiri-kanan
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(1.4f);
                p.setColor(0xFF7FE8FF);
                c.drawRoundRect(new RectF(x - 5, y - 5, x + 5, y + 3), 1.5f, 1.5f, p);
                c.drawLine(x - 3, y - 1, x + 3, y - 1, p);
                c.drawLine(x - 3, y - 1, x - 1.5f, y - 2.5f, p);
                c.drawLine(x + 3, y - 1, x + 1.5f, y + 0.5f, p);
                break;
            case 6:   // saluran: gelembung chat hijau WhatsApp
                p.setColor(0xFF25D366);
                c.drawRoundRect(new RectF(x - 6, y - 4.5f, x + 6, y + 3.5f), 3, 3, p);
                c.drawPath(bentuk(x - 3, y + 3.5f, x - 4, y + 6, x + 0.5f, y + 3.5f), p);
                break;
            case 7:   // matikan: X merah
                p.setStrokeWidth(2f);
                p.setColor(0xFFFF4D6D);
                c.drawLine(x - 4, y - 4, x + 4, y + 4, p);
                c.drawLine(x + 4, y - 4, x - 4, y + 4, p);
                break;
            case 8:   // rotasi: busur panah cyan
                p.setColor(0xFF7FE8FF);
                c.drawArc(new RectF(x - 5, y - 5, x + 5, y + 5), 40, 280, false, p);
                c.drawLine(x + 4, y - 5, x + 4, y - 1, p);
                break;
            case 9:   // mute: speaker pink
                p.setColor(PINK);
                c.drawPath(bentuk(x - 6, y - 2, x - 2.5f, y - 2, x + 1, y - 5, x + 1, y + 5, x - 2.5f, y + 2, x - 6, y + 2), p);
                c.drawArc(new RectF(x + 1, y - 3, x + 5, y + 3), -50, 100, false, p);
                break;
            case 10:  // koordinat: sumbu cyan dengan titik
                p.setStyle(Paint.Style.STROKE);
                p.setColor(0xFF00F0FF);
                c.drawLine(x - 5, y - 5, x - 5, y + 5, p);
                c.drawLine(x - 5, y + 5, x + 5, y + 5, p);
                p.setStyle(Paint.Style.FILL);
                c.drawCircle(x + 1.5f, y - 1.5f, 1.6f, p);
                break;
            case 11:  // ketuk: tangan menunjuk dengan riak di ujung jari
                p.setStyle(Paint.Style.FILL);
                p.setColor(PUTIH);
                c.drawRoundRect(new RectF(x - 1.7f, y - 6f, x + 1.7f, y + 1f), 1.7f, 1.7f, p);   // telunjuk
                c.drawRoundRect(new RectF(x - 3.8f, y - 1f, x + 3.8f, y + 5.5f), 2.5f, 2.5f, p); // telapak
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(1.2f);
                c.drawArc(new RectF(x - 3f, y - 9f, x + 3f, y - 3f), 215, 110, false, p);         // riak ketukan
                break;
            default:
                break;
        }
    }

    /** Bar bersegmen (6 segmen): segmen menyala sesuai nilai 0..1. */
    private void bar(Canvas c, float x, float nilai, String nama) {
        int nyala = Math.round(Math.max(0, Math.min(1, nilai)) * 6);
        p.setStyle(Paint.Style.FILL);
        p.setShader(null);
        for (int k = 0; k < 6; k++) {
            float top = 96 + k * 9;
            boolean lit = (5 - k) < nyala;
            p.setColor(lit ? UNGU : UNGU_TUA);
            c.drawRoundRect(new RectF(x, top, x + 12, top + 5), 1.2f, 1.2f, p);
        }
        teks(c, nama, x + 6, 156, 4.2f, REDUP, false);
    }

    /** Gauge cincin dengan busur 270 derajat, glow ungu, nilai di tengah, dan label di atas. */
    private void gaugeCincin(Canvas c, float cx, float cy, float nilai, String angka, String nama) {
        float r = 16;
        RectF busur = new RectF(cx - r, cy - r, cx + r, cy + r);
        float frac = Math.max(0, Math.min(1, nilai));
        p.setShader(null);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeWidth(3);
        p.setColor(UNGU_TUA);
        c.drawArc(busur, 135, 270, false, p);
        if (frac > 0) {
            p.setStrokeWidth(7);
            p.setColor(UNGU);
            p.setAlpha(50);
            c.drawArc(busur, 135, 270 * frac, false, p);
            p.setAlpha(255);
            p.setStrokeWidth(2.5f);
            c.drawArc(busur, 135, 270 * frac, false, p);
        }
        p.setStrokeCap(Paint.Cap.BUTT);
        teks(c, angka, cx, cy + 2.5f, 6.5f, PUTIH);
        teks(c, nama, cx, cy - r - 4, 4.4f, REDUP, false);
    }

    /** Menu kiri/kanan, gauge tengah, dan bar. */
    private void gambarPanel(Canvas c) {
        // chevron atas dan bayangan gelap
        p.setStyle(Paint.Style.FILL);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(3);
        p.setColor(UNGU);
        c.drawPath(bentuk(266, 61, 280, 72, 294, 61), p);
        p.setStyle(Paint.Style.FILL);
        p.setColor(UNGU_GELAP);
        c.drawPath(bentuk(246, 84, 354, 84, 340, 92, 260, 92), p);

        // kotak tengah hitam dengan tepi merah
        Path tengah = bentuk(228, 100, 332, 100, 346, 180, 214, 180);
        p.setStyle(Paint.Style.FILL);
        p.setColor(HITAM);
        c.drawPath(tengah, p);
        p.setStyle(Paint.Style.STROKE);
        p.setColor(UNGU);
        p.setStrokeWidth(1.2f);
        c.drawLine(228, 100, 214, 180, p);
        c.drawLine(332, 100, 346, 180, p);
        p.setStyle(Paint.Style.FILL);
        teks(c, "PING " + (ping < 0 ? "--" : ping + "ms") + "  \u2022  " + jam.format(new Date()), 280, 114, 5.2f, ABU, false);
        teks(c, "TZX SPACE", 280, 132, 16, PUTIH);
        teks(c, "TACTICAL ZONE X", 280, 146, 5, ABU, false);
        // ikon bawah: timer dan baterai
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(1.2f);
        p.setColor(PUTIH);
        c.drawCircle(258, 168, 4, p);
        c.drawLine(258, 168, 258, 165.5f, p);
        c.drawRect(298, 165, 306, 170, p);
        p.setStyle(Paint.Style.FILL);
        c.drawRect(299, 166, 299 + 6 * Math.max(0, Math.min(100, baterai)) / 100f, 169, p);

        // gauge cincin kiri (suhu) dan kanan (RAM)
        gaugeCincin(c, 50, 152, (suhu - 25) / 25f, suhuX10 + "\u00B0", "SUHU");
        gaugeCincin(c, 510, 152, ram / 100f, ram + "%", "RAM");

        // bar kecerahan (kiri) dan volume (kanan)
        bar(c, 92, terang(), "TERANG");
        bar(c, 456, volume(), "SUARA");

        // 12 tombol bulat
        for (int i = 0; i < UBIN.length; i++) tombol(c, i, menyala(i));
    }

    // ================= SMART DPI =================
    private void bukaDpi() {
        halaman = 2;
        dpiKetik = "";
    }

    /** Angka yang diketik, -1 kalau belum valid. */
    private int angkaDpi() {
        try {
            return Integer.parseInt(dpiKetik);
        } catch (Exception e) {
            return -1;
        }
    }

    /** DPI sistem: makin besar angka yang diketik, makin kecil DPI sistem, jadi layar makin luas. 600 = DPI asli. */
    private int dpiSistem(int nilai) {
        int asli = prefs.getInt("dpiAsli", getResources().getDisplayMetrics().densityDpi);
        return Math.round(asli * 600f / nilai);
    }

    private void gambarDpi(Canvas c) {
        p.setShader(null);
        teks(c, "SMART DPI", 280, 40, 12, UNGU);
        String info = "KETUK KOTAK LALU KETIK  \u2022  MAX 300 - 900";
        int nilai = angkaDpi();
        if (nilai >= DPI_MIN && nilai <= DPI_MAX) info += "  \u2022  DPI SISTEM " + dpiSistem(nilai);
        teks(c, info, 280, 76, 5, ABU, false);

        p.setStyle(Paint.Style.FILL);
        p.setColor(0xFF0F0818);
        c.drawRoundRect(new RectF(180, 82, 380, 108), 6, 6, p);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(1.2f);
        p.setColor(UNGU);
        c.drawRoundRect(new RectF(180, 82, 380, 108), 6, 6, p);
        p.setStyle(Paint.Style.FILL);
        if (dpiKetik.length() == 0) teks(c, "KETUK UNTUK KETIK", 280, 99, 5.5f, REDUP, false);
        else teks(c, dpiKetik, 280, 101, 11, PUTIH);

        kotakDpi(c, new RectF(100, 118, 220, 138), "APPLY", UNGU);
        kotakDpi(c, new RectF(240, 118, 360, 138), "RESET", PINK);
        kotakDpi(c, new RectF(380, 118, 500, 138), "KEMBALI", ABU);
    }

    private void kotakDpi(Canvas c, RectF r, String label, int warna) {
        p.setStyle(Paint.Style.FILL);
        p.setColor(0xFF0F0818);
        c.drawRoundRect(r, 6, 6, p);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(1.2f);
        p.setColor(warna);
        c.drawRoundRect(r, 6, 6, p);
        p.setStyle(Paint.Style.FILL);
        teks(c, label, r.centerX(), r.centerY() + 2.2f, 5.6f, PUTIH);
    }

    /** Kotak kecil transparan yang bisa fokus, supaya keyboard HP muncul walau panel overlay tidak fokus. */
    private void bukaKeyboardDpi() {
        if (dpiEdit != null) return;
        final EditText et = new EditText(getContext());
        et.setInputType(InputType.TYPE_CLASS_NUMBER);
        et.setFilters(new InputFilter[]{new InputFilter.LengthFilter(3)});
        et.setTextColor(0x00000000);
        et.setBackgroundColor(0x00000000);
        et.setText("");
        et.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int a, int b, int c) {
            }

            @Override
            public void onTextChanged(CharSequence s, int a, int b, int c) {
                dpiKetik = s.toString();
                invalidate();
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });
        dpiEditLp = new WindowManager.LayoutParams(1, 1,
                Build.VERSION.SDK_INT >= 26 ? 2038 : WindowManager.LayoutParams.TYPE_PHONE,
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL, PixelFormat.TRANSLUCENT);
        dpiEditLp.gravity = Gravity.TOP | Gravity.START;
        dpiEditLp.softInputMode = WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_VISIBLE;
        try {
            wm.addView(et, dpiEditLp);
        } catch (Exception e) {
            return;
        }
        dpiEdit = et;
        et.postDelayed(new Runnable() {
            @Override
            public void run() {
                et.requestFocus();
                InputMethodManager imm = (InputMethodManager) getContext().getSystemService(Context.INPUT_METHOD_SERVICE);
                if (imm != null) imm.showSoftInput(et, InputMethodManager.SHOW_FORCED);
            }
        }, 200);
    }

    private void tutupKeyboardDpi() {
        if (dpiEdit == null) return;
        InputMethodManager imm = (InputMethodManager) getContext().getSystemService(Context.INPUT_METHOD_SERVICE);
        if (imm != null) imm.hideSoftInputFromWindow(dpiEdit.getWindowToken(), 0);
        try {
            wm.removeView(dpiEdit);
        } catch (Exception ignored) {
        }
        dpiEdit = null;
    }

    private void dpiSentuh(float x, float y, int aksi) {
        if (aksi != MotionEvent.ACTION_UP) return;
        if (y > 82 && y < 108 && x > 180 && x < 380) {
            bukaKeyboardDpi();
        } else if (y > 118 && y < 138) {
            if (x > 100 && x < 220) terapkanDpi(true);
            else if (x > 240 && x < 360) terapkanDpi(false);
            else if (x > 380 && x < 500) {
                tutupKeyboardDpi();
                halaman = 0;
            }
        } else if (y < 76 && x > 236 && x < 324) {
            tutupKeyboardDpi();
            halaman = 0;
            setKecil(true);
        }
    }

    /** Pasang DPI yang diketik lewat Shizuku (wm density). Reset mengembalikan DPI asli. */
    private void terapkanDpi(final boolean pasang) {
        tutupKeyboardDpi();
        final int nilai = angkaDpi();
        if (pasang && (nilai < DPI_MIN || nilai > DPI_MAX)) {
            Toast.makeText(getContext(), "DPI harus 300 sampai 900", Toast.LENGTH_SHORT).show();
            return;
        }
        if (!pasang) dpiKetik = "";
        new Thread(new Runnable() {
            @Override
            public void run() {
                boolean hasil;
                if (pasang) {
                    // DPI asli dibaca dari sistem supaya hitungannya tidak ikut DPI yang sudah diubah
                    String keluaran = shizukuOutput("wm density");
                    int asli = prefs.getInt("dpiAsli", getResources().getDisplayMetrics().densityDpi);
                    if (keluaran != null) {
                        java.util.regex.Matcher m = java.util.regex.Pattern.compile("Physical density: (\\d+)").matcher(keluaran);
                        if (m.find()) asli = Integer.parseInt(m.group(1));
                    }
                    prefs.edit().putInt("dpiAsli", asli).apply();
                    hasil = shizukuJalankan("wm density " + Math.round(asli * 600f / nilai));
                } else {
                    hasil = shizukuJalankan("wm density reset");
                }
                final boolean ok = hasil;
                post(new Runnable() {
                    @Override
                    public void run() {
                        Toast.makeText(getContext(), !ok ? "Shizuku belum aktif"
                                : pasang ? "DPI diterapkan" : "DPI dikembalikan", Toast.LENGTH_SHORT).show();
                        invalidate();
                    }
                });
            }
        }).start();
    }

    // ================= MENU CROSSHAIR =================
    private void gambarMenuCross(Canvas c) {
        int bentukX = prefs.getInt("cBentuk", 0), warna = prefs.getInt("cWarna", 0), ukuran = prefs.getInt("cUkuran", 8);
        boolean on = prefs.getBoolean("cross", false);
        teks(c, "CROSSHAIR", 280, 40, 12, UNGU);
        for (int i = 0; i < 4; i++) {
            float cx = 150 + i * 80, cy = 88;
            RectF r = new RectF(cx - 22, cy - 22, cx + 22, cy + 22);
            p.setStyle(Paint.Style.FILL);
            p.setColor(bentukX == i ? 0xFF3A1464 : 0xFF0F0818);
            c.drawCircle(cx, cy, 22, p);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(bentukX == i ? 2 : 1);
            p.setColor(bentukX == i ? UNGU : PUTIH);
            c.drawCircle(cx, cy, 22, p);
            c.save();
            c.translate(cx, cy);
            TZXSpace.Crosshair.lukis(c, p, i, WARNA_X[warna], 9);
            c.restore();
        }
        for (int i = 0; i < 6; i++) {
            float x = 150 + i * 36, y = 128;
            p.setStyle(Paint.Style.FILL);
            p.setColor(WARNA_X[i]);
            c.drawCircle(x, y, 8, p);
            if (warna == i) {
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(1.5f);
                p.setColor(PUTIH);
                c.drawCircle(x, y, 11, p);
            }
        }
        teks(c, "-", kotakKurang.centerX(), 132, 14, PUTIH);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(1);
        p.setColor(UNGU);
        c.drawRoundRect(kotakKurang, 3, 3, p);
        c.drawRoundRect(kotakTambah, 3, 3, p);
        teks(c, "+", kotakTambah.centerX(), 132, 14, PUTIH);
        teks(c, "UKURAN " + ukuran, 430, 132, 6, PUTIH);

        p.setStyle(Paint.Style.FILL);
        p.setColor(on ? 0xFF3A1464 : UNGU_TUA);
        c.drawRoundRect(kotakNyala, 6, 6, p);
        p.setStyle(Paint.Style.STROKE);
        p.setColor(UNGU);
        c.drawRoundRect(kotakNyala, 6, 6, p);
        c.drawRoundRect(kotakKembali, 6, 6, p);
        teks(c, on ? "CROSSHAIR: ON" : "CROSSHAIR: OFF", kotakNyala.centerX(), 163, 6.5f, PUTIH);
        teks(c, "KEMBALI", kotakKembali.centerX(), 163, 6.5f, PUTIH);
    }

    private void menuCross(float x, float y) {
        for (int i = 0; i < 4; i++) {
            float cx = 150 + i * 80;
            if (Math.hypot(x - cx, y - 88) <= 22) {
                prefs.edit().putInt("cBentuk", i).putBoolean("cross", true).apply();
                pusat.segarCross();
                return;
            }
        }
        for (int i = 0; i < 6; i++) {
            if (Math.hypot(x - (150 + i * 36), y - 128) <= 10) {
                prefs.edit().putInt("cWarna", i).putBoolean("cross", true).apply();
                pusat.segarCross();
                return;
            }
        }
        if (kotakKurang.contains(x, y) || kotakTambah.contains(x, y)) {
            int u = prefs.getInt("cUkuran", 8) + (kotakKurang.contains(x, y) ? -1 : 1);
            prefs.edit().putInt("cUkuran", Math.max(3, Math.min(30, u))).putBoolean("cross", true).apply();
            pusat.segarCross();
        } else if (kotakNyala.contains(x, y)) {
            prefs.edit().putBoolean("cross", !prefs.getBoolean("cross", false)).apply();
            pusat.segarCross();
        } else if (kotakKembali.contains(x, y)) {
            halaman = 0;
        }
    }

    // ================= FUNGSI =================
    private float volume() {
        return audio.getStreamVolume(AudioManager.STREAM_MUSIC)
                / (float) Math.max(1, audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC));
    }

    private float terang() {
        return Settings.System.getInt(getContext().getContentResolver(),
                Settings.System.SCREEN_BRIGHTNESS, 128) / 255f;
    }

    private void bukaHalaman(Intent i, String pesan) {
        if (pesan != null) Toast.makeText(getContext(), pesan, Toast.LENGTH_LONG).show();
        try {
            getContext().startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        } catch (Exception e) {
            Toast.makeText(getContext(), "Menu tidak ada di HP ini", Toast.LENGTH_SHORT).show();
        }
    }

    /** Bar: area y 96..146, atas = penuh. */
    private void geserSlider(float y) {
        float nilai = Math.max(0, Math.min(1, (146 - y) / 50f));
        if (seret == 1) {
            if (Build.VERSION.SDK_INT >= 23 && !Settings.System.canWrite(getContext())) {
                seret = 0;
                bukaHalaman(new Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS,
                        Uri.parse("package:" + getContext().getPackageName())),
                        "Izinkan ubah setelan sistem untuk mengatur kecerahan");
                return;
            }
            Settings.System.putInt(getContext().getContentResolver(), Settings.System.SCREEN_BRIGHTNESS_MODE,
                    Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL);
            Settings.System.putInt(getContext().getContentResolver(), Settings.System.SCREEN_BRIGHTNESS,
                    Math.max(2, Math.round(nilai * 255)));
        } else if (seret == 2) {
            try {
                audio.setStreamVolume(AudioManager.STREAM_MUSIC,
                        Math.round(nilai * audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC)), 0);
            } catch (SecurityException ignored) {
            }
        }
        invalidate();
    }

    private void ubahDnd() {
        if (Build.VERSION.SDK_INT < 23) return;
        if (!notif.isNotificationPolicyAccessGranted()) {
            bukaHalaman(new Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS),
                    "Izinkan akses Jangan Ganggu");
            return;
        }
        boolean nyala = !dndAktif();
        notif.setInterruptionFilter(nyala ? NotificationManager.INTERRUPTION_FILTER_PRIORITY
                : NotificationManager.INTERRUPTION_FILTER_ALL);
    }

    /** Senter (torch) lewat CameraManager; tidak perlu izin kamera. */
    static boolean setSenter(Context c, boolean on) {
        if (Build.VERSION.SDK_INT < 23) return false;
        try {
            CameraManager cm = (CameraManager) c.getSystemService(Context.CAMERA_SERVICE);
            cm.setTorchMode(cm.getCameraIdList()[0], on);
            senterNyala = on;
            return true;
        } catch (Exception e) {
            senterNyala = false;
            return false;
        }
    }

    private void toggleSenter() {
        if (!setSenter(getContext(), !senterNyala)) {
            Toast.makeText(getContext(), "Senter tidak bisa dipakai di HP ini", Toast.LENGTH_SHORT).show();
        }
    }

    /** Auto-rotate: ubah setelan sistem (butuh izin ubah setelan). */
    private void toggleRotasi() {
        if (Build.VERSION.SDK_INT >= 23 && !Settings.System.canWrite(getContext())) {
            bukaHalaman(new Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS,
                    Uri.parse("package:" + getContext().getPackageName())),
                    "Izinkan ubah setelan sistem untuk mengatur rotasi");
            return;
        }
        ContentResolver cr = getContext().getContentResolver();
        try {
            Settings.System.putInt(cr, Settings.System.ACCELEROMETER_ROTATION, rotasiOtomatis() ? 0 : 1);
        } catch (Exception e) {
            Toast.makeText(getContext(), "Rotasi tidak bisa diubah", Toast.LENGTH_SHORT).show();
        }
    }

    private void toggleMute() {
        if (Build.VERSION.SDK_INT < 23) return;
        audio.setStreamMute(AudioManager.STREAM_MUSIC, !audio.isStreamMute(AudioManager.STREAM_MUSIC));
    }

    private void bukaTzx() {
        getContext().startActivity(new Intent(getContext(), TzxSpaceActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP));
    }

    /** Buka saluran WhatsApp TZX SPACE. */
    private void bukaSaluran() {
        try {
            getContext().startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(LINK_SALURAN))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        } catch (Exception e) {
            Toast.makeText(getContext(), "Buka WhatsApp dulu ya", Toast.LENGTH_SHORT).show();
        }
    }

    private void bukaWifi() {
        try {
            getContext().startActivity(new Intent(Settings.ACTION_WIFI_SETTINGS)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        } catch (Exception e) {
            Toast.makeText(getContext(), "Pengaturan WiFi tidak bisa dibuka", Toast.LENGTH_SHORT).show();
        }
    }

    private void bukaBluetooth() {
        try {
            getContext().startActivity(new Intent(Settings.ACTION_BLUETOOTH_SETTINGS)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        } catch (Exception e) {
            Toast.makeText(getContext(), "Pengaturan Bluetooth tidak bisa dibuka", Toast.LENGTH_SHORT).show();
        }
    }

    private void boostRam() {
        ActivityManager am = (ActivityManager) getContext().getSystemService(Context.ACTIVITY_SERVICE);
        int dibersihkan = 0;
        List<ActivityManager.RunningAppProcessInfo> daftar = am.getRunningAppProcesses();
        if (daftar != null) {
            for (ActivityManager.RunningAppProcessInfo pr : daftar) {
                if (pr.processName.equals(getContext().getPackageName())
                        || pr.processName.startsWith("com.dts.freefire")) continue;
                if (pr.importance > ActivityManager.RunningAppProcessInfo.IMPORTANCE_VISIBLE) {
                    am.killBackgroundProcesses(pr.processName);
                    dibersihkan++;
                }
            }
        }
        Runtime.getRuntime().gc();
        Toast.makeText(getContext(), "Boost: " + dibersihkan + " proses latar dibersihkan", Toast.LENGTH_SHORT).show();
    }

    private void tekanUbin(int i) {
        switch (i) {
            case 0:
                halaman = 1;
                break;
            case 1: {
                int n = (prefs.getInt("gaya", 0) + 1) % GAYA.length;
                prefs.edit().putInt("gaya", n).putInt("cBentuk", GAYA[n][0]).putBoolean("cross", true).apply();
                pusat.segarCross();
                break;
            }
            case 2:
                prefs.edit().putBoolean("hud", !pusat.monitorTampil()).apply();
                pusat.segarMonitor();
                break;
            case 3:
                ubahDnd();
                break;
            case 4:
                boostRam();
                break;
            case 5:
                bukaDpi();
                break;
            case 6:
                bukaSaluran();
                break;
            case 7:
                lepas();
                break;
            case 8:
                toggleRotasi();
                break;
            case 9:
                toggleMute();
                break;
            case 10:
                toggleAturan("pointer_location");   // koordinat sentuh di layar
                break;
            default:
                toggleAturan("show_touches");       // tampilkan ketukan
                break;
        }
    }

    /** Jalankan perintah shell lewat Shizuku (izin shell, tanpa root). Tidak butuh dependensi compile. */
    private static boolean shizukuJalankan(String perintah) {
        try {
            Class<?> kelas = Class.forName("rikka.shizuku.Shizuku");
            boolean aktif = (Boolean) kelas.getMethod("pingBinder").invoke(null);
            int izin = (Integer) kelas.getMethod("checkSelfPermission").invoke(null);
            if (!aktif || izin != PackageManager.PERMISSION_GRANTED) return false;
            Method m = kelas.getDeclaredMethod("newProcess", String[].class, String[].class, String.class);
            m.setAccessible(true);
            Process pr = (Process) m.invoke(null, new String[]{"sh", "-c", perintah}, null, null);
            pr.waitFor();
            return pr.exitValue() == 0;
        } catch (Throwable t) {
            return false;
        }
    }

    /** Jalankan perintah shell lewat Shizuku dan kembalikan outputnya. null kalau Shizuku belum aktif. */
    static String shizukuOutput(String perintah) {
        try {
            Class<?> kelas = Class.forName("rikka.shizuku.Shizuku");
            boolean aktif = (Boolean) kelas.getMethod("pingBinder").invoke(null);
            int izin = (Integer) kelas.getMethod("checkSelfPermission").invoke(null);
            if (!aktif || izin != PackageManager.PERMISSION_GRANTED) return null;
            Method m = kelas.getDeclaredMethod("newProcess", String[].class, String[].class, String.class);
            m.setAccessible(true);
            Process pr = (Process) m.invoke(null, new String[]{"sh", "-c", perintah}, null, null);
            BufferedReader br = new BufferedReader(new InputStreamReader(pr.getInputStream()));
            StringBuilder sb = new StringBuilder();
            String baris;
            while ((baris = br.readLine()) != null) sb.append(baris).append('\n');
            br.close();
            pr.waitFor();
            return sb.toString();
        } catch (Throwable t) {
            return null;
        }
    }

    /** Nyalakan/matikan pengaturan sistem (0/1): lewat Shizuku kalau aktif, kalau tidak lewat izin biasa. */
    private void toggleAturan(final String kunci) {
        final int baru = Settings.System.getInt(getContext().getContentResolver(), kunci, 0) == 1 ? 0 : 1;
        new Thread(new Runnable() {
            @Override
            public void run() {
                final boolean lewatShizuku = shizukuJalankan(
                        "settings put global development_settings_enabled 1; settings put system " + kunci + " " + baru);
                post(new Runnable() {
                    @Override
                    public void run() {
                        if (lewatShizuku) {
                            invalidate();
                            return;
                        }
                        if (Build.VERSION.SDK_INT >= 23 && !Settings.System.canWrite(getContext())) {
                            bukaHalaman(new Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS,
                                    Uri.parse("package:" + getContext().getPackageName())),
                                    "Shizuku belum aktif, izinkan ubah setelan sistem dulu");
                            return;
                        }
                        try {
                            Settings.System.putInt(getContext().getContentResolver(), kunci, baru);
                        } catch (Exception e) {
                            Toast.makeText(getContext(), "Gagal ubah setelan sistem", Toast.LENGTH_SHORT).show();
                        }
                        invalidate();
                    }
                });
            }
        }).start();
    }

    // ================= GAMBAR UTAMA =================
    /** Badan dilebarkan 5% dari pusat supaya panel lebih lebar ke samping. */
    private static float lx(float x) {
        return 280 + (x - 280) * 1.05f;
    }

    @Override
    protected void onDraw(Canvas c) {
        c.save();
        c.scale(skala, skala);
        if (kecil) {
            c.restore();
            if (logoMode()) gambarLogo(c);
            else gambarGaris(c);
            return;
        }
        // animasi turun dari atas saat ditampilkan
        muncul = Math.min(1, (SystemClock.uptimeMillis() - waktuMuncul) / 260f);
        float sisa = 1 - muncul;
        c.translate(GESER_X, sisa * sisa * sisa * TINGGI);

        Path badan = bentuk(lx(90), 70, lx(190), 70, lx(206), 58, lx(354), 58, lx(370), 70, lx(470), 70,
                lx(536), 118, lx(552), 148, lx(546), 190, lx(452), 196, lx(426), 190, lx(134), 190,
                lx(108), 196, lx(14), 190, lx(8), 160, lx(24), 118);
        gambarBadan(c, badan);
        if (halaman == 1) gambarMenuCross(c);
        else if (halaman == 2) gambarDpi(c);
        else gambarPanel(c);

        c.restore();
        if (muncul < 1) postInvalidateOnAnimation();
        else postInvalidateDelayed(40);
    }

    // ================= SENTUH =================
    @Override
    public boolean onTouchEvent(MotionEvent e) {
        float x = e.getX() / skala - GESER_X, y = e.getY() / skala;
        int aksi = e.getActionMasked();
        if (kecil) {   // tab stick: ketuk = tampilkan, geser = naik turun atau pindah sisi
            if (aksi == MotionEvent.ACTION_DOWN) {
                sentuhX = e.getRawX();
                sentuhY = e.getRawY();
                asalY = lp.y;
                digeser = false;
            } else if (aksi == MotionEvent.ACTION_MOVE) {
                float dy = e.getRawY() - sentuhY;
                if (Math.abs(dy) > 16 || Math.abs(e.getRawX() - sentuhX) > 60) digeser = true;
                if (digeser) {
                    int maks = Math.max(0, getResources().getDisplayMetrics().heightPixels - getHeight());
                    lp.y = Math.max(0, Math.min(maks, asalY - (int) dy));   // gravity bawah: turun = y berkurang
                    wm.updateViewLayout(this, lp);
                }
            } else if (aksi == MotionEvent.ACTION_UP) {
                if (!digeser) {
                    if (logoMode()) logoAktif = false;   // logo sudah dibuka: berikutnya garis ramping
                    setKecil(false);
                } else {
                    float lebarLayar = getResources().getDisplayMetrics().widthPixels;
                    float jauh = e.getRawX() - sentuhX;
                    boolean kanan = Math.abs(jauh) > lebarLayar / 4 ? jauh > 0 : diKanan();
                    prefs.edit().putBoolean("tacKanan", kanan).putInt("tacY", lp.y).apply();
                    setKecil(true);
                }
            }
            return true;
        }

        removeCallbacks(sembunyi);
        if (halaman == 2) {
            dpiSentuh(x, y, aksi);
            invalidate();
            return true;
        }
        if (aksi == MotionEvent.ACTION_DOWN) {
            sentuhY = y;
            sentuhX = x;
            boolean tinggi = y > 94 && y < 150;
            seret = halaman == 0 && tinggi && x > 86 && x < 110 ? 1
                    : halaman == 0 && tinggi && x > 450 && x < 474 ? 2 : 0;
        }
        if (seret > 0 && (aksi == MotionEvent.ACTION_DOWN || aksi == MotionEvent.ACTION_MOVE)) geserSlider(y);
        if (aksi == MotionEvent.ACTION_UP || aksi == MotionEvent.ACTION_CANCEL) {
            jadwalSembunyi();
        }
        if (aksi != MotionEvent.ACTION_UP) return true;

        if (seret > 0) {
            seret = 0;
            return true;
        }
        performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
        if (halaman == 1) {
            menuCross(x, y);
            invalidate();
            return true;
        }
        if ((y < 76 && x > 236 && x < 324) || sentuhY - y > 40) {   // chevron ∨ di atas atau usap ke atas
            setKecil(true);
        } else if (y > 150 && y < 170 && x > 250 && x < 310) {
            Toast.makeText(getContext(), "Baterai " + baterai + "%  \u2022  sisa \u00B1 " + sisaBaterai(), Toast.LENGTH_SHORT).show();
        } else {
            for (int i = 0; i < UBIN.length; i++) {
                if (ubin(i).contains(x, y)) tekanUbin(i);
            }
        }
        invalidate();
        return true;
    }
}
