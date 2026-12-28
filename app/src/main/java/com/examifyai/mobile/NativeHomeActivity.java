package com.examifyai.mobile;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.Dialog;
import android.view.Window;
import android.view.WindowManager;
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
import android.widget.ImageView;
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
    private String currentUserId = "";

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
    private static final String XP_PREFS = "ExamifyXP";
    private static final String XP_KEY = "total_xp";

    private static final MediaType JSON_MEDIA_TYPE =
            MediaType.parse("application/json; charset=utf-8");

    private final OkHttpClient client = new OkHttpClient();

    private JSONArray currentQuestions;
    private String[] selectedAnswers;
    private int currentQuestionIndex = 0;
    private int getTotalXP() {
    return getSharedPreferences(XP_PREFS, MODE_PRIVATE)
            .getInt(XP_KEY, 0);
    }
    private int getPlayerLevel() {
    return Math.min(10, (getTotalXP() / 100) + 1);
    }
    private void addXP(int points) {
    int currentXP = getTotalXP();

    getSharedPreferences(XP_PREFS, MODE_PRIVATE)
            .edit()
            .putInt(XP_KEY, currentXP + points)
            .apply();
    }
    private String getRankName() {
    int xp = getTotalXP();

    if (xp < 100) return "Rookie";
    if (xp < 200) return "Bronze Warrior";
    if (xp < 300) return "Silver Warrior";
    if (xp < 400) return "Gold Warrior";
    if (xp < 500) return "Platinum Knight";
    if (xp < 600) return "Diamond Knight";
    if (xp < 700) return "Master";
    if (xp < 800) return "Grandmaster";
    if (xp < 900) return "Legendary Hero";

    return "Mythic Legend";
    }
    private String getRankAvatar() {
    int xp = getTotalXP();

    if (xp < 100) return "🥉";
    if (xp < 200) return "🛡️";
    if (xp < 300) return "⚔️";
    if (xp < 400) return "🥇";
    if (xp < 500) return "💠";
    if (xp < 600) return "💎";
    if (xp < 700) return "👑";
    if (xp < 800) return "🔥";
    if (xp < 900) return "🦸";

    return "🌟";
}
    private int getRankAvatarResource() {
    int xp = getTotalXP();

    if (xp < 100) return R.drawable.rank_rookie;
    if (xp < 200) return R.drawable.rank_bronze;
    if (xp < 300) return R.drawable.rank_silver;
    if (xp < 400) return R.drawable.rank_gold;
    if (xp < 500) return R.drawable.rank_platinum;
    if (xp < 600) return R.drawable.rank_diamond;
    if (xp < 700) return R.drawable.rank_master;
    if (xp < 800) return R.drawable.rank_grandmaster;
    if (xp < 900) return R.drawable.rank_legendary;

    return R.drawable.rank_mythic;
    }
    private String tr(String text) {
    boolean isArabic = getSharedPreferences(
            SETTINGS_PREFS, MODE_PRIVATE
    ).getBoolean("arabic_mode", false);

    if (!isArabic) return text;

    switch (text) {

        case "Great Job!": return "أحسنتِ!";
        case "You answered all questions correctly!":
            return "أجبتِ عن جميع الأسئلة بشكل صحيح!";
        case "OK": return "حسناً";
        case "Correct answer:": return "الإجابة الصحيحة:";
        case "Correct answer: ": return "الإجابة الصحيحة: ";
        case "Not available": return "غير متاحة";
        case "Review Mistakes": return "مراجعة الأخطاء";
        case "Review mistakes": return "مراجعة الأخطاء";
        case "Review answers": return "مراجعة الإجابات";
        case "Close": return "إغلاق";
        case "Finish Quiz": return "إنهاء الاختبار";
        case "Your Score": return "نتيجتك";
        case "Quiz History": return "سجل الاختبارات";
        case "Profile": return "الملف الشخصي";
        case "Settings": return "الإعدادات";
        case "Home": return "الرئيسية";
        case "Language": return "اللغة";
        case "Arabic": return "العربية";
        case "English": return "الإنجليزية";

        case "Turn Learning into Testing.":
            return "حوّل التعلم إلى اختبار.";
        case "Preparing your learning space...":
            return "جارٍ تجهيز مساحة التعلم...";
        case "Welcome Back!": return "أهلاً بعودتك!";
        case "Ready to test your knowledge?":
            return "هل أنت مستعد لاختبار معرفتك؟";

        case "📚 Create Your Quiz": return "📚 أنشئ اختبارك";
        case "📄 Quiz from PDF": return "📄 اختبار من PDF";
        case "Upload a PDF and generate an AI quiz.":
            return "ارفع ملف PDF وأنشئ اختباراً بالذكاء الاصطناعي.";
        case "✍️ Quiz from Text": return "✍️ اختبار من نص";
        case "Enter your text and create questions.":
            return "أدخل النص وأنشئ الأسئلة.";
        case "📊 Your Learning": return "📊 تعلمك";
        case "📈 My Results": return "📈 نتائجي";
        case "Track your quiz scores and progress.":
            return "تابع درجات اختباراتك وتقدمك.";
        case "📜 Quiz History": return "📜 سجل الاختبارات";
        case "Review your previous quizzes.":
            return "راجع اختباراتك السابقة.";
        case "👤 Account": return "👤 الحساب";
        case "Manage your personal information.":
            return "إدارة معلوماتك الشخصية.";
        case "⚙️ App Settings": return "⚙️ إعدادات التطبيق";
        case "🌙 Theme": return "🌙 المظهر";
        case "Switch between dark and light mode.":
            return "التبديل بين الوضع الداكن والفاتح.";
        case "🌐 Language": return "🌐 اللغة";
        case "Switch between Arabic and English":
            return "التبديل بين العربية والإنجليزية.";
        case "Examify AI • Learn Smarter":
            return "Examify AI • تعلمي بذكاء";
        case "✨ Learning Dashboard":
            return "✨ لوحة التعلم";

        case "No activity yet": return "لا يوجد نشاط حتى الآن";
        case "Quizzes": return "الاختبارات";
        case "Accuracy": return "الدقة";
        case "Best score": return "أفضل نتيجة";
        case "Latest activity: ": return "آخر نشاط: ";

        case "Reading PDF...": return "جارٍ قراءة ملف PDF...";
        case "Could not read PDF text":
            return "تعذرت قراءة نص ملف PDF";
        case "This PDF may be scanned or contain no selectable text. Please try another PDF.":
            return "قد يكون الملف ممسوحاً ضوئياً أو لا يحتوي على نص قابل للتحديد. جرّبي ملفاً آخر.";
        case "PDF text extracted. Creating your quiz...":
            return "تم استخراج النص. جارٍ إنشاء الاختبار...";
        case "PDF reading failed": return "فشلت قراءة ملف PDF";
        case "Could not extract text from this PDF: ":
            return "تعذر استخراج النص من هذا الملف: ";

        case "Enter your study text here...":
            return "أدخلي نصك الدراسي هنا...";
        case "Create Quiz from Text":
            return "إنشاء اختبار من النص";
        case "Generate Quiz": return "إنشاء الاختبار";
        case "Please enter at least 80 characters.":
            return "يرجى إدخال 80 حرفاً على الأقل.";
        case "Cancel": return "إلغاء";
        case "Generating your quiz...":
            return "جارٍ إنشاء الاختبار...";
        case "Connection failed: ": return "فشل الاتصال: ";
        case "No questions available.":
            return "لا توجد أسئلة متاحة.";
        case "Question": return "السؤال";
        case "Next Question": return "السؤال التالي";
        case "Please select an answer.":
            return "يرجى اختيار إجابة.";
        case "Quiz Completed!": return "اكتمل الاختبار!";
        case "Your score: ": return "نتيجتك: ";
        case "Finish": return "إنهاء";

        case "No quizzes yet.": return "لا توجد اختبارات بعد.";
        case "Quiz": return "اختبار";
        case "Quiz Details": return "تفاصيل الاختبار";
        case "No review data available.":
            return "لا توجد بيانات للمراجعة.";
        case "Score": return "النتيجة";
        case "Quiz Review": return "مراجعة الاختبار";

        case "Please sign in first.":
            return "يرجى تسجيل الدخول أولاً.";
        case "Full Name": return "الاسم الكامل";
        case "About Me": return "نبذة عني";
        case "Email Address": return "البريد الإلكتروني";
        case "Personal Information": return "المعلومات الشخصية";
        case "Account Information": return "معلومات الحساب";
        case "Created at: ": return "تاريخ الإنشاء: ";
        case "Updated at: ": return "تاريخ التحديث: ";
        case "My Profile": return "ملفي الشخصي";
        case "Save Changes": return "حفظ التغييرات";
        case "Profile updated successfully":
            return "تم تحديث الملف الشخصي بنجاح";
        case "Profile Error": return "خطأ في الملف الشخصي";
        case "Unknown error": return "خطأ غير معروف";


        default: return text;
    }
}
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
        TextView menuButton = new TextView(this);
        menuButton.setText("☰");
        menuButton.setTextSize(30);
        menuButton.setTextColor(textColor);
        menuButton.setGravity(Gravity.END);
        menuButton.setPadding(0, 0, 5, 20);
        menuButton.setOnClickListener(v -> showSidebar());
        content.addView(menuButton);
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
        LinearLayout rankCard = new LinearLayout(this);
