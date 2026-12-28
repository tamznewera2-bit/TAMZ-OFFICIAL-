package com.tzx;

import android.animation.*;
import android.app.*;
import android.content.*;
import android.content.Intent;
import android.content.res.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.media.*;
import android.net.*;
import android.net.Uri;
import android.os.*;
import android.os.Bundle;
import android.text.*;
import android.text.style.*;
import android.util.*;
import android.view.*;
import android.view.View;
import android.view.View.*;
import android.view.animation.*;
import android.webkit.*;
import android.widget.*;
import android.widget.CompoundButton;
import androidx.annotation.*;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.DialogFragment;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import com.AndroidSketchwareMaster.*;
import com.AndroidSketchwareMaster.ShizukuMaster;
import com.AndroidSketchwareMaster.ShizukuShell;
import com.AndroidSketchwareMaster.ShizukuShell.OnProcessCompleteListener;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.bottomnavigation.BottomNavigationView.OnNavigationItemSelectedListener;
import com.tzx.databinding.*;
import java.io.*;
import java.io.InputStream;
import java.text.*;
import java.util.*;
import java.util.regex.*;
import org.json.*;
import rikka.shizuku.Shizuku;

import rikka.shizuku.Shizuku;
import android.content.pm.PackageManager;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.pm.PackageManager.NameNotFoundException;

public class MainActivity extends AppCompatActivity {
	
	private MainBinding binding;
	
	private Intent intent = new Intent();
	private ShizukuMaster shizuku;
	
	@Override
	protected void onCreate(Bundle _savedInstanceState) {
		super.onCreate(_savedInstanceState);
		binding = MainBinding.inflate(getLayoutInflater());
		setContentView(binding.getRoot());
		initialize(_savedInstanceState);
		initializeLogic();
	}
	
	private void initialize(Bundle _savedInstanceState) {
		
		binding.imageview4.setOnClickListener(new View.OnClickListener() {
			@Override
			public void onClick(View _view) {
				try {
					Intent intent = new Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
					intent.setData(android.net.Uri.parse("package:" + getPackageName()));
					intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
					startActivity(intent);
				} catch (Exception e) {
					Toast.makeText(getApplicationContext(), "Info aplikasi tidak bisa dibuka", Toast.LENGTH_SHORT).show();
				}
			}
		});
		
		binding.linear49.setOnClickListener(new View.OnClickListener() {
			@Override
			public void onClick(View _view) {
				// TZX SPACE: animasi masuk (tempel di onClick tombol MainActivity)
				final android.view.ViewGroup akar = (android.view.ViewGroup) getWindow().getDecorView();
				if (akar.findViewWithTag("tzxmasuk") == null) {
					final TZXSpace.Bunyi suara = new TZXSpace.Bunyi();
					final android.view.View layar = new android.view.View(MainActivity.this) {
						final long mulai = android.os.SystemClock.uptimeMillis();
						final android.graphics.Paint p = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG
						| android.graphics.Paint.SUBPIXEL_TEXT_FLAG);
						boolean pindah;
						
						float halus(float v) {
							v = v < 0 ? 0 : (v > 1 ? 1 : v);
							return v * v * (3 - 2 * v);
						}
						
						int alfa(int warna, float a) {
							int v = (int) (255 * Math.max(0, Math.min(1, a)));
							return (v << 24) | (warna & 0xFFFFFF);
						}
						
						void segiEnam(android.graphics.Canvas c, float x, float y, float r, float putar, int warna, float tebal) {
							android.graphics.Path q = new android.graphics.Path();
							for (int i = 0; i < 6; i++) {
								double a = Math.toRadians(i * 60 + putar);
								float px = x + (float) Math.cos(a) * r, py = y + (float) Math.sin(a) * r;
								if (i == 0) q.moveTo(px, py);
								else q.lineTo(px, py);
							}
							q.close();
							p.setStyle(android.graphics.Paint.Style.STROKE);
							p.setStrokeWidth(tebal);
							p.setColor(warna);
							c.drawPath(q, p);
						}
						
						void tulis(android.graphics.Canvas c, String s, float x, float y, float ukuran, int warna) {
							p.setStyle(android.graphics.Paint.Style.FILL);
							p.setTypeface(android.graphics.Typeface.create("sans-serif-condensed",
							android.graphics.Typeface.BOLD_ITALIC));
							p.setTextAlign(android.graphics.Paint.Align.CENTER);
							p.setTextSize(ukuran);
							p.setColor(warna);
							c.drawText(s, x, y, p);
						}
						
						@Override
						protected void onDraw(android.graphics.Canvas c) {
							float dt = (android.os.SystemClock.uptimeMillis() - mulai) / 1000f;
							float w = getWidth(), h = getHeight(), cx = w / 2, cy = h / 2;
							float u = Math.min(w, h) / 100f;
							int ungu = 0xFFB026FF, merah = 0xFFFF1744, cyan = 0xFF38F8FF;
							float masuk = halus(dt / 0.35f);
							float isi = Math.max(0, Math.min(1, (dt - 0.3f) / 1.2f));
							float ledak = Math.max(0, Math.min(1, (dt - 1.5f) / 0.7f));
							
							c.drawColor(alfa(0xFF07020F, masuk));
							p.setStyle(android.graphics.Paint.Style.FILL);
							p.setShader(new android.graphics.RadialGradient(cx, cy, u * (40 + isi * 50),
							alfa(ungu, 0.6f * masuk), 0x00000000, android.graphics.Shader.TileMode.CLAMP));
							c.drawCircle(cx, cy, u * (40 + isi * 50), p);
							p.setShader(null);
							
							// garis energi tersedot ke tengah, lalu menyembur saat meledak
							java.util.Random acak = new java.util.Random(9);
							for (int i = 0; i < 80; i++) {
								float fase = (acak.nextFloat() + dt * (0.7f + isi + ledak)) % 1f;
								double a = acak.nextFloat() * Math.PI * 2;
								float jarak = u * (12 + (ledak > 0 ? fase : 1 - fase) * 90);
								float panjang = u * (2 + 8 * fase);
								p.setStrokeWidth(u * 0.4f);
								p.setStyle(android.graphics.Paint.Style.STROKE);
								p.setColor(alfa(i % 2 == 0 ? cyan : ungu, fase * masuk));
								c.drawLine(cx + (float) Math.cos(a) * jarak, cy + (float) Math.sin(a) * jarak,
								cx + (float) Math.cos(a) * (jarak + panjang), cy + (float) Math.sin(a) * (jarak + panjang), p);
							}
							
							// cincin segi enam mengunci, lalu pecah keluar
							for (int i = 0; i < 4; i++) {
								float k = halus(dt * 1.6f - i * 0.22f);
								float r = u * (20 + i * 7 + (1 - k) * 70 + ledak * ledak * (60 + i * 25));
								segiEnam(c, cx, cy, r, dt * (i % 2 == 0 ? 80 : -110) + i * 15,
								alfa(i % 2 == 0 ? ungu : merah, k * (1 - ledak)), u * (1.2f - i * 0.2f));
							}
							
							if (dt < 1.5f) {
								tulis(c, "TZX", cx, cy + u * 5, u * 15, alfa(0xFFFFFFFF, masuk));
								p.setStyle(android.graphics.Paint.Style.FILL);
								for (int i = 0; i < 20; i++) {
									float x = cx - u * 30 + i * u * 3;
									p.setColor(i < isi * 20 ? (i < 14 ? cyan : merah) : 0x33FFFFFF);
									c.drawRect(x, h - u * 14, x + u * 2.2f, h - u * 11, p);
								}
								tulis(c, "MEMUAT " + (int) (isi * 100) + "%", cx, h - u * 6, u * 4, alfa(cyan, masuk));
							} else {
								float k = halus((dt - 1.5f) / 0.25f);
								c.save();
								c.scale(2.6f - 1.6f * k, 2.6f - 1.6f * k, cx, cy);
								float geser = u * (0.5f + 2 * (1 - halus((dt - 1.7f) * 4)));
								tulis(c, "TZX SPACE", cx - geser, cy + u * 5, u * 15, alfa(cyan, k));
								tulis(c, "TZX SPACE", cx + geser, cy + u * 5, u * 15, alfa(merah, k));
								tulis(c, "TZX SPACE", cx, cy + u * 5, u * 15, alfa(0xFFFFFFFF, k));
								c.restore();
								if (dt < 1.75f) c.drawColor(alfa(0xFFFFFFFF, 1 - (dt - 1.5f) * 4));
							}
							
							if (dt >= 2.2f && !pindah) {
								pindah = true;
								startActivity(new android.content.Intent(MainActivity.this, TzxSpaceActivity.class));
								overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
								postDelayed(new Runnable() {
									@Override
									public void run() {
										suara.lepas();
										akar.removeView(akar.findViewWithTag("tzxmasuk"));
									}
								}, 600);
							}
							if (!pindah) invalidate();
						}
					};
					layar.setTag("tzxmasuk");
					layar.setClickable(true);
					akar.addView(layar, new android.view.ViewGroup.LayoutParams(-1, -1));
					suara.main(TZXSpace.Bunyi.INTRO);
				}
				
			}
		});
		
		binding.linear63.setOnClickListener(new View.OnClickListener() {
			@Override
			public void onClick(View _view) {
				try {
					android.content.SharedPreferences sp = getSharedPreferences("tzx_res", MODE_PRIVATE);
					int ow = sp.getInt("orig_w", 0);
					int oh = sp.getInt("orig_h", 0);
					int odpi = sp.getInt("orig_dpi", 0);
					
					String[] cmdSize = (ow == 0) ? new String[]{"wm", "size", "reset"} : new String[]{"wm", "size", ow + "x" + oh};
					String[] cmdDpi = (odpi == 0) ? new String[]{"wm", "density", "reset"} : new String[]{"wm", "density", String.valueOf(odpi)};
					
					java.lang.Process p1 = rikka.shizuku.Shizuku.newProcess(cmdSize, null, null);
					p1.waitFor();
					java.lang.Process p2 = rikka.shizuku.Shizuku.newProcess(cmdDpi, null, null);
					p2.waitFor();
					
					((android.widget.EditText) findViewById(R.id.editwidth)).setText("");
					((android.widget.EditText) findViewById(R.id.editheight)).setText("");
					((android.widget.EditText) findViewById(R.id.editdpi)).setText("");
					
					android.widget.Toast.makeText(MainActivity.this, "Dikembalikan", android.widget.Toast.LENGTH_LONG).show();
				} catch (Exception e) {
					android.widget.Toast.makeText(MainActivity.this, "Gagal: " + e.getMessage(), android.widget.Toast.LENGTH_LONG).show();
				}
			}
		});
		
