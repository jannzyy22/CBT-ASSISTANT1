package id.cbtassistant.app;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.view.ViewGroup;
import android.widget.*;

public class MainActivity extends Activity {
    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(28, 36, 28, 28);
        root.setBackgroundColor(0xFFF4F6FA);

        TextView title = new TextView(this);
        title.setText("CBT ASSISTANT");
        title.setTextSize(26);
        title.setTextColor(0xFF17233C);
        root.addView(title);

        TextView info = new TextView(this);
        info.setText("Pendamping belajar dan simulasi soal. Versi starter, tanpa audio.");
        info.setTextSize(14);
        info.setPadding(0, 12, 0, 20);
        root.addView(info);

        Button grant = new Button(this);
        grant.setText("Aktifkan izin floating button");
        grant.setOnClickListener(v -> {
            if (!Settings.canDrawOverlays(this)) {
                Intent i = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:" + getPackageName()));
                startActivity(i);
            } else Toast.makeText(this, "Izin sudah aktif", Toast.LENGTH_SHORT).show();
        });
        root.addView(grant, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        Button show = new Button(this);
        show.setText("Tampilkan floating button");
        show.setOnClickListener(v -> {
            if (Settings.canDrawOverlays(this)) {
                startService(new Intent(this, FloatingService.class));
            } else {
                Toast.makeText(this, "Aktifkan izin overlay terlebih dahulu", Toast.LENGTH_LONG).show();
            }
        });
        root.addView(show);

        Button hide = new Button(this);
        hide.setText("Sembunyikan floating button");
        hide.setOnClickListener(v -> stopService(new Intent(this, FloatingService.class)));
        root.addView(hide);

        TextView note = new TextView(this);
        note.setText("\nCatatan: saran jawaban pada starter ini hanya demo lokal. AI sungguhan belum terhubung. Soal dimasukkan manual untuk latihan/simulasi.");
        note.setTextSize(13);
        note.setTextColor(0xFF536078);
        root.addView(note);

        setContentView(root);
    }
}