rankCard.setOrientation(LinearLayout.VERTICAL);
rankCard.setGravity(Gravity.CENTER);
rankCard.setPadding(20, 20, 20, 20);
rankCard.setBackgroundColor(cardColor);

ImageView rankAvatar = new ImageView(this);
rankAvatar.setImageResource(getRankAvatarResource());
rankAvatar.setLayoutParams(new LinearLayout.LayoutParams(
        dp(110), dp(110)
));
rankAvatar.setScaleType(ImageView.ScaleType.FIT_CENTER);
rankAvatar.setAdjustViewBounds(true);

TextView rankTitle = new TextView(this);
rankTitle.setText(getRankName());
rankTitle.setTextSize(20);
rankTitle.setTextColor(textColor);
rankTitle.setTypeface(null, Typeface.BOLD);

TextView xpText = new TextView(this);
xpText.setText("⭐ " + getTotalXP() + " XP");
xpText.setTextSize(16);
xpText.setTextColor(textColor);
android.widget.ProgressBar xpProgress =
        new android.widget.ProgressBar(
                this, null,
                android.R.attr.progressBarStyleHorizontal
        );

xpProgress.setMax(100);
xpProgress.setProgress(getTotalXP() % 100);

LinearLayout.LayoutParams progressParams =
        new LinearLayout.LayoutParams(
                -1, 12
        );

progressParams.setMargins(10, 12, 10, 12);

rankCard.addView(xpProgress, progressParams);
rankCard.addView(rankAvatar);
rankCard.addView(rankTitle);
TextView levelText = new TextView(this);
levelText.setText("Level " + getPlayerLevel());
levelText.setTextSize(16);
levelText.setTextColor(textColor);
levelText.setGravity(Gravity.CENTER);
rankCard.addView(levelText);
rankCard.addView(xpText);
TextView nextRankText = new TextView(this);

int remainingXP = 100 - (getTotalXP() % 100);

nextRankText.setText(
        tr("XP remaining for next rank")
        + ": " + remainingXP + " XP"
);

nextRankText.setTextSize(14);
nextRankText.setTextColor(textColor);
nextRankText.setGravity(Gravity.CENTER);
nextRankText.setPadding(10, 8, 10, 8);

rankCard.addView(nextRankText);

layout.addView(rankCard);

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
       latestActivity = formatProfileDate(
        item.optString("date", "")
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

                        showQuizSetupDialog(material);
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
                        showQuizSetupDialog(studyText);
                    }
                })
                .setNegativeButton(tr("Cancel"), null)
                .show();
    }

    // ---------------- AI QUIZ GENERATION ----------------
