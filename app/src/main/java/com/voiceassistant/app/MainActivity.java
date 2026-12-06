package com.voiceassistant.app;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.speech.RecognitionListener;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;
import android.view.MotionEvent;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import com.google.android.material.button.MaterialButton;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public class MainActivity extends AppCompatActivity {

    private static final int PERMISSIONS_REQUEST = 100;

    private TextView tvStatus, tvCommand;
    private MaterialButton btnListen;
    private SpeechRecognizer speechRecognizer;

    // نگاشت نام‌های اپ به Package Name
    private static final Map<String, String> APP_PACKAGES = new HashMap<String, String>() {{
        put("gallery", "com.google.android.apps.photos");
        put("camera", "android.hardware.camera2");
        put("chrome", "com.android.chrome");
        put("youtube", "com.google.android.youtube");
        put("instagram", "com.instagram.android");
        put("telegram", "org.telegram.messenger");
        put("whatsapp", "com.whatsapp");
        put("settings", "com.android.settings");
        put("maps", "com.google.android.apps.maps");
        put("spotify", "com.spotify.music");
    }};

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        tvStatus  = findViewById(R.id.tvStatus);
        tvCommand = findViewById(R.id.tvCommand);
        btnListen = findViewById(R.id.btnListen);

        requestPermissions();
        setupSpeechRecognizer();

        btnListen.setOnTouchListener((v, event) -> {
            if (event.getAction() == MotionEvent.ACTION_DOWN) {
                startListening();
            } else if (event.getAction() == MotionEvent.ACTION_UP) {
                stopListening();
            }
            return true;
        });
    }

    private void requestPermissions() {
        String[] perms = {
            Manifest.permission.RECORD_AUDIO,
            Manifest.permission.CALL_PHONE,
            Manifest.permission.READ_CONTACTS,
            Manifest.permission.READ_MEDIA_AUDIO
        };
        boolean needRequest = false;
        for (String p : perms) {
            if (ContextCompat.checkSelfPermission(this, p) != PackageManager.PERMISSION_GRANTED) {
                needRequest = true;
                break;
            }
        }
        if (needRequest) {
            ActivityCompat.requestPermissions(this, perms, PERMISSIONS_REQUEST);
        }
    }

    private void setupSpeechRecognizer() {
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            tvStatus.setText("تشخیص گفتار روی این دستگاه موجود نیست.");
            return;
        }

        speechRecognizer = SpeechRecognizer.createSpeechRecognizer(this);
        speechRecognizer.setRecognitionListener(new RecognitionListener() {

            @Override public void onReadyForSpeech(Bundle params) {
                tvStatus.setText("🔴 در حال گوش دادن...");
                btnListen.setBackgroundTintList(
                    ContextCompat.getColorStateList(MainActivity.this,
                        android.R.color.holo_red_light));
            }

            @Override public void onResults(Bundle results) {
                ArrayList<String> matches = results.getStringArrayList(
                    SpeechRecognizer.RESULTS_RECOGNITION);
                if (matches != null && !matches.isEmpty()) {
                    String cmd = matches.get(0);
                    tvCommand.setText(cmd);
                    processCommand(cmd);
                }
                resetButton();
            }

            @Override public void onError(int error) {
                tvStatus.setText("خطا در تشخیص. دوباره امتحان کن.");
                resetButton();
            }

            @Override public void onBeginningOfSpeech() {}
            @Override public void onRmsChanged(float rmsdB) {}
            @Override public void onBufferReceived(byte[] buffer) {}
            @Override public void onEndOfSpeech() {}
            @Override public void onPartialResults(Bundle partialResults) {}
            @Override public void onEvent(int eventType, Bundle params) {}
        });
    }

    private void startListening() {
        Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,
            RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.ENGLISH);
        intent.putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1);
        speechRecognizer.startListening(intent);
    }

    private void stopListening() {
        speechRecognizer.stopListening();
    }

    private void processCommand(String input) {
        VoiceCommandProcessor.Command cmd = VoiceCommandProcessor.parse(input);

        switch (cmd.type) {

            case CALL:
                makeCall(cmd.argument);
                break;

            case PLAY_MUSIC:
                MusicController.playMusic(this, msg -> showResult(msg));
                break;

            case PLAY_SPECIFIC:
                MusicController.playSpecific(this, cmd.argument, msg -> showResult(msg));
                break;

            case STOP_MUSIC:
                MusicController.stopMusic(msg -> showResult(msg));
                break;

            case OPEN_APP:
                openApp(cmd.argument);
                break;

            case CLOSE_APP:
                closeApp(cmd.argument);
                break;

            default:
                showResult("فرمان شناخته نشد: " + input);
        }
    }

    private void makeCall(String name) {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CALL_PHONE)
                != PackageManager.PERMISSION_GRANTED) {
            showResult("دسترسی تماس داده نشده.");
            return;
        }

        // ابتدا در مخاطبین جستجو می‌کنیم
        String number = findContactNumber(name);
        if (number != null) {
            Intent callIntent = new Intent(Intent.ACTION_CALL,
                Uri.parse("tel:" + number));
            startActivity(callIntent);
            showResult("در حال تماس با " + name + "...");
        } else {
            showResult("مخاطبی با نام '" + name + "' پیدا نشد.");
        }
    }

    private String findContactNumber(String name) {
        android.database.Cursor cursor = getContentResolver().query(
            android.provider.ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
            new String[]{
                android.provider.ContactsContract.CommonDataKinds.Phone.NUMBER,
                android.provider.ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME
            },
            android.provider.ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME
                + " LIKE ?",
            new String[]{"%" + name + "%"},
            null
        );

        if (cursor != null) {
            try {
                if (cursor.moveToFirst()) {
                    return cursor.getString(0);
                }
            } finally {
                cursor.close();
            }
        }
        return null;
    }

    private void openApp(String appName) {
        String pkg = APP_PACKAGES.get(appName.toLowerCase());
        if (pkg == null) {
            // جستجو در همه اپ‌های نصب شده
            pkg = findInstalledApp(appName);
        }
        if (pkg != null) {
            Intent launchIntent = getPackageManager().getLaunchIntentForPackage(pkg);
            if (launchIntent != null) {
                startActivity(launchIntent);
                showResult("باز کردن " + appName + "...");
            } else {
                showResult("اپ " + appName + " نصب نیست.");
            }
        } else {
            showResult("اپ '" + appName + "' پیدا نشد.");
        }
    }

    private String findInstalledApp(String name) {
        Intent intent = new Intent(Intent.ACTION_MAIN, null);
        intent.addCategory(Intent.CATEGORY_LAUNCHER);
        java.util.List<android.content.pm.ResolveInfo> apps =
            getPackageManager().queryIntentActivities(intent, 0);
        for (android.content.pm.ResolveInfo app : apps) {
            String label = app.loadLabel(getPackageManager()).toString().toLowerCase();
            if (label.contains(name.toLowerCase())) {
                return app.activityInfo.packageName;
            }
        }
        return null;
    }

    private void closeApp(String appName) {
        // در اندروید مدرن، بستن اپ دیگری از طریق API ممکن نیست
        // بهترین رویکرد: بردن کاربر به صفحه‌ی recent apps
        showResult("برای بستن " + appName
            + "، لطفاً از منوی اخیر استفاده کن.\n"
            + "(اندروید 8+ اجازه بستن اپ دیگران را نمی‌دهد.)");
        // اگر اپ خودمان باشد:
        if (appName.equalsIgnoreCase("this app") || appName.equalsIgnoreCase("voice assistant")) {
            finish();
        }
    }

    private void showResult(String message) {
        runOnUiThread(() -> {
            tvStatus.setText(message);
            Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
        });
    }

    private void resetButton() {
        runOnUiThread(() -> {
            tvStatus.setText("آماده‌ام. دکمه را نگه دار و فرمان بده.");
            btnListen.setBackgroundTintList(
                ContextCompat.getColorStateList(this,
                    com.google.android.material.R.color.material_blue_grey_800));
        });
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (speechRecognizer != null) {
            speechRecognizer.destroy();
        }
        MusicController.stopMusic(msg -> {});
    }
}
