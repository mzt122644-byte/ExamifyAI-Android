package com.examifyai.mobile;

import android.app.Activity;
import android.app.AlertDialog;
import android.os.Bundle;
import android.content.Intent;
import android.net.Uri;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.EditText;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.IOException;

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

private static final String SUPABASE_URL =
        "https://kecfjawuemctzqvwpakk.supabase.co";

private static final String SUPABASE_KEY =
        "sb_publishable_9Rt9FRQbiCMBcgimoCDQnA_Ey_ZGLC0";

private static final String FUNCTION_URL =
        SUPABASE_URL + "/functions/v1/generate-quiz";

private static final int PDF_REQUEST = 100;

private final OkHttpClient client = new OkHttpClient();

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
protected void onActivityResult(int requestCode,
                                int resultCode,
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
            } catch (Exception e) {
                // Temporary access remains available.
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

                String studyText =
                        input.getText().toString().trim();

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
                .addHeader("Authorization",
                        "Bearer " + SUPABASE_KEY)
                .build();

        client.newCall(request).enqueue(new Callback() {

            @Override
            public void onFailure(Call call, IOException e) {
                runOnUiThread(() ->
                        Toast.makeText(
                                NativeHomeActivity.this,
                                "Connection failed: " + e.getMessage(),
                                Toast.LENGTH_LONG
                        ).show()
                );
            }

            @Override
            public void onResponse(Call call, Response response)
                    throws IOException {

                String result = response.body() != null
                        ? response.body().string() : "";

                if (!response.isSuccessful()) {
                    runOnUiThread(() ->
                            Toast.makeText(
                                    NativeHomeActivity.this,
                                    "Server error: " + result,
                                    Toast.LENGTH_LONG
                            ).show()
                    );
                    return;
                }

                try {
                    JSONObject quiz = new JSONObject(result);
                    JSONArray questions =
                            quiz.getJSONArray("questions");

                    runOnUiThread(() ->
                            showQuizQuestions(questions)
                    );

                } catch (Exception e) {
                    runOnUiThread(() ->
                            Toast.makeText(
                                    NativeHomeActivity.this,
                                    "Invalid quiz response.",
                                    Toast.LENGTH_LONG
                            ).show()
                    );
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

    StringBuilder output = new StringBuilder();

    for (int i = 0; i < questions.length(); i++) {

        JSONObject question = questions.optJSONObject(i);

        if (question == null) continue;

        output.append(i + 1).append(". ")
                .append(question.optString("question"))
                .append("\n\n");

        JSONArray options =
                question.optJSONArray("options");

        if (options != null) {
            for (int j = 0; j < options.length(); j++) {
                output.append("• ")
                        .append(options.optString(j))
                        .append("\n");
            }
        }

        output.append("\nAnswer: ")
                .append(question.optString("answer"))
                .append("\n\nExplanation: ")
                .append(question.optString("explanation"))
                .append("\n\n--------------------\n\n");
    }

    ScrollView scroll = new ScrollView(this);

    TextView resultText = new TextView(this);
    resultText.setText(output.toString());
    resultText.setTextSize(16);
    resultText.setTextColor(Color.BLACK);
    resultText.setPadding(20, 20, 20, 20);

    scroll.addView(resultText);

    new AlertDialog.Builder(this)
            .setTitle("Your AI Quiz")
            .setView(scroll)
            .setPositiveButton("Close", null)
            .show();
}

private void showResults() {
    new AlertDialog.Builder(this)
            .setTitle("📊 My Results")
            .setMessage("Your quiz results will appear here.\n\nNo results available yet.")
            .setPositiveButton("OK", null)
            .show();
}

private void showHistory() {
    new AlertDialog.Builder(this)
            .setTitle("📜 Quiz History")
            .setMessage("Your previous quizzes will appear here.\n\nNo quiz history available yet.")
            .setPositiveButton("OK", null)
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
                    LinearLayout.LayoutParams.WRAP_CONTENT);

    params.setMargins(0, 0, 0, 12);
    layout.addView(card, params);
}

}