private void showQuizSetupDialog(String material) {

int pageBg = darkMode
        ? Color.rgb(15, 23, 42)
        : Color.rgb(238, 232, 255);

int cardBg = darkMode
        ? Color.rgb(30, 41, 59)
        : Color.rgb(250, 247, 255);

int mainText = darkMode
        ? Color.WHITE
        : Color.rgb(45, 35, 75);

SharedPreferences prefs = getSharedPreferences(
        SETTINGS_PREFS, MODE_PRIVATE);

LinearLayout container = new LinearLayout(this);
container.setOrientation(LinearLayout.VERTICAL);
container.setPadding(22, 22, 22, 22);
container.setBackgroundColor(pageBg);
LinearLayout card = new LinearLayout(this);
card.setOrientation(LinearLayout.VERTICAL);
card.setPadding(24, 24, 24, 24);

GradientDrawable cardBackground = new GradientDrawable();
cardBackground.setColor(cardBg);
cardBackground.setCornerRadius(28);
cardBackground.setStroke(2, Color.rgb(155, 110, 230));

card.setBackground(cardBackground);
TextView title = new TextView(this);
title.setText(arabicMode
        ? "إعداد الاختبار"
        : "Quiz Setup");
title.setTextSize(23);
title.setTextColor(mainText);
title.setTypeface(null, Typeface.BOLD);
title.setGravity(Gravity.CENTER);
card.addView(title);

TextView countLabel = new TextView(this);
countLabel.setText(arabicMode
        ? "عدد الأسئلة"
        : "Number of Questions");
countLabel.setTextColor(mainText);
countLabel.setTextSize(16);
countLabel.setPadding(0, 20, 0, 8);
card.addView(countLabel);

EditText countInput = new EditText(this);
countInput.setInputType(2);
countInput.setText(String.valueOf(
        prefs.getInt("question_count", 10)));
countInput.setTextColor(mainText);
countInput.setHintTextColor(Color.GRAY);
countInput.setBackgroundTintList(
        android.content.res.ColorStateList.valueOf(
                Color.rgb(155, 110, 230)));
card.addView(countInput);

TextView difficultyLabel = new TextView(this);
difficultyLabel.setText(arabicMode
        ? "مستوى الصعوبة"
        : "Difficulty Level");
difficultyLabel.setTextColor(mainText);
difficultyLabel.setTextSize(16);
difficultyLabel.setPadding(0, 20, 0, 8);
card.addView(difficultyLabel);

RadioGroup difficultyGroup = new RadioGroup(this);
String[] levels = {"Easy", "Medium", "Hard"};
String[] arabicLevels = {"سهل", "متوسط", "صعب"};

String savedDifficulty =
        prefs.getString("difficulty", "Medium");

for (int i = 0; i < levels.length; i++) {
    RadioButton button = new RadioButton(this);
    button.setId(i + 1);
    button.setText(arabicMode
            ? arabicLevels[i] : levels[i]);
    button.setTextColor(mainText);
    difficultyGroup.addView(button);

    if (levels[i].equals(savedDifficulty)) {
        button.setChecked(true);
    }
}

card.addView(difficultyGroup);
    container.addView(card);

ScrollView scroll = new ScrollView(this);
scroll.addView(container);

AlertDialog dialog = new AlertDialog.Builder(this)
        .setView(scroll)
        .setPositiveButton(
                arabicMode ? "إنشاء الاختبار" : "Generate Quiz",
                null)
        .setNegativeButton(
                arabicMode ? "إلغاء" : "Cancel", null)
        .create();

dialog.setOnShowListener(d -> {
    dialog.getButton(AlertDialog.BUTTON_POSITIVE)
            .setOnClickListener(v -> {

        String value = countInput.getText().toString().trim();

        if (value.isEmpty()) {
            countInput.setError(
                    arabicMode ? "أدخل عدد الأسئلة" :
                    "Enter question count");
            return;
        }
        if (!value.matches("\\d+")) {
            countInput.setError(
            arabicMode ? "أدخل أرقاماً فقط" : "Numbers only");
            return;
       }
        int count = Integer.parseInt(value);

        if (count < 5 || count > 30) {
            countInput.setError(
                    arabicMode ? "اختر من 5 إلى 30" :
                    "Choose between 5 and 30");
            return;
        }

        int selected = difficultyGroup.getCheckedRadioButtonId();

        if (selected == -1) {
            Toast.makeText(this,
                    arabicMode ? "اختر مستوى الصعوبة" :
                    "Choose difficulty",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        String difficulty = levels[selected - 1];

        prefs.edit()
                .putInt("question_count", count)
                .putString("difficulty", difficulty)
                .apply();

        dialog.dismiss();
        generateQuiz(material);
    });
});

dialog.show();

}
    private void generateQuiz(String material) {

        Toast.makeText(this, tr("Generating your quiz..."),
                Toast.LENGTH_SHORT).show();

        try {

            JSONObject data = new JSONObject();

            data.put("material", material);
            SharedPreferences prefs = getSharedPreferences(
        SETTINGS_PREFS, MODE_PRIVATE);

data.put("count", prefs.getInt("question_count", 10));
data.put("difficulty", prefs.getString("difficulty", "Medium"));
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

    currentQuestions = questions;
    selectedAnswers = new String[questions.length()];
    currentQuestionIndex = 0;
renderQuizPage();
}
private void renderQuizPage() {

    if (currentQuestions == null ||
            currentQuestionIndex >= currentQuestions.length()) {
        showQuizScore();
        return;
    }

    try {
        JSONObject question =
                currentQuestions.getJSONObject(currentQuestionIndex);

        JSONArray options = question.optJSONArray("options");

        int pageBg = darkMode
                ? Color.rgb(15, 23, 42)
                : Color.rgb(238, 232, 255);

        int cardBg = darkMode
                ? Color.rgb(30, 41, 59)
                : Color.rgb(250, 247, 255);

        int mainText = darkMode
                ? Color.WHITE
                : Color.rgb(45, 35, 75);

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(pageBg);

        LinearLayout container = new LinearLayout(this);
        container.setOrientation(LinearLayout.VERTICAL);
        container.setGravity(Gravity.CENTER);
        container.setPadding(22, 25, 22, 25);

        scroll.addView(container);

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(22, 25, 22, 25);

        android.graphics.drawable.GradientDrawable cardBgShape =
                new android.graphics.drawable.GradientDrawable();
        cardBgShape.setColor(cardBg);
        cardBgShape.setCornerRadius(28);
        cardBgShape.setStroke(2, Color.rgb(155, 110, 230));

        card.setBackground(cardBgShape);

        container.addView(card,
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                ));

        TextView progress = new TextView(this);
        progress.setText(
                tr("Question") + " " +
                (currentQuestionIndex + 1) + " / " +
                currentQuestions.length()
        );
        progress.setTextColor(Color.rgb(155, 110, 230));
        progress.setTextSize(16);
        progress.setTypeface(null, Typeface.BOLD);
        progress.setGravity(Gravity.CENTER);
        progress.setPadding(0, 0, 0, 22);

        card.addView(progress);

        TextView title = new TextView(this);
        title.setText(question.optString("question"));
        title.setTextColor(mainText);
        title.setTextSize(21);
        title.setTypeface(null, Typeface.BOLD);
        title.setGravity(Gravity.CENTER);
        title.setPadding(5, 15, 5, 25);

        card.addView(title);

        RadioGroup group = new RadioGroup(this);
        group.setOrientation(RadioGroup.VERTICAL);

        if (options != null) {
            for (int i = 0; i < options.length(); i++) {
                RadioButton option = new RadioButton(this);
                option.setText(options.optString(i));
                option.setTextColor(mainText);
                option.setTextSize(16);
                option.setPadding(8, 12, 8, 12);
                option.setId(View.generateViewId());

                group.addView(option);

                if (selectedAnswers[currentQuestionIndex] != null &&
                        selectedAnswers[currentQuestionIndex]
                                .equals(options.optString(i))) {
                    option.setChecked(true);
                }
            }
        }

        group.setOnCheckedChangeListener((radioGroup, checkedId) -> {
            RadioButton selected = findViewById(checkedId);
            if (selected != null) {
                selectedAnswers[currentQuestionIndex] =
                        selected.getText().toString();
            }
        });

        card.addView(group);

        TextView next = new TextView(this);
        next.setText(currentQuestionIndex ==
                currentQuestions.length() - 1
                ? tr("Finish Quiz")
                : tr("Next Question"));

        next.setTextColor(Color.WHITE);
        next.setTextSize(17);
        next.setTypeface(null, Typeface.BOLD);
        next.setGravity(Gravity.CENTER);
        next.setPadding(15, 17, 15, 17);

        android.graphics.drawable.GradientDrawable buttonBg =
                new android.graphics.drawable.GradientDrawable();
        buttonBg.setColor(Color.rgb(125, 85, 205));
        buttonBg.setCornerRadius(18);
        next.setBackground(buttonBg);

        LinearLayout.LayoutParams buttonParams =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                );

        buttonParams.setMargins(0, 28, 0, 0);
        card.addView(next, buttonParams);

        next.setOnClickListener(v -> {
            if (selectedAnswers[currentQuestionIndex] == null) {
                Toast.makeText(this,
                        tr("Please select an answer."),
                        Toast.LENGTH_SHORT).show();
                return;
            }

            currentQuestionIndex++;

            if (currentQuestionIndex < currentQuestions.length()) {
                renderQuizPage();
            } else {
                showQuizScore();
            }
        });

        applyDirection(container);
        applyDirection(card);
        applyDirection(title);
        applyDirection(group);

        setContentView(scroll);

    } catch (Exception e) {
        Toast.makeText(this,
                "Quiz error: " + e.getMessage(),
                Toast.LENGTH_LONG).show();
    }
}
private void showQuizScore() {

int total = currentQuestions.length();
int score = 0;

JSONArray review = new JSONArray();
JSONArray mistakes = new JSONArray();

for (int i = 0; i < total; i++) {
    try {
        JSONObject q = currentQuestions.getJSONObject(i);
        JSONArray options = q.optJSONArray("options");

        Object rawAnswer = q.opt("answer");
        int correct = -1;
        String correctText = "";

        if (rawAnswer instanceof Number) {
            correct = ((Number) rawAnswer).intValue();

        } else if (rawAnswer != null) {
            String answerText = rawAnswer.toString().trim();

            try {
                correct = Integer.parseInt(answerText);
            } catch (NumberFormatException e) {
                if (options != null) {
                    for (int j = 0; j < options.length(); j++) {
                        if (options.optString(j).trim()
                                .equalsIgnoreCase(answerText)) {
                            correct = j;
                            break;
                        }
                    }
                }
            }
        }

        if (options != null && correct >= 0
                && correct < options.length()) {
            correctText = options.optString(correct);
        }

        String selectedText = selectedAnswers[i] == null
                ? "" : selectedAnswers[i].trim();

        boolean isCorrect = !correctText.isEmpty()
                && selectedText.equalsIgnoreCase(correctText);

        if (isCorrect) {
            score++;
        } else {
            mistakes.put(q);
        }

        JSONObject item = new JSONObject();
        item.put("question", q.optString("question"));
        item.put("selected", selectedText);
        item.put("correct", correct);
        item.put("correctText", correctText);
        item.put("isCorrect", isCorrect);
        item.put("options", options);

        review.put(item);

    } catch (Exception e) {
        e.printStackTrace();
    }
}

saveQuizResult(score, total, review);

int finalScore = score;

new AlertDialog.Builder(this)
        .setTitle(tr("Quiz Completed!"))
        .setMessage(tr("Your score: ") + finalScore + " / " + total)
        .setPositiveButton(tr("Finish"),
                (dialog, which) -> buildHomeScreen())
        .setNegativeButton(tr("Review mistakes"),
                (dialog, which) -> showMistakes(mistakes))
        .setNeutralButton(tr("Review answers"),
                (dialog, which) ->
                        showSavedQuizDetails(review, finalScore, total))
        .show();

}
private void showMistakes(JSONArray mistakes) {

    if (mistakes == null || mistakes.length() == 0) {
        new AlertDialog.Builder(this)
                .setTitle(tr("Great Job!"))
                .setMessage(tr("You answered all questions correctly!"))
                .setPositiveButton(tr("OK"), null)
                .show();
        return;
    }

    StringBuilder result = new StringBuilder();

    for (int i = 0; i < mistakes.length(); i++) {
        JSONObject question = mistakes.optJSONObject(i);

        if (question == null) continue;

        result.append(i + 1)
                .append(". ")
                .append(question.optString("question"))
                .append("\n");

        JSONArray options = question.optJSONArray("options");
        Object rawAnswer = question.opt("answer");

        String correctText = "";

        if (rawAnswer instanceof Number) {
            int answer = ((Number) rawAnswer).intValue();

            if (options != null && answer >= 0
                    && answer < options.length()) {
                correctText = options.optString(answer);
            }

        } else if (rawAnswer != null) {
            String answerText = rawAnswer.toString().trim();

            if (options != null) {
                try {
                    int answer = Integer.parseInt(answerText);

                    if (answer >= 0 && answer < options.length()) {
                        correctText = options.optString(answer);
                    }
                } catch (NumberFormatException e) {
                    for (int j = 0; j < options.length(); j++) {
                        if (options.optString(j).trim()
                                .equalsIgnoreCase(answerText)) {
                            correctText = options.optString(j);
                            break;
                        }
                    }
                }
            }
        }

        result.append(tr("Correct answer: "))
                .append(correctText.isEmpty()
                        ? "Not available" : correctText)
                .append("\n\n");
    }

ScrollView scroll = new ScrollView(this);
scroll.setBackgroundColor(cardColor);

TextView text = new TextView(this);
text.setText(result.toString());
text.setTextSize(16);
text.setTextColor(textColor);
text.setBackgroundColor(cardColor);
text.setPadding(24, 20, 24, 20);
applyDirection(text);

scroll.addView(text);
    new AlertDialog.Builder(this)
            .setTitle(tr("Review Mistakes"))
            .setView(scroll)
            .setPositiveButton(tr("Close"), null)
            .show();
}
    private void saveQuizResult(
int score,
int total,
JSONArray review
) {
try {
JSONArray history = getSavedHistory();

    JSONObject quiz = new JSONObject();
    quiz.put("score", score);
    quiz.put("total", total);
    quiz.put("percentage",
            total == 0 ? 0 : score * 100 / total);
    quiz.put("date", System.currentTimeMillis());
    quiz.put("review", review);

    history.put(quiz);
    addXP(10 + (score * 5));

    getSharedPreferences(HISTORY_PREFS, MODE_PRIVATE)
            .edit()
            .putString(HISTORY_KEY, history.toString())
            .apply();

} catch (Exception e) {
    e.printStackTrace();
}

}

private JSONArray getSavedHistory() {
try {
SharedPreferences prefs =
getSharedPreferences(HISTORY_PREFS, MODE_PRIVATE);

    String saved = prefs.getString(HISTORY_KEY, "[]");

    return new JSONArray(saved);

} catch (Exception e) {
    e.printStackTrace();
    return new JSONArray();
}

}

private void showResults() {
showHistory();
}
private void showHistory() {
    JSONArray history = getSavedHistory();

    if (history.length() == 0) {
        new AlertDialog.Builder(this)
                .setTitle(tr("Quiz History"))
                .setMessage(tr("No quizzes yet."))
                .setPositiveButton(tr("OK"), null)
                .show();
        return;
    }

    String[] items = new String[history.length()];

    for (int i = history.length() - 1; i >= 0; i--) {
        JSONObject quiz = history.optJSONObject(i);

        if (quiz == null) continue;

        int score = quiz.optInt("score", 0);
        int total = quiz.optInt("total", 0);
        int percentage = total == 0 ? 0 : score * 100 / total;

        String date = formatProfileDate(
                quiz.optLong("date", 0)
        );

        items[history.length() - 1 - i] =
                tr("Quiz") + " " + (i + 1)
                        + "  •  " + score + "/" + total
                        + "  •  " + percentage + "%"
                        + "\n" + date;
    }

    new AlertDialog.Builder(this)
            .setTitle(tr("Quiz History"))
            .setItems(items, (dialog, which) -> {
                int index = history.length() - 1 - which;
                JSONObject selected = history.optJSONObject(index);

                if (selected != null) {
                    JSONArray review =
                            selected.optJSONArray("review");

                    showSavedQuizDetails(
                            review == null ? new JSONArray() : review,
                            selected.optInt("score", 0),
                            selected.optInt("total", 0)
                    );
                }
            })
            .setPositiveButton(tr("Close"), null)
            .show();
}

private void showSavedQuizDetails(
        JSONArray review,
        int score,
        int total
) {
    if (review == null || review.length() == 0) {
        new AlertDialog.Builder(this)
                .setTitle(tr("Quiz Details"))
                .setMessage(tr("No review data available."))
                .setPositiveButton(tr("OK"), null)
                .show();
        return;
    }

    StringBuilder details = new StringBuilder();

    details.append(tr("Score"))
            .append(": ")
            .append(score)
            .append("/")
            .append(total)
            .append("\n\n");

    for (int i = 0; i < review.length(); i++) {
        JSONObject item = review.optJSONObject(i);
        if (item == null) continue;

        details.append(i + 1)
                .append(". ")
                .append(item.optString("question"))
                .append("\n");

        JSONArray options = item.optJSONArray("options");
        int selected = item.optInt("selected", -1);
        int correct = item.optInt("correct", -1);

        if (options != null) {
            for (int j = 0; j < options.length(); j++) {
                String prefix = "";

                if (j == correct) {
                    prefix = "✓ ";
                } else if (j == selected) {
                    prefix = "✗ ";
                }

                details.append(prefix)
                        .append(options.optString(j))
                        .append("\n");
            }
        }

        details.append("\n");
    }

    ScrollView scroll = new ScrollView(this);
    scroll.setBackgroundColor(cardColor);

    TextView text = new TextView(this);
    text.setText(details.toString());
    text.setTextSize(16);
    text.setTextColor(textColor);
    text.setBackgroundColor(cardColor);
    text.setPadding(24, 20, 24, 20);
    applyDirection(text);

    scroll.addView(text);

    new AlertDialog.Builder(this)
            .setTitle(tr("Quiz Review"))
            .setView(scroll)
            .setPositiveButton(tr("Close"), null)
            .show();
}
/* ================= PROFILE ================= */

private void showProfile() {
    getAccessToken(new ProfileTokenCallback() {
        @Override
        public void onTokenReceived(String token) {
            if (token == null || token.isEmpty()) {
                runOnUiThread(() -> showProfileError(
                        tr("Please sign in first.")
                ));
                return;
            }

            OkHttpClient client = new OkHttpClient();

            Request request = new Request.Builder()
                    .url(SUPABASE_URL + "/rest/v1/profiles?select=*")
                    .addHeader("apikey", SUPABASE_KEY)
                    .addHeader("Authorization", "Bearer " + token)
                    .build();

            client.newCall(request).enqueue(new Callback() {
                @Override
                public void onFailure(Call call, IOException e) {
                    runOnUiThread(() ->
                            showProfileError(e.getMessage()));
                }

                @Override
                public void onResponse(Call call, Response response)
                        throws IOException {

                    String body = response.body() == null
                            ? ""
                            : response.body().string();

                    if (!response.isSuccessful()) {
                        runOnUiThread(() ->
                                showProfileError(body));
                        return;
                    }

                    try {
                        JSONArray array = new JSONArray(body);

                        JSONObject profile = array.length() > 0
                                ? array.getJSONObject(0)
                                : new JSONObject();
    runOnUiThread(() -> {
    currentUserId = profile.optString("id", "");
    displayProfile(profile, token);
});

                    } catch (Exception e) {
                        runOnUiThread(() ->
                                showProfileError(e.getMessage()));
                    }
                }
            });
        }
    });
}

private void displayProfile(JSONObject profile, String token) {
    LinearLayout layout = new LinearLayout(this);
    layout.setOrientation(LinearLayout.VERTICAL);
    layout.setPadding(24, 20, 24, 20);

    EditText nameInput = profileInput(
            tr("Full Name"),
            profile.optString("name", "")
    );

    EditText bioInput = profileInput(
            tr("About Me"),
            profile.optString("bio", "")
    );

    EditText emailInput = profileInput(
            tr("Email Address"),
            profile.optString("email", "")
    );
ImageView profileRankAvatar = new ImageView(this);
profileRankAvatar.setImageResource(getRankAvatarResource());
profileRankAvatar.setLayoutParams(new LinearLayout.LayoutParams(
        110, 110
));
profileRankAvatar.setScaleType(ImageView.ScaleType.FIT_CENTER);
profileRankAvatar.setAdjustViewBounds(true);
profileRankAvatar.setGravity(Gravity.CENTER);
    emailInput.setEnabled(false);
    TextView profileRank = new TextView(this);
profileRank.setText(
        getRankAvatar() + "  " + getRankName()
        + "\n⭐ " + getTotalXP() + " XP"
+ "\n🏅 Level " + getPlayerLevel()
);
profileRank.setTextSize(20);
profileRank.setTextColor(textColor);
profileRank.setGravity(Gravity.CENTER);
profileRank.setPadding(10, 20, 10, 20);

android.widget.ProgressBar profileXPProgress =
        new android.widget.ProgressBar(
                this, null,
                android.R.attr.progressBarStyleHorizontal
        );

profileXPProgress.setMax(100);
profileXPProgress.setProgress(getTotalXP() % 100);

layout.addView(profileXPProgress,
        new LinearLayout.LayoutParams(
                -1, 12
        ));
layout.addView(profileRankAvatar);
layout.addView(profileRank);
    TextView nextRankXP = new TextView(this);

int remainingXP = 100 - (getTotalXP() % 100);

nextRankXP.setText(
        tr("XP remaining for next rank") 
        + ": " + remainingXP + " XP"
);

nextRankXP.setTextSize(14);
nextRankXP.setTextColor(textColor);
nextRankXP.setGravity(Gravity.CENTER);
nextRankXP.setPadding(10, 8, 10, 16);
layout.addView(nextRankXP);
    layout.addView(profileLabel(tr("Personal Information")));
    layout.addView(nameInput);
    layout.addView(bioInput);
    layout.addView(emailInput);

    layout.addView(profileLabel(tr("Account Information")));

    layout.addView(profileInfoText(
            tr("Created at: ") +
                    formatProfileDate(
                            profile.optString("created_at", "")
                    )
    ));

    layout.addView(profileInfoText(
            tr("Updated at: ") +
                    formatProfileDate(
                            profile.optString("updated_at", "")
                    )
    ));

    new AlertDialog.Builder(this)
            .setTitle(tr("My Profile"))
            .setView(layout)
            .setPositiveButton(tr("Save Changes"), (dialog, which) -> {
                saveProfile(
                        nameInput.getText().toString().trim(),
                        bioInput.getText().toString().trim(),
                        token
                );
            })
            .setNegativeButton(tr("Close"), null)
            .show();
}

private TextView profileLabel(String text) {
    TextView label = new TextView(this);
    label.setText(text);
    label.setTextSize(16);
    label.setTypeface(null, Typeface.BOLD);
    label.setTextColor(textColor);
    label.setPadding(0, 18, 0, 10);
    return label;
}

private EditText profileInput(String hint, String value) {
    EditText input = new EditText(this);

    input.setHint(hint);
    input.setText(value);
    input.setTextSize(15);
    input.setTextColor(textColor);
    input.setHintTextColor(Color.GRAY);
    input.setPadding(14, 10, 14, 10);

    LinearLayout.LayoutParams params =
            new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
            );

    params.setMargins(0, 5, 0, 10);
    input.setLayoutParams(params);

    return input;
}

