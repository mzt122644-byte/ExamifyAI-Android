package com.examifyai.mobile;

import android.app.Activity;
import android.app.AlertDialog;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.EditText;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import android.widget.RadioButton;
import android.widget.RadioGroup;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.io.InputStream;

import com.tom_roush.pdfbox.android.PDFBoxResourceLoader;
import com.tom_roush.pdfbox.pdmodel.PDDocument;
import com.tom_roush.pdfbox.text.PDFTextStripper;

import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

public class NativeHomeActivity extends Activity {

    private int backgroundColor = Color.rgb(15, 23, 42);
    private int cardColor = Color.rgb(30, 41, 59);
    private int textColor = Color.WHITE;

    private boolean darkMode = true;
    private boolean arabicMode = false;

    private static final String SETTINGS_PREFS = "ExamifySettings";
    private static final String SESSION_PREFS = "ExamifySession";

    private static final String SUPABASE_URL =
            "https://kecfjawuemctzqvwpakk.supabase.co";

    private static final String SUPABASE_KEY =
            "sb_publishable_9Rt9FRQbiCMBcgimoCDQnA_Ey_ZGLC0";

    private static final String FUNCTION_URL =
            SUPABASE_URL + "/functions/v1/generate-quiz";

    private static final String AUTH_USER_URL =
            SUPABASE_URL + "/auth/v1/user";

    private static final String PROFILES_URL =
            SUPABASE_URL + "/rest/v1/profiles";

    private static final int PDF_REQUEST = 100;

    private static final String HISTORY_PREFS = "ExamifyQuizHistory";
    private static final String HISTORY_KEY = "saved_quizzes";

    private static final MediaType JSON_MEDIA_TYPE =
            MediaType.parse("application/json; charset=utf-8");

    private final OkHttpClient client = new OkHttpClient();

    private JSONArray currentQuestions;
    private String[] selectedAnswers;
    private int currentQuestionIndex = 0;

