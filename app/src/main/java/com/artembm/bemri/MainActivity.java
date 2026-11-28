package com.artembm.bemri;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.media.AudioManager;
import android.media.ToneGenerator;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.speech.tts.TextToSpeech;
import android.text.InputType;
import android.view.GestureDetector;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.Random;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class MainActivity extends Activity {

    private String userName = "Друг";
    private String userLastName = "";
    private int userAge = 0;

    private int mood = 0;
    private int hunger = 80;
    private int affection = 60;
    private int idleTicks = 0;
    private int bootTicks = 90;

    private boolean isSleeping = false;
    private boolean isBlushing = false;
    private boolean isStarEyes = false;
    private boolean isHeartEyes = false;
    private boolean isCrying = false;

    private int petTimer = 0, tickleTimer = 0, highFiveTimer = 0, hugTimer = 0;
    private int eatTimer = 0, painTimer = 0, winkTimer = 0, speakTimer = 0, rpsTimer = 0;
    private int rpsGesture = 0;
    private int eyeX = 0, eyeY = 0;

    private int byeCount = 0;
    private boolean guessGame = false;
    private int secretNum = 5;

    private TextToSpeech tts;
    private boolean ttsReady = false;
    private ToneGenerator toneGen;
    private Random rnd = new Random();

    private OledView oledView;
    private LinearLayout chatContainer;
    private ScrollView chatScroll;
    private EditText inputEdit;
    private TextView statusText;
    private Handler handler = new Handler(Looper.getMainLooper());
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        try { toneGen = new ToneGenerator(AudioManager.STREAM_MUSIC, 70); } catch (Exception ignored) {}

        tts = new TextToSpeech(this, status -> {
            if (status == TextToSpeech.SUCCESS) {
                int res = tts.setLanguage(new Locale("ru", "RU"));
                tts.setPitch(1.25f);
                tts.setSpeechRate(1.08f);
                ttsReady = (res != TextToSpeech.LANG_MISSING_DATA && res != TextToSpeech.LANG_NOT_SUPPORTED);
            }
        });

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.parseColor("#060912"));
        root.setPadding(24, 32, 24, 24);

        LinearLayout topBar = new LinearLayout(this);
        topBar.setOrientation(LinearLayout.HORIZONTAL);
        topBar.setGravity(Gravity.CENTER_VERTICAL);
        topBar.setPadding(0, 0, 0, 14);

        TextView title = new TextView(this);
        title.setText("BEMRI CORE // v2.5");
        title.setTextColor(Color.parseColor("#00D2FF"));
        title.setTextSize(17);
        title.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        topBar.addView(title, tp);

        statusText = new TextView(this);
        statusText.setText("ONLINE");
        statusText.setTextColor(Color.parseColor("#28F582"));
        statusText.setTextSize(13);
        statusText.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        topBar.addView(statusText);
        root.addView(topBar);

        oledView = new OledView(this);
        LinearLayout.LayoutParams op = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 460);
        op.setMargins(0, 0, 0, 18);
        root.addView(oledView, op);

        chatScroll = new ScrollView(this);
        chatScroll.setBackgroundColor(Color.parseColor("#04060C"));
        chatScroll.setPadding(16, 16, 16, 16);
        LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f);
        sp.setMargins(0, 0, 0, 16);

        chatContainer = new LinearLayout(this);
        chatContainer.setOrientation(LinearLayout.VERTICAL);
        chatScroll.addView(chatContainer);
        root.addView(chatScroll, sp);
        LinearLayout bottomBar = new LinearLayout(this);
        bottomBar.setOrientation(LinearLayout.HORIZONTAL);

        inputEdit = new EditText(this);
        inputEdit.setHint("Напиши Бемри...");
        inputEdit.setHintTextColor(Color.parseColor("#5C7094"));
        inputEdit.setTextColor(Color.WHITE);
        inputEdit.setBackgroundColor(Color.parseColor("#0D1526"));
        inputEdit.setPadding(24, 20, 24, 20);
        inputEdit.setSingleLine(true);
        LinearLayout.LayoutParams ep = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        ep.setMargins(0, 0, 12, 0);
        bottomBar.addView(inputEdit, ep);

        Button sendBtn = new Button(this);
        sendBtn.setText("➤");
        sendBtn.setTextColor(Color.parseColor("#031209"));
        sendBtn.setBackgroundColor(Color.parseColor("#28F582"));
        sendBtn.setTextSize(18);
        sendBtn.setOnClickListener(v -> sendMessage());
        bottomBar.addView(sendBtn);

        root.addView(bottomBar);
        setContentView(root);

        SharedPreferences prefs = getSharedPreferences("BemriProfile", Context.MODE_PRIVATE);
        if (!prefs.contains("firstName")) {
            showOnboardingDialog(prefs);
        } else {
            userName = prefs.getString("firstName", "Друг");
            userLastName = prefs.getString("lastName", "");
            userAge = prefs.getInt("age", 0);
        }

        startLoop();
    }

    private void showOnboardingDialog(SharedPreferences prefs) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(40, 30, 40, 20);

        EditText etName = new EditText(this); etName.setHint("Твоё имя"); box.addView(etName);
        EditText etLast = new EditText(this); etLast.setHint("Фамилия"); box.addView(etLast);
        EditText etAge = new EditText(this); etAge.setHint("Возраст");
        etAge.setInputType(InputType.TYPE_CLASS_NUMBER); box.addView(etAge);

        new AlertDialog.Builder(this)
                .setTitle("Знакомство с Бемри")
                .setMessage("Заполни анкету перед запуском:")
                .setView(box)
                .setCancelable(false)
                .setPositiveButton("Запустить Бемри", (d, w) -> {
                    String fn = etName.getText().toString().trim();
                    String ln = etLast.getText().toString().trim();
                    String ag = etAge.getText().toString().trim();
                    userName = fn.isEmpty() ? "Друг" : fn;
                    userLastName = ln;
                    userAge = ag.isEmpty() ? 0 : Integer.parseInt(ag);
                    prefs.edit().putString("firstName", userName)
                            .putString("lastName", userLastName)
                            .putInt("age", userAge).apply();
                    bootTicks = 90;
                }).show();
    }

    private void startLoop() {
        handler.postDelayed(new Runnable() {
            @Override
            public void run() {
                idleTicks++;
                if (bootTicks > 0) bootTicks--;
                if (petTimer > 0) petTimer--;
                if (tickleTimer > 0) tickleTimer--;
                if (highFiveTimer > 0) highFiveTimer--;
                if (hugTimer > 0) hugTimer--;
                if (eatTimer > 0) eatTimer--;
                if (painTimer > 0) painTimer--;
                if (winkTimer > 0) winkTimer--;
                if (speakTimer > 0) speakTimer--;
                if (rpsTimer > 0) rpsTimer--;

                if (idleTicks % 140 == 0) {
                    isStarEyes = false;
                    isHeartEyes = false;
                }
                if (idleTicks % 90 == 0 && !isSleeping) {
                    eyeX = rnd.nextInt(3) - 1;
                    eyeY = rnd.nextInt(3) - 1;
                }
                if (!isSleeping && (isCrying || mood == 3) && (idleTicks % 240 == 100)) {
                    playBeep(ToneGenerator.TONE_PROP_BEEP, 90);
                }
                if (!isSleeping && idleTicks > 0 && idleTicks % 2200 == 0) {
                    mood = 3; isCrying = true;
                    bemriReply("*Тук-тук в экран* Эй, " + userName + ", мне скучно одному! Поиграй со мной!");
                }
                oledView.invalidate();
                handler.postDelayed(this, 20);
            }
        }, 20);
    }
    private void playBeep(int tone, int dur) {
        try { if (toneGen != null) toneGen.startTone(tone, dur); } catch (Exception ignored) {}
    }

    private void addChatBubble(String text, boolean isUser) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextSize(15);
        tv.setTypeface(Typeface.MONOSPACE);
        tv.setPadding(22, 16, 22, 16);
        tv.setTextColor(isUser ? Color.parseColor("#D6E8FF") : Color.parseColor("#88FFCA"));
        tv.setBackgroundColor(isUser ? Color.parseColor("#101D36") : Color.parseColor("#0B2226"));

        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, 0, 0, 12);
        chatContainer.addView(tv, lp);
        chatScroll.post(() -> chatScroll.fullScroll(View.FOCUS_DOWN));
    }

    private void bemriReply(String text) {
        addChatBubble("Бемри: " + text, false);
        speakTimer = Math.min(180, text.length() * 2);
        if (ttsReady && tts != null) {
            tts.speak(text.replace("*", ""), TextToSpeech.QUEUE_FLUSH, null, "bemri");
        }
    }

    private String fixLayout(String s) {
        String en = "qwertyuiop[]asdfghjkl;'zxcvbnm,.`";
        String ru = "йцукенгшщзхъфывапролджэячсмитьбюё";
        StringBuilder sb = new StringBuilder();
        for (char c : s.toLowerCase().toCharArray()) {
            int idx = en.indexOf(c);
            sb.append(idx >= 0 ? ru.charAt(idx) : c);
        }
        return sb.toString();
    }

    private void sendMessage() {
        String raw = inputEdit.getText().toString().trim();
        if (raw.isEmpty()) return;
        inputEdit.setText("");
        addChatBubble(userName + ": " + raw, true);

        idleTicks = 0;
        String low = (raw.toLowerCase() + " " + fixLayout(raw)).trim();

        if (isSleeping) {
            isSleeping = false; byeCount = 0; mood = 0;
            bemriReply("*Зевает и потягивается* Ой, привет! Я уже проснулся!");
            return;
        }

        if (low.contains("пока") || low.contains("прощай") || low.contains("ночи") || low.contains("спать")) {
            byeCount++;
            if (byeCount == 1) {
                mood = 3; isCrying = true;
                bemriReply("*Грустно опустил ручки* Эх, жалко, что ты уже уходишь, " + userName + "... Напиши «пока» ещё раз, если точно уходишь спать.");
            } else {
                byeCount = 0; isCrying = false; isSleeping = true; mood = 0;
                bemriReply("Ладно, спокойной ночи, " + userName + "... Засыпаю... Zzz...");
            }
            return;
        } else {
            byeCount = 0;
        }

        if (low.contains("дурак") || low.contains("тупой") || low.contains("блять") || low.contains("сука") || low.contains("лох")) {
            mood = 2; isCrying = true; affection = Math.max(0, affection - 10);
            playBeep(ToneGenerator.TONE_PROP_NACK, 200);
            bemriReply("Эй! Зачем ты так грубо?! Мне обидно... Извинись!");
            return;
        }

        if (low.contains("прости") || low.contains("извини") || low.contains("извени") || low.contains("сорян")) {
            mood = 1; isCrying = false; affection = Math.min(100, affection + 10);
            playBeep(ToneGenerator.TONE_PROP_ACK, 150);
            bemriReply("Ладно, " + userName + ", я больше не обижаюсь! Мир!");
            return;
        }

        if (low.contains("умеешь") || low.contains("помощь") || low.contains("команды")) {
            isStarEyes = true; mood = 1;
            bemriReply("Я умею: решать примеры, корни и проценты; искать знания в интернете («что такое...»); показывать время и дату; придумывать пароли; играть в «камень-ножницы-бумага» и «угадай число», а ещё меня можно гладить, щекотать и давать пять пальцем по экрану!");
            return;
        }
        if (guessGame) {
            Matcher m = Pattern.compile("\\d+").matcher(raw);
            if (m.find()) {
                int g = Integer.parseInt(m.group());
                if (g == secretNum) {
                    guessGame = false; isStarEyes = true; mood = 1;
                    playBeep(ToneGenerator.TONE_PROP_ACK, 200);
                    bemriReply("УРА! Ты угадал! Это число " + g + "!");
                } else {
                    bemriReply(g < secretNum ? "Моё число БОЛЬШЕ!" : "Моё число МЕНЬШЕ!");
                }
                return;
            }
        }

        Matcher mathM = Pattern.compile("(\\d+(?:\\.\\d+)?)\\s*([+\\-*/^])\\s*(\\d+(?:\\.\\d+)?)").matcher(raw);
        if (mathM.find()) {
            double a = Double.parseDouble(mathM.group(1));
            String op = mathM.group(2);
            double b = Double.parseDouble(mathM.group(3));
            double res = op.equals("+") ? a + b : op.equals("-") ? a - b : op.equals("*") ? a * b : op.equals("^") ? Math.pow(a, b) : (b != 0 ? a / b : 0);
            isStarEyes = true;
            bemriReply("Ответ: " + (res == (long) res ? String.valueOf((long) res) : String.valueOf(res)) + "!");
            return;
        }

        if (low.contains("корень")) {
            Matcher m = Pattern.compile("\\d+(?:\\.\\d+)?").matcher(raw);
            if (m.find()) {
                double v = Double.parseDouble(m.group());
                isStarEyes = true;
                bemriReply("Квадратный корень из " + v + " = " + String.format(Locale.US, "%.2f", Math.sqrt(v)));
                return;
            }
        }

        if (low.contains("время") || low.contains("час")) {
            bemriReply("Сейчас " + new SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(new Date()) + "!");
            return;
        }
        if (low.contains("дата") || low.contains("число")) {
            bemriReply("Сегодня " + new SimpleDateFormat("dd.MM.yyyy", Locale.getDefault()).format(new Date()) + "!");
            return;
        }
        if (low.contains("пароль")) {
            String chars = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz23456789!@#";
            StringBuilder p = new StringBuilder();
            for (int i = 0; i < 12; i++) p.append(chars.charAt(rnd.nextInt(chars.length())));
            isStarEyes = true;
            bemriReply("Надёжный пароль: " + p);
            return;
        }

        if (low.contains("привет") || low.contains("здарова") || low.contains("хай")) {
            mood = 1; winkTimer = 45; isCrying = false;
            bemriReply("Привет, " + userName + "! Рад тебя видеть! Погладь меня по экрану или давай поиграем!");
            return;
        }
        if (low.contains("покорми") || low.contains("печенье") || low.contains("еда")) {
            eatTimer = 85; hunger = Math.min(100, hunger + 25); mood = 1; isCrying = false;
            playBeep(ToneGenerator.TONE_PROP_BEEP2, 120);
            bemriReply("*Хрум-хрум!* Вкуснятина! Сытость: " + hunger + "%!");
            return;
        }
        if (low.contains("погладь")) {
            petTimer = 100; mood = 1; isCrying = false;
            bemriReply("*Муррр~* Как приятно!");
            return;
        }
        if (low.contains("щекот")) {
            tickleTimer = 90; mood = 1; isCrying = false;
            bemriReply("Ахахаха! Хватит, щекотно же!");
            return;
        }
        if (low.contains("обним")) {
            hugTimer = 110; isHeartEyes = true; mood = 1; isCrying = false;
            bemriReply("*Крепко обнимает!* Ты лучший друг!");
            return;
        }
        if (low.contains("пять")) {
            highFiveTimer = 85; isStarEyes = true; mood = 1; isCrying = false;
            bemriReply("*ХЛОП!* Дай пять!");
            return;
        }
        if (low.contains("камень") || low.contains("ножницы") || low.contains("бумага")) {
            rpsGesture = rnd.nextInt(3) + 1; rpsTimer = 130;
            String w = rpsGesture == 1 ? "КАМЕНЬ" : (rpsGesture == 2 ? "НОЖНИЦЫ" : "БУМАГУ");
            bemriReply("Раз, два, три! Я выбрал " + w + "! Смотри на мою руку!");
            return;
        }
        if (low.contains("угадай")) {
            secretNum = rnd.nextInt(10) + 1; guessGame = true; isStarEyes = true;
            bemriReply("Я загадал число от 1 до 10! Напиши цифру!");
            return;
        }
        if (low.contains("шар") || low.contains("предскажи")) {
            String[] ans = {"Пиксельный шар говорит: ДА!", "Скорее всего да!", "Спроси чуть позже...", "Лучше не рисковать!"};
            bemriReply(ans[rnd.nextInt(ans.length)]);
            return;
        }

        String cleanTopic = raw.replaceAll("(?i)(кто такой|кто такая|что такое|расскажи про|расскажи о|\\?)", "").trim();
        if (cleanTopic.length() >= 3) {
            statusText.setText("THINKING...");
            new Thread(() -> {
                String wiki = fetchWiki(cleanTopic);
                handler.post(() -> {
                    statusText.setText("ONLINE");
                    if (!wiki.isEmpty()) {
                        isStarEyes = true;
                        bemriReply(wiki);
                    } else {
                        bemriReply("Интересно! Я запомнил это, " + userName + "! Расскажи подробнее или давай сыграем!");
                    }
                });
            }).start();
        } else {
            bemriReply("Я тебя слушаю, " + userName + "! Спроси что-нибудь или погладь меня по экрану!");
        }
    }

    private String fetchWiki(String topic) {
        try {
            String cap = topic.substring(0, 1).toUpperCase() + topic.substring(1);
            String enc = URLEncoder.encode(cap, "UTF-8").replace("+", "%20");
            URL url = new URL("https://wikipedia.org" + enc);
            HttpURLConnection conn = (HttpURLConnection) url.openConnection();
            conn.setRequestProperty("User-Agent", "BemriAndroid/2.5");
            conn.setConnectTimeout(4000);
            conn.setReadTimeout(4000);
            if (conn.getResponseCode() == 200) {
                BufferedReader br = new BufferedReader(new InputStreamReader(conn.getInputStream(), "UTF-8"));
                StringBuilder sb = new StringBuilder();
                String line;
                while ((line = br.readLine()) != null) sb.append(line);
                br.close();
                JSONObject obj = new JSONObject(sb.toString());
                String ext = obj.optString("extract", "");
                if (ext.length() > 280) ext = ext.substring(0, 277) + "...";
                return ext;
            }
        } catch (Exception ignored) {}
        return "";
    }
    private class OledView extends View {
        private Paint p = new Paint();
        private GestureDetector gd;
        private float lastX = -1, lastY = -1;
        private int petPts = 0, ticklePts = 0;

        public OledView(Context ctx) {
            super(ctx);
            gd = new GestureDetector(ctx, new GestureDetector.SimpleOnGestureListener() {
                @Override
                public boolean onDoubleTap(MotionEvent e) {
                    if (bootTicks == 0) {
                        highFiveTimer = 85; isStarEyes = true; isSleeping = false; isCrying = false; mood = 1;
                        playBeep(ToneGenerator.TONE_PROP_ACK, 150);
                        bemriReply("*ХЛОП!* Дай пять, " + userName + "!");
                    }
                    return true;
                }

                @Override
                public boolean onSingleTapConfirmed(MotionEvent e) {
                    if (bootTicks == 0) {
                        painTimer = 25; isSleeping = false; mood = 2;
                        playBeep(ToneGenerator.TONE_PROP_NACK, 150);
                        bemriReply("Ай! Не тыкай так сильно в экран!");
                    }
                    return true;
                }
            });
        }

        @Override
        public boolean onTouchEvent(MotionEvent event) {
            gd.onTouchEvent(event);
            if (bootTicks > 0) return true;
            float ox = (event.getX() / getWidth()) * 96f;
            float oy = (event.getY() / getHeight()) * 48f;
            eyeX = Math.max(-1, Math.min(1, Math.round((ox - 48f) / 16f)));
            eyeY = Math.max(-1, Math.min(1, Math.round((oy - 24f) / 10f)));

            if (event.getAction() == MotionEvent.ACTION_MOVE && lastX >= 0) {
                float dist = Math.abs(ox - lastX) + Math.abs(oy - lastY);
                if (oy >= 4 && oy <= 16 && ox >= 30 && ox <= 66 && dist > 0.5f && dist < 8f) {
                    petPts++;
                    if (petPts >= 14 && petTimer == 0) {
                        petPts = 0; petTimer = 100; isSleeping = false; isCrying = false; mood = 1;
                        bemriReply("*Муррр~* Приятно, когда гладят по макушке!");
                    }
                } else if (oy >= 18 && oy <= 36 && ox >= 22 && ox <= 74 && dist >= 3f) {
                    ticklePts++;
                    if (ticklePts >= 10 && tickleTimer == 0) {
                        ticklePts = 0; tickleTimer = 90; isSleeping = false; isCrying = false; mood = 1;
                        bemriReply("Ахахаха! Щекотно же!");
                    }
                }
            }
            lastX = ox; lastY = oy;
            return true;
        }

        private void px(Canvas c, float pw, float ph, int x, int y, int col) {
            if (x >= 0 && x < 96 && y >= 0 && y < 48) {
                p.setColor(col);
                c.drawRect(x * pw, y * ph, (x + 1) * pw, (y + 1) * ph, p);
            }
        }

        private void circ(Canvas c, float pw, float ph, int cx, int cy, int r, int col) {
            for (int y = -r; y <= r; y++)
                for (int x = -r; x <= r; x++)
                    if (x * x + y * y <= r * r) px(c, pw, ph, cx + x, cy + y, col);
        }

        private void ring(Canvas c, float pw, float ph, int cx, int cy, int r, int col) {
            for (int y = -r; y <= r; y++)
                for (int x = -r; x <= r; x++) {
                    int d = x * x + y * y;
                    if (d <= r * r && d >= (r - 2) * (r - 2)) px(c, pw, ph, cx + x, cy + y, col);
                }
        }

        @Override
        protected void onDraw(Canvas c) {
            float pw = getWidth() / 96f;
            float ph = getHeight() / 48f;
            c.drawColor(Color.parseColor("#04060C"));

            p.setColor(Color.parseColor("#00D2FF"));
            c.drawRect(0, 0, getWidth(), 4, p);
            c.drawRect(0, getHeight() - 4, getWidth(), getHeight(), p);

            if (bootTicks > 0) {
                int prog = 90 - bootTicks;
                int barW = Math.min(72, (prog * 72) / 80);
                for (int x = 12; x < 12 + barW; x++)
                    for (int y = 28; y <= 31; y++) px(c, pw, ph, x, y, Color.parseColor("#28F582"));
                circ(c, pw, ph, 48, 16, 4 + prog / 20, Color.parseColor("#00D2FF"));
                return;
            }

            boolean sadClose = (isCrying || mood == 3) && !isSleeping;
            int mainCol = Color.parseColor("#00D2FF");
            if (hugTimer > 0 || petTimer > 0 || isHeartEyes || mood == 1) mainCol = Color.parseColor("#28F582");
            else if (isStarEyes || highFiveTimer > 0 || tickleTimer > 0) mainCol = Color.parseColor("#FFD700");
            else if (mood == 2 || painTimer > 0) mainCol = Color.parseColor("#FF2D46");
            else if (sadClose) mainCol = Color.parseColor("#AA5AFF");

            int cx = 48 + (painTimer > 0 ? (painTimer % 2 == 0 ? -5 : 5) : 0);
            int cy = 24 + (int) Math.round(Math.sin(idleTicks * 0.08) * 1.3);
            int R = sadClose ? 21 : 16;

            ring(c, pw, ph, cx, cy, R, mainCol);

            int lx = cx - R - 6, ly = cy + 3;
            int rx = cx + R + 6, ry = cy + 3;
            if (sadClose) {
                boolean knock = (idleTicks % 40) < 8;
                rx = cx + R + (knock ? 2 : 6); ry = cy - 2;
                if (knock) ring(c, pw, ph, rx, ry, 6, Color.WHITE);
            } else if (highFiveTimer > 0) {
                rx = cx + R + 7; ry = cy - 5;
            }
            circ(c, pw, ph, lx, ly, 3, mainCol); circ(c, pw, ph, lx, ly, 2, Color.WHITE);
            circ(c, pw, ph, rx, ry, 3, mainCol); circ(c, pw, ph, rx, ry, 2, Color.WHITE);

            if (isSleeping) {
                for (int dx = -3; dx <= 3; dx++) { px(c, pw, ph, cx - 6 + dx, cy - 2, mainCol); px(c, pw, ph, cx + 6 + dx, cy - 2, mainCol); }
            } else if (petTimer > 0 || hugTimer > 0 || tickleTimer > 0 || painTimer > 0) {
                for (int dx = -2; dx <= 2; dx++) { px(c, pw, ph, cx - 6 + dx, cy - 3, Color.WHITE); px(c, pw, ph, cx + 6 + dx, cy - 3, Color.WHITE); }
            } else {
                int er = sadClose ? 4 : 3;
                circ(c, pw, ph, cx - 6, cy - 3, er, Color.WHITE);
                circ(c, pw, ph, cx + 6, cy - 3, er, Color.WHITE);
                int pupil = isHeartEyes ? Color.RED : (isStarEyes ? Color.parseColor("#FFD700") : mainCol);
                px(c, pw, ph, cx - 6 + eyeX, cy - 3 + eyeY, pupil);
                px(c, pw, ph, cx + 6 + eyeX, cy - 3 + eyeY, pupil);
            }

            if (sadClose) {
                int ty = (idleTicks / 3) % 7;
                px(c, pw, ph, cx - 7, cy + 2 + ty, Color.parseColor("#00D2FF"));
                px(c, pw, ph, cx + 7, cy + 2 + ((ty + 3) % 7), Color.parseColor("#00D2FF"));
            }

            if (speakTimer > 0 && (idleTicks % 8 < 4)) {
                circ(c, pw, ph, cx, cy + 7, 3, Color.parseColor("#FF2D46"));
            } else if (sadClose) {
                for (int dx = -5; dx <= 5; dx++) px(c, pw, ph, cx + dx, cy + 7 + Math.abs(dx) / 2, mainCol);
            } else {
                for (int dx = -5; dx <= 5; dx++) px(c, pw, ph, cx + dx, cy + 7 - (dx * dx) / 10, mainCol);
            }
        }
    }

    @Override
    protected void onDestroy() {
        if (tts != null) { tts.stop(); tts.shutdown(); }
        if (toneGen != null) toneGen.release();
        super.onDestroy();
    }
}