private TextView profileInfoText(String text) {
    TextView view = new TextView(this);
    view.setText(text);
    view.setTextSize(13);
    view.setTextColor(textColor);
    view.setPadding(0, 8, 0, 8);
    return view;
}

private String formatProfileDate(String value) {
    try {
        if (value == null || value.isEmpty()) {
            return tr("Not available");
        }

        long timestamp;

        try {
            timestamp = Long.parseLong(value);
        } catch (NumberFormatException e) {
            SimpleDateFormat inputFormat =
                    new SimpleDateFormat(
                            "yyyy-MM-dd'T'HH:mm:ss",
                            Locale.US
                    );

            Date date = inputFormat.parse(
                    value.replace("Z", "")
            );

            if (date == null) return value;

            timestamp = date.getTime();
        }

        return new SimpleDateFormat(
                "yyyy-MM-dd HH:mm",
                Locale.getDefault()
        ).format(new Date(timestamp));

    } catch (Exception e) {
        return value;
    }
}

private String formatProfileDate(long timestamp) {
    if (timestamp <= 0) {
        return tr("Not available");
    }

    return new SimpleDateFormat(
            "yyyy-MM-dd HH:mm",
            Locale.getDefault()
    ).format(new Date(timestamp));
}

private void saveProfile(String name, String bio, String token) {
    if (currentUserId.isEmpty()) {
    showProfileError("User ID not found. Please reopen Profile.");
    return;
    }
    try {
        JSONObject data = new JSONObject();
        data.put("name", name);
        data.put("bio", bio);
        data.put("updated_at",
                new SimpleDateFormat(
                        "yyyy-MM-dd'T'HH:mm:ss'Z'",
                        Locale.US
                ).format(new Date()));

        OkHttpClient client = new OkHttpClient();

        RequestBody body = RequestBody.create(
                data.toString(),
                MediaType.parse("application/json")
        );

        Request request = new Request.Builder()
                .url(SUPABASE_URL + "/rest/v1/profiles?id=eq." + currentUserId)
                .addHeader("apikey", SUPABASE_KEY)
                .addHeader("Authorization", "Bearer " + token)
                .addHeader("Content-Type", "application/json")
                .addHeader("Prefer", "return=representation")
                .patch(body)
                .build();

        client.newCall(request).enqueue(new Callback() {
            @Override
            public void onFailure(Call call, IOException e) {
                runOnUiThread(() ->
                        showProfileError(e.getMessage()));
            }

            @Override
            public void onResponse(Call call, Response response)
                    throws IOException {

                String result = response.body() == null
                        ? ""
                        : response.body().string();

                if (response.isSuccessful()) {
                    runOnUiThread(() -> {
                        Toast.makeText(
                                thisActivity(),
                                tr("Profile updated successfully"),
                                Toast.LENGTH_SHORT
                        ).show();

                        showProfile();
                    });
                } else {
                    runOnUiThread(() ->
                            showProfileError(result));
                }
            }
        });

    } catch (Exception e) {
        showProfileError(e.getMessage());
    }
}

