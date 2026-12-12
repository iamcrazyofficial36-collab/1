package com.nazeer.orb;

import android.Manifest;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

public class MainActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setBackgroundColor(Color.parseColor("#0B0F19"));
        layout.setPadding(50, 80, 50, 50);
        layout.setGravity(Gravity.CENTER_HORIZONTAL);

        TextView header = new TextView(this);
        header.setText("ORB AGENT (ONE REQUEST BOOM)");
        header.setTextColor(Color.parseColor("#00F5FF"));
        header.setTextSize(20f);
        header.setGravity(Gravity.CENTER);
        layout.addView(header);

        TextView sub = new TextView(this);
        sub.setText("Created & Owned by NAZEER\n\n");
        sub.setTextColor(Color.LTGRAY);
        sub.setTextSize(14f);
        sub.setGravity(Gravity.CENTER);
        layout.addView(sub);

        SharedPreferences prefs = getSharedPreferences("ORB_PREFS", MODE_PRIVATE);

        EditText apiInput = new EditText(this);
        apiInput.setHint("Paste Free Groq API Key (gsk_...)");
        apiInput.setHintTextColor(Color.GRAY);
        apiInput.setTextColor(Color.WHITE);
        apiInput.setBackgroundColor(Color.parseColor("#1A2234"));
        apiInput.setPadding(30, 30, 30, 30);
        apiInput.setText(prefs.getString("GROQ_API_KEY", ""));
        layout.addView(apiInput);

        Button saveKeyBtn = new Button(this);
        saveKeyBtn.setText("1. SAVE GROQ API KEY");
        saveKeyBtn.setBackgroundColor(Color.parseColor("#1F2937"));
        saveKeyBtn.setTextColor(Color.parseColor("#00F5FF"));
        saveKeyBtn.setOnClickListener(v -> {
            String key = apiInput.getText().toString().trim();
            prefs.edit().putString("GROQ_API_KEY", key).apply();
            Toast.makeText(this, "API Key Saved Boss NAZEER!", Toast.LENGTH_SHORT).show();
        });
        layout.addView(saveKeyBtn);

        Button overlayPermBtn = new Button(this);
        overlayPermBtn.setText("2. ALLOW FLOATING BALL (OVERLAY)");
        overlayPermBtn.setBackgroundColor(Color.parseColor("#1F2937"));
        overlayPermBtn.setTextColor(Color.WHITE);
        overlayPermBtn.setOnClickListener(v -> {
            if (!Settings.canDrawOverlays(this)) {
                Intent intent = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        Uri.parse("package:" + getPackageName()));
                startActivity(intent);
            } else {
                Toast.makeText(this, "Overlay Already Allowed!", Toast.LENGTH_SHORT).show();
            }
        });
        layout.addView(overlayPermBtn);

        Button accPermBtn = new Button(this);
        accPermBtn.setText("3. ENABLE ACCESSIBILITY CONTROL");
        accPermBtn.setBackgroundColor(Color.parseColor("#1F2937"));
        accPermBtn.setTextColor(Color.WHITE);
        accPermBtn.setOnClickListener(v -> {
            Intent intent = new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS);
            startActivity(intent);
            Toast.makeText(this, "Downloaded Apps mein ORB Agent ON karein", Toast.LENGTH_LONG).show();
        });
        layout.addView(accPermBtn);

        Button startOrbBtn = new Button(this);
        startOrbBtn.setText("🚀 START ORB BUBBLE");
        startOrbBtn.setBackgroundColor(Color.parseColor("#00F5FF"));
        startOrbBtn.setTextColor(Color.BLACK);
        startOrbBtn.setOnClickListener(v -> {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO)
                    != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(this,
                        new String[]{Manifest.permission.RECORD_AUDIO}, 101);
                return;
            }
            if (!Settings.canDrawOverlays(this)) {
                Toast.makeText(this, "Pehle Step 2 (Overlay) Allow karein!", Toast.LENGTH_SHORT).show();
                return;
            }
            Intent serviceIntent = new Intent(this, OrbOverlayService.class);
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                startForegroundService(serviceIntent);
            } else {
                startService(serviceIntent);
            }
            Toast.makeText(this, "ORB Active Boss NAZEER!", Toast.LENGTH_SHORT).show();
            finish();
        });
        layout.addView(startOrbBtn);

        setContentView(layout);
    }
}
