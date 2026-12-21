package com.examifyai.mobile;

import android.app.Activity;
import android.app.AlertDialog;
import android.os.Bundle;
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

    private static final String SUPABASE_URL =
            "https://kecfjawuemctzqvwpakk.supabase.co";

    private static final String SUPABASE_KEY =
            "sb_publishable_9Rt9FRQbiCMBcgimoCDQnA_Ey_ZGLC0";

    private static final String FUNCTION_URL =
            SUPABASE_URL + "/functions/v1/generate-quiz";

    private static final int PDF_REQUEST = 100;
    private static final String HISTORY_PREFS = "ExamifyQuizHistory";
    private static final String HISTORY_KEY = "saved_quizzes";

    private final OkHttpClient client = new OkHttpClient();

    private JSONArray currentQuestions;
    private String[] selectedAnswers;
    private int currentQuestionIndex = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        loadAppSettings();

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
        slogan.setTextColor(Color.LTGRAY);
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
        description.setTextColor(Color.LTGRAY);
        description.setPadding(0, 8, 0, 25);
        content.addView(description);

        addSectionTitle(content, tr("📚 Create Your Quiz"));
        addActionCard(content, tr("📄 Quiz from PDF"),
                tr("Upload a PDF and generate an AI quiz."));
        addActionCard(content, tr("✍️ Quiz from Text"),
                tr("Enter your text and create questions."));

        addSectionTitle(content, tr("📊 Your Learning"));
        addActionCard(content, tr("📈 My Results"),
                tr("Track your quiz scores and progress."));
        addActionCard(content, tr("📜 Quiz History"),
                tr("Review your previous quizzes."));

        addSectionTitle(content, tr("👤 Account"));
        addActionCard(content, tr("Profile"),
                tr("Manage your personal information."));

        addSectionTitle(content, tr("⚙️ App Settings"));
        addActionCard(content, tr("🌙 Theme"),
                tr("Switch between dark and light mode."));
        addActionCard(content, tr("🌐 Language"),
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
                    // Temporary access may still be available.
                }

                extractPdfTextAndGenerateQuiz(pdfUri);
            }
        }
    }

    // Reads selectable text from a PDF and starts quiz generation.
    private void extractPdfTextAndGenerateQuiz(Uri pdfUri) {
        Toast.makeText(this, tr("Reading PDF..."), Toast.LENGTH_SHORT).show();

        new Thread(() -> {
            try {
                PDFBoxResourceLoader.init(getApplicationContext());
                String extractedText;

                try (InputStream input = getContentResolver().openInputStream(pdfUri);
                     PDDocument document = PDDocument.load(input)) {
                    PDFTextStripper stripper = new PDFTextStripper();
                    extractedText = stripper.getText(document);
                }

                if (extractedText == null) extractedText = "";
                extractedText = extractedText.trim();

                // Limit very large documents to avoid oversized API requests.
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
                        Toast.makeText(this, tr("PDF text extracted. Creating your quiz..."),
                                Toast.LENGTH_LONG).show();
                        generateQuiz(material);
                    }
                });
            } catch (Exception e) {
                runOnUiThread(() -> new AlertDialog.Builder(this)
                        .setTitle(tr("PDF reading failed"))
                        .setMessage(tr("Could not extract text from this PDF: ") + e.getMessage())
                        .setPositiveButton(tr("OK"), null)
                        .show());
            }
        }).start();
    }

    private void showTextDialog() {
        EditText input = new EditText(this);
        input.setHint(tr("Enter your study text here..."));
        input.setMinLines(6);
        input.setGravity(Gravity.TOP);
        input.setPadding(20, 20, 20, 20);

        new AlertDialog.Builder(this)
                .setTitle(tr("Create Quiz from Text"))
                .setView(input)
                .setPositiveButton(tr("Generate Quiz"), (dialog, which) -> {
                    String studyText = input.getText().toString().trim();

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

    private void generateQuiz(String material) {
        Toast.makeText(this,
                tr("Generating your quiz..."),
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
                    MediaType.parse("application/json; charset=utf-8")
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
                    String result = response.body() != null
                            ? response.body().string() : "";

                    if (!response.isSuccessful()) {
                        runOnUiThread(() -> Toast.makeText(
                                NativeHomeActivity.this,
                                "Server error: " + result,
                                Toast.LENGTH_LONG
                        ).show());
                        return;
                    }

                    try {
                        JSONObject quiz = new JSONObject(result);
                        JSONArray questions = quiz.getJSONArray("questions");

                        runOnUiThread(() -> showQuizQuestions(questions));
                    } catch (Exception e) {
                        runOnUiThread(() -> Toast.makeText(
                                NativeHomeActivity.this,
                                "Invalid quiz response: " + e.getMessage(),
                                Toast.LENGTH_LONG
                        ).show());
                    }
                }
            });
        } catch (Exception e) {
            Toast.makeText(this,
                    "Error: " + e.getMessage(),
                    Toast.LENGTH_LONG).show();
        }
    }

    private void showQuizQuestions(JSONArray questions) {
        if (questions == null || questions.length() == 0) {
            Toast.makeText(this, "No questions available.",
                    Toast.LENGTH_LONG).show();
            return;
        }

        currentQuestions = questions;
        selectedAnswers = new String[questions.length()];
        currentQuestionIndex = 0;

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        applyDirection(root);
        root.setPadding(24, 20, 24, 20);
        root.setBackgroundColor(backgroundColor);

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("🎓 Examify AI Quiz")
                .setView(root)
                .setCancelable(false)
                .create();

        renderQuizPage(root, dialog);
        dialog.show();
    }

    private void renderQuizPage(LinearLayout root, AlertDialog dialog) {
        root.removeAllViews();

        JSONObject question =
                currentQuestions.optJSONObject(currentQuestionIndex);
        if (question == null) return;

        TextView progress = new TextView(this);
        progress.setText("Question " + (currentQuestionIndex + 1)
                + " of " + currentQuestions.length());
        progress.setTextColor(Color.CYAN);
        progress.setTextSize(16);
        progress.setPadding(0, 0, 0, 20);
        root.addView(progress);

        TextView questionText = new TextView(this);
        questionText.setText(question.optString("question", tr("Question")));
        applyDirection(questionText);
        questionText.setTextColor(Color.WHITE);
        questionText.setTextSize(20);
        questionText.setTypeface(null, Typeface.BOLD);
        questionText.setPadding(0, 10, 0, 25);
        root.addView(questionText);

        RadioGroup optionsGroup = new RadioGroup(this);
        optionsGroup.setOrientation(RadioGroup.VERTICAL);
        applyDirection(optionsGroup);

        JSONArray options = question.optJSONArray("options");
        if (options != null) {
            for (int i = 0; i < options.length(); i++) {
                String option = options.optString(i);

                RadioButton button = new RadioButton(this);
                button.setId(View.generateViewId());
                button.setText(option);
                applyDirection(button);
                button.setTextColor(Color.WHITE);
                button.setTextSize(16);
                button.setPadding(8, 12, 8, 12);
                optionsGroup.addView(button);

                if (option.equals(selectedAnswers[currentQuestionIndex])) {
                    button.setChecked(true);
                }
            }
        }

        optionsGroup.setOnCheckedChangeListener((group, checkedId) -> {
            RadioButton selected = group.findViewById(checkedId);
            if (selected != null) {
                selectedAnswers[currentQuestionIndex] =
                        selected.getText().toString();
            }
        });
        root.addView(optionsGroup);

        LinearLayout navigation = new LinearLayout(this);
        navigation.setOrientation(LinearLayout.HORIZONTAL);
        applyDirection(navigation);
        navigation.setGravity(Gravity.CENTER_VERTICAL);
        navigation.setPadding(0, 30, 0, 0);

        if (currentQuestionIndex > 0) {
            TextView previous = new TextView(this);
            previous.setText("← Previous");
            previous.setTextColor(Color.CYAN);
            previous.setTextSize(16);
            previous.setPadding(10, 15, 15, 15);
            previous.setOnClickListener(v -> {
                currentQuestionIndex--;
                renderQuizPage(root, dialog);
            });
            navigation.addView(previous);
        }

        TextView next = new TextView(this);
        next.setText(currentQuestionIndex == currentQuestions.length() - 1
                ? "Finish ✓" : "Next →");
        next.setTextColor(Color.WHITE);
        next.setTextSize(16);
        next.setTypeface(null, Typeface.BOLD);
        next.setPadding(20, 15, 10, 15);

        next.setOnClickListener(v -> {
            if (selectedAnswers[currentQuestionIndex] == null) {
                Toast.makeText(this, tr("Please select an answer first."),
                        Toast.LENGTH_SHORT).show();
                return;
            }

            if (currentQuestionIndex < currentQuestions.length() - 1) {
                currentQuestionIndex++;
                renderQuizPage(root, dialog);
            } else {
                dialog.dismiss();
                showQuizScore();
            }
        });

        navigation.addView(next);
        root.addView(navigation);
    }

    private void showQuizScore() {
        int score = 0;
        StringBuilder review = new StringBuilder();
        StringBuilder mistakes = new StringBuilder();

        for (int i = 0; i < currentQuestions.length(); i++) {
            JSONObject question = currentQuestions.optJSONObject(i);
            if (question == null) continue;

            String correct = question.optString("answer", "").trim();
            String selected = selectedAnswers[i];

            boolean isCorrect = selected != null
                    && selected.trim().equalsIgnoreCase(correct);

            if (isCorrect) score++;

            review.append("Question ").append(i + 1)
                    .append("\nYour answer: ")
                    .append(selected == null ? "Not answered" : selected)
                    .append("\nCorrect answer: ").append(correct)
                    .append("\n")
                    .append(isCorrect ? "✅ Correct" : "❌ Incorrect")
                    .append("\nExplanation: ")
                    .append(question.optString("explanation", ""))
                    .append("\n\n");

            if (!isCorrect) {
                mistakes.append("Question ").append(i + 1)
                        .append("\nYour answer: ")
                        .append(selected == null ? "Not answered" : selected)
                        .append("\nCorrect answer: ").append(correct)
                        .append("\nExplanation: ")
                        .append(question.optString("explanation", ""))
                        .append("\n\n");
            }
        }

        int total = currentQuestions.length();

        // Save this completed quiz on the phone.
        saveQuizResult(score, total, review.toString());

        ScrollView scroll = new ScrollView(this);
        TextView details = new TextView(this);
        details.setText("Your score: " + score + " / " + total
                + "\n\n" + review);
        details.setTextSize(16);
        details.setTextColor(darkMode ? Color.WHITE : Color.BLACK);
        details.setPadding(20, 20, 20, 20);
        scroll.addView(details);

        AlertDialog.Builder resultDialog = new AlertDialog.Builder(this)
                .setTitle(tr("📊 Quiz Results"))
                .setView(scroll)
                .setPositiveButton(tr("Finish"), (d, w) -> {
                    currentQuestions = null;
                    selectedAnswers = null;
                    currentQuestionIndex = 0;
                });

        if (mistakes.length() > 0) {
            final String mistakesText = mistakes.toString();
            resultDialog.setNeutralButton(tr("Review mistakes"), (d, w) ->
                    showMistakes(mistakesText));
        } else {
            resultDialog.setMessage(tr("Perfect score! No mistakes to review."));
        }

        resultDialog.setCancelable(false).show();
    }

    // Stores quiz results locally using Android SharedPreferences.
    private void saveQuizResult(int score, int total, String review) {
        try {
            SharedPreferences prefs =
                    getSharedPreferences(HISTORY_PREFS, MODE_PRIVATE);

            String saved = prefs.getString(HISTORY_KEY, "[]");
            JSONArray history = new JSONArray(saved);

            JSONObject item = new JSONObject();
            item.put("date", new SimpleDateFormat(
                    "yyyy-MM-dd HH:mm", Locale.getDefault()
            ).format(new Date()));
            item.put("score", score);
            item.put("total", total);
            item.put("percentage", total == 0 ? 0 : (score * 100 / total));
            item.put("review", review);

            history.put(item);

            prefs.edit().putString(HISTORY_KEY, history.toString()).apply();

            Toast.makeText(this, "Quiz result saved on this device.",
                    Toast.LENGTH_SHORT).show();
        } catch (Exception e) {
            Toast.makeText(this, "Could not save quiz result.",
                    Toast.LENGTH_LONG).show();
        }
    }

    private JSONArray getSavedHistory() {
        try {
            SharedPreferences prefs =
                    getSharedPreferences(HISTORY_PREFS, MODE_PRIVATE);
            return new JSONArray(prefs.getString(HISTORY_KEY, "[]"));
        } catch (Exception e) {
            return new JSONArray();
        }
    }

    private void showResults() {
        JSONArray history = getSavedHistory();

        if (history.length() == 0) {
            new AlertDialog.Builder(this)
                    .setTitle("📊 My Results")
                    .setMessage("No completed quizzes yet. Complete a quiz to see your results here.")
                    .setPositiveButton("OK", null)
                    .show();
            return;
        }

        int totalQuizzes = history.length();
        int totalScore = 0;
        int totalQuestions = 0;

        for (int i = 0; i < history.length(); i++) {
            JSONObject item = history.optJSONObject(i);
            if (item != null) {
                totalScore += item.optInt("score", 0);
                totalQuestions += item.optInt("total", 0);
            }
        }

        int average = totalQuestions == 0
                ? 0 : totalScore * 100 / totalQuestions;

        String message = "Completed quizzes: " + totalQuizzes
                + "\nTotal correct answers: " + totalScore
                + "\nTotal questions: " + totalQuestions
                + "\nOverall accuracy: " + average + "%";

        new AlertDialog.Builder(this)
                .setTitle("📊 My Results")
                .setMessage(message)
                .setPositiveButton("OK", null)
                .show();
    }

    private void showHistory() {
        JSONArray history = getSavedHistory();

        if (history.length() == 0) {
            new AlertDialog.Builder(this)
                    .setTitle("📜 Quiz History")
                    .setMessage("No quiz history available yet. Your completed quizzes will appear here.")
                    .setPositiveButton("OK", null)
                    .show();
            return;
        }

        String[] entries = new String[history.length()];
        for (int i = history.length() - 1; i >= 0; i--) {
            JSONObject item = history.optJSONObject(i);
            if (item == null) {
                entries[history.length() - 1 - i] = "Quiz";
                continue;
            }

            entries[history.length() - 1 - i] =
                    item.optString("date", "Unknown date")
                    + "\nScore: " + item.optInt("score", 0)
                    + " / " + item.optInt("total", 0)
                    + " (" + item.optInt("percentage", 0) + "%)";
        }

        new AlertDialog.Builder(this)
                .setTitle("📜 Quiz History")
                .setItems(entries, (dialog, which) -> {
                    int originalIndex = history.length() - 1 - which;
                    JSONObject selected = history.optJSONObject(originalIndex);
                    if (selected != null) {
                        showSavedQuizDetails(selected);
                    }
                })
                .setPositiveButton("Close", null)
                .show();
    }

    private void showSavedQuizDetails(JSONObject item) {
        ScrollView scroll = new ScrollView(this);
        TextView details = new TextView(this);

        details.setText(
                "Date: " + item.optString("date", "")
                + "\nScore: " + item.optInt("score", 0)
                + " / " + item.optInt("total", 0)
                + "\n\n" + item.optString("review", "")
        );
        details.setTextSize(15);
        details.setTextColor(darkMode ? Color.WHITE : Color.BLACK);
        details.setPadding(20, 20, 20, 20);
        scroll.addView(details);

        new AlertDialog.Builder(this)
                .setTitle("Quiz Review")
                .setView(scroll)
                .setPositiveButton("Close", null)
                .show();
    }

    private void showProfile() {
        new AlertDialog.Builder(this)
                .setTitle("👤 My Profile")
                .setMessage("Welcome to your Examify AI profile!\n\nAccount information will appear here.")
                .setPositiveButton("OK", null)
                .show();
    }

    private void showMistakes(String mistakes) {
        ScrollView scroll = new ScrollView(this);
        TextView text = new TextView(this);
        text.setText(mistakes);
        applyDirection(text);
        text.setTextSize(16);
        text.setTextColor(darkMode ? Color.WHITE : Color.BLACK);
        text.setPadding(20, 20, 20, 20);
        applyDirection(text);
        scroll.addView(text);

        new AlertDialog.Builder(this)
                .setTitle(tr("❌ Review mistakes"))
                .setView(scroll)
                .setPositiveButton(tr("Close"), null)
                .show();
    }

    private void loadAppSettings() {
        SharedPreferences prefs = getSharedPreferences(SETTINGS_PREFS, MODE_PRIVATE);
        darkMode = prefs.getBoolean("dark_mode", true);
        arabicMode = prefs.getBoolean("arabic_mode", false);
        updateThemeColors();
    }

    private void updateThemeColors() {
        if (darkMode) {
            backgroundColor = Color.rgb(15, 23, 42);
            cardColor = Color.rgb(30, 41, 59);
            textColor = Color.WHITE;
        } else {
            backgroundColor = Color.rgb(245, 247, 250);
            cardColor = Color.WHITE;
            textColor = Color.rgb(25, 35, 50);
        }
    }

    private void toggleTheme() {
        darkMode = !darkMode;
        getSharedPreferences(SETTINGS_PREFS, MODE_PRIVATE).edit()
                .putBoolean("dark_mode", darkMode).apply();
        updateThemeColors();
        recreate();
    }

    private void toggleLanguage() {
        arabicMode = !arabicMode;
        getSharedPreferences(SETTINGS_PREFS, MODE_PRIVATE).edit()
                .putBoolean("arabic_mode", arabicMode).apply();
        recreate();
    }

    private void applyDirection(View view) {
        view.setLayoutDirection(arabicMode ? View.LAYOUT_DIRECTION_RTL
                : View.LAYOUT_DIRECTION_LTR);
    }

    private String tr(String english) {
        if (!arabicMode) return english;
        switch (english) {
            case "Turn Learning into Testing.": return "حوّل التعلّم إلى اختبار.";
            case "Welcome Back!": return "مرحباً بعودتك!";
            case "Ready to test your knowledge?": return "هل أنت مستعد لاختبار معرفتك؟";
            case "📚 Create Your Quiz": return "📚 أنشئ اختبارك";
            case "📄 Quiz from PDF": return "📄 اختبار من ملف PDF";
            case "Upload a PDF and generate an AI quiz.": return "ارفع ملف PDF وأنشئ اختباراً بالذكاء الاصطناعي.";
            case "✍️ Quiz from Text": return "✍️ اختبار من نص";
            case "Enter your text and create questions.": return "أدخل النص وأنشئ الأسئلة.";
            case "📊 Your Learning": return "📊 تعلّمك";
            case "📈 My Results": return "📈 نتائجي";
            case "Track your quiz scores and progress.": return "تابع درجاتك وتقدمك.";
            case "📜 Quiz History": return "📜 سجل الاختبارات";
            case "Review your previous quizzes.": return "راجع اختباراتك السابقة.";
            case "👤 Account": return "👤 الحساب";
            case "Profile": return "الملف الشخصي";
            case "Manage your personal information.": return "إدارة معلوماتك الشخصية.";
            case "⚙️ App Settings": return "⚙️ إعدادات التطبيق";
            case "🌙 Theme": return "🌙 المظهر";
            case "Switch between dark and light mode.": return "التبديل بين الوضع الليلي والنهاري.";
            case "🌐 Language": return "🌐 اللغة";
            case "Switch between Arabic and English.": return "التبديل بين العربية والإنجليزية.";
            case "Examify AI • Learn Smarter": return "Examify AI • تعلّم بذكاء";
            case "Reading PDF...": return "جارٍ قراءة ملف PDF...";
            case "Could not read PDF text": return "تعذرت قراءة نص PDF";
            case "This PDF may be scanned or contain no selectable text. Please try another PDF.":
                return "قد يكون الملف ممسوحاً ضوئياً أو لا يحتوي على نص قابل للتحديد. جرّب ملفاً آخر.";
            case "PDF text extracted. Creating your quiz...": return "تم استخراج النص. جارٍ إنشاء الاختبار...";
            case "PDF reading failed": return "فشلت قراءة ملف PDF";
            case "Could not extract text from this PDF: ": return "تعذر استخراج النص من الملف: ";
            case "OK": return "حسناً";
            case "Enter your study text here...": return "أدخل النص الدراسي هنا...";
            case "Create Quiz from Text": return "إنشاء اختبار من نص";
            case "Generate Quiz": return "إنشاء الاختبار";
            case "Cancel": return "إلغاء";
            case "Please enter at least 80 characters.": return "يرجى إدخال 80 حرفاً على الأقل.";
            case "Generating your quiz...": return "جارٍ إنشاء الاختبار...";
            case "Connection failed: ": return "فشل الاتصال: ";
            case "Please select an answer first.": return "يرجى اختيار إجابة أولاً.";
            case "📊 Quiz Results": return "📊 نتيجة الاختبار";
            case "Finish": return "إنهاء";
            case "Review mistakes": return "مراجعة الأخطاء";
            case "❌ Review mistakes": return "❌ مراجعة الأخطاء";
            case "Perfect score! No mistakes to review.": return "درجة كاملة! لا توجد أخطاء للمراجعة.";
            case "Close": return "إغلاق";
            case "Question": return "السؤال";
            case "Your score: ": return "نتيجتك: ";
            case "Your answer: ": return "إجابتك: ";
            case "Correct answer: ": return "الإجابة الصحيحة: ";
            case "Explanation: ": return "التفسير: ";
            case "Not answered": return "لم تتم الإجابة";
            case "Finish ✓": return "إنهاء ✓";
            case "Next →": return "التالي →";
            case "← Previous": return "السابق ←";
            default: return english;
        }
    }

    private void addSectionTitle(LinearLayout layout, String title) {
        TextView text = new TextView(this);
        text.setText(title);
        text.setTextSize(19);
        text.setTextColor(textColor);
        text.setTypeface(null, Typeface.BOLD);
        text.setPadding(0, 18, 0, 12);
        layout.addView(text);
    }

    private void addActionCard(LinearLayout layout,
                               String title, String subtitle) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(18, 18, 18, 18);

        GradientDrawable shape = new GradientDrawable();
        shape.setColor(cardColor);
        shape.setCornerRadius(20);
        card.setBackground(shape);

        TextView heading = new TextView(this);
        heading.setText(title);
        heading.setTextSize(17);
        heading.setTextColor(textColor);
        heading.setTypeface(null, Typeface.BOLD);

        TextView detail = new TextView(this);
        detail.setText(subtitle);
        detail.setTextSize(13);
        detail.setTextColor(Color.LTGRAY);
        detail.setPadding(0, 8, 0, 0);

        card.addView(heading);
        card.addView(detail);

        if (title.contains("PDF") || title.contains("ملف PDF")) {
            card.setOnClickListener(v -> openPdfPicker());
        }
        if (title.contains("Text") || title.contains("نص")) {
            card.setOnClickListener(v -> showTextDialog());
        }
        if (title.contains("My Results") || title.contains("نتائجي")) {
            card.setOnClickListener(v -> showResults());
        }
        if (title.contains("Quiz History") || title.contains("سجل الاختبارات")) {
            card.setOnClickListener(v -> showHistory());
        }
        if (title.contains("Profile") || title.contains("الملف الشخصي")) {
            card.setOnClickListener(v -> showProfile());
        }
        if (title.contains("Theme") || title.contains("المظهر")) {
            card.setOnClickListener(v -> toggleTheme());
        }
        if (title.contains("Language") || title.contains("اللغة")) {
            card.setOnClickListener(v -> toggleLanguage());
        }

        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                );
        params.setMargins(0, 0, 0, 12);
        layout.addView(card, params);
    }
}