		binding.linear64.setOnClickListener(new View.OnClickListener() {
			@Override
			public void onClick(View _view) {
				try {
					android.widget.EditText _ew = (android.widget.EditText) findViewById(R.id.editwidth);
					android.widget.EditText _eh = (android.widget.EditText) findViewById(R.id.editheight);
					android.widget.EditText _ed = (android.widget.EditText) findViewById(R.id.editdpi);
					
					String sW = _ew.getText().toString().trim();
					String sH = _eh.getText().toString().trim();
					String sDpi = _ed.getText().toString().trim();
					if (sW.isEmpty() || sH.isEmpty() || sDpi.isEmpty()) return;
					
					int w = Integer.parseInt(sW);
					int h = Integer.parseInt(sH);
					int dpi = Integer.parseInt(sDpi);
					
					android.content.SharedPreferences sp = getSharedPreferences("tzx_res", MODE_PRIVATE);
					if (!sp.contains("orig_w")) {
						android.util.DisplayMetrics dm = getResources().getDisplayMetrics();
						android.graphics.Point size = new android.graphics.Point();
						getWindowManager().getDefaultDisplay().getRealSize(size);
						sp.edit().putInt("orig_w", size.x).putInt("orig_h", size.y).putInt("orig_dpi", dm.densityDpi).apply();
					}
					
					java.lang.Process p1 = rikka.shizuku.Shizuku.newProcess(new String[]{"wm", "size", w + "x" + h}, null, null);
					p1.waitFor();
					java.lang.Process p2 = rikka.shizuku.Shizuku.newProcess(new String[]{"wm", "density", String.valueOf(dpi)}, null, null);
					p2.waitFor();
					
					android.widget.Toast.makeText(MainActivity.this, "Diterapkan: " + w + "x" + h + " | DPI " + dpi, android.widget.Toast.LENGTH_LONG).show();
				} catch (Exception e) {
					android.widget.Toast.makeText(MainActivity.this, "Gagal: " + e.getMessage(), android.widget.Toast.LENGTH_LONG).show();
				}
			}
		});
		
		binding.switch1.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
			@Override
			public void onCheckedChanged(CompoundButton _param1, boolean _param2) {
				final boolean _isChecked = _param2;
				if (_isChecked) {
					// MADE BY SHOUKAKU07 || BlackTails
					// SUBSCRIBE DLU DONG Ch. HiddenPrjkt
					
					if (_isChecked) {
						try {
							java.lang.Process process = Shizuku.newProcess(new String[]{"settings", "put", "system", "peak_refresh_rate", "120.0"}, null, null);
							BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()));
							StringBuilder output = new StringBuilder();
							
							String line;
							while ((line = reader.readLine()) != null) {
								output.append(line).append("\n");
							}
							process = Shizuku.newProcess(new String[]{"settings", "put", "system", "min_refresh_rate", "60.0"}, null, null);
							reader = new BufferedReader(new InputStreamReader(process.getInputStream()));
							while ((line = reader.readLine()) != null) {
								output.append(line).append("\n");
							}
							reader.close();
						} catch (Exception e) {
							e.printStackTrace();
						}
					} else {
						try {
							java.lang.Process process = Shizuku.newProcess(new String[]{"settings", "delete", "system", "peak_refresh_rate"}, null, null);
							BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()));
							StringBuilder output = new StringBuilder();
							
