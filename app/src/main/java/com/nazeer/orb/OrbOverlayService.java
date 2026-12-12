package com.nazeer.orb;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.graphics.drawable.GradientDrawable;
import android.net.ConnectivityManager;
import android.net.NetworkInfo;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.provider.AlarmClock;
import android.speech.RecognitionListener;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;
import android.speech.tts.TextToSpeech;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class OrbOverlayService extends Service {
    private WindowManager windowManager;
    private View bubbleView;
    private LinearLayout popupLayout;
    private WindowManager.LayoutParams bubbleParams;
    private WindowManager.LayoutParams popupParams;
    private boolean isPopupVisible = false;
    private TextToSpeech tts;
    private TextView statusText;
    private EditText inputBox;
    private SpeechRecognizer speechRecognizer;

    @Override
    public void onCreate() {
        super.onCreate();
        startForegroundNotification();
        initTTS();
        setupFloatingBubble();
        setupPopupPanel();
    }

    private void startForegroundNotification() {
        String channelId = "orb_agent_channel";
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    channelId, "ORB Agent Active", NotificationManager.IMPORTANCE_LOW);
            getSystemService(NotificationManager.class).createNotificationChannel(channel);
        }
        Notification notification = new Notification.Builder(this, channelId)
                .setContentTitle("ORB Agent Active")
                .setContentText("One Request Boom - Created by NAZEER")
                .setSmallIcon(android.R.drawable.ic_btn_speak_now)
                .build();
        startForeground(101, notification);
    }

    private void initTTS() {
        tts = new TextToSpeech(this, status -> {
            if (status == TextToSpeech.SUCCESS) {
                tts.setLanguage(new Locale("hi", "IN"));
                tts.setPitch(1.05f);
                tts.setSpeechRate(1.0f);
            }
        });
    }

    private void speak(String text) {
        new Handler(Looper.getMainLooper()).post(() -> {
            if (statusText != null) statusText.setText("ORB: " + text);
            if (tts != null) {
                tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "ORB_ID");
            }
        });
    }

    private void setupFloatingBubble() {
        windowManager = (WindowManager) getSystemService(WINDOW_SERVICE);
        TextView orbBall = new TextView(this);
        orbBall.setText("ORB");
        orbBall.setTextColor(Color.parseColor("#00F5FF"));
        orbBall.setTextSize(13f);
        orbBall.setGravity(Gravity.CENTER);

        GradientDrawable shape = new GradientDrawable();
        shape.setShape(GradientDrawable.OVAL);
        shape.setColor(Color.parseColor("#0D1117"));
        shape.setStroke(5, Color.parseColor("#00F5FF"));
        orbBall.setBackground(shape);

        int size = (int) (58 * getResources().getDisplayMetrics().density);
        int layoutFlag = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                : WindowManager.LayoutParams.TYPE_PHONE;

        bubbleParams = new WindowManager.LayoutParams(
                size, size, layoutFlag,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
                PixelFormat.TRANSLUCENT);
        bubbleParams.gravity = Gravity.TOP | Gravity.START;
        bubbleParams.x = 30;
        bubbleParams.y = 300;

        orbBall.setOnTouchListener(new View.OnTouchListener() {
            private int initialX, initialY;
            private float initialTouchX, initialTouchY;
            private boolean isClick;

            @Override
            public boolean onTouch(View v, MotionEvent event) {
                switch (event.getAction()) {
                    case MotionEvent.ACTION_DOWN:
                        initialX = bubbleParams.x;
                        initialY = bubbleParams.y;
                        initialTouchX = event.getRawX();
                        initialTouchY = event.getRawY();
                        isClick = true;
                        return true;
                    case MotionEvent.ACTION_MOVE:
                        int dx = (int) (event.getRawX() - initialTouchX);
                        int dy = (int) (event.getRawY() - initialTouchY);
                        if (Math.abs(dx) > 10 || Math.abs(dy) > 10) isClick = false;
                        bubbleParams.x = initialX + dx;
                        bubbleParams.y = initialY + dy;
                        windowManager.updateViewLayout(bubbleView, bubbleParams);
                        return true;
                    case MotionEvent.ACTION_UP:
                        if (isClick) togglePopup();
                        return true;
                }
                return false;
            }
        });

        bubbleView = orbBall;
        windowManager.addView(bubbleView, bubbleParams);
    }

    private void setupPopupPanel() {
        popupLayout = new LinearLayout(this);
        popupLayout.setOrientation(LinearLayout.VERTICAL);
        popupLayout.setPadding(30, 30, 30, 30);

        GradientDrawable bg = new GradientDrawable();
        bg.setColor(Color.parseColor("#EE0B0F19"));
        bg.setCornerRadius(35f);
        bg.setStroke(4, Color.parseColor("#00F5FF"));
        popupLayout.setBackground(bg);

        TextView title = new TextView(this);
        title.setText("ORB AI - Boss: NAZEER");
        title.setTextColor(Color.parseColor("#00F5FF"));
        title.setTextSize(15f);
        popupLayout.addView(title);

        statusText = new TextView(this);
        statusText.setText("Bolo Boss NAZEER, kya hukm hai?");
        statusText.setTextColor(Color.WHITE);
        statusText.setTextSize(13f);
        statusText.setPadding(0, 15, 0, 20);
        popupLayout.addView(statusText);

        inputBox = new EditText(this);
        inputBox.setHint("Command likho (e.g. Open YouTube)...");
        inputBox.setHintTextColor(Color.GRAY);
        inputBox.setTextColor(Color.WHITE);
        inputBox.setBackgroundColor(Color.parseColor("#1A2234"));
        inputBox.setPadding(20, 20, 20, 20);
        popupLayout.addView(inputBox);

        LinearLayout btnRow = new LinearLayout(this);
        btnRow.setOrientation(LinearLayout.HORIZONTAL);
        btnRow.setPadding(0, 20, 0, 0);

        Button micBtn = new Button(this);
        micBtn.setText("BOLEN");
        micBtn.setBackgroundColor(Color.parseColor("#00F5FF"));
        micBtn.setTextColor(Color.BLACK);
        micBtn.setOnClickListener(v -> startVoiceListening());

        Button sendBtn = new Button(this);
        sendBtn.setText("BOOM");
        sendBtn.setBackgroundColor(Color.parseColor("#7000FF"));
        sendBtn.setTextColor(Color.WHITE);
        sendBtn.setOnClickListener(v -> {
            String cmd = inputBox.getText().toString().trim();
            if (!cmd.isEmpty()) {
                inputBox.setText("");
                processCommand(cmd);
            }
        });

        Button closeBtn = new Button(this);
        closeBtn.setText("X");
        closeBtn.setBackgroundColor(Color.DKGRAY);
        closeBtn.setTextColor(Color.WHITE);
        closeBtn.setOnClickListener(v -> togglePopup());

        btnRow.addView(micBtn);
        btnRow.addView(sendBtn);
        btnRow.addView(closeBtn);
        popupLayout.addView(btnRow);

        int layoutFlag = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                : WindowManager.LayoutParams.TYPE_PHONE;

        popupParams = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                layoutFlag,
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
                PixelFormat.TRANSLUCENT);
        popupParams.gravity = Gravity.CENTER;
    }

    private void togglePopup() {
        if (isPopupVisible) {
            windowManager.removeView(popupLayout);
            isPopupVisible = false;
        } else {
            windowManager.addView(popupLayout, popupParams);
            isPopupVisible = true;
        }
    }

    private void startVoiceListening() {
        statusText.setText("Sun raha hoon Boss...");
        if (speechRecognizer == null) {
            speechRecognizer = SpeechRecognizer.createSpeechRecognizer(this);
            speechRecognizer.setRecognitionListener(new RecognitionListener() {
                @Override public void onReadyForSpeech(Bundle params) {}
                @Override public void onBeginningOfSpeech() {}
                @Override public void onRmsChanged(float rmsdB) {}
                @Override public void onBufferReceived(byte[] buffer) {}
                @Override public void onEndOfSpeech() {}
                @Override public void onError(int error) {
                    statusText.setText("Aawaz samajh nahi aayi, dobara try karein.");
                }
                @Override
                public void onResults(Bundle results) {
                    ArrayList<String> matches = results.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
                    if (matches != null && !matches.isEmpty()) {
                        String spoken = matches.get(0);
                        inputBox.setText(spoken);
                        processCommand(spoken);
                    }
                }
                @Override public void onPartialResults(Bundle partialResults) {}
                @Override public void onEvent(int eventType, Bundle params) {}
            });
        }
        Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "hi-IN");
        speechRecognizer.startListening(intent);
    }

    private boolean isOnline() {
        ConnectivityManager cm = (ConnectivityManager) getSystemService(Context.CONNECTIVITY_SERVICE);
        NetworkInfo netInfo = cm.getActiveNetworkInfo();
        return netInfo != null && netInfo.isConnected();
    }

    private void processCommand(String cmd) {
        String lower = cmd.toLowerCase();

        if (lower.contains("developer") || lower.contains("maalik") || lower.contains("owner") || lower.contains("kisne banaya") || lower.contains("boss")) {
            speak("Mera naam ORB hai, yani One Request Boom. Mujhe mere boss aur developer NAZEER ne banaya hai!");
            return;
        }

        if (lower.contains("alarm")) {
            Matcher m = Pattern.compile("(\\d{1,2})(?::(\\d{2}))?").matcher(lower);
            if (m.find()) {
                int hour = Integer.parseInt(m.group(1));
                int min = m.group(2) != null ? Integer.parseInt(m.group(2)) : 0;
                Intent i = new Intent(AlarmClock.ACTION_SET_ALARM);
                i.putExtra(AlarmClock.EXTRA_HOUR, hour);
                i.putExtra(AlarmClock.EXTRA_MINUTES, min);
                i.putExtra(AlarmClock.EXTRA_SKIP_UI, true);
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                startActivity(i);
                speak("Boss NAZEER, " + hour + " bajkar " + min + " minute ka alarm laga diya hai.");
                return;
            }
        }

        if (lower.startsWith("open ") || lower.contains("kholo") || lower.contains("khol")) {
            String appName = lower.replace("open", "").replace("kholo", "").replace("khol", "").trim();
            if (OrbAccessibilityService.instance != null && OrbAccessibilityService.instance.openAppByName(appName)) {
                speak(appName + " open kar diya hai Boss.");
                if (isPopupVisible) togglePopup();
                return;
            }
        }

        if (isOnline()) {
            askGroqLLM(cmd);
        } else {
            speak("Abhi internet off hai Boss. Offline mein aap mujhse alarm lagwa sakte hain ya koi bhi app open karwa sakte hain.");
        }
    }

    private void askGroqLLM(String userPrompt) {
        statusText.setText("ORB soch raha hai...");
        new Thread(() -> {
            try {
                SharedPreferences prefs = getSharedPreferences("ORB_PREFS", MODE_PRIVATE);
                String apiKey = prefs.getString("GROQ_API_KEY", "");
                if (apiKey.isEmpty()) {
                    speak("Boss NAZEER, pehle ORB app khol kar apni free Groq API Key save kar dijiye.");
                    return;
                }

                String screenContext = OrbAccessibilityService.instance != null
                        ? OrbAccessibilityService.instance.getScreenText() : "No screen access";
                if (screenContext.length() > 800) screenContext = screenContext.substring(0, 800);

                URL url = new URL("https://groq.com");
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("POST");
                conn.setRequestProperty("Authorization", "Bearer " + apiKey);
                conn.setRequestProperty("Content-Type", "application/json");
                conn.setDoOutput(true);

                String sysPrompt = "You are ORB (One Request Boom), an intelligent AI employee created and owned by NAZEER. " +
                        "Respond concisely in friendly Hinglish so your voice sounds natural. " +
                        "If user wants to control screen, output JSON at the end like: " +
                        "{\"action\":\"open\",\"target\":\"YouTube\"} or {\"action\":\"search\",\"target\":\"song name\"} or {\"action\":\"click\",\"target\":\"button text\"}. " +
                        "Current phone screen text: " + screenContext;

                JSONObject body = new JSONObject();
                body.put("model", "llama-3.3-70b-versatile");
                JSONArray messages = new JSONArray();
                messages.put(new JSONObject().put("role", "system").put("content", sysPrompt));
                messages.put(new JSONObject().put("role", "user").put("content", userPrompt));
                body.put("messages", messages);

                OutputStream os = conn.getOutputStream();
                os.write(body.toString().getBytes("UTF-8"));
                os.close();

                BufferedReader br = new BufferedReader(new InputStreamReader(conn.getInputStream()));
                StringBuilder response = new StringBuilder();
                String line;
                while ((line = br.readLine()) != null) response.append(line);
                br.close();

                JSONObject jsonRes = new JSONObject(response.toString());
                String reply = jsonRes.getJSONArray("choices").getJSONObject(0)
                        .getJSONObject("message").getString("content");

                executeAIActionIfAny(reply);
            } catch (Exception e) {
                speak("Server se connect nahi ho paya Boss. Internet ya API key check karein.");
            }
        }).start();
    }

    private void executeAIActionIfAny(String reply) {
        String cleanReply = reply;
        try {
            int jsonStart = reply.indexOf("{");
            int jsonEnd = reply.lastIndexOf("}");
            if (jsonStart != -1 && jsonEnd > jsonStart) {
                String jsonStr = reply.substring(jsonStart, jsonEnd + 1);
                cleanReply = reply.substring(0, jsonStart).trim();
                JSONObject actionObj = new JSONObject(jsonStr);
                String action = actionObj.optString("action");
                String target = actionObj.optString("target");

                if (OrbAccessibilityService.instance != null) {
                    if ("open".equalsIgnoreCase(action)) {
                        OrbAccessibilityService.instance.openAppByName(target);
                    } else if ("click".equalsIgnoreCase(action)) {
                        OrbAccessibilityService.instance.clickByText(target);
                    } else if ("search".equalsIgnoreCase(action)) {
                        OrbAccessibilityService.instance.clickByText("Search");
                        new Handler(Looper.getMainLooper()).postDelayed(() ->
                                OrbAccessibilityService.instance.typeTextInFocusedOrFirstInput(target), 800);
                    }
                }
            }
        } catch (Exception ignored) {}

        if (cleanReply.isEmpty()) cleanReply = "Kaam ho gaya Boss NAZEER!";
        speak(cleanReply);
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        if (bubbleView != null) windowManager.removeView(bubbleView);
        if (isPopupVisible && popupLayout != null) windowManager.removeView(popupLayout);
        if (tts != null) tts.shutdown();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
