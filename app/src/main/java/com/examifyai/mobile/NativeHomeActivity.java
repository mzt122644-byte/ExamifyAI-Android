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
    private static final String SESSION_PREFS = "ExamifySession";

    private static final String SUPABASE_URL =
            "https://kecfjawuemctzqvwpakk.supabase.co";

    // This is the Supabase publishable key. Never put a service_role key in an Android app.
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
    // Scanned/image-only PDFs need OCR, which is not included in this version.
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
        input.setTextColor(darkMode ? Color.WHITE : Color.BLACK);
        input.setHintTextColor(darkMode ? Color.LTGRAY : Color.GRAY);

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
        Toast.makeText(this, tr("Generating your quiz..."),
                Toast.LENGTH_SHORT).show();

        try {
            JSONObject data = new JSONObject();
            data.put("material", material);
            data.put("count", 10);
            data.put("difficulty", "Medium");
            data.put("kind", "Mixed");
            data.put("language", arabicMode ? "Arabic" : "English");

            RequestBody body = RequestBody.create(data.toString(), JSON_MEDIA_TYPE);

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
                }
            });
        } catch (Exception e) {
            Toast.makeText(this, "Error: " + e.getMessage(),
                    Toast.LENGTH_LONG).show();
        }
    }

    private void showQuizQuestions(JSONArray questions) {
        if (questions == null || questions.length() == 0) {
            Toast.makeText(this, tr("No questions available."),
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

        JSONObject question = currentQuestions.optJSONObject(currentQuestionIndex);
        if (question == null) return;

        TextView progress = new TextView(this);
        progress.setText(tr("Question") + " " + (currentQuestionIndex + 1)
                + " " + tr("of") + " " + currentQuestions.length());
        progress.setTextColor(Color.rgb(0, 212, 255));
        progress.setTextSize(16);
        progress.setPadding(0, 0, 0, 20);
        root.addView(progress);

        TextView questionText = new TextView(this);
        questionText.setText(question.optString("question", tr("Question")));
        applyDirection(questionText);
        questionText.setTextColor(textColor);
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
                button.setTextColor(textColor);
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
                selectedAnswers[currentQuestionIndex] = selected.getText().toString();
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
            previous.setText(tr("← Previous"));
            previous.setTextColor(Color.rgb(0, 212, 255));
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
                ? tr("Finish ✓") : tr("Next →"));
        next.setTextColor(textColor);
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

            review.append(tr("Question")).append(" ").append(i + 1)
                    .append("\n").append(tr("Your answer: "))
                    .append(selected == null ? tr("Not answered") : selected)
                    .append("\n").append(tr("Correct answer: ")).append(correct)
                    .append("\n")
                    .append(isCorrect ? "✅ " + tr("Correct") : "❌ " + tr("Incorrect"))
                    .append("\n").append(tr("Explanation: "))
                    .append(question.optString("explanation", ""))
                    .append("\n\n");

            if (!isCorrect) {
                mistakes.append(tr("Question")).append(" ").append(i + 1)
                        .append("\n").append(tr("Your answer: "))
                        .append(selected == null ? tr("Not answered") : selected)
                        .append("\n").append(tr("Correct answer: ")).append(correct)
                        .append("\n").append(tr("Explanation: "))
                        .append(question.optString("explanation", ""))
                        .append("\n\n");
            }
        }

        int total = currentQuestions.length();
        saveQuizResult(score, total, review.toString());

        ScrollView scroll = new ScrollView(this);
        TextView details = new TextView(this);
        details.setText(tr("Your score: ") + score + " / " + total
                + "\n\n" + review);
        details.setTextSize(16);
        details.setTextColor(textColor);
        details.setPadding(20, 20, 20, 20);
        applyDirection(details);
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

    private void saveQuizResult(int score, int total, String review) {
        try {
            SharedPreferences prefs = getSharedPreferences(HISTORY_PREFS, MODE_PRIVATE);
            JSONArray history = new JSONArray(prefs.getString(HISTORY_KEY, "[]"));

            JSONObject item = new JSONObject();
            item.put("date", new SimpleDateFormat(
                    "yyyy-MM-dd HH:mm", Locale.getDefault()).format(new Date()));
            item.put("score", score);
            item.put("total", total);
            item.put("percentage", total == 0 ? 0 : (score * 100 / total));
            item.put("review", review);
            history.put(item);

            prefs.edit().putString(HISTORY_KEY, history.toString()).apply();
            Toast.makeText(this, tr("Quiz result saved on this device."),
                    Toast.LENGTH_SHORT).show();
        } catch (Exception e) {
            Toast.makeText(this, tr("Could not save quiz result."),
                    Toast.LENGTH_LONG).show();
        }
    }

    private JSONArray getSavedHistory() {
        try {
            SharedPreferences prefs = getSharedPreferences(HISTORY_PREFS, MODE_PRIVATE);
            return new JSONArray(prefs.getString(HISTORY_KEY, "[]"));
        } catch (Exception e) {
            return new JSONArray();
        }
    }

    private void showResults() {
        JSONArray history = getSavedHistory();
        if (history.length() == 0) {
            new AlertDialog.Builder(this)
                    .setTitle(tr("📊 My Results"))
                    .setMessage(tr("No completed quizzes yet. Complete a quiz to see your results here."))
                    .setPositiveButton(tr("OK"), null).show();
            return;
        }

        int totalQuizzes = history.length();
        int totalScore = 0;
        int totalQuestions = 0;
        int bestPercentage = 0;

        for (int i = 0; i < history.length(); i++) {
            JSONObject item = history.optJSONObject(i);
            if (item != null) {
                totalScore += item.optInt("score", 0);
                totalQuestions += item.optInt("total", 0);
                bestPercentage = Math.max(bestPercentage, item.optInt("percentage", 0));
            }
        }

        int average = totalQuestions == 0 ? 0 : totalScore * 100 / totalQuestions;
        String message = tr("Completed quizzes: ") + totalQuizzes
                + "\n" + tr("Total correct answers: ") + totalScore
                + "\n" + tr("Total questions: ") + totalQuestions
                + "\n" + tr("Overall accuracy: ") + average + "%"
                + "\n" + tr("Best result: ") + bestPercentage + "%";

        new AlertDialog.Builder(this)
                .setTitle(tr("📊 My Results"))
                .setMessage(message)
                .setPositiveButton(tr("OK"), null).show();
    }

    private void showHistory() {
        JSONArray history = getSavedHistory();
        if (history.length() == 0) {
            new AlertDialog.Builder(this)
                    .setTitle(tr("📜 Quiz History"))
                    .setMessage(tr("No quiz history available yet. Your completed quizzes will appear here."))
                    .setPositiveButton(tr("OK"), null).show();
            return;
        }

        String[] entries = new String[history.length()];
        for (int i = history.length() - 1; i >= 0; i--) {
            JSONObject item = history.optJSONObject(i);
            entries[history.length() - 1 - i] = item == null ? tr("Quiz")
                    : item.optString("date", tr("Unknown date"))
                    + "\n" + tr("Score: ") + item.optInt("score", 0)
                    + " / " + item.optInt("total", 0)
                    + " (" + item.optInt("percentage", 0) + "%)";
        }

        new AlertDialog.Builder(this)
                .setTitle(tr("📜 Quiz History"))
                .setItems(entries, (dialog, which) -> {
                    int originalIndex = history.length() - 1 - which;
                    JSONObject selected = history.optJSONObject(originalIndex);
                    if (selected != null) showSavedQuizDetails(selected);
                })
                .setPositiveButton(tr("Close"), null).show();
    }

    private void showSavedQuizDetails(JSONObject item) {
        ScrollView scroll = new ScrollView(this);
        TextView details = new TextView(this);
        details.setText(tr("Date: ") + item.optString("date", "")
                + "\n" + tr("Score: ") + item.optInt("score", 0)
                + " / " + item.optInt("total", 0)
                + "\n\n" + item.optString("review", ""));
        details.setTextSize(15);
        details.setTextColor(textColor);
        details.setPadding(20, 20, 20, 20);
        applyDirection(details);
        scroll.addView(details);

        new AlertDialog.Builder(this)
                .setTitle(tr("Quiz Review"))
                .setView(scroll)
                .setPositiveButton(tr("Close"), null).show();
    }

    // ----------------------- SUPABASE PROFILE -----------------------

    private void showProfile() {
        String accessToken = getAccessToken();
        if (accessToken.isEmpty()) {
            new AlertDialog.Builder(this)
                    .setTitle(tr("Profile"))
                    .setMessage(tr("Please sign in again to view your profile."))
                    .setPositiveButton(tr("OK"), null).show();
            return;
        }

        Toast.makeText(this, tr("Loading profile..."), Toast.LENGTH_SHORT).show();

        Request request = new Request.Builder()
                .url(AUTH_USER_URL)
                .get()
                .addHeader("apikey", SUPABASE_KEY)
                .addHeader("Authorization", "Bearer " + accessToken)
                .build();

        client.newCall(request).enqueue(new Callback() {
            @Override
            public void onFailure(Call call, IOException e) {
                runOnUiThread(() -> showProfileError(
                        tr("Could not connect to Supabase: ") + e.getMessage()));
            }

            @Override
            public void onResponse(Call call, Response response) throws IOException {
                try (Response closeable = response) {
                    String body = closeable.body() != null
                            ? closeable.body().string() : "";
                    if (!closeable.isSuccessful()) {
                        runOnUiThread(() -> showProfileError(
                                tr("Session expired or authentication failed. Please sign in again.")));
                        return;
                    }

                    try {
                        JSONObject user = new JSONObject(body);
                        String userId = user.optString("id", "");
                        String email = user.optString("email", "");
                        JSONObject metadata = user.optJSONObject("user_metadata");
                        String metadataName = metadata == null ? ""
                                : metadata.optString("name", "");

                        if (userId.isEmpty()) {
                            runOnUiThread(() -> showProfileError(
                                    tr("Could not identify your account.")));
                            return;
                        }

                        loadProfileRecord(userId, email, metadataName, accessToken);
                    } catch (Exception e) {
                        runOnUiThread(() -> showProfileError(
                                tr("Could not read account information.")));
                    }
                }
            }
        });
    }

    private void loadProfileRecord(String userId, String email,
                                   String metadataName, String accessToken) {
        String url = PROFILES_URL + "?id=eq." + Uri.encode(userId)
                + "&select=id,name,bio,email,created_at,updated_at";

        Request request = new Request.Builder()
                .url(url)
                .get()
                .addHeader("apikey", SUPABASE_KEY)
                .addHeader("Authorization", "Bearer " + accessToken)
                .build();

        client.newCall(request).enqueue(new Callback() {
            @Override
            public void onFailure(Call call, IOException e) {
                runOnUiThread(() -> showProfileError(
                        tr("Could not load profile: ") + e.getMessage()));
            }

            @Override
            public void onResponse(Call call, Response response) throws IOException {
                try (Response closeable = response) {
                    String body = closeable.body() != null
                            ? closeable.body().string() : "";
                    if (!closeable.isSuccessful()) {
                        runOnUiThread(() -> showProfileError(
                                tr("Could not load profile. Check your profiles table permissions.")));
                        return;
                    }

                    try {
                        JSONArray rows = new JSONArray(body);
                        JSONObject profile = rows.length() > 0
                                ? rows.getJSONObject(0) : new JSONObject();

                        String name = profile.optString("name", "");
                        String bio = profile.optString("bio", "");
                        String profileEmail = profile.optString("email", "");
                        String createdAt = profile.optString("created_at", "");
                        String updatedAt = profile.optString("updated_at", "");

                        if (name.isEmpty()) name = metadataName;
                        if (profileEmail.isEmpty()) profileEmail = email;

                        final JSONObject profileData = new JSONObject();
                        profileData.put("id", userId);
                        profileData.put("name", name);
                        profileData.put("bio", bio);
                        profileData.put("email", profileEmail);
                        profileData.put("created_at", createdAt);
                        profileData.put("updated_at", updatedAt);

                        runOnUiThread(() -> displayProfile(profileData, accessToken));
                    } catch (Exception e) {
                        runOnUiThread(() -> showProfileError(
                                tr("Could not process profile information.")));
                    }
                }
            }
        });
    }

    private void displayProfile(JSONObject profile, String accessToken) {
        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(22, 18, 22, 10);
        applyDirection(panel);

        TextView avatar = new TextView(this);
        String name = profile.optString("name", "");
        String initial = name.trim().isEmpty() ? "E"
                : name.trim().substring(0, 1).toUpperCase(Locale.getDefault());
        avatar.setText(initial);
        avatar.setTextColor(Color.WHITE);
        avatar.setTextSize(28);
        avatar.setTypeface(null, Typeface.BOLD);
        avatar.setGravity(Gravity.CENTER);
        GradientDrawable avatarBg = new GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                new int[]{Color.rgb(124, 77, 255), Color.rgb(0, 212, 255)});
        avatarBg.setShape(GradientDrawable.OVAL);
        avatar.setBackground(avatarBg);
        LinearLayout.LayoutParams avatarParams =
                new LinearLayout.LayoutParams(82, 82);
        avatarParams.gravity = Gravity.CENTER_HORIZONTAL;
        avatarParams.bottomMargin = 12;
        panel.addView(avatar, avatarParams);

        TextView heading = new TextView(this);
        heading.setText(tr("Your Examify AI account"));
        heading.setTextSize(18);
        heading.setTypeface(null, Typeface.BOLD);
        heading.setTextColor(textColor);
        heading.setGravity(Gravity.CENTER);
        heading.setPadding(0, 0, 0, 16);
        panel.addView(heading);

        TextView emailView = new TextView(this);
        emailView.setText(tr("Email: ") + profile.optString("email", ""));
        emailView.setTextSize(14);
        emailView.setTextColor(darkMode ? Color.LTGRAY : Color.DKGRAY);
        emailView.setPadding(0, 0, 0, 16);
        panel.addView(emailView);

        TextView nameLabel = profileLabel(tr("Full name"));
        panel.addView(nameLabel);
        EditText nameInput = profileInput(tr("Enter your name"));
        nameInput.setText(profile.optString("name", ""));
        panel.addView(nameInput);

        TextView bioLabel = profileLabel(tr("Bio"));
        panel.addView(bioLabel);
        EditText bioInput = profileInput(tr("Tell us about yourself"));
        bioInput.setMinLines(3);
        bioInput.setGravity(Gravity.TOP);
        bioInput.setText(profile.optString("bio", ""));
        panel.addView(bioInput);

        TextView created = profileInfoText(tr("Created at: ")
                + formatProfileDate(profile.optString("created_at", "")));
        panel.addView(created);

        TextView updated = profileInfoText(tr("Updated at: ")
                + formatProfileDate(profile.optString("updated_at", "")));
        panel.addView(updated);

        JSONArray history = getSavedHistory();
        int quizzes = history.length();
        int correct = 0;
        int questions = 0;
        for (int i = 0; i < history.length(); i++) {
            JSONObject item = history.optJSONObject(i);
            if (item != null) {
                correct += item.optInt("score", 0);
                questions += item.optInt("total", 0);
            }
        }
        int accuracy = questions == 0 ? 0 : correct * 100 / questions;

        TextView stats = profileInfoText(tr("Learning statistics (this device)")
                + "\n" + tr("Completed quizzes: ") + quizzes
                + "\n" + tr("Correct answers: ") + correct
                + "\n" + tr("Accuracy: ") + accuracy + "%");
        stats.setPadding(0, 16, 0, 12);
        panel.addView(stats);

        ScrollView scroll = new ScrollView(this);
        scroll.addView(panel);

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("👤 " + tr("My Profile"))
                .setView(scroll)
                .setPositiveButton(tr("Save changes"), null)
                .setNegativeButton(tr("Close"), null)
                .create();

        dialog.setOnShowListener(d -> dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener(v -> {
                    String newName = nameInput.getText().toString().trim();
                    String newBio = bioInput.getText().toString().trim();

                    if (newName.isEmpty()) {
                        nameInput.setError(tr("Name is required."));
                        return;
                    }
                    saveProfile(profile.optString("id", ""),
                            newName, newBio, profile.optString("email", ""),
                            profile.optString("created_at", ""),
                            accessToken, dialog);
                }));

        dialog.show();
    }

    private TextView profileLabel(String value) {
        TextView label = new TextView(this);
        label.setText(value);
        label.setTextColor(textColor);
        label.setTextSize(14);
        label.setTypeface(null, Typeface.BOLD);
        label.setPadding(0, 8, 0, 5);
        applyDirection(label);
        return label;
    }

    private EditText profileInput(String hint) {
        EditText input = new EditText(this);
        input.setHint(hint);
        input.setTextColor(textColor);
        input.setHintTextColor(darkMode ? Color.LTGRAY : Color.GRAY);
        input.setTextSize(15);
        input.setSingleLine(false);
        input.setPadding(14, 10, 14, 10);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(cardColor);
        bg.setCornerRadius(14);
        bg.setStroke(1, darkMode ? Color.rgb(71, 85, 105)
                : Color.rgb(210, 218, 228));
        input.setBackground(bg);
        applyDirection(input);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        params.bottomMargin = 8;
        input.setLayoutParams(params);
        return input;
    }

    private TextView profileInfoText(String value) {
        TextView text = new TextView(this);
        text.setText(value);
        text.setTextColor(darkMode ? Color.LTGRAY : Color.DKGRAY);
        text.setTextSize(13);
        text.setPadding(0, 5, 0, 5);
        applyDirection(text);
        return text;
    }

    private String formatProfileDate(String raw) {
        if (raw == null || raw.trim().isEmpty()) return tr("Not available");
        return raw.replace("T", " ").replace("Z", "");
    }

    private void saveProfile(String userId, String name, String bio,
                             String email, String createdAt,
                             String accessToken, AlertDialog dialog) {
        try {
            String now = new SimpleDateFormat(
                    "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US).format(new Date());

            JSONObject payload = new JSONObject();
            payload.put("id", userId);
            payload.put("name", name);
            payload.put("bio", bio);
            payload.put("email", email);
            payload.put("updated_at", now);

            boolean needsInsert = createdAt == null || createdAt.trim().isEmpty();
            if (needsInsert) payload.put("created_at", now);

            Request.Builder builder = new Request.Builder()
                    .url(needsInsert ? PROFILES_URL
                            : PROFILES_URL + "?id=eq." + Uri.encode(userId))
                    .addHeader("apikey", SUPABASE_KEY)
                    .addHeader("Authorization", "Bearer " + accessToken)
                    .addHeader("Content-Type", "application/json")
                    .addHeader("Prefer", needsInsert
                            ? "return=representation" : "return=minimal");

            RequestBody body = RequestBody.create(payload.toString(), JSON_MEDIA_TYPE);
            Request request = needsInsert
                    ? builder.post(body).build()
                    : builder.patch(body).build();

            Toast.makeText(this, tr("Saving profile..."), Toast.LENGTH_SHORT).show();

            client.newCall(request).enqueue(new Callback() {
                @Override
                public void onFailure(Call call, IOException e) {
                    runOnUiThread(() -> showProfileError(
                            tr("Could not save profile: ") + e.getMessage()));
                }

                @Override
                public void onResponse(Call call, Response response) throws IOException {
                    try (Response closeable = response) {
                        String responseText = closeable.body() != null
                                ? closeable.body().string() : "";
                        if (!closeable.isSuccessful()) {
                            runOnUiThread(() -> showProfileError(
                                    tr("Profile save failed: ") + responseText));
                            return;
                        }

                        runOnUiThread(() -> {
                            Toast.makeText(thisActivity(),
                                    tr("Profile updated successfully."),
                                    Toast.LENGTH_LONG).show();
                            dialog.dismiss();
                            showProfile();
                        });
                    }
                }
            });
        } catch (Exception e) {
            showProfileError(tr("Could not prepare profile update: ") + e.getMessage());
        }
    }

    private Activity thisActivity() {
        return NativeHomeActivity.this;
    }

    private String getAccessToken() {
        SharedPreferences prefs = getSharedPreferences(SESSION_PREFS, MODE_PRIVATE);
        String token = prefs.getString("access_token", "");
        return token == null ? "" : token.trim();
    }

    private void showProfileError(String message) {
        if (isFinishing()) return;
        new AlertDialog.Builder(this)
                .setTitle(tr("Profile"))
                .setMessage(message)
                .setPositiveButton(tr("OK"), null)
                .show();
    }

    // ----------------------- END SUPABASE PROFILE -----------------------

    private void showMistakes(String mistakes) {
        ScrollView scroll = new ScrollView(this);
        TextView text = new TextView(this);
        text.setText(mistakes);
        applyDirection(text);
        text.setTextSize(16);
        text.setTextColor(textColor);
        text.setPadding(20, 20, 20, 20);
        scroll.addView(text);

        new AlertDialog.Builder(this)
                .setTitle(tr("❌ Review mistakes"))
                .setView(scroll)
                .setPositiveButton(tr("Close"), null).show();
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
        view.setLayoutDirection(arabicMode
                ? View.LAYOUT_DIRECTION_RTL : View.LAYOUT_DIRECTION_LTR);
        if (view instanceof TextView) {
            ((TextView) view).setTextAlignment(arabicMode
                    ? View.TEXT_ALIGNMENT_VIEW_END : View.TEXT_ALIGNMENT_VIEW_START);
        }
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
            case "My Profile": return "ملفي الشخصي";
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
            case "of": return "من";
            case "Your score: ": return "نتيجتك: ";
            case "Your answer: ": return "إجابتك: ";
            case "Correct answer: ": return "الإجابة الصحيحة: ";
            case "Explanation: ": return "التفسير: ";
            case "Not answered": return "لم تتم الإجابة";
            case "Finish ✓": return "إنهاء ✓";
            case "Next →": return "التالي →";
            case "← Previous": return "السابق ←";
            case "Correct": return "صحيح";
            case "Incorrect": return "غير صحيح";
            case "No questions available.": return "لا توجد أسئلة متاحة.";
            case "Quiz result saved on this device.": return "تم حفظ نتيجة الاختبار على هذا الجهاز.";
            case "Could not save quiz result.": return "تعذر حفظ نتيجة الاختبار.";
            case "No completed quizzes yet. Complete a quiz to see your results here.":
                return "لا توجد اختبارات مكتملة بعد. أكمل اختباراً لعرض نتائجك هنا.";
            case "Completed quizzes: ": return "الاختبارات المكتملة: ";
            case "Total correct answers: ": return "الإجابات الصحيحة: ";
            case "Total questions: ": return "إجمالي الأسئلة: ";
            case "Overall accuracy: ": return "الدقة الإجمالية: ";
            case "Best result: ": return "أفضل نتيجة: ";
            case "No quiz history available yet. Your completed quizzes will appear here.":
                return "لا يوجد سجل اختبارات بعد. ستظهر اختباراتك المكتملة هنا.";
            case "Score: ": return "النتيجة: ";
            case "Date: ": return "التاريخ: ";
            case "Quiz Review": return "مراجعة الاختبار";
            case "Loading profile...": return "جارٍ تحميل الملف الشخصي...";
            case "Could not connect to Supabase: ": return "تعذر الاتصال بـ Supabase: ";
            case "Session expired or authentication failed. Please sign in again.":
                return "انتهت الجلسة أو فشل التحقق. يرجى تسجيل الدخول مجدداً.";
            case "Could not identify your account.": return "تعذر تحديد حسابك.";
            case "Could not read account information.": return "تعذرت قراءة معلومات الحساب.";
            case "Could not load profile: ": return "تعذر تحميل الملف الشخصي: ";
            case "Could not load profile. Check your profiles table permissions.":
                return "تعذر تحميل الملف الشخصي. تحقق من صلاحيات جدول profiles.";
            case "Could not process profile information.":
                return "تعذرت معالجة معلومات الملف الشخصي.";
            case "Your Examify AI account": return "حسابك في Examify AI";
            case "Email: ": return "البريد الإلكتروني: ";
            case "Full name": return "الاسم الكامل";
            case "Enter your name": return "أدخل اسمك";
            case "Bio": return "نبذة شخصية";
            case "Tell us about yourself": return "أخبرنا عن نفسك";
            case "Created at: ": return "تاريخ إنشاء الحساب: ";
            case "Updated at: ": return "آخر تحديث: ";
            case "Not available": return "غير متاح";
            case "Learning statistics (this device)": return "إحصائيات التعلم (على هذا الجهاز)";
            case "Correct answers: ": return "الإجابات الصحيحة: ";
            case "Accuracy: ": return "الدقة: ";
            case "Save changes": return "حفظ التغييرات";
            case "Name is required.": return "الاسم مطلوب.";
            case "Saving profile...": return "جارٍ حفظ الملف الشخصي...";
            case "Could not save profile: ": return "تعذر حفظ الملف الشخصي: ";
            case "Profile save failed: ": return "فشل حفظ الملف الشخصي: ";
            case "Profile updated successfully.": return "تم تحديث الملف الشخصي بنجاح.";
            case "Could not prepare profile update: ": return "تعذر تجهيز تحديث الملف الشخصي: ";
            case "Please sign in again to view your profile.":
                return "يرجى تسجيل الدخول مجدداً لعرض ملفك الشخصي.";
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
        applyDirection(text);
        layout.addView(text);
    }

    private void addActionCard(LinearLayout layout, String title, String subtitle) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(18, 18, 18, 18);
        applyDirection(card);

        GradientDrawable shape = new GradientDrawable();
        shape.setColor(cardColor);
        shape.setCornerRadius(20);
        card.setBackground(shape);

        TextView heading = new TextView(this);
        heading.setText(title);
        heading.setTextSize(17);
        heading.setTextColor(textColor);
        heading.setTypeface(null, Typeface.BOLD);
        applyDirection(heading);

        TextView detail = new TextView(this);
        detail.setText(subtitle);
        detail.setTextSize(13);
        detail.setTextColor(darkMode ? Color.LTGRAY : Color.DKGRAY);
        detail.setPadding(0, 8, 0, 0);
        applyDirection(detail);

        card.addView(heading);
        card.addView(detail);

        if (title.contains("PDF") || title.contains("ملف PDF")) {
            card.setOnClickListener(v -> openPdfPicker());
        } else if (title.contains("Text") || title.contains("نص")) {
            card.setOnClickListener(v -> showTextDialog());
        } else if (title.contains("My Results") || title.contains("نتائجي")) {
            card.setOnClickListener(v -> showResults());
        } else if (title.contains("Quiz History") || title.contains("سجل الاختبارات")) {
            card.setOnClickListener(v -> showHistory());
        } else if (title.contains("Profile") || title.contains("الملف الشخصي")) {
            card.setOnClickListener(v -> showProfile());
        } else if (title.contains("Theme") || title.contains("المظهر")) {
            card.setOnClickListener(v -> toggleTheme());
        } else if (title.contains("Language") || title.contains("اللغة")) {
            card.setOnClickListener(v -> toggleLanguage());
        }

        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        params.setMargins(0, 0, 0, 12);
        layout.addView(card, params);
    }
}