private Activity thisActivity() {
    return this;
}

private void getAccessToken(ProfileTokenCallback callback) {
    SharedPreferences prefs =
            getSharedPreferences("ExamifySession", MODE_PRIVATE);

    String refreshToken = prefs.getString("refresh_token", "");

    if (refreshToken.isEmpty()) {
        callback.onTokenReceived("");
        return;
    }

    try {
        JSONObject data = new JSONObject();
        data.put("refresh_token", refreshToken);

        RequestBody body = RequestBody.create(
                data.toString(),
                JSON_MEDIA_TYPE
        );

        Request request = new Request.Builder()
                .url(SUPABASE_URL + "/auth/v1/token?grant_type=refresh_token")
                .addHeader("apikey", SUPABASE_KEY)
                .addHeader("Content-Type", "application/json")
                .post(body)
                .build();

        client.newCall(request).enqueue(new Callback() {
            @Override
            public void onFailure(Call call, IOException e) {
                callback.onTokenReceived("");
            }

            @Override
            public void onResponse(Call call, Response response)
                    throws IOException {

                String responseBody = response.body() == null
                        ? ""
                        : response.body().string();

                if (!response.isSuccessful()) {
                    callback.onTokenReceived("");
                    return;
                }

                try {
                    JSONObject result = new JSONObject(responseBody);

                    String newAccessToken =
                            result.optString("access_token", "");

                    String newRefreshToken =
                            result.optString("refresh_token", "");

                    if (newAccessToken.isEmpty()) {
                        callback.onTokenReceived("");
                        return;
                    }

                    SharedPreferences session =
                            getSharedPreferences(
                                    "ExamifySession", MODE_PRIVATE);

                    session.edit()
                            .putString("access_token", newAccessToken)
                            .putString(
                                    "refresh_token",
                                    newRefreshToken.isEmpty()
                                            ? refreshToken
                                            : newRefreshToken
                            )
                            .apply();

                    callback.onTokenReceived(newAccessToken);

                } catch (Exception e) {
                    callback.onTokenReceived("");
                }
            }
        });

    } catch (Exception e) {
        callback.onTokenReceived("");
    }
}

private void showProfileError(String message) {
    new AlertDialog.Builder(this)
            .setTitle(tr("Profile Error"))
            .setMessage(message == null ? tr("Unknown error") : message)
            .setPositiveButton(tr("OK"), null)
            .show();
}

interface ProfileTokenCallback {
    void onTokenReceived(String token);
}
    private void showAppSettings() {

    SharedPreferences prefs = getSharedPreferences(
            SETTINGS_PREFS, MODE_PRIVATE);

    LinearLayout layout = new LinearLayout(this);
    layout.setOrientation(LinearLayout.VERTICAL);
    layout.setPadding(25, 20, 25, 10);
    layout.setBackgroundColor(backgroundColor);

    TextView countLabel = new TextView(this);
    countLabel.setText(arabicMode ? "عدد الأسئلة" : "Number of Questions");
    countLabel.setTextColor(textColor);
    layout.addView(countLabel);

    EditText countInput = new EditText(this);
    countInput.setInputType(2);
    countInput.setText(String.valueOf(
            prefs.getInt("question_count", 10)));
    countInput.setTextColor(textColor);
    layout.addView(countInput);

    TextView difficultyLabel = new TextView(this);
    difficultyLabel.setText(arabicMode ? "مستوى الصعوبة" : "Difficulty");
    difficultyLabel.setTextColor(textColor);
    layout.addView(difficultyLabel);

    RadioGroup difficultyGroup = new RadioGroup(this);

    String[] difficulties = {"Easy", "Medium", "Hard"};
    String[] arabicDifficulties = {"سهل", "متوسط", "صعب"};

    for (int i = 0; i < 3; i++) {
        RadioButton button = new RadioButton(this);
        button.setText(arabicMode ? arabicDifficulties[i] : difficulties[i]);
        button.setTextColor(textColor);
        button.setId(i + 1);
        difficultyGroup.addView(button);

        if (difficulties[i].equals(
                prefs.getString("difficulty", "Medium"))) {
            button.setChecked(true);
        }
    }

    layout.addView(difficultyGroup);

    new AlertDialog.Builder(this)
            .setTitle(arabicMode ? "إعدادات التطبيق" : "App Settings")
            .setView(layout)
            .setPositiveButton(arabicMode ? "حفظ" : "Save",
                    (dialog, which) -> {

                int count = 10;

                try {
                    count = Integer.parseInt(
                            countInput.getText().toString());
                } catch (Exception e) {
                    count = 10;
                }

                count = Math.max(5, Math.min(count, 30));

                String difficulty =
                        difficulties[Math.max(0,
                        difficultyGroup.getCheckedRadioButtonId() - 1)];

                prefs.edit()
                        .putInt("question_count", count)
                        .putString("difficulty", difficulty)
                        .apply();

                Toast.makeText(this,
                        arabicMode ? "تم حفظ الإعدادات" : "Settings saved",
                        Toast.LENGTH_SHORT).show();
            })
            .setNegativeButton(arabicMode ? "إلغاء" : "Cancel", null)
            .show();
    }
    private void showSidebar() {
    Dialog sidebar = new Dialog(this);

    LinearLayout menu = new LinearLayout(this);
    menu.setOrientation(LinearLayout.VERTICAL);
    menu.setPadding(25, 30, 25, 30);
    GradientDrawable sidebarBackground = new GradientDrawable(
        GradientDrawable.Orientation.TOP_BOTTOM,
        darkMode
        ? new int[]{
            Color.rgb(25, 0, 65),
            Color.rgb(55, 0, 120),
            Color.rgb(35, 0, 85)
        }
        : new int[]{
            Color.rgb(250, 245, 255),
            Color.rgb(235, 220, 255),
            Color.rgb(245, 235, 255)
        });

sidebarBackground.setCornerRadius(28);
sidebarBackground.setStroke(2, Color.rgb(155, 110, 230));
menu.setBackground(sidebarBackground);
    applyDirection(menu);
TextView brand = new TextView(this);
brand.setText("🎓 Examify AI");
brand.setTextSize(26);
brand.setTypeface(null, Typeface.BOLD);
brand.setTextColor(darkMode
        ? Color.WHITE
        : Color.rgb(75, 35, 130));
brand.setGravity(Gravity.CENTER);
brand.setPadding(10, 25, 10, 8);
menu.addView(brand);

TextView subtitle = new TextView(this);
subtitle.setText(tr("Your Smart Learning Companion"));
subtitle.setTextSize(13);
subtitle.setTextColor(darkMode
        ? Color.rgb(210, 190, 255)
        : Color.rgb(105, 75, 145));
subtitle.setGravity(Gravity.CENTER);
subtitle.setPadding(5, 0, 5, 25);
menu.addView(subtitle);
        View divider = new View(this);

LinearLayout.LayoutParams dividerParams =
        new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                2);

dividerParams.setMargins(15, 10, 15, 25);

divider.setBackgroundColor(
        Color.rgb(155, 110, 230));

menu.addView(divider, dividerParams);
    String[] options = {
            "👤 " + tr("My Profile"),
            "⚙️ " + tr("Settings"),
            darkMode ? "☀️ " + tr("Light Mode")
                     : "🌙 " + tr("Dark Mode"),
            "🌐 " + tr("Language")
    };

    for (int i = 0; i < options.length; i++) {
        final int index = i;

        TextView item = new TextView(this);
        item.setText(options[i]);
        item.setTextSize(19);
item.setTypeface(null, Typeface.BOLD);
item.setTextColor(darkMode
        ? Color.WHITE
        : Color.rgb(45, 35, 75));
item.setPadding(20, 22, 20, 22);

GradientDrawable itemBackground = new GradientDrawable();
itemBackground.setColor(darkMode
        ? Color.argb(45, 200, 160, 255)
        : Color.argb(100, 190, 150, 240));
itemBackground.setCornerRadius(18);
item.setBackground(itemBackground);
item.setGravity(Gravity.CENTER_VERTICAL);
item.setMinHeight(
        (int) (64 * getResources().getDisplayMetrics().density));
item.setElevation(
        4 * getResources().getDisplayMetrics().density);
        applyDirection(item);

        item.setOnClickListener(v -> {
            sidebar.dismiss();

            if (index == 0) {
                showProfile();
            } else if (index == 1) {
               showAppSettings();
            } else if (index == 2) {
                toggleTheme();
            } else {
                toggleLanguage();
            }
        });

        LinearLayout.LayoutParams itemParams =
        new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);

itemParams.setMargins(0, 8, 0, 8);
menu.addView(item, itemParams);
    }

    sidebar.setContentView(menu);
    int screenWidth = getResources().getDisplayMetrics().widthPixels;

int sidebarWidth = Math.min(
        (int) (screenWidth * 0.85),
        (int) (380 * getResources().getDisplayMetrics().density)
);
    Window window = sidebar.getWindow();
    if (window != null) {
        window.setBackgroundDrawableResource(
                android.R.color.transparent);
        window.setLayout(
                sidebarWidth,
                WindowManager.LayoutParams.MATCH_PARENT);
        window.setGravity(arabicMode
                ? Gravity.RIGHT : Gravity.LEFT);
    }

    sidebar.show();

    window = sidebar.getWindow();
    if (window != null) {
        window.setLayout(
                sidebarWidth,
                WindowManager.LayoutParams.MATCH_PARENT);
    }
}
    private void loadAppSettings() {
    SharedPreferences prefs = getSharedPreferences(SETTINGS_PREFS, MODE_PRIVATE);
    darkMode = prefs.getBoolean("dark_mode", true);
    arabicMode = prefs.getBoolean("arabic_mode", false);
    updateThemeColors();
}

private void applyDirection(View view) {
    view.setLayoutDirection(arabicMode
            ? View.LAYOUT_DIRECTION_RTL : View.LAYOUT_DIRECTION_LTR);

    if (view instanceof TextView) {
        ((TextView) view).setTextAlignment(arabicMode
                ? View.TEXT_ALIGNMENT_VIEW_END
                : View.TEXT_ALIGNMENT_VIEW_START);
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
}