    // ---------------- SPLASH SCREEN ----------------

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        loadAppSettings();
        showSplashScreen();
    }

    private void showSplashScreen() {

        LinearLayout splash = new LinearLayout(this);
        splash.setOrientation(LinearLayout.VERTICAL);
        splash.setGravity(Gravity.CENTER);
        splash.setBackgroundColor(backgroundColor);

        TextView logo = new TextView(this);
        logo.setText("🎓");
        logo.setTextSize(65);
        logo.setGravity(Gravity.CENTER);

        TextView title = new TextView(this);
        title.setText("Examify AI");
        title.setTextSize(32);
        title.setTextColor(Color.WHITE);
        title.setTypeface(null, Typeface.BOLD);
        title.setGravity(Gravity.CENTER);
        title.setPadding(0, 15, 0, 8);

        TextView slogan = new TextView(this);
        slogan.setText(tr("Turn Learning into Testing."));
        slogan.setTextSize(16);
        slogan.setTextColor(Color.LTGRAY);
        slogan.setGravity(Gravity.CENTER);

        TextView loading = new TextView(this);
        loading.setText(tr("Preparing your learning space..."));
        loading.setTextSize(13);
        loading.setTextColor(Color.rgb(0, 212, 255));
        loading.setGravity(Gravity.CENTER);
        loading.setPadding(0, 35, 0, 0);

        splash.addView(logo);
        splash.addView(title);
        splash.addView(slogan);
        splash.addView(loading);

        setContentView(splash);

        new Handler(Looper.getMainLooper()).postDelayed(
                this::buildHomeScreen, 1600
        );
    }

    // ---------------- HOME SCREEN ----------------

    private void buildHomeScreen() {

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        applyDirection(root);
        root.setBackgroundColor(backgroundColor);

        ScrollView scrollView = new ScrollView(this);

        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        applyDirection(content);
        content.setPadding(22, 35, 22, 30);

        TextView logo = new TextView(this);
        logo.setText("🎓 Examify AI");
        logo.setTextSize(27);
        logo.setTextColor(textColor);
        logo.setTypeface(null, Typeface.BOLD);
        content.addView(logo);

        TextView slogan = new TextView(this);
        slogan.setText(tr("Turn Learning into Testing."));
        slogan.setTextSize(14);
        slogan.setTextColor(darkMode ? Color.LTGRAY : Color.DKGRAY);
        slogan.setPadding(0, 5, 0, 25);
        content.addView(slogan);

        TextView welcome = new TextView(this);
        welcome.setText(tr("Welcome Back!"));
        welcome.setTextSize(25);
        welcome.setTextColor(textColor);
        welcome.setTypeface(null, Typeface.BOLD);
        content.addView(welcome);

        TextView description = new TextView(this);
        description.setText(tr("Ready to test your knowledge?"));
        description.setTextSize(15);
        description.setTextColor(darkMode ? Color.LTGRAY : Color.DKGRAY);
        description.setPadding(0, 8, 0, 20);
        content.addView(description);

        // NEW LEARNING DASHBOARD
        addDashboard(content);

        addSectionTitle(content, tr("📚 Create Your Quiz"));

        addActionCard(content,
                tr("📄 Quiz from PDF"),
                tr("Upload a PDF and generate an AI quiz."));

        addActionCard(content,
                tr("✍️ Quiz from Text"),
                tr("Enter your text and create questions."));

        addSectionTitle(content, tr("📊 Your Learning"));

        addActionCard(content,
                tr("📈 My Results"),
                tr("Track your quiz scores and progress."));

        addActionCard(content,
                tr("📜 Quiz History"),
                tr("Review your previous quizzes."));

        addSectionTitle(content, tr("👤 Account"));

        addActionCard(content,
                tr("Profile"),
                tr("Manage your personal information."));

        addSectionTitle(content, tr("⚙️ App Settings"));

        addActionCard(content,
                tr("🌙 Theme"),
                tr("Switch between dark and light mode."));

        addActionCard(content,
                tr("🌐 Language"),
                tr("Switch between Arabic and English."));

        TextView footer = new TextView(this);
        footer.setText(tr("Examify AI • Learn Smarter"));
        footer.setTextColor(Color.GRAY);
        footer.setTextSize(12);
        footer.setGravity(Gravity.CENTER);
        footer.setPadding(0, 30, 0, 10);
        content.addView(footer);

        scrollView.addView(content);
        root.addView(scrollView);

        setContentView(root);
    }

    // ---------------- LEARNING DASHBOARD ----------------

    private void addDashboard(LinearLayout layout) {

        addSectionTitle(layout, tr("✨ Learning Dashboard"));

        JSONArray history = getSavedHistory();

        int quizzes = history.length();
        int correct = 0;
        int questions = 0;
        int bestScore = 0;

        String latestActivity = tr("No activity yet");

        for (int i = 0; i < history.length(); i++) {

            JSONObject item = history.optJSONObject(i);

            if (item == null) continue;

            correct += item.optInt("score", 0);
            questions += item.optInt("total", 0);

            int percentage = item.optInt("percentage", 0);

            if (percentage > bestScore) {
                bestScore = percentage;
            }

            if (i == history.length() - 1) {
                latestActivity = item.optString(
                        "date", tr("No activity yet")
                );
            }
        }

        int accuracy = questions == 0
                ? 0 : correct * 100 / questions;

        LinearLayout rowOne = new LinearLayout(this);
        rowOne.setOrientation(LinearLayout.HORIZONTAL);

        addDashboardCard(
                rowOne,
                "📝",
                String.valueOf(quizzes),
                tr("Quizzes")
        );

        addDashboardCard(
                rowOne,
                "🎯",
                accuracy + "%",
                tr("Accuracy")
        );

        layout.addView(rowOne);

        LinearLayout rowTwo = new LinearLayout(this);
        rowTwo.setOrientation(LinearLayout.HORIZONTAL);

        addDashboardCard(
                rowTwo,
                "🏆",
                bestScore + "%",
                tr("Best score")
        );

        addDashboardCard(
                rowTwo,
                "📅",
                latestActivity,
                tr("Latest activity: ")
        );

        layout.addView(rowTwo);
    }

    private void addDashboardCard(
            LinearLayout row,
            String icon,
            String value,
            String label
    ) {

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setGravity(Gravity.CENTER);
        card.setPadding(10, 18, 10, 18);

        GradientDrawable shape = new GradientDrawable();
        shape.setColor(cardColor);
        shape.setCornerRadius(18);
        shape.setStroke(
                1,
                darkMode
                        ? Color.rgb(71, 85, 105)
                        : Color.rgb(220, 225, 235)
        );

        card.setBackground(shape);

        TextView iconView = new TextView(this);
        iconView.setText(icon);
        iconView.setTextSize(25);
        iconView.setGravity(Gravity.CENTER);

        TextView valueView = new TextView(this);
        valueView.setText(value);
        valueView.setTextSize(19);
        valueView.setTextColor(Color.rgb(0, 212, 255));
        valueView.setTypeface(null, Typeface.BOLD);
        valueView.setGravity(Gravity.CENTER);
        valueView.setPadding(0, 8, 0, 5);

        TextView labelView = new TextView(this);
        labelView.setText(label);
        labelView.setTextSize(12);
        labelView.setTextColor(
                darkMode ? Color.LTGRAY : Color.DKGRAY
        );
        labelView.setGravity(Gravity.CENTER);

        card.addView(iconView);
        card.addView(valueView);
        card.addView(labelView);

        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(
                        0,
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                        1
                );

        params.setMargins(5, 5, 5, 10);

        row.addView(card, params);
    }
        // ---------------- PDF PICKER ----------------

    private void openPdfPicker() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.setType("application/pdf");
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        intent.addFlags(Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
        startActivityForResult(intent, PDF_REQUEST);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode,
                                    Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        if (requestCode == PDF_REQUEST && resultCode == RESULT_OK
                && data != null) {

            Uri pdfUri = data.getData();

            if (pdfUri != null) {
                try {
                    getContentResolver().takePersistableUriPermission(
                            pdfUri,
                            Intent.FLAG_GRANT_READ_URI_PERMISSION
                    );
                } catch (Exception ignored) {
                }

                extractPdfTextAndGenerateQuiz(pdfUri);
            }
        }
    }

    private void extractPdfTextAndGenerateQuiz(Uri pdfUri) {

        Toast.makeText(this, tr("Reading PDF..."),
                Toast.LENGTH_SHORT).show();

        new Thread(() -> {
            try {
                PDFBoxResourceLoader.init(getApplicationContext());

                String extractedText;

                try (InputStream input =
                             getContentResolver().openInputStream(pdfUri);
                     PDDocument document = PDDocument.load(input)) {

                    PDFTextStripper stripper = new PDFTextStripper();
                    extractedText = stripper.getText(document);
                }

                if (extractedText == null) extractedText = "";

                extractedText = extractedText.trim();

                if (extractedText.length() > 30000) {
                    extractedText = extractedText.substring(0, 30000);
                }

                final String material = extractedText;

                runOnUiThread(() -> {
                    if (material.length() < 80) {

                        new AlertDialog.Builder(this)
                                .setTitle(tr("Could not read PDF text"))
                                .setMessage(tr("This PDF may be scanned or contain no selectable text. Please try another PDF."))
                                .setPositiveButton(tr("OK"), null)
                                .show();

                    } else {

                        Toast.makeText(this,
                                tr("PDF text extracted. Creating your quiz..."),
                                Toast.LENGTH_LONG).show();

                        generateQuiz(material);
                    }
                });

            } catch (Exception e) {

                runOnUiThread(() -> new AlertDialog.Builder(this)
                        .setTitle(tr("PDF reading failed"))
                        .setMessage(tr("Could not extract text from this PDF: ")
                                + e.getMessage())
                        .setPositiveButton(tr("OK"), null)
                        .show());
            }
        }).start();
    }

    // ---------------- TEXT INPUT ----------------

    private void showTextDialog() {

        EditText input = new EditText(this);

        input.setHint(tr("Enter your study text here..."));
        input.setMinLines(6);
        input.setGravity(Gravity.TOP);
        input.setPadding(20, 20, 20, 20);

        input.setTextColor(darkMode ? Color.WHITE : Color.BLACK);
        input.setHintTextColor(darkMode ? Color.LTGRAY : Color.GRAY);

        new AlertDialog.Builder(this)
                .setTitle(tr("Create Quiz from Text"))
                .setView(input)
                .setPositiveButton(tr("Generate Quiz"), (dialog, which) -> {

                    String studyText =
                            input.getText().toString().trim();

                    if (studyText.length() < 80) {

                        Toast.makeText(this,
                                tr("Please enter at least 80 characters."),
                                Toast.LENGTH_LONG).show();

                    } else {
                        generateQuiz(studyText);
                    }
                })
                .setNegativeButton(tr("Cancel"), null)
                .show();
    }

    // ---------------- AI QUIZ GENERATION ----------------

    private void generateQuiz(String material) {

        Toast.makeText(this, tr("Generating your quiz..."),
                Toast.LENGTH_SHORT).show();

        try {

            JSONObject data = new JSONObject();

            data.put("material", material);
            data.put("count", 10);
            data.put("difficulty", "Medium");
            data.put("kind", "Mixed");
            data.put("language", arabicMode ? "Arabic" : "English");

            RequestBody body = RequestBody.create(
                    data.toString(),
                    JSON_MEDIA_TYPE
            );

            Request request = new Request.Builder()
                    .url(FUNCTION_URL)
                    .post(body)
                    .addHeader("Content-Type", "application/json")
                    .addHeader("apikey", SUPABASE_KEY)
                    .addHeader("Authorization", "Bearer " + SUPABASE_KEY)
                    .build();

            client.newCall(request).enqueue(new Callback() {

                @Override
                public void onFailure(Call call, IOException e) {

                    runOnUiThread(() -> Toast.makeText(
                            NativeHomeActivity.this,
                            tr("Connection failed: ") + e.getMessage(),
                            Toast.LENGTH_LONG
                    ).show());
                }

                @Override
                public void onResponse(Call call, Response response)
                        throws IOException {

                    try (Response closeableResponse = response) {

                        String result = closeableResponse.body() != null
                                ? closeableResponse.body().string() : "";

                        if (!closeableResponse.isSuccessful()) {

                            runOnUiThread(() -> Toast.makeText(
                                    NativeHomeActivity.this,
                                    "Server error: " + result,
                                    Toast.LENGTH_LONG
                            ).show());

                            return;
                        }

                        try {

                            JSONObject quiz = new JSONObject(result);

                            JSONArray questions =
                                    quiz.getJSONArray("questions");

                            runOnUiThread(() ->
                                    showQuizQuestions(questions));

                        } catch (Exception e) {

                            runOnUiThread(() -> Toast.makeText(
                                    NativeHomeActivity.this,
                                    "Invalid quiz response: " + e.getMessage(),
                                    Toast.LENGTH_LONG
                            ).show());
                        }
                    }
                }
            });

        } catch (Exception e) {

            Toast.makeText(this,
                    "Error: " + e.getMessage(),
                    Toast.LENGTH_LONG).show();
        }
    }

    // ---------------- QUIZ QUESTIONS ----------------

    private void showQuizQuestions(JSONArray questions) {

        if (questions == null || questions.length() == 0) {

            Toast.makeText(this,
                    tr("No questions available."),
                    Toast.LENGTH_LONG).show();

            return;
        }

        currentQuestions
