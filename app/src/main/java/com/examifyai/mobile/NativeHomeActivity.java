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

import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

public class NativeHomeActivity extends Activity {

    private final int backgroundColor = Color.rgb(15, 23, 42);
    private final int cardColor = Color.rgb(30, 41, 59);
    private final int textColor = Color.WHITE;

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

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(backgroundColor);

        ScrollView scrollView = new ScrollView(this);

        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(22, 35, 22, 30);

        TextView logo = new TextView(this);
        logo.setText("🎓 Examify AI");
        logo.setTextSize(27);
        logo.setTextColor(textColor);
        logo.setTypeface(null, Typeface.BOLD);
        content.addView(logo);

        TextView slogan = new TextView(this);
        slogan.setText("Turn Learning into Testing.");
        slogan.setTextSize(14);
        slogan.setTextColor(Color.LTGRAY);
        slogan.setPadding(0, 5, 0, 25);
        content.addView(slogan);

        TextView welcome = new TextView(this);
        welcome.setText("Welcome Back!");
        welcome.setTextSize(25);
        welcome.setTextColor(textColor);
        welcome.setTypeface(null, Typeface.BOLD);
        content.addView(welcome);

        TextView description = new TextView(this);
        description.setText("Ready to test your knowledge?");
        description.setTextSize(15);
        description.setTextColor(Color.LTGRAY);
        description.setPadding(0, 8, 0, 25);
        content.addView(description);

        addSectionTitle(content, "📚 Create Your Quiz");
        addActionCard(content, "📄 Quiz from PDF",
                "Upload a PDF and generate an AI quiz.");
        addActionCard(content, "✍️ Quiz from Text",
                "Enter your text and create questions.");

        addSectionTitle(content, "📊 Your Learning");
        addActionCard(content, "📈 My Results",
                "Track your quiz scores and progress.");
        addActionCard(content, "📜 Quiz History",
                "Review your previous quizzes.");

        addSectionTitle(content, "👤 Account");
        addActionCard(content, "Profile",
                "Manage your personal information.");

        TextView footer = new TextView(this);
        footer.setText("Examify AI • Learn Smarter");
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

                Toast.makeText(this,
                        "PDF selected successfully!",
                        Toast.LENGTH_LONG).show();
            }
        }
    }

    private void showTextDialog() {
        EditText input = new EditText(this);
        input.setHint("Enter your study text here...");
        input.setMinLines(6);
        input.setGravity(Gravity.TOP);
        input.setPadding(20, 20, 20, 20);

        new AlertDialog.Builder(this)
                .setTitle("Create Quiz from Text")
                .setView(input)
                .setPositiveButton("Generate Quiz", (dialog, which) -> {
                    String studyText = input.getText().toString().trim();

                    if (studyText.length() < 80) {
                        Toast.makeText(this,
                                "Please enter at least 80 characters.",
                                Toast.LENGTH_LONG).show();
                    } else {
                        generateQuiz(studyText);
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void generateQuiz(String material) {
        Toast.makeText(this,
                "Generating your quiz...",
                Toast.LENGTH_SHORT).show();

        try {
            JSONObject data = new JSONObject();
            data.put("material", material);
            data.put("count", 10);
            data.put("difficulty", "Medium");
            data.put("kind", "Mixed");
            data.put("language", "English");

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
                            "Connection failed: " + e.getMessage(),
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
        questionText.setText(question.optString("question", "Question"));
        questionText.setTextColor(Color.WHITE);
        questionText.setTextSize(20);
        questionText.setTypeface(null, Typeface.BOLD);
        questionText.setPadding(0, 10, 0, 25);
        root.addView(questionText);

        RadioGroup optionsGroup = new RadioGroup(this);
        optionsGroup.setOrientation(RadioGroup.VERTICAL);

        JSONArray options = question.optJSONArray("options");
        if (options != null) {
            for (int i = 0; i < options.length(); i++) {
                String option = options.optString(i);

                RadioButton button = new RadioButton(this);
                button.setId(View.generateViewId());
                button.setText(option);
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
                Toast.makeText(this, "Please select an answer first.",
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
        }

        int total = currentQuestions.length();

        // Save this completed quiz on the phone.
        saveQuizResult(score, total, review.toString());

        ScrollView scroll = new ScrollView(this);
        TextView details = new TextView(this);
        details.setText("Your score: " + score + " / " + total
                + "\n\n" + review);
        details.setTextSize(16);
        details.setTextColor(Color.BLACK);
        details.setPadding(20, 20, 20, 20);
        scroll.addView(details);

        new AlertDialog.Builder(this)
                .setTitle("📊 Quiz Results")
                .setView(scroll)
                .setPositiveButton("Finish", (d, w) -> {
                    currentQuestions = null;
                    selectedAnswers = null;
                    currentQuestionIndex = 0;
                })
                .setCancelable(false)
                .show();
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
        details.setTextColor(Color.BLACK);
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

        if (title.contains("PDF")) {
            card.setOnClickListener(v -> openPdfPicker());
        }
        if (title.contains("Text")) {
            card.setOnClickListener(v -> showTextDialog());
        }
        if (title.contains("My Results")) {
            card.setOnClickListener(v -> showResults());
        }
        if (title.contains("Quiz History")) {
            card.setOnClickListener(v -> showHistory());
        }
        if (title.contains("Profile")) {
            card.setOnClickListener(v -> showProfile());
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