							String line;
							while ((line = reader.readLine()) != null) {
								output.append(line).append("\n");
							}
							process = Shizuku.newProcess(new String[]{"settings", "delete", "system", "min_refresh_rate"}, null, null);
							reader = new BufferedReader(new InputStreamReader(process.getInputStream()));
							while ((line = reader.readLine()) != null) {
								output.append(line).append("\n");
							}
							reader.close();
						} catch (Exception e) {
							e.printStackTrace();
						}
					}
				} else {
					// MADE BY SHOUKAKU07 || BlackTails
					// SUBSCRIBE DLU DONG Ch. HiddenPrjkt
					
					if (_isChecked) {
						try {
							java.lang.Process process = Shizuku.newProcess(new String[]{"settings", "put", "system", "peak_refresh_rate", "120.0"}, null, null);
							BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()));
							StringBuilder output = new StringBuilder();
							
							String line;
							while ((line = reader.readLine()) != null) {
								output.append(line).append("\n");
							}
							process = Shizuku.newProcess(new String[]{"settings", "put", "system", "min_refresh_rate", "60.0"}, null, null);
							reader = new BufferedReader(new InputStreamReader(process.getInputStream()));
							while ((line = reader.readLine()) != null) {
								output.append(line).append("\n");
							}
							reader.close();
						} catch (Exception e) {
							e.printStackTrace();
						}
					} else {
						try {
							java.lang.Process process = Shizuku.newProcess(new String[]{"settings", "delete", "system", "peak_refresh_rate"}, null, null);
							BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()));
							StringBuilder output = new StringBuilder();
							
							String line;
							while ((line = reader.readLine()) != null) {
								output.append(line).append("\n");
							}
							process = Shizuku.newProcess(new String[]{"settings", "delete", "system", "min_refresh_rate"}, null, null);
							reader = new BufferedReader(new InputStreamReader(process.getInputStream()));
							while ((line = reader.readLine()) != null) {
								output.append(line).append("\n");
							}
							reader.close();
						} catch (Exception e) {
							e.printStackTrace();
						}
					}
				}
			}
		});
		
		binding.switch2.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
			@Override
			public void onCheckedChanged(CompoundButton _param1, boolean _param2) {
				final boolean _isChecked = _param2;
				if (_isChecked) {
					// MADE BY SHOUKAKU07 || BlackTails
					// SUBSCRIBE DLU DONG Ch. HiddenPrjkt
					
					if (_isChecked) {
						try {
							java.lang.Process process = Shizuku.newProcess(new String[]{"settings", "put", "global", "window_animation_scale", "0.5"}, null, null);
							BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()));
							StringBuilder output = new StringBuilder();
							
							String line;
							while ((line = reader.readLine()) != null) {
								output.append(line).append("\n");
							}
							process = Shizuku.newProcess(new String[]{"settings", "put", "global", "transition_animation_scale", "0.5"}, null, null);
							reader = new BufferedReader(new InputStreamReader(process.getInputStream()));
							while ((line = reader.readLine()) != null) {
								output.append(line).append("\n");
							}
							process = Shizuku.newProcess(new String[]{"settings", "put", "global", "animator_duration_scale", "0.5"}, null, null);
							reader = new BufferedReader(new InputStreamReader(process.getInputStream()));
							while ((line = reader.readLine()) != null) {
								output.append(line).append("\n");
							}
							reader.close();
						} catch (Exception e) {
							e.printStackTrace();
						}
					} else {
						try {
							java.lang.Process process = Shizuku.newProcess(new String[]{"settings", "put", "global", "window_animation_scale", "1.0"}, null, null);
							BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()));
							StringBuilder output = new StringBuilder();
							
							String line;
							while ((line = reader.readLine()) != null) {
								output.append(line).append("\n");
							}
							process = Shizuku.newProcess(new String[]{"settings", "put", "global", "transition_animation_scale", "1.0"}, null, null);
							reader = new BufferedReader(new InputStreamReader(process.getInputStream()));
							while ((line = reader.readLine()) != null) {
								output.append(line).append("\n");
							}
							process = Shizuku.newProcess(new String[]{"settings", "put", "global", "animator_duration_scale", "1.0"}, null, null);
							reader = new BufferedReader(new InputStreamReader(process.getInputStream()));
							while ((line = reader.readLine()) != null) {
								output.append(line).append("\n");
							}
							reader.close();
						} catch (Exception e) {
							e.printStackTrace();
						}
					}
				} else {
					// MADE BY SHOUKAKU07 || BlackTails
					// SUBSCRIBE DLU DONG Ch. HiddenPrjkt
					
					if (_isChecked) {
						try {
							java.lang.Process process = Shizuku.newProcess(new String[]{"settings", "put", "global", "window_animation_scale", "0.5"}, null, null);
							BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()));
							StringBuilder output = new StringBuilder();
							
							String line;
							while ((line = reader.readLine()) != null) {
								output.append(line).append("\n");
							}
							process = Shizuku.newProcess(new String[]{"settings", "put", "global", "transition_animation_scale", "0.5"}, null, null);
							reader = new BufferedReader(new InputStreamReader(process.getInputStream()));
							while ((line = reader.readLine()) != null) {
								output.append(line).append("\n");
							}
							process = Shizuku.newProcess(new String[]{"settings", "put", "global", "animator_duration_scale", "0.5"}, null, null);
							reader = new BufferedReader(new InputStreamReader(process.getInputStream()));
							while ((line = reader.readLine()) != null) {
								output.append(line).append("\n");
							}
							reader.close();
						} catch (Exception e) {
							e.printStackTrace();
						}
					} else {
						try {
							java.lang.Process process = Shizuku.newProcess(new String[]{"settings", "put", "global", "window_animation_scale", "1.0"}, null, null);
							BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()));
							StringBuilder output = new StringBuilder();
							
							String line;
							while ((line = reader.readLine()) != null) {
								output.append(line).append("\n");
							}
							process = Shizuku.newProcess(new String[]{"settings", "put", "global", "transition_animation_scale", "1.0"}, null, null);
							reader = new BufferedReader(new InputStreamReader(process.getInputStream()));
							while ((line = reader.readLine()) != null) {
								output.append(line).append("\n");
							}
							process = Shizuku.newProcess(new String[]{"settings", "put", "global", "animator_duration_scale", "1.0"}, null, null);
							reader = new BufferedReader(new InputStreamReader(process.getInputStream()));
							while ((line = reader.readLine()) != null) {
								output.append(line).append("\n");
							}
							reader.close();
						} catch (Exception e) {
							e.printStackTrace();
						}
					}
				}
			}
		});
		
		binding.switch3.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
			@Override
			public void onCheckedChanged(CompoundButton _param1, boolean _param2) {
				final boolean _isChecked = _param2;
				if (_isChecked) {
					// MADE BY SHOUKAKU07 || BlackTails
					// SUBSCRIBE DLU DONG Ch. HiddenPrjkt
					
					if (_isChecked) {
						try {
							java.lang.Process process = Shizuku.newProcess(new String[]{"echo", "'performance'", ">", "/sys/devices/system/cpu/cpu0/cpufreq/scaling_governor"}, null, null);
							BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()));
							StringBuilder output = new StringBuilder();
							
							String line;
							while ((line = reader.readLine()) != null) {
								output.append(line).append("\n");
							}
							process = Shizuku.newProcess(new String[]{"echo", "'performance'", ">", "/sys/devices/system/cpu/cpu1/cpufreq/scaling_governor"}, null, null);
							reader = new BufferedReader(new InputStreamReader(process.getInputStream()));
							while ((line = reader.readLine()) != null) {
								output.append(line).append("\n");
							}
							process = Shizuku.newProcess(new String[]{"echo", "'performance'", ">", "/sys/devices/system/cpu/cpu2/cpufreq/scaling_governor"}, null, null);
							reader = new BufferedReader(new InputStreamReader(process.getInputStream()));
							while ((line = reader.readLine()) != null) {
								output.append(line).append("\n");
							}
							process = Shizuku.newProcess(new String[]{"echo", "'performance'", ">", "/sys/devices/system/cpu/cpu3/cpufreq/scaling_governor"}, null, null);
							reader = new BufferedReader(new InputStreamReader(process.getInputStream()));
							while ((line = reader.readLine()) != null) {
								output.append(line).append("\n");
							}
							process = Shizuku.newProcess(new String[]{"am", "kill-all"}, null, null);
							reader = new BufferedReader(new InputStreamReader(process.getInputStream()));
							while ((line = reader.readLine()) != null) {
								output.append(line).append("\n");
							}
							reader.close();
						} catch (Exception e) {
							e.printStackTrace();
						}
					} else {
						try {
							java.lang.Process process = Shizuku.newProcess(new String[]{"echo", "'ondemand'", ">", "/sys/devices/system/cpu/cpu0/cpufreq/scaling_governor"}, null, null);
							BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()));
							StringBuilder output = new StringBuilder();
							
							String line;
							while ((line = reader.readLine()) != null) {
								output.append(line).append("\n");
							}
							process = Shizuku.newProcess(new String[]{"echo", "'ondemand'", ">", "/sys/devices/system/cpu/cpu1/cpufreq/scaling_governor"}, null, null);
							reader = new BufferedReader(new InputStreamReader(process.getInputStream()));
							while ((line = reader.readLine()) != null) {
								output.append(line).append("\n");
							}
							process = Shizuku.newProcess(new String[]{"echo", "'ondemand'", ">", "/sys/devices/system/cpu/cpu2/cpufreq/scaling_governor"}, null, null);
							reader = new BufferedReader(new InputStreamReader(process.getInputStream()));
							while ((line = reader.readLine()) != null) {
								output.append(line).append("\n");
							}
							process = Shizuku.newProcess(new String[]{"echo", "'ondemand'", ">", "/sys/devices/system/cpu/cpu3/cpufreq/scaling_governor"}, null, null);
							reader = new BufferedReader(new InputStreamReader(process.getInputStream()));
							while ((line = reader.readLine()) != null) {
								output.append(line).append("\n");
							}
							reader.close();
						} catch (Exception e) {
							e.printStackTrace();
						}
					}
				} else {
					// MADE BY SHOUKAKU07 || BlackTails
					// SUBSCRIBE DLU DONG Ch. HiddenPrjkt
					
					if (_isChecked) {
						try {
							java.lang.Process process = Shizuku.newProcess(new String[]{"echo", "'performance'", ">", "/sys/devices/system/cpu/cpu0/cpufreq/scaling_governor"}, null, null);
							BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()));
							StringBuilder output = new StringBuilder();
							
							String line;
							while ((line = reader.readLine()) != null) {
								output.append(line).append("\n");
							}
							process = Shizuku.newProcess(new String[]{"echo", "'performance'", ">", "/sys/devices/system/cpu/cpu1/cpufreq/scaling_governor"}, null, null);
							reader = new BufferedReader(new InputStreamReader(process.getInputStream()));
							while ((line = reader.readLine()) != null) {
								output.append(line).append("\n");
							}
							process = Shizuku.newProcess(new String[]{"echo", "'performance'", ">", "/sys/devices/system/cpu/cpu2/cpufreq/scaling_governor"}, null, null);
							reader = new BufferedReader(new InputStreamReader(process.getInputStream()));
							while ((line = reader.readLine()) != null) {
								output.append(line).append("\n");
							}
							process = Shizuku.newProcess(new String[]{"echo", "'performance'", ">", "/sys/devices/system/cpu/cpu3/cpufreq/scaling_governor"}, null, null);
							reader = new BufferedReader(new InputStreamReader(process.getInputStream()));
							while ((line = reader.readLine()) != null) {
								output.append(line).append("\n");
							}
							process = Shizuku.newProcess(new String[]{"am", "kill-all"}, null, null);
							reader = new BufferedReader(new InputStreamReader(process.getInputStream()));
							while ((line = reader.readLine()) != null) {
								output.append(line).append("\n");
							}
							reader.close();
						} catch (Exception e) {
							e.printStackTrace();
						}
					} else {
						try {
							java.lang.Process process = Shizuku.newProcess(new String[]{"echo", "'ondemand'", ">", "/sys/devices/system/cpu/cpu0/cpufreq/scaling_governor"}, null, null);
							BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()));
							StringBuilder output = new StringBuilder();
							
							String line;
							while ((line = reader.readLine()) != null) {
								output.append(line).append("\n");
							}
							process = Shizuku.newProcess(new String[]{"echo", "'ondemand'", ">", "/sys/devices/system/cpu/cpu1/cpufreq/scaling_governor"}, null, null);
							reader = new BufferedReader(new InputStreamReader(process.getInputStream()));
							while ((line = reader.readLine()) != null) {
								output.append(line).append("\n");
							}
							process = Shizuku.newProcess(new String[]{"echo", "'ondemand'", ">", "/sys/devices/system/cpu/cpu2/cpufreq/scaling_governor"}, null, null);
							reader = new BufferedReader(new InputStreamReader(process.getInputStream()));
							while ((line = reader.readLine()) != null) {
								output.append(line).append("\n");
							}
							process = Shizuku.newProcess(new String[]{"echo", "'ondemand'", ">", "/sys/devices/system/cpu/cpu3/cpufreq/scaling_governor"}, null, null);
							reader = new BufferedReader(new InputStreamReader(process.getInputStream()));
							while ((line = reader.readLine()) != null) {
								output.append(line).append("\n");
							}
							reader.close();
						} catch (Exception e) {
							e.printStackTrace();
						}
					}
				}
			}
		});
		
		binding.linear74.setOnClickListener(new View.OnClickListener() {
			@Override
			public void onClick(View _view) {
				intent.setAction(Intent.ACTION_VIEW);
				intent.setData(Uri.parse("https://whatsapp.com/channel/0029VbEcUxH3AzNNzKivMf2i"));
				startActivity(intent);
			}
		});
		
		binding.linear78.setOnClickListener(new View.OnClickListener() {
			@Override
			public void onClick(View _view) {
				// ===== DIALOG TZX - YANG TADI =====
				final android.app.Dialog dialogHapus = new android.app.Dialog(MainActivity.this);
				dialogHapus.requestWindowFeature(android.view.Window.FEATURE_NO_TITLE);
				dialogHapus.setCancelable(false);
				dialogHapus.setCanceledOnTouchOutside(false);
				
				android.widget.LinearLayout cardHapus = new android.widget.LinearLayout(MainActivity.this);
				cardHapus.setOrientation(android.widget.LinearLayout.VERTICAL);
				cardHapus.setGravity(android.view.Gravity.CENTER_HORIZONTAL);
				cardHapus.setPadding(64, 52, 64, 44);
				
				android.graphics.drawable.GradientDrawable bgCardHapus = new android.graphics.drawable.GradientDrawable(
				android.graphics.drawable.GradientDrawable.Orientation.TOP_BOTTOM,
				new int[]{0xFF22103D, 0xFF0A0614}
				);
				bgCardHapus.setCornerRadius(60);
				bgCardHapus.setStroke(3, 0xFFC878FF);
				cardHapus.setBackground(bgCardHapus);
				cardHapus.setElevation(30);
				
				android.widget.TextView tvMerek = new android.widget.TextView(MainActivity.this);
				tvMerek.setText("T A C T I C A L   Z O N E   X");
				tvMerek.setTextColor(0xFFE0B0FF);
				tvMerek.setTextSize(11);
				tvMerek.setTypeface(null, android.graphics.Typeface.BOLD);
				tvMerek.setGravity(android.view.Gravity.CENTER);
				cardHapus.addView(tvMerek);
				
				android.widget.TextView iconHapus = new android.widget.TextView(MainActivity.this);
				iconHapus.setText("!");
				iconHapus.setTextColor(0xFFC878FF);
				iconHapus.setTextSize(40);
				iconHapus.setTypeface(null, android.graphics.Typeface.BOLD);
				iconHapus.setGravity(android.view.Gravity.CENTER);
				android.graphics.drawable.GradientDrawable bgIcon = new android.graphics.drawable.GradientDrawable();
				bgIcon.setShape(android.graphics.drawable.GradientDrawable.OVAL);
				bgIcon.setColor(0x33C878FF);
				bgIcon.setStroke(3, 0xFFC878FF);
				iconHapus.setBackground(bgIcon);
				iconHapus.setLayoutParams(new android.widget.LinearLayout.LayoutParams(140, 140));
				cardHapus.addView(iconHapus);
				
				android.widget.TextView tvJudul = new android.widget.TextView(MainActivity.this);
				tvJudul.setText("HAPUS APLIKASI");
				tvJudul.setTextColor(0xFFFFFFFF);
				tvJudul.setTextSize(22);
				tvJudul.setTypeface(null, android.graphics.Typeface.BOLD);
				tvJudul.setGravity(android.view.Gravity.CENTER);
				cardHapus.addView(tvJudul);
				
				android.widget.TextView tvDesc = new android.widget.TextView(MainActivity.this);
				tvDesc.setText("YAKIN UNTUK MENGHAPUS APLIKASI INI?");
				tvDesc.setTextColor(0xFFBFA3DA);
				tvDesc.setTextSize(13);
				tvDesc.setGravity(android.view.Gravity.CENTER);
				cardHapus.addView(tvDesc);
				
				// HAPUS
				android.widget.Button btnHapus = new android.widget.Button(MainActivity.this);
				btnHapus.setText("HAPUS");
				btnHapus.setTextColor(0xFFFFFFFF);
				btnHapus.setTextSize(15);
				btnHapus.setTypeface(null, android.graphics.Typeface.BOLD);
				btnHapus.setAllCaps(false);
				android.graphics.drawable.GradientDrawable bgHapus = new android.graphics.drawable.GradientDrawable(
				android.graphics.drawable.GradientDrawable.Orientation.LEFT_RIGHT,
				new int[]{0xFFFF3B3B, 0xFFCC0000}
				);
				bgHapus.setCornerRadius(100);
				btnHapus.setBackground(bgHapus);
				btnHapus.setOnClickListener(new android.view.View.OnClickListener() {
					@Override public void onClick(View v) {
						try { dialogHapus.dismiss(); } catch (Exception e) {}
						try {
							android.content.Intent i = new android.content.Intent(android.content.Intent.ACTION_DELETE);
							i.setData(android.net.Uri.fromParts("package", "com.tzx", null));
							startActivity(i);
						} catch (Exception e) {
							android.widget.Toast.makeText(MainActivity.this, "Gagal: " + e.getMessage(), android.widget.Toast.LENGTH_LONG).show();
						}
					}
				});
				cardHapus.addView(btnHapus);
				
				// BATAL
				android.widget.Button btnBatal = new android.widget.Button(MainActivity.this);
				btnBatal.setText("BATAL");
				btnBatal.setTextColor(0xFFE0B0FF);
				btnBatal.setTextSize(12);
				btnBatal.setAllCaps(false);
				android.graphics.drawable.GradientDrawable bgBatal = new android.graphics.drawable.GradientDrawable();
				bgBatal.setCornerRadius(100);
				bgBatal.setColor(0x00000000);
				bgBatal.setStroke(2, 0x66C878FF);
				btnBatal.setBackground(bgBatal);
				btnBatal.setOnClickListener(new android.view.View.OnClickListener() {
					@Override public void onClick(View v) {
						try { dialogHapus.dismiss(); } catch (Exception e) {}
					}
				});
				cardHapus.addView(btnBatal);
				
				dialogHapus.setContentView(cardHapus);
				dialogHapus.getWindow().setLayout(android.view.ViewGroup.LayoutParams.MATCH_PARENT, android.view.ViewGroup.LayoutParams.WRAP_CONTENT);
				dialogHapus.getWindow().setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(android.graphics.Color.TRANSPARENT));
				android.view.WindowManager.LayoutParams wlp = dialogHapus.getWindow().getAttributes();
				wlp.dimAmount = 0.85f;
				dialogHapus.getWindow().setAttributes(wlp);
				dialogHapus.show();
			}
		});
		
		binding.bottomnav.setOnNavigationItemSelectedListener(new BottomNavigationView.OnNavigationItemSelectedListener() {
			@Override
			public boolean onNavigationItemSelected(MenuItem item) {
				final int _itemId = item.getItemId();
				if (_itemId == 0) {
					binding.BERANDA.setVisibility(View.VISIBLE);
					binding.FEATURE.setVisibility(View.GONE);
					binding.PROFILE.setVisibility(View.GONE);
				}
				if (_itemId == 1) {
					binding.BERANDA.setVisibility(View.GONE);
					binding.FEATURE.setVisibility(View.VISIBLE);
					binding.PROFILE.setVisibility(View.GONE);
				}
				if (_itemId == 2) {
					binding.BERANDA.setVisibility(View.GONE);
					binding.FEATURE.setVisibility(View.GONE);
					binding.PROFILE.setVisibility(View.VISIBLE);
				}
				return true;
			}
		});
	}
	
	private void initializeLogic() {
		// MADE BY SHOUKAKU07 || TailsApps
		// SUBSCRIBE DLU DONG Ch. TailsApps
		
		if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R) {
			
			if (!Environment.isExternalStorageManager()) {
				Intent intent = new Intent(android.provider.Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION, Uri.parse("package:" + getPackageName()));
				startActivity(intent); 
			}
		}
		ShizukuMaster shizuku = new ShizukuMaster(MainActivity.this);
		//AndroidSketchwareamaster
		
		
		
		
		shizuku.oncreatShizukuByAndroidSketchwareMaster();
		
		// LISTENER HASIL ALLOW / DENY - JANGAN AUTO REQUEST
		try {
			Shizuku.addRequestPermissionResultListener(new Shizuku.OnRequestPermissionResultListener() {
				@Override public void onRequestPermissionResult(int requestCode, int grantResult) {
					if (requestCode == 1001) {
						if (grantResult == android.content.pm.PackageManager.PERMISSION_GRANTED) {
							recreate();
						}
					}
				}
			});
		} catch (Exception e) {}
		
		boolean hasOverlay2 = android.provider.Settings.canDrawOverlays(MainActivity.this);
		boolean hasWrite2 = android.provider.Settings.System.canWrite(MainActivity.this);
		boolean hasUsage2 = false;
		try {
			android.app.AppOpsManager appOps = (android.app.AppOpsManager) getSystemService(android.content.Context.APP_OPS_SERVICE);
			int mode = appOps.checkOpNoThrow(android.app.AppOpsManager.OPSTR_GET_USAGE_STATS, android.os.Process.myUid(), getPackageName());
			hasUsage2 = (mode == android.app.AppOpsManager.MODE_ALLOWED);
		} catch (Exception e) {}
		
		boolean hasDnd2 = false;
		try {
			android.app.NotificationManager nm = (android.app.NotificationManager) getSystemService(android.content.Context.NOTIFICATION_SERVICE);
			hasDnd2 = nm.isNotificationPolicyAccessGranted();
		} catch (Exception e) {}
		
		boolean hasShizuku2 = false;
		try {
			hasShizuku2 = Shizuku.pingBinder() && Shizuku.checkSelfPermission() == android.content.pm.PackageManager.PERMISSION_GRANTED;
		} catch (Exception e) {}
		
		// URUTAN FULL: 0=Shizuku, 1=Overlay, 2=Write, 3=Usage, 4=DND
		if (!hasShizuku2 || !hasOverlay2 || !hasWrite2 || !hasUsage2 || !hasDnd2) {
			
			final int tipeIzin;
			final String judulIzin;
			if (!hasShizuku2) {
				tipeIzin = 0;
				judulIzin = "Akses Shizuku";
			} else if (!hasOverlay2) {
				tipeIzin = 1;
				judulIzin = "Tampil di atas aplikasi lain";
			} else if (!hasWrite2) {
				tipeIzin = 2;
				judulIzin = "Ubah Pengaturan Sistem";
			} else if (!hasUsage2) {
				tipeIzin = 3;
				judulIzin = "Akses Penggunaan";
			} else {
				tipeIzin = 4;
				judulIzin = "Akses Jangan Ganggu (DND)";
			}
			
			final int UNGU_TZX = 0xFFC878FF;
			final int UNGU_TUA = 0xFFA040FF;
			final int LILAC = 0xFFE0B0FF;
			final int REDUP = 0xFF6B5A80;
			final int ABU_TZX = 0xFFBFA3DA;
			final int GELAP = 0xFF140A1E;
			
			android.widget.FrameLayout kunci = new android.widget.FrameLayout(MainActivity.this);
			kunci.setBackgroundColor(0xFF060408);
			setContentView(kunci);
			
			final android.app.Dialog dialog = new android.app.Dialog(MainActivity.this);
			dialog.requestWindowFeature(android.view.Window.FEATURE_NO_TITLE);
			dialog.setCancelable(false);
			dialog.setCanceledOnTouchOutside(false);
			
			android.widget.LinearLayout card = new android.widget.LinearLayout(MainActivity.this);
			card.setOrientation(android.widget.LinearLayout.VERTICAL);
			card.setGravity(android.view.Gravity.CENTER_HORIZONTAL);
			card.setPadding(64, 52, 64, 44);
			
			android.graphics.drawable.GradientDrawable bgCard = new android.graphics.drawable.GradientDrawable(
			android.graphics.drawable.GradientDrawable.Orientation.TOP_BOTTOM,
			new int[]{0xFF22103D, 0xFF0A0614}
			);
			bgCard.setShape(android.graphics.drawable.GradientDrawable.RECTANGLE);
			bgCard.setCornerRadius(60);
			bgCard.setStroke(3, UNGU_TZX);
			card.setBackground(bgCard);
			card.setElevation(30);
			
			android.widget.TextView tvMerek = new android.widget.TextView(MainActivity.this);
			tvMerek.setText("T A C T I C A L   Z O N E   X");
			tvMerek.setTextColor(LILAC);
			tvMerek.setTextSize(11);
			tvMerek.setTypeface(null, android.graphics.Typeface.BOLD);
			tvMerek.setGravity(android.view.Gravity.CENTER);
			android.widget.LinearLayout.LayoutParams lpMerek = new android.widget.LinearLayout.LayoutParams(-2, -2);
			lpMerek.bottomMargin = 22;
			tvMerek.setLayoutParams(lpMerek);
			card.addView(tvMerek);
			
			android.widget.LinearLayout cincin = new android.widget.LinearLayout(MainActivity.this);
			cincin.setGravity(android.view.Gravity.CENTER);
			android.graphics.drawable.GradientDrawable bgCincin = new android.graphics.drawable.GradientDrawable();
			bgCincin.setShape(android.graphics.drawable.GradientDrawable.OVAL);
			bgCincin.setColor(0x00000000);
			bgCincin.setStroke(2, 0x66C878FF);
			cincin.setBackground(bgCincin);
			cincin.setPadding(16, 16, 16, 16);
			android.widget.LinearLayout.LayoutParams lpCincin = new android.widget.LinearLayout.LayoutParams(-2, -2);
			lpCincin.bottomMargin = 24;
			cincin.setLayoutParams(lpCincin);
			
			android.widget.TextView icon = new android.widget.TextView(MainActivity.this);
			icon.setText("!");
			icon.setTextColor(UNGU_TZX);
			icon.setTextSize(40);
			icon.setTypeface(null, android.graphics.Typeface.BOLD);
			icon.setGravity(android.view.Gravity.CENTER);
			android.graphics.drawable.GradientDrawable bgIcon = new android.graphics.drawable.GradientDrawable();
			bgIcon.setShape(android.graphics.drawable.GradientDrawable.OVAL);
			bgIcon.setColor(0x33C878FF);
			bgIcon.setStroke(3, UNGU_TZX);
			icon.setBackground(bgIcon);
			icon.setLayoutParams(new android.widget.LinearLayout.LayoutParams(140, 140));
			cincin.addView(icon);
			card.addView(cincin);
			
			android.widget.TextView tvJudul = new android.widget.TextView(MainActivity.this);
			tvJudul.setText("IZIN DIPERLUKAN");
			tvJudul.setTextColor(0xFFFFFFFF);
			tvJudul.setTextSize(22);
			tvJudul.setTypeface(null, android.graphics.Typeface.BOLD);
			tvJudul.setGravity(android.view.Gravity.CENTER);
			card.addView(tvJudul);
			
			android.widget.TextView tvSub = new android.widget.TextView(MainActivity.this);
			tvSub.setText("Aktifkan semua izin biar TACTICAL ZONE X jalan penuh");
			tvSub.setTextColor(ABU_TZX);
			tvSub.setTextSize(13);
			tvSub.setGravity(android.view.Gravity.CENTER);
			android.widget.LinearLayout.LayoutParams lpSub = new android.widget.LinearLayout.LayoutParams(-2, -2);
			lpSub.topMargin = 8;
			lpSub.bottomMargin = 22;
			tvSub.setLayoutParams(lpSub);
			card.addView(tvSub);
			
			String[] namaIzin = {"Akses Shizuku", "Tampil di atas aplikasi lain", "Ubah Pengaturan Sistem", "Akses Penggunaan", "Akses Jangan Ganggu (DND)"};
			boolean[] sudahIzin = {hasShizuku2, hasOverlay2, hasWrite2, hasUsage2, hasDnd2};
			int jumlahSudah = 0;
			for (int n = 0; n < sudahIzin.length; n++) {
				if (sudahIzin[n]) jumlahSudah++;
			}
			
			android.widget.LinearLayout progresRow = new android.widget.LinearLayout(MainActivity.this);
			progresRow.setOrientation(android.widget.LinearLayout.HORIZONTAL);
			progresRow.setGravity(android.view.Gravity.CENTER_VERTICAL);
			android.widget.LinearLayout.LayoutParams lpProgres = new android.widget.LinearLayout.LayoutParams(-1, -2);
			lpProgres.bottomMargin = 22;
			progresRow.setLayoutParams(lpProgres);
			
			for (int n = 0; n < sudahIzin.length; n++) {
				android.view.View seg = new android.view.View(MainActivity.this);
				android.graphics.drawable.GradientDrawable bgSeg = new android.graphics.drawable.GradientDrawable();
				bgSeg.setShape(android.graphics.drawable.GradientDrawable.RECTANGLE);
				bgSeg.setCornerRadius(8);
				bgSeg.setColor(sudahIzin[n] ? UNGU_TZX : 0x552A1F3D);
				seg.setBackground(bgSeg);
				android.widget.LinearLayout.LayoutParams lpSeg = new android.widget.LinearLayout.LayoutParams(0, 12, 1f);
				if (n > 0) lpSeg.leftMargin = 8;
				seg.setLayoutParams(lpSeg);
				progresRow.addView(seg);
			}
			card.addView(progresRow);
			
			android.widget.TextView tvHitung = new android.widget.TextView(MainActivity.this);
			tvHitung.setText(jumlahSudah + " / " + sudahIzin.length + " izin aktif");
			tvHitung.setTextColor(ABU_TZX);
			tvHitung.setTextSize(12);
			tvHitung.setTypeface(null, android.graphics.Typeface.BOLD);
			tvHitung.setGravity(android.view.Gravity.CENTER);
			android.widget.LinearLayout.LayoutParams lpHitung = new android.widget.LinearLayout.LayoutParams(-2, -2);
			lpHitung.bottomMargin = 22;
			tvHitung.setLayoutParams(lpHitung);
			card.addView(tvHitung);
			
			android.widget.LinearLayout daftar = new android.widget.LinearLayout(MainActivity.this);
			daftar.setOrientation(android.widget.LinearLayout.VERTICAL);
			android.graphics.drawable.GradientDrawable bgDaftar = new android.graphics.drawable.GradientDrawable();
			bgDaftar.setShape(android.graphics.drawable.GradientDrawable.RECTANGLE);
			bgDaftar.setCornerRadius(36);
			bgDaftar.setColor(0x55241A38);
			bgDaftar.setStroke(2, 0x66C878FF);
			daftar.setBackground(bgDaftar);
			daftar.setPadding(24, 16, 24, 16);
			android.widget.LinearLayout.LayoutParams lpDaftar = new android.widget.LinearLayout.LayoutParams(-1, -2);
			lpDaftar.bottomMargin = 24;
			daftar.setLayoutParams(lpDaftar);
			
			for (int n = 0; n < namaIzin.length; n++) {
				android.widget.LinearLayout baris = new android.widget.LinearLayout(MainActivity.this);
				baris.setOrientation(android.widget.LinearLayout.HORIZONTAL);
				baris.setGravity(android.view.Gravity.CENTER_VERTICAL);
				baris.setPadding(18, 12, 18, 12);
				android.widget.LinearLayout.LayoutParams lpBaris = new android.widget.LinearLayout.LayoutParams(-1, -2);
				lpBaris.topMargin = 4;
				lpBaris.bottomMargin = 4;
				baris.setLayoutParams(lpBaris);
				
				if (n == tipeIzin) {
					android.graphics.drawable.GradientDrawable bgAktif = new android.graphics.drawable.GradientDrawable();
					bgAktif.setShape(android.graphics.drawable.GradientDrawable.RECTANGLE);
					bgAktif.setCornerRadius(24);
					bgAktif.setColor(0x33C878FF);
					bgAktif.setStroke(1, 0x88C878FF);
					baris.setBackground(bgAktif);
				}
				
				android.widget.TextView tanda = new android.widget.TextView(MainActivity.this);
				tanda.setText(sudahIzin[n] ? "\u2713" : "");
				tanda.setTextColor(GELAP);
				tanda.setTextSize(15);
				tanda.setTypeface(null, android.graphics.Typeface.BOLD);
				tanda.setGravity(android.view.Gravity.CENTER);
				android.graphics.drawable.GradientDrawable bgTanda = new android.graphics.drawable.GradientDrawable();
				bgTanda.setShape(android.graphics.drawable.GradientDrawable.OVAL);
				if (sudahIzin[n]) {
					bgTanda.setColor(UNGU_TZX);
				} else {
					bgTanda.setColor(0x00000000);
					bgTanda.setStroke(2, REDUP);
				}
				tanda.setBackground(bgTanda);
				tanda.setLayoutParams(new android.widget.LinearLayout.LayoutParams(40, 40));
				baris.addView(tanda);
				
				android.widget.TextView teksIzin = new android.widget.TextView(MainActivity.this);
				teksIzin.setText(namaIzin[n]);
				teksIzin.setTextSize(14);
				if (n == tipeIzin) {
					teksIzin.setTextColor(0xFFFFFFFF);
					teksIzin.setTypeface(null, android.graphics.Typeface.BOLD);
				} else {
					teksIzin.setTextColor(sudahIzin[n] ? LILAC : REDUP);
				}
				android.widget.LinearLayout.LayoutParams lpTeks = new android.widget.LinearLayout.LayoutParams(0, -2, 1f);
				lpTeks.leftMargin = 16;
				teksIzin.setLayoutParams(lpTeks);
				baris.addView(teksIzin);
				
				daftar.addView(baris);
			}
			card.addView(daftar);
			
			final android.widget.TextView tvInfoShizuku;
			if (tipeIzin == 0) {
				android.widget.TextView tvTemp = new android.widget.TextView(MainActivity.this);
				tvTemp.setTypeface(null, android.graphics.Typeface.BOLD);
				tvTemp.setGravity(android.view.Gravity.CENTER);
				tvTemp.setTextColor(ABU_TZX);
				tvTemp.setTextSize(12);
				android.widget.LinearLayout.LayoutParams lpInfo = new android.widget.LinearLayout.LayoutParams(-2, -2);
				lpInfo.bottomMargin = 22;
				tvTemp.setLayoutParams(lpInfo);
				card.addView(tvTemp);
				tvInfoShizuku = tvTemp;
			} else {
				tvInfoShizuku = null;
			}
			
			final android.widget.Button btnIzin = new android.widget.Button(MainActivity.this);
			btnIzin.setTextColor(0xFFFFFFFF);
			btnIzin.setTextSize(15);
			btnIzin.setTypeface(null, android.graphics.Typeface.BOLD);
			btnIzin.setAllCaps(false);
			android.graphics.drawable.GradientDrawable bgBtn = new android.graphics.drawable.GradientDrawable(
			android.graphics.drawable.GradientDrawable.Orientation.LEFT_RIGHT,
			new int[]{UNGU_TZX, UNGU_TUA, 0xFF6A00FF}
			);
			bgBtn.setCornerRadius(100);
			btnIzin.setBackground(bgBtn);
			btnIzin.setPadding(0, 30, 0, 30);
			btnIzin.setElevation(14);
			android.widget.LinearLayout.LayoutParams lpBtn = new android.widget.LinearLayout.LayoutParams(-1, -2);
			lpBtn.bottomMargin = 4;
			btnIzin.setLayoutParams(lpBtn);
			if (tipeIzin == 0) {
				btnIzin.setText("BUKA SHIZUKU");
			} else {
				btnIzin.setText("\u2726  IZINKAN SEKARANG");
			}
			btnIzin.setOnClickListener(new android.view.View.OnClickListener() {
				@Override public void onClick(View v) {
					if (tipeIzin == 0) {
						try {
							if (!Shizuku.pingBinder()) {
								android.content.Intent i = getPackageManager().getLaunchIntentForPackage("moe.shizuku.privileged.api");
								if (i != null) {
									startActivity(i);
								} else {
									startActivity(new android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse("https://play.google.com/store/apps/details?id=moe.shizuku.privileged.api")));
								}
							} else {
								// KLIK BERI IZIN -> MUNCUL POPUP ALLOW / DENY SHIZUKU
								Shizuku.requestPermission(1001);
							}
						} catch (Exception e) {}
						return;
					}
					android.content.Intent intent;
					if (tipeIzin == 1) {
						intent = new android.content.Intent(android.provider.Settings.ACTION_MANAGE_OVERLAY_PERMISSION, android.net.Uri.parse("package:" + getPackageName()));
					} else if (tipeIzin == 2) {
						intent = new android.content.Intent(android.provider.Settings.ACTION_MANAGE_WRITE_SETTINGS, android.net.Uri.parse("package:" + getPackageName()));
					} else if (tipeIzin == 3) {
						intent = new android.content.Intent(android.provider.Settings.ACTION_USAGE_ACCESS_SETTINGS, android.net.Uri.parse("package:" + getPackageName()));
					} else {
						intent = new android.content.Intent(android.provider.Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS);
					}
					startActivity(intent);
				}
			});
			card.addView(btnIzin);
			
			android.widget.Button btnKeluar = new android.widget.Button(MainActivity.this);
			btnKeluar.setText("KELUAR APLIKASI");
			btnKeluar.setTextColor(LILAC);
			btnKeluar.setTextSize(12);
			btnKeluar.setAllCaps(false);
			android.graphics.drawable.GradientDrawable bgKeluar = new android.graphics.drawable.GradientDrawable();
			bgKeluar.setCornerRadius(100);
			bgKeluar.setColor(0x00000000);
			bgKeluar.setStroke(2, 0x66C878FF);
			btnKeluar.setBackground(bgKeluar);
			android.widget.LinearLayout.LayoutParams lpKeluar = new android.widget.LinearLayout.LayoutParams(-1, -2);
			lpKeluar.topMargin = 16;
			btnKeluar.setLayoutParams(lpKeluar);
			btnKeluar.setPadding(0, 22, 0, 22);
			btnKeluar.setOnClickListener(new android.view.View.OnClickListener() {
				@Override public void onClick(View v) {
					finishAffinity();
					System.exit(0);
				}
			});
			card.addView(btnKeluar);
			
			dialog.setContentView(card);
			dialog.getWindow().setLayout(android.view.ViewGroup.LayoutParams.MATCH_PARENT, android.view.ViewGroup.LayoutParams.WRAP_CONTENT);
			dialog.getWindow().setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(android.graphics.Color.TRANSPARENT));
			android.view.WindowManager.LayoutParams wlp = dialog.getWindow().getAttributes();
			wlp.dimAmount = 0.85f;
			dialog.getWindow().setAttributes(wlp);
			dialog.show();
			
			final android.os.Handler cek = new android.os.Handler();
			final Runnable[] cekHolder = new Runnable[1];
			cekHolder[0] = new Runnable() {
				@Override public void run() {
					if (tipeIzin == 0 && tvInfoShizuku != null) {
						boolean jalanSekarang = false;
						try { jalanSekarang = Shizuku.pingBinder(); } catch (Exception e) {}
						final boolean jalanFinal = jalanSekarang;
						runOnUiThread(new Runnable() {
							@Override public void run() {
								if (jalanFinal) {
									tvInfoShizuku.setText("SHIZUKU AKTIF!\nKLIK BERI IZIN DI BAWAH");
									tvInfoShizuku.setTextColor(0xFFFFFFFF);
									tvInfoShizuku.setTextSize(18);
									btnIzin.setText("BERI IZIN");
								} else {
									tvInfoShizuku.setText("SHIZUKU BELUM AKTIF, SILAHKAN AKTIFKAN TERLEBIH DAHULU");
									tvInfoShizuku.setTextColor(ABU_TZX);
									tvInfoShizuku.setTextSize(12);
									btnIzin.setText("BUKA SHIZUKU");
								}
							}
						});
					}
					boolean udah = false;
					if (tipeIzin == 0) {
						try {
							udah = Shizuku.pingBinder() && Shizuku.checkSelfPermission() == android.content.pm.PackageManager.PERMISSION_GRANTED;
						} catch (Exception e) {}
					} else if (tipeIzin == 1) {
						udah = android.provider.Settings.canDrawOverlays(MainActivity.this);
					} else if (tipeIzin == 2) {
						udah = android.provider.Settings.System.canWrite(MainActivity.this);
					} else if (tipeIzin == 3) {
						try {
							android.app.AppOpsManager appOps2 = (android.app.AppOpsManager) getSystemService(android.content.Context.APP_OPS_SERVICE);
							int mode2 = appOps2.checkOpNoThrow(android.app.AppOpsManager.OPSTR_GET_USAGE_STATS, android.os.Process.myUid(), getPackageName());
							udah = (mode2 == android.app.AppOpsManager.MODE_ALLOWED);
						} catch (Exception e) {}
					} else {
						try {
							android.app.NotificationManager nm2 = (android.app.NotificationManager) getSystemService(android.content.Context.NOTIFICATION_SERVICE);
							udah = nm2.isNotificationPolicyAccessGranted();
						} catch (Exception e) {}
					}
					if (udah) {
						try { dialog.dismiss(); } catch (Exception e) {}
						recreate();
					} else {
						cek.postDelayed(cekHolder[0], 500);
					}
				}
			};
			cek.postDelayed(cekHolder[0], 100);
			return;
		}
		binding.bottomnav.getMenu().add(0, 0, 0, "").setIcon(R.drawable.icon_home_round);
		binding.bottomnav.getMenu().add(0, 1, 0, "").setIcon(R.drawable.icon_toggle_on_round);
		binding.bottomnav.getMenu().add(0, 2, 0, "").setIcon(R.drawable.icon_person_round);
		// ===== TZX FULL - FIX ERROR setGravity + BG #0F0F0F + PIL #3A3A3A + PINDAH HALAMAN =====
		final com.google.android.material.bottomnavigation.BottomNavigationView navFix = (com.google.android.material.bottomnavigation.BottomNavigationView) findViewById(R.id.bottomnav);
		if (navFix != null) {
			try {
				android.view.ViewGroup.LayoutParams lp1 = navFix.getLayoutParams();
				if (lp1 instanceof android.view.ViewGroup.MarginLayoutParams) {
					android.view.ViewGroup.MarginLayoutParams mlp1 = (android.view.ViewGroup.MarginLayoutParams) lp1;
					int m1 = (int) (16 * getResources().getDisplayMetrics().density);
					mlp1.leftMargin = m1; mlp1.rightMargin = m1; mlp1.bottomMargin = m1;
					mlp1.topMargin = (int) (8 * getResources().getDisplayMetrics().density);
					navFix.setLayoutParams(mlp1);
				}
				navFix.setElevation(0);
			} catch (Exception e1) {}
			android.graphics.drawable.GradientDrawable bgNav = new android.graphics.drawable.GradientDrawable();
			bgNav.setColor(android.graphics.Color.parseColor("#0F0F0F"));
			bgNav.setStroke((int) (1 * getResources().getDisplayMetrics().density), android.graphics.Color.parseColor("#2A2A2A"));
			bgNav.setCornerRadius(100 * getResources().getDisplayMetrics().density);
			navFix.setBackground(bgNav);
			try { navFix.setLabelVisibilityMode(0); } catch (Exception e2) {}
			try { navFix.setItemHorizontalTranslationEnabled(false); } catch (Exception e3) {}
			try { navFix.setItemIconSize((int) (26 * getResources().getDisplayMetrics().density)); } catch (Exception e4) {}
			int[][] states = new int[][]{ new int[]{android.R.attr.state_checked}, new int[]{-android.R.attr.state_checked} };
			int[] colorsIcon = new int[]{ android.graphics.Color.parseColor("#FFFFFF"), android.graphics.Color.parseColor("#8A8A8A") };
			android.content.res.ColorStateList tintIcon = new android.content.res.ColorStateList(states, colorsIcon);
			navFix.setItemIconTintList(tintIcon);
			navFix.setItemTextColor(tintIcon);
			final Runnable updatePil = new Runnable() {
				public void run() {
					try {
						android.view.ViewGroup menuView = (android.view.ViewGroup) navFix.getChildAt(0);
						try { java.lang.reflect.Field f1 = menuView.getClass().getDeclaredField("itemHorizontalTranslationEnabled"); f1.setAccessible(true); f1.setBoolean(menuView, false); } catch (Exception e5) {}
						try { menuView.setPadding(0, 0, 0, 0); } catch (Exception e6) {}
						if (menuView instanceof android.widget.LinearLayout) { ((android.widget.LinearLayout) menuView).setGravity(android.view.Gravity.CENTER); }
						int selected = navFix.getSelectedItemId();
						for (int i1 = 0; i1 < menuView.getChildCount(); i1++) {
							android.view.View itemView = menuView.getChildAt(i1);
							itemView.setPadding(0, 0, 0, 0);
							if (itemView instanceof android.widget.LinearLayout) { 
								((android.widget.LinearLayout) itemView).setGravity(android.view.Gravity.CENTER); 
							}
							if (itemView instanceof android.view.ViewGroup) {
								android.view.ViewGroup vg = (android.view.ViewGroup) itemView;
								vg.setPadding(0, 0, 0, 0);
								if (vg instanceof android.widget.LinearLayout) { ((android.widget.LinearLayout) vg).setGravity(android.view.Gravity.CENTER); }
								for (int k1 = 0; k1 < vg.getChildCount(); k1++) {
									android.view.View child = vg.getChildAt(k1);
									child.setPadding(0, 0, 0, 0);
									if (child instanceof android.widget.TextView) {
										child.setVisibility(android.view.View.GONE);
										android.view.ViewGroup.LayoutParams lpT = child.getLayoutParams();
										if (lpT != null) { lpT.width = 0; lpT.height = 0; child.setLayoutParams(lpT); }
									}
									if (child instanceof android.widget.LinearLayout) {
										((android.widget.LinearLayout) child).setGravity(android.view.Gravity.CENTER);
										android.view.ViewGroup iconWrap = (android.view.ViewGroup) child;
										iconWrap.setPadding(0, 0, 0, 0);
										for (int j1 = 0; j1 < iconWrap.getChildCount(); j1++) {
											android.view.View icon = iconWrap.getChildAt(j1);
											icon.setPadding(0, 0, 0, 0);
											if (icon instanceof android.widget.ImageView) {
												android.widget.LinearLayout.LayoutParams lpI = new android.widget.LinearLayout.LayoutParams((int) (26 * getResources().getDisplayMetrics().density), (int) (26 * getResources().getDisplayMetrics().density));
												lpI.gravity = android.view.Gravity.CENTER;
												icon.setLayoutParams(lpI);
												((android.widget.ImageView) icon).setScaleType(android.widget.ImageView.ScaleType.CENTER_INSIDE);
											}
										}
									}
									if (child instanceof android.widget.ImageView) {
										android.widget.LinearLayout.LayoutParams lpI2 = new android.widget.LinearLayout.LayoutParams((int) (26 * getResources().getDisplayMetrics().density), (int) (26 * getResources().getDisplayMetrics().density));
										lpI2.gravity = android.view.Gravity.CENTER;
										child.setLayoutParams(lpI2);
									}
								}
							}
							android.graphics.drawable.GradientDrawable bgPil = new android.graphics.drawable.GradientDrawable();
							android.view.MenuItem menuItem = navFix.getMenu().getItem(i1);
							if (menuItem.getItemId() == selected) { bgPil.setColor(android.graphics.Color.parseColor("#3A3A3A")); } else { bgPil.setColor(android.graphics.Color.parseColor("#00000000")); }
							bgPil.setCornerRadius(100 * getResources().getDisplayMetrics().density);
							int inset = (int) (6 * getResources().getDisplayMetrics().density);
							android.graphics.drawable.InsetDrawable insetPil = new android.graphics.drawable.InsetDrawable(bgPil, inset, (int) (6 * getResources().getDisplayMetrics().density), inset, (int) (6 * getResources().getDisplayMetrics().density));
							itemView.setBackground(insetPil);
						}
					} catch (Exception e7) {}
				}
			};
			new android.os.Handler().postDelayed(updatePil, 200);
			new android.os.Handler().postDelayed(updatePil, 500);
			navFix.setOnNavigationItemSelectedListener(new com.google.android.material.bottomnavigation.BottomNavigationView.OnNavigationItemSelectedListener() {
				public boolean onNavigationItemSelected(android.view.MenuItem item) {
					// ===== PINDAH HALAMAN - DARI _itemId 0,1,2 =====
					int _itemId = -1;
					for (int i = 0; i < navFix.getMenu().size(); i++) {
						if (navFix.getMenu().getItem(i).getItemId() == item.getItemId()) {
							_itemId = i;
							break;
						}
					}
					if (_itemId == 0) {
						binding.BERANDA.setVisibility(View.VISIBLE);
						binding.FEATURE.setVisibility(View.GONE);
						binding.PROFILE.setVisibility(View.GONE);
					}
					if (_itemId == 1) {
						binding.BERANDA.setVisibility(View.GONE);
						binding.FEATURE.setVisibility(View.VISIBLE);
						binding.PROFILE.setVisibility(View.GONE);
					}
					if (_itemId == 2) {
						binding.BERANDA.setVisibility(View.GONE);
						binding.FEATURE.setVisibility(View.GONE);
						binding.PROFILE.setVisibility(View.VISIBLE);
					}
					// ===== UPDATE PIL =====
					new android.os.Handler().postDelayed(updatePil, 50);
					new android.os.Handler().postDelayed(updatePil, 200);
					return true;
				}
			});
		}
		{
			int[] ids = {R.id.linear7, R.id.linear15, R.id.linear16, R.id.linear12, R.id.bg_ram, R.id.bg_storage, R.id.linear_cpu, R.id.linear45, R.id.linear52, R.id.linear58, R.id.linear60, R.id.linear61, R.id.linear63, R.id.linear64, R.id.linear65, R.id.linear67, R.id.linear70, R.id.linear72, R.id.linear74, R.id.linear78, R.id.linear82};
			for (int id : ids) {
				android.view.View v = findViewById(id);
				float density = getResources().getDisplayMetrics().density;
				final int cutPx = (int) (8 * density);
				final int strokePx = (int) (2 * density);
				final int bg = android.graphics.Color.parseColor("#0F0F0F");
				final int stroke = android.graphics.Color.parseColor("#2A2A2A");
				android.graphics.drawable.Drawable d = new android.graphics.drawable.Drawable() {
					@Override public void draw(android.graphics.Canvas canvas) {
						android.graphics.Rect b = getBounds();
						android.graphics.Path path = new android.graphics.Path();
						path.moveTo(b.left + cutPx, b.top);
						path.lineTo(b.right - cutPx, b.top);
						path.lineTo(b.right, b.top + cutPx);
						path.lineTo(b.right, b.bottom - cutPx);
						path.lineTo(b.right - cutPx, b.bottom);
						path.lineTo(b.left + cutPx, b.bottom);
						path.lineTo(b.left, b.bottom - cutPx);
						path.lineTo(b.left, b.top + cutPx);
						path.close();
						android.graphics.Paint paintBg = new android.graphics.Paint();
						paintBg.setAntiAlias(true);
						paintBg.setColor(bg);
						paintBg.setStyle(android.graphics.Paint.Style.FILL);
						canvas.drawPath(path, paintBg);
						android.graphics.Paint paintStroke = new android.graphics.Paint();
						paintStroke.setAntiAlias(true);
						paintStroke.setColor(stroke);
						paintStroke.setStyle(android.graphics.Paint.Style.STROKE);
						paintStroke.setStrokeWidth(strokePx);
						canvas.drawPath(path, paintStroke);
					}
					@Override public void setAlpha(int alpha) {}
					@Override public void setColorFilter(android.graphics.ColorFilter cf) {}
					@Override public int getOpacity() { return android.graphics.PixelFormat.TRANSLUCENT; }
				};
				v.setBackground(d);
			}
		}
		// === FULL onCreate - PAKE ID ASLI LU ===
		
		// --- 1. BATTERY ID ---
		final android.widget.TextView textview_battery_center = findViewById(R.id.textview_battery_center);
		final android.widget.TextView textview_battery_sub = findViewById(R.id.textview_battery_sub);
		final android.widget.TextView textview_battery_temp = findViewById(R.id.textview_battery_temp);
		final android.widget.TextView textview_battery_percent = findViewById(R.id.textview_battery_percent);
		final android.widget.ProgressBar progress_battery_circle = findViewById(R.id.progress_battery_circle);
		
		// --- 2. RAM ID ASLI LU ---
		final android.widget.TextView textview_ram_value = findViewById(R.id.textview_ram_value);
		final android.widget.ProgressBar progress_ram = findViewById(R.id.progress_ram);
		
		// --- 3. STORAGE ID ASLI LU ---
		final android.widget.TextView textview_storage_value = findViewById(R.id.textview_storage_value);
		final android.widget.ProgressBar progress_storage = findViewById(R.id.progress_storage);
		
		// --- 4. SETTING PROGRESS ---
		progress_battery_circle.setIndeterminate(false);
		progress_battery_circle.setMax(100);
		progress_battery_circle.setProgressDrawable(getDrawable(R.drawable.battery_ring));
		
		progress_ram.setIndeterminate(false);
		progress_ram.setMax(100);
		progress_ram.setProgressDrawable(getDrawable(R.drawable.progress_white));
		
		progress_storage.setIndeterminate(false);
		progress_storage.setMax(100);
		progress_storage.setProgressDrawable(getDrawable(R.drawable.progress_white));
		
		// --- 5. TIMER 1x BUAT SEMUA, 1 DETIK ---
		java.util.Timer timerReal = new java.util.Timer();
		timerReal.scheduleAtFixedRate(new java.util.TimerTask() {
			@Override
			public void run() {
				runOnUiThread(new Runnable() {
					@Override
					public void run() {
						
						// ===== BATTERY =====
						android.content.IntentFilter ifilter = new android.content.IntentFilter(android.content.Intent.ACTION_BATTERY_CHANGED);
						android.content.Intent batteryStatus = registerReceiver(null, ifilter);
						int level = batteryStatus.getIntExtra(android.os.BatteryManager.EXTRA_LEVEL, -1);
						int scale = batteryStatus.getIntExtra(android.os.BatteryManager.EXTRA_SCALE, -1);
						int batPercent = (int) ((level * 100) / (float) scale);
						int temp = batteryStatus.getIntExtra(android.os.BatteryManager.EXTRA_TEMPERATURE, 0) / 10;
						int status = batteryStatus.getIntExtra(android.os.BatteryManager.EXTRA_STATUS, -1);
						boolean isCharging = status == android.os.BatteryManager.BATTERY_STATUS_CHARGING || status == android.os.BatteryManager.BATTERY_STATUS_FULL;
						
						textview_battery_center.setText(String.valueOf(batPercent));
						textview_battery_sub.setText(isCharging ? "Charging" : "Discharging");
						textview_battery_temp.setText("Temp " + temp + "°C");
						textview_battery_percent.setText(batPercent + "%");
						progress_battery_circle.setProgress(batPercent);
						
						// ===== RAM REAL DARI HP =====
						android.app.ActivityManager am = (android.app.ActivityManager) getSystemService(ACTIVITY_SERVICE);
						android.app.ActivityManager.MemoryInfo mi = new android.app.ActivityManager.MemoryInfo();
						am.getMemoryInfo(mi);
						long totalRamByte = mi.totalMem;
						long availRamByte = mi.availMem;
						long usedRamByte = totalRamByte - availRamByte;
						int ramPercentReal = (int) ((usedRamByte * 100) / totalRamByte);
						textview_ram_value.setText(String.valueOf(ramPercentReal));
						progress_ram.setProgress(ramPercentReal);
						
						// ===== STORAGE REAL DARI HP =====
						android.os.StatFs stat = new android.os.StatFs(android.os.Environment.getDataDirectory().getPath());
						long totalStorByte = stat.getBlockCountLong() * stat.getBlockSizeLong();
						long freeStorByte = stat.getAvailableBlocksLong() * stat.getBlockSizeLong();
						long usedStorByte = totalStorByte - freeStorByte;
						int storPercentReal = (int) ((usedStorByte * 100) / totalStorByte);
						textview_storage_value.setText(String.valueOf(storPercentReal));
						progress_storage.setProgress(storPercentReal);
					}
				});
			}
		}, 0, 1000);
		{
			final TextView tvBig = findViewById(R.id.tv_cpu_ghz_big);
			final TextView tvSmall = findViewById(R.id.tv_cpu_ghz_small);
			final TextView tvInfo = findViewById(R.id.tv_cpu_info);
			final ProgressBar pb = findViewById(R.id.progress_cpu);
			
			// --- UPDATE REAL TIAP 1 DETIK ---
			final android.os.Handler handler = new android.os.Handler();
			final Runnable[] runnableHolder = new Runnable[1];
			runnableHolder[0] = new Runnable() {
				@Override public void run() {
					try {
						double maxGhz = 0;
						double maxFreq = 0;
						for (int i = 0; i < 16; i++) {
							try {
								java.io.BufferedReader br = new java.io.BufferedReader(new java.io.FileReader("/sys/devices/system/cpu/cpu" + i + "/cpufreq/scaling_cur_freq"));
								String line = br.readLine(); br.close();
								if (line != null) {
									double g = Double.parseDouble(line.trim()) / 1000000.0;
									if (g > maxGhz) maxGhz = g;
								}
							} catch (Exception e) {}
							try {
								java.io.BufferedReader br2 = new java.io.BufferedReader(new java.io.FileReader("/sys/devices/system/cpu/cpu" + i + "/cpufreq/cpuinfo_max_freq"));
								String line2 = br2.readLine(); br2.close();
								if (line2 != null) {
									double g2 = Double.parseDouble(line2.trim()) / 1000000.0;
									if (g2 > maxFreq) maxFreq = g2;
								}
							} catch (Exception e) {}
						}
						if (maxFreq == 0) maxFreq = 3.0;
						
						int cores = 0;
						try {
							java.io.File dir = new java.io.File("/sys/devices/system/cpu/");
							java.io.File[] files = dir.listFiles();
							for (java.io.File f : files) {
								if (f.getName().matches("cpu[0-9]+")) cores++;
							}
						} catch (Exception e) {}
						if (cores == 0) cores = Runtime.getRuntime().availableProcessors();
						
						String tempStr = "--°C";
						for (int i = 0; i < 20; i++) {
							try {
								java.io.BufferedReader brT = new java.io.BufferedReader(new java.io.FileReader("/sys/class/thermal/thermal_zone" + i + "/type"));
								String type = brT.readLine(); brT.close();
								if (type != null && (type.contains("cpu") || type.contains("tsens") || type.contains("soc"))) {
									java.io.BufferedReader brTemp = new java.io.BufferedReader(new java.io.FileReader("/sys/class/thermal/thermal_zone" + i + "/temp"));
									String t = brTemp.readLine(); brTemp.close();
									double temp = Double.parseDouble(t.trim());
									if (temp > 1000) temp = temp / 1000.0;
									if (temp > 20 && temp < 120) { tempStr = String.format("%.0f°C", temp); break; }
								}
							} catch (Exception e) {}
						}
						
						String ghzStr = String.format("%.2f", maxGhz);
						tvBig.setText(ghzStr);
						tvSmall.setText(ghzStr);
						tvInfo.setText(cores + " Cores ");
						int persen = (int) ((maxGhz / maxFreq) * 100);
						pb.setProgress(persen);
					} catch (Exception e) {}
					handler.postDelayed(runnableHolder[0], 1000);
				}
			};
			handler.post(runnableHolder[0]);
		}
		{
			int[] ids = {R.id.linear63};
			for (int id : ids) {
				android.view.View v = findViewById(id);
				float density = getResources().getDisplayMetrics().density;
				final int cutPx = (int) (8 * density);
				final int strokePx = (int) (2 * density);
				final int bg = android.graphics.Color.parseColor("#B71C1C");
				final int stroke = android.graphics.Color.parseColor("#B71C1C");
				android.graphics.drawable.Drawable d = new android.graphics.drawable.Drawable() {
					@Override public void draw(android.graphics.Canvas canvas) {
						android.graphics.Rect b = getBounds();
						android.graphics.Path path = new android.graphics.Path();
						path.moveTo(b.left + cutPx, b.top);
						path.lineTo(b.right - cutPx, b.top);
						path.lineTo(b.right, b.top + cutPx);
						path.lineTo(b.right, b.bottom - cutPx);
						path.lineTo(b.right - cutPx, b.bottom);
						path.lineTo(b.left + cutPx, b.bottom);
						path.lineTo(b.left, b.bottom - cutPx);
						path.lineTo(b.left, b.top + cutPx);
						path.close();
						android.graphics.Paint paintBg = new android.graphics.Paint();
						paintBg.setAntiAlias(true);
						paintBg.setColor(bg);
						paintBg.setStyle(android.graphics.Paint.Style.FILL);
						canvas.drawPath(path, paintBg);
						android.graphics.Paint paintStroke = new android.graphics.Paint();
						paintStroke.setAntiAlias(true);
						paintStroke.setColor(stroke);
						paintStroke.setStyle(android.graphics.Paint.Style.STROKE);
						paintStroke.setStrokeWidth(strokePx);
						canvas.drawPath(path, paintStroke);
					}
					@Override public void setAlpha(int alpha) {}
					@Override public void setColorFilter(android.graphics.ColorFilter cf) {}
					@Override public int getOpacity() { return android.graphics.PixelFormat.TRANSLUCENT; }
				};
				v.setBackground(d);
			}
		}
		{
			int[] ids = {R.id.linear64};
			for (int id : ids) {
				android.view.View v = findViewById(id);
				float density = getResources().getDisplayMetrics().density;
				final int cutPx = (int) (8 * density);
				final int strokePx = (int) (2 * density);
				final int bg = android.graphics.Color.parseColor("#00FF66");
				final int stroke = android.graphics.Color.parseColor("#00FF66");
				android.graphics.drawable.Drawable d = new android.graphics.drawable.Drawable() {
					@Override public void draw(android.graphics.Canvas canvas) {
						android.graphics.Rect b = getBounds();
						android.graphics.Path path = new android.graphics.Path();
						path.moveTo(b.left + cutPx, b.top);
						path.lineTo(b.right - cutPx, b.top);
						path.lineTo(b.right, b.top + cutPx);
						path.lineTo(b.right, b.bottom - cutPx);
						path.lineTo(b.right - cutPx, b.bottom);
						path.lineTo(b.left + cutPx, b.bottom);
						path.lineTo(b.left, b.bottom - cutPx);
						path.lineTo(b.left, b.top + cutPx);
						path.close();
						android.graphics.Paint paintBg = new android.graphics.Paint();
						paintBg.setAntiAlias(true);
						paintBg.setColor(bg);
						paintBg.setStyle(android.graphics.Paint.Style.FILL);
						canvas.drawPath(path, paintBg);
						android.graphics.Paint paintStroke = new android.graphics.Paint();
						paintStroke.setAntiAlias(true);
						paintStroke.setColor(stroke);
						paintStroke.setStyle(android.graphics.Paint.Style.STROKE);
						paintStroke.setStrokeWidth(strokePx);
						canvas.drawPath(path, paintStroke);
					}
					@Override public void setAlpha(int alpha) {}
					@Override public void setColorFilter(android.graphics.ColorFilter cf) {}
					@Override public int getOpacity() { return android.graphics.PixelFormat.TRANSLUCENT; }
				};
				v.setBackground(d);
			}
		}
		{
			int[] ids = {R.id.linear76, R.id.linear79, R.id.linear73};
			for (int id : ids) {
				android.view.View v = findViewById(id);
				float density = getResources().getDisplayMetrics().density;
				final int cutPx = (int) (8 * density);
				final int strokePx = (int) (2 * density);
				final int bg = android.graphics.Color.parseColor("#000000");
				final int stroke = android.graphics.Color.parseColor("#000000");
				android.graphics.drawable.Drawable d = new android.graphics.drawable.Drawable() {
					@Override public void draw(android.graphics.Canvas canvas) {
						android.graphics.Rect b = getBounds();
						android.graphics.Path path = new android.graphics.Path();
						path.moveTo(b.left + cutPx, b.top);
						path.lineTo(b.right - cutPx, b.top);
						path.lineTo(b.right, b.top + cutPx);
						path.lineTo(b.right, b.bottom - cutPx);
						path.lineTo(b.right - cutPx, b.bottom);
						path.lineTo(b.left + cutPx, b.bottom);
						path.lineTo(b.left, b.bottom - cutPx);
						path.lineTo(b.left, b.top + cutPx);
						path.close();
						android.graphics.Paint paintBg = new android.graphics.Paint();
						paintBg.setAntiAlias(true);
						paintBg.setColor(bg);
						paintBg.setStyle(android.graphics.Paint.Style.FILL);
						canvas.drawPath(path, paintBg);
						android.graphics.Paint paintStroke = new android.graphics.Paint();
						paintStroke.setAntiAlias(true);
						paintStroke.setColor(stroke);
						paintStroke.setStyle(android.graphics.Paint.Style.STROKE);
						paintStroke.setStrokeWidth(strokePx);
						canvas.drawPath(path, paintStroke);
					}
					@Override public void setAlpha(int alpha) {}
					@Override public void setColorFilter(android.graphics.ColorFilter cf) {}
					@Override public int getOpacity() { return android.graphics.PixelFormat.TRANSLUCENT; }
				};
				v.setBackground(d);
			}
		}
	}
	
}