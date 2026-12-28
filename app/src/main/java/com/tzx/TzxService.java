package com.tzx;

import android.app.ActivityManager;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.Process;

import java.util.List;

/**
 * Mengecek apakah TZX SPACE masih ada di recent apps. Begitu tugasnya hilang (di-swipe / ditutup),
 * service berhenti dan proses ditutup supaya overlay ikut hilang. Tanpa notifikasi.
 */
public class TzxService extends Service {
    private static final long JEDA_CEK = 1500;   // ms

    /** true saat sedang dibersihkan: overlay tidak boleh muncul lagi. */
    private static boolean sedangBersih = false;

    private final Handler jaga = new Handler(Looper.getMainLooper());

    /** Cek berkala: masih ada tugas TZX SPACE atau tidak. */
    private final Runnable cekTugas = new Runnable() {
        @Override
        public void run() {
            if (sedangBersih) return;
            if (adaTugas(TzxService.this)) {
                jaga.postDelayed(this, JEDA_CEK);
            } else {
                bersihkan();
            }
        }
    };

    /** Dipakai TZX SPACE: true = sudah dibersihkan, jangan pasang overlay lagi. */
    static boolean sudahBersih() {
        return sedangBersih;
    }

    /** Apakah aplikasi TZX SPACE masih punya tugas di recent apps. */
    private static boolean adaTugas(Context c) {
        try {
            ActivityManager am = (ActivityManager) c.getSystemService(Context.ACTIVITY_SERVICE);
            if (am == null) return true;
            if (Build.VERSION.SDK_INT >= 21) {
                List<ActivityManager.AppTask> tugas = am.getAppTasks();
                return tugas != null && !tugas.isEmpty();
            }
        } catch (Exception ignored) {
        }
        return true;   // versi lama: anggap masih ada, jangan mematikan sendiri
    }

    /** Dipertahankan supaya pemanggilan dari TZX SPACE tetap aman. Notifikasi sudah dihapus. */
    static void segar(Context c, boolean menunggu) {
    }

    /** Bersihkan: service berhenti, proses ditutup (overlay ikut hilang). */
    private void bersihkan() {
        sedangBersih = true;
        jaga.removeCallbacksAndMessages(null);
        stopSelf();
        Process.killProcess(Process.myPid());
    }

    @Override
    public int onStartCommand(Intent in, int flags, int id) {
        if (sedangBersih) {
            stopSelf();
            return START_NOT_STICKY;
        }
        jaga.removeCallbacks(cekTugas);
        jaga.postDelayed(cekTugas, JEDA_CEK);
        return START_NOT_STICKY;
    }

    /** Dipanggil saat TZX SPACE di-swipe dari recent apps: langsung bersihkan. */
    @Override
    public void onTaskRemoved(Intent rootIntent) {
        super.onTaskRemoved(rootIntent);
        sedangBersih = true;
        jaga.removeCallbacks(cekTugas);
        jaga.postDelayed(new Runnable() {
            @Override
            public void run() {
                bersihkan();
            }
        }, 300);
    }

    @Override
    public void onDestroy() {
        jaga.removeCallbacksAndMessages(null);
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
