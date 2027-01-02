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
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.PixelFormat;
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
import android.widget.ProgressBar;
import android.widget.Button;
import android.widget.SeekBar;
import android.widget.Switch;
import android.media.MediaPlayer;
import android.media.ToneGenerator;
import android.media.AudioManager;
import android.speech.SpeechRecognizer;
import android.speech.RecognizerIntent;
import android.speech.RecognitionListener;
import android.speech.tts.TextToSpeech;
import android.content.pm.PackageManager;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.Calendar;
import java.util.TimeZone;
import java.util.Set;
import java.util.TreeSet;
import java.io.InputStream;
import java.io.File;
import java.io.FileOutputStream;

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

    // ================= ANIMATED STARFIELD BACKGROUND =================

    private static class StarfieldDrawable extends android.graphics.drawable.Drawable {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final int backgroundColor;
        private final float[] x = new float[125];
        private final float[] y = new float[125];
        private final float[] size = new float[125];
        private final float[] speed = new float[125];
        private final float[] phase = new float[125];
        private final long startedAt = System.currentTimeMillis();
        private final Handler animationHandler = new Handler(Looper.getMainLooper());
        private boolean animationRunning = false;

        private final Runnable animator = new Runnable() {
            @Override public void run() {
                if (!isVisible()) {
                    animationRunning = false;
                    return;
                }
                invalidateSelf();
                animationHandler.postDelayed(this, 32L);
            }
        };

        StarfieldDrawable(int backgroundColor) {
            this.backgroundColor = backgroundColor;
            java.util.Random random = new java.util.Random(6539L);
            for (int i = 0; i < x.length; i++) {
                x[i] = random.nextFloat();
                y[i] = random.nextFloat();
                size[i] = 0.8f + random.nextFloat() * 2.0f;
                speed[i] = 0.018f + random.nextFloat() * 0.035f;
                phase[i] = random.nextFloat() * 6.28318f;
            }
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(backgroundColor == Color.rgb(15, 23, 42)
                    ? Color.rgb(199, 210, 254) : Color.rgb(79, 70, 229));
        }

        private void startAnimation() {
            if (animationRunning || !isVisible()) return;
            animationRunning = true;
            animationHandler.removeCallbacks(animator);
            animationHandler.post(animator);
        }

        private void stopAnimation() {
            animationRunning = false;
            animationHandler.removeCallbacks(animator);
        }

        @Override public void draw(Canvas canvas) {
            android.graphics.Rect bounds = getBounds();
            if (bounds.isEmpty()) return;

            canvas.drawColor(backgroundColor);
            float width = bounds.width();
            float height = bounds.height();
            float elapsed = (System.currentTimeMillis() - startedAt) / 1000f;

            // Three visual depth layers: distant stars, mid stars and foreground stars.
            for (int i = 0; i < x.length; i++) {
                float layerSpeed = speed[i] * (i < 45 ? 0.48f : (i < 90 ? 0.78f : 1.0f));
                float py = (y[i] + elapsed * layerSpeed) % 1f;
                float twinkle = 0.35f + 0.65f
                        * (float) Math.abs(Math.sin(elapsed * (1.4f + phase[i] * 0.35f) + phase[i]));
                int baseAlpha = i < 45 ? 75 : (i < 90 ? 115 : 155);
                paint.setAlpha((int) (baseAlpha * twinkle));
                float radius = size[i] * (0.7f + twinkle * 0.65f);
                float px = bounds.left + x[i] * width;
                float drawY = bounds.top + py * height;
                canvas.drawCircle(px, drawY, radius, paint);
                if (i >= 90 && twinkle > 0.82f) {
                    paint.setAlpha((int) (105 * twinkle));
                    canvas.drawCircle(px, drawY, radius * 2.2f, paint);
                }
            }
            paint.setAlpha(255);
        }

        @Override public void setAlpha(int alpha) {
            paint.setAlpha(alpha);
            invalidateSelf();
        }

        @Override public void setColorFilter(android.graphics.ColorFilter filter) {
            paint.setColorFilter(filter);
            invalidateSelf();
        }

        @Override public int getOpacity() { return PixelFormat.OPAQUE; }

        @Override protected void onBoundsChange(android.graphics.Rect bounds) {
            invalidateSelf();
            startAnimation();
        }

        @Override public boolean setVisible(boolean visible, boolean restart) {
            boolean changed = super.setVisible(visible, restart);
            if (visible) startAnimation();
            else stopAnimation();
            return changed;
        }
    }

    private android.graphics.drawable.Drawable createAnimatedStarfield() {
        return new StarfieldDrawable(darkMode ? Color.rgb(15, 23, 42) : COLOR_LIGHT_BG);
    }

    // ================= DESIGN SYSTEM =================

    private static final int COLOR_INDIGO =
            Color.rgb(79, 70, 229);

    private static final int COLOR_NAVY =
            Color.rgb(24, 35, 62);

    private static final int COLOR_GOLD =
            Color.rgb(234, 179, 8);

    private static final int COLOR_SUCCESS =
            Color.rgb(22, 163, 74);

    private static final int COLOR_LIGHT_BG =
            Color.rgb(245, 247, 252);

    private static final int COLOR_LIGHT_CARD =
            Color.WHITE;

    private static final int COLOR_DARK_BG =
            Color.rgb(15, 23, 42);

    private static final int COLOR_DARK_CARD =
            Color.rgb(30, 41, 59);

    private int backgroundColor;
    private int cardColor;
    private int textColor;
    private int secondaryTextColor;
    // ================= PAGE NAVIGATION =================

private LinearLayout mainRoot;
private LinearLayout pageContainer;
private LinearLayout bottomNavigation;

private int selectedPage = 0; // 0 Dashboard, 1 Create Quiz, 2 Your Learning

    private boolean darkMode = false;
    private boolean arabicMode = true;

    // ================= EXAMIFY SOUND SYSTEM =================
    private static final String MUSIC_URL =
            "https://raw.githubusercontent.com/mzt122644-byte/ExamifyAI-Android/main/examify_ai_music_new.ogg";
    private static final String MUSIC_FILE_NAME = "examify_ai_background.ogg";
    private MediaPlayer ambientMusicPlayer;
    private boolean musicDownloadInProgress = false;
    private boolean homeScreenReady = false;
    private ToneGenerator soundToneGenerator;
    private TextToSpeech assistantTts;
    private boolean ttsReady = false;
    private SpeechRecognizer speechRecognizer;
    private EditText voiceInputTarget;
    private static final int AUDIO_PERMISSION_REQUEST = 7412;

    private String currentUserId = "";

    // ================= APP SETTINGS =================

    private static final String SETTINGS_PREFS =
            "ExamifySettings";

    private static final String SESSION_PREFS =
            "ExamifySession";

    private static final String SUPABASE_URL =
            "https://kecfjawuemctzqvwpakk.supabase.co";

    private static final String SUPABASE_KEY =
            "sb_publishable_9Rt9FRQbiCMBcgimoCDQnA_Ey_ZGLC0";

    private static final String FUNCTION_URL =
            SUPABASE_URL + "/functions/v1/generate-quiz";

    private static final String STUDY_ASSISTANT_URL =
            SUPABASE_URL + "/functions/v1/study-assistant";

    private static final String AUTH_USER_URL =
            SUPABASE_URL + "/auth/v1/user";

    private static final String PROFILES_URL =
            SUPABASE_URL + "/rest/v1/profiles";

    private static final int PDF_REQUEST = 100;

    private static final String HISTORY_PREFS =
            "ExamifyQuizHistory";

    private static final String HISTORY_KEY =
            "saved_quizzes";

    private static final String XP_PREFS =
            "ExamifyXP";

    private static final String XP_KEY =
            "total_xp";

    private static final MediaType JSON_MEDIA_TYPE =
            MediaType.parse("application/json; charset=utf-8");

    private final OkHttpClient client =
            new OkHttpClient();

    // ================= QUIZ VARIABLES =================

    private JSONArray currentQuestions;

    private String[] selectedAnswers;

    private int currentQuestionIndex = 0;
    private int quizCorrectStreak = 0;

    // Ensures one history entry and one XP reward per quiz session.
    private boolean quizResultSaved = false;

    // ================= XP AND RANK SYSTEM =================

    private String getAccountXPPreferencesName() {

        if (currentUserId == null || currentUserId.isEmpty()) {
            return null;
        }

        return XP_PREFS + "_" + currentUserId;
    }

    private int getTotalXP() {

        String prefsName = getAccountXPPreferencesName();

        if (prefsName == null) {
            return 0;
        }

        return getSharedPreferences(
                prefsName, MODE_PRIVATE
        ).getInt(XP_KEY, 0);
    }

    // Cumulative XP thresholds: each new rank requires more XP than the previous one.
    private static final int[] RANK_XP_THRESHOLDS = {
            0, 100, 250, 450, 700, 1000, 1400, 1900, 2500, 3200
    };

    private int getPlayerLevel() {
        int xp = Math.max(0, getTotalXP());
        int level = 1;
        for (int i = 1; i < RANK_XP_THRESHOLDS.length; i++) {
            if (xp >= RANK_XP_THRESHOLDS[i]) level = i + 1;
            else break;
        }
        return level;
    }

    private int getRankLevelForXP(int xp) {
        int level = 1;
        for (int i = 1; i < RANK_XP_THRESHOLDS.length; i++) {
            if (xp >= RANK_XP_THRESHOLDS[i]) level = i + 1;
            else break;
        }
        return level;
    }

    private int getXPRequiredForCurrentRank() {
        int level = getPlayerLevel();
        return RANK_XP_THRESHOLDS[level - 1];
    }

    private int getXPRequiredForNextRank() {
        int level = getPlayerLevel();
        return level >= 10 ? 0 : RANK_XP_THRESHOLDS[level] - RANK_XP_THRESHOLDS[level - 1];
    }

    private int getXPProgressInCurrentRank() {
        return Math.max(0, getTotalXP() - getXPRequiredForCurrentRank());
    }

    private int getXPRemainingForNextRank() {
        int level = getPlayerLevel();
        return level >= 10 ? 0 : Math.max(0, RANK_XP_THRESHOLDS[level] - getTotalXP());
    }

    private void addXP(int points) {

        String prefsName = getAccountXPPreferencesName();

        if (prefsName == null || points <= 0) {
            return;
        }

        int oldLevel = getPlayerLevel();
        int newXP = getTotalXP() + points;
        int newLevel = getRankLevelForXP(newXP);

        getSharedPreferences(
                prefsName, MODE_PRIVATE
        ).edit()
                .putInt(XP_KEY, newXP)
                .apply();

        saveXPToSupabase(newXP);
        runOnUiThread(() -> { playUiSound(ToneGenerator.TONE_PROP_BEEP2); showXpGainAnimation(points); });

        // Claim each reached rank reward only once for this account.
        if (newLevel > oldLevel) {
            SharedPreferences rewardPrefs = getSharedPreferences(
                    "ExamifyRankRewards_" + currentUserId,
                    MODE_PRIVATE
            );
            int claimedLevel = rewardPrefs.getInt("claimed_level", 1);

            if (newLevel > claimedLevel) {
                rewardPrefs.edit()
                        .putInt("claimed_level", newLevel)
                        .apply();

                runOnUiThread(() -> { playRankUpSound(); showRankRewardDialog(newLevel); });
            }
        }
    }

    private void showXpGainAnimation(int points) {
        if (isFinishing() || isDestroyed() || points <= 0) return;
        android.view.View decor = getWindow().getDecorView();
        if (!(decor instanceof android.view.ViewGroup)) return;

        TextView popup = new TextView(this);
        popup.setText("+" + points + " XP  ✦");
        popup.setTextColor(COLOR_GOLD);
        popup.setTextSize(19);
        popup.setTypeface(null, Typeface.BOLD);
        popup.setGravity(Gravity.CENTER);
        popup.setShadowLayer(12f, 0f, 2f, Color.BLACK);
        popup.setPadding(18, 10, 18, 10);
        popup.setBackground(createRoundedBackground(
                darkMode ? Color.rgb(30, 41, 59) : Color.WHITE,
                COLOR_GOLD, 22));

        android.widget.FrameLayout.LayoutParams params =
                new android.widget.FrameLayout.LayoutParams(
                        -2, -2, Gravity.TOP | Gravity.CENTER_HORIZONTAL);
        params.topMargin = (int) (105 * getResources().getDisplayMetrics().density);
        android.view.ViewGroup root = (android.view.ViewGroup) decor;
        root.addView(popup, params);
        popup.setAlpha(0f);
        popup.setScaleX(0.75f);
        popup.setScaleY(0.75f);
        popup.setTranslationY(18f);
        popup.animate().alpha(1f).scaleX(1f).scaleY(1f).translationY(0f)
                .setDuration(260)
                .withEndAction(() -> popup.animate().alpha(0f)
                        .translationY(-55f).setStartDelay(650)
                        .setDuration(420)
                        .withEndAction(() -> root.removeView(popup)).start())
                .start();
    }

    private void animateEntrance(View view, long delay) {
        if (view == null) return;
        view.setAlpha(0f); view.setTranslationY(sidebarDp(14));
        view.animate().alpha(1f).translationY(0f).setStartDelay(delay).setDuration(360)
                .setInterpolator(new android.view.animation.DecelerateInterpolator()).start();
    }

    private void showCriticalAnswerAnimation() {
        if (isFinishing() || isDestroyed()) return;
        android.view.View decor = getWindow().getDecorView();
        if (!(decor instanceof android.view.ViewGroup)) return;
        android.widget.FrameLayout overlay = new android.widget.FrameLayout(this);
        TextView burst = new TextView(this);
        burst.setText(arabicMode ? "🔥 إجابات متتالية!" : "🔥 CRITICAL STREAK!");
        burst.setTextColor(Color.WHITE); burst.setTextSize(20);
        burst.setTypeface(null, Typeface.BOLD); burst.setGravity(Gravity.CENTER);
        burst.setPadding(sidebarDp(18), sidebarDp(12), sidebarDp(18), sidebarDp(12));
        burst.setBackground(createRoundedBackground(COLOR_SUCCESS, COLOR_SUCCESS, 24));
        overlay.addView(burst, new android.widget.FrameLayout.LayoutParams(-2, -2, Gravity.CENTER));
        android.view.ViewGroup root = (android.view.ViewGroup) decor;
        root.addView(overlay, new android.view.ViewGroup.LayoutParams(-1, -1));
        burst.setScaleX(.55f); burst.setScaleY(.55f); burst.setAlpha(0f);
        burst.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(260)
                .setInterpolator(new android.view.animation.OvershootInterpolator())
                .withEndAction(() -> burst.animate().alpha(0f).scaleX(1.15f).scaleY(1.15f)
                        .setStartDelay(650).setDuration(300)
                        .withEndAction(() -> root.removeView(overlay)).start()).start();
    }

    private void showTreasureChestRewardDialog(int points, String message) {
        if (isFinishing() || isDestroyed()) return;
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL); box.setGravity(Gravity.CENTER);
        box.setPadding(sidebarDp(24), sidebarDp(22), sidebarDp(24), sidebarDp(18));
        box.setBackground(createRoundedBackground(cardColor,
                darkMode ? Color.rgb(71,85,105) : Color.rgb(226,232,240), 22));
        TextView chest = new TextView(this);
        chest.setText("🎁"); chest.setTextSize(58); chest.setGravity(Gravity.CENTER);
        box.addView(chest);
        TextView heading = new TextView(this);
        heading.setText(arabicMode ? "تم فتح صندوق المكافأة!" : "TREASURE UNLOCKED!");
        heading.setTextColor(COLOR_GOLD); heading.setTextSize(19);
        heading.setTypeface(null, Typeface.BOLD); heading.setGravity(Gravity.CENTER);
        heading.setPadding(0, sidebarDp(10), 0, sidebarDp(7)); box.addView(heading);
        TextView detail = new TextView(this);
        detail.setText(message + "\n+" + points + " XP"); detail.setTextColor(textColor);
        detail.setTextSize(16); detail.setGravity(Gravity.CENTER); box.addView(detail);
        AlertDialog dialog = new AlertDialog.Builder(this).setView(box)
                .setPositiveButton(tr("Awesome!"), null).create();
        dialog.setOnShowListener(d -> {
            chest.setScaleX(.35f); chest.setScaleY(.35f);
            chest.animate().scaleX(1.12f).scaleY(1.12f).setDuration(420)
                    .setInterpolator(new android.view.animation.OvershootInterpolator())
                    .withEndAction(() -> chest.animate().scaleX(1f).scaleY(1f).setDuration(180).start()).start();
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setTextColor(COLOR_INDIGO);
        });
        dialog.show();
    }

    private void showRankShowcaseDialog() {
        if (isFinishing() || isDestroyed()) return;
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL); box.setGravity(Gravity.CENTER);
        box.setPadding(sidebarDp(22), sidebarDp(20), sidebarDp(22), sidebarDp(16));
        box.setBackground(createRoundedBackground(cardColor,
                darkMode ? Color.rgb(71,85,105) : Color.rgb(226,232,240), 22));
        ImageView avatar = new ImageView(this);
        avatar.setImageResource(getRankAvatarResource());
        styleRankAvatar(avatar);
        box.addView(avatar, new LinearLayout.LayoutParams(sidebarDp(150), sidebarDp(150)));
        TextView name = new TextView(this);
        name.setText(tr(getRankName())); name.setTextColor(textColor); name.setTextSize(22);
        name.setTypeface(null, Typeface.BOLD); name.setGravity(Gravity.CENTER);
        name.setPadding(0, sidebarDp(10), 0, sidebarDp(5)); box.addView(name);
        TextView stats = new TextView(this);
        stats.setText(tr("LEVEL") + " " + getPlayerLevel() + "  •  " + getTotalXP() + " XP");
        stats.setTextColor(COLOR_GOLD); stats.setTextSize(15); stats.setGravity(Gravity.CENTER);
        box.addView(stats);
        AlertDialog dialog = new AlertDialog.Builder(this).setView(box)
                .setPositiveButton(tr("Close"), null).create();
        dialog.setOnShowListener(d -> {
            avatar.setScaleX(.7f); avatar.setScaleY(.7f);
            avatar.animate().scaleX(1f).scaleY(1f).setDuration(500)
                    .setInterpolator(new android.view.animation.OvershootInterpolator()).start();
        });
        dialog.show();
    }

    private void addDailyLoginRewardCard(LinearLayout parent) {
        if (currentUserId == null || currentUserId.isEmpty()) return;
        SharedPreferences prefs = getSharedPreferences("ExamifyDailyLogin_" + currentUserId, MODE_PRIVATE);
        String today = getDailyQuestDateKey();
        boolean claimed = today.equals(prefs.getString("claimed_date", ""));
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.HORIZONTAL); card.setGravity(Gravity.CENTER_VERTICAL);
        card.setPadding(sidebarDp(15), sidebarDp(13), sidebarDp(15), sidebarDp(13));
        card.setBackground(createRoundedBackground(cardColor,
                darkMode ? Color.rgb(71,85,105) : Color.rgb(226,232,240), 17));
        TextView icon = new TextView(this); icon.setText("🎁"); icon.setTextSize(27); card.addView(icon);
        LinearLayout words = new LinearLayout(this);
        words.setOrientation(LinearLayout.VERTICAL); words.setPadding(sidebarDp(12), 0, sidebarDp(8), 0);
        TextView title = new TextView(this); title.setText(tr("Daily Login Reward"));
        title.setTextColor(textColor); title.setTextSize(14); title.setTypeface(null, Typeface.BOLD); words.addView(title);
        TextView subtitle = new TextView(this);
        subtitle.setText(claimed ? tr("Reward claimed") : tr("Claim your daily 5 XP"));
        subtitle.setTextColor(secondaryTextColor); subtitle.setTextSize(11); words.addView(subtitle);
        card.addView(words, new LinearLayout.LayoutParams(0, -2, 1));
        TextView claim = createPrimaryButton(claimed ? tr("Claimed") : tr("Claim"));
        claim.setEnabled(!claimed); claim.setAlpha(claimed ? .55f : 1f);
        claim.setOnClickListener(v -> {
            if (today.equals(prefs.getString("claimed_date", ""))) return;
            prefs.edit().putString("claimed_date", today).apply();
            addXP(5); showTreasureChestRewardDialog(5, tr("Daily Login Reward"));
            renderSelectedPage();
        });
        card.addView(claim, new LinearLayout.LayoutParams(sidebarDp(94), -2));
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, -2);
        params.setMargins(0, 0, 0, sidebarDp(14)); parent.addView(card, params);
    }

    private String getRankRewardName(int level) {
        switch (level) {
            case 2: return tr("Apprentice Avatar");
            case 3: return tr("Scholar Avatar");
            case 4: return tr("Expert Avatar");
            case 5: return tr("Master Avatar");
            case 6: return tr("Grand Master Avatar");
            case 7: return tr("Legend Avatar");
            case 8: return tr("Mythic Avatar");
            case 9: return tr("Mythic Champion Avatar");
            case 10: return tr("Mythic Legend Avatar");
            default: return tr("Rookie Avatar");
        }
    }

    private void showRankRewardDialog(int level) {
        if (isFinishing() || isDestroyed()) return;

        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER);
        box.setPadding(28, 26, 28, 24);
        box.setBackground(createRoundedBackground(
                cardColor,
                darkMode ? Color.rgb(71, 85, 105) : Color.rgb(226, 232, 240),
                24
        ));

        TextView celebration = new TextView(this);
        celebration.setText("🏆  ✨  🎁");
        celebration.setTextSize(34);
        celebration.setGravity(Gravity.CENTER);
        box.addView(celebration);

        ImageView badge = new ImageView(this);
        badge.setImageResource(getRankAvatarResource());
        styleRankAvatar(badge);
        LinearLayout.LayoutParams badgeParams =
                new LinearLayout.LayoutParams(132, 132);
        badgeParams.setMargins(0, 14, 0, 10);
        box.addView(badge, badgeParams);

        TextView heading = new TextView(this);
        heading.setText(tr("RANK UNLOCKED!"));
        heading.setTextColor(COLOR_GOLD);
        heading.setTextSize(23);
        heading.setTypeface(null, Typeface.BOLD);
        heading.setGravity(Gravity.CENTER);
        box.addView(heading);

        TextView rank = new TextView(this);
        rank.setText(tr(getRankName()) + "  •  " + tr("LEVEL") + " " + level);
        rank.setTextColor(textColor);
        rank.setTextSize(18);
        rank.setTypeface(null, Typeface.BOLD);
        rank.setGravity(Gravity.CENTER);
        rank.setPadding(0, 9, 0, 5);
        box.addView(rank);

        TextView reward = new TextView(this);
        reward.setText("🎁  " + tr("Rank Reward") + "\n" + getRankRewardName(level));
        reward.setTextColor(textColor);
        reward.setTextSize(15);
        reward.setGravity(Gravity.CENTER);
        reward.setPadding(0, 8, 0, 8);
        box.addView(reward);

        TextView description = new TextView(this);
        description.setText(tr("Your new player avatar is now active across your profile and dashboard."));
        description.setTextColor(secondaryTextColor);
        description.setTextSize(13);
        description.setGravity(Gravity.CENTER);
        description.setPadding(0, 4, 0, 16);
        box.addView(description);

        AlertDialog rewardDialog = new AlertDialog.Builder(this)
                .setView(box)
                .setPositiveButton(tr("Awesome!"), (dialog, which) -> dialog.dismiss())
                .create();

        rewardDialog.setOnShowListener(dialog -> {
            badge.setScaleX(0.45f);
            badge.setScaleY(0.45f);
            badge.setAlpha(0f);
            badge.animate()
                    .scaleX(1f).scaleY(1f).alpha(1f)
                    .setDuration(650)
                    .setInterpolator(new android.view.animation.OvershootInterpolator())
                    .start();

            heading.setScaleX(0.85f);
            heading.setScaleY(0.85f);
            heading.animate()
                    .scaleX(1f).scaleY(1f)
                    .setStartDelay(180)
                    .setDuration(420)
                    .start();

            celebration.setRotation(-8f);
            celebration.animate().rotation(8f).setDuration(420)
                    .withEndAction(() -> celebration.animate().rotation(-5f)
                            .setDuration(420).withEndAction(() ->
                                    celebration.animate().rotation(0f)
                                            .setDuration(260).start()).start())
                    .start();
            badge.setElevation(14f);

            rewardDialog.getButton(AlertDialog.BUTTON_POSITIVE)
                    .setTextColor(COLOR_INDIGO);
            rewardDialog.getButton(AlertDialog.BUTTON_POSITIVE)
                    .setTypeface(null, Typeface.BOLD);
        });

        rewardDialog.show();
        rewardDialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
    }

    private String getRankName() {
        switch (getPlayerLevel()) {
            case 1: return "Rookie";
            case 2: return "Apprentice";
            case 3: return "Scholar";
            case 4: return "Expert";
            case 5: return "Master";
            case 6: return "Grand Master";
            case 7: return "Legend";
            case 8: return "Mythic";
            case 9: return "Mythic Champion";
            default: return "Mythic Legend";
        }
    }

    // Each rank avatar is framed as the player's in-game identity, not a plain badge.
    private int getRankAvatarResource() {
        switch (getPlayerLevel()) {
            case 1: return R.drawable.rank_rookie;
            case 2: return R.drawable.rank_bronze;
            case 3: return R.drawable.rank_silver;
            case 4: return R.drawable.rank_gold;
            case 5: return R.drawable.rank_platinum;
            case 6: return R.drawable.rank_diamond;
            case 7: return R.drawable.rank_master;
            case 8: return R.drawable.rank_grandmaster;
            case 9: return R.drawable.rank_legendary;
            default: return R.drawable.rank_mythic;
        }
    }

    private void styleRankAvatar(ImageView avatar) {
        if (avatar == null) return;
        GradientDrawable frame = new GradientDrawable();
        frame.setShape(GradientDrawable.OVAL);
        frame.setColor(Color.TRANSPARENT);
        frame.setStroke(sidebarDp(2), COLOR_GOLD);
        avatar.setBackground(frame);
        avatar.setPadding(sidebarDp(4), sidebarDp(4), sidebarDp(4), sidebarDp(4));
        avatar.setScaleType(ImageView.ScaleType.FIT_CENTER);
        avatar.setContentDescription(tr("Player Avatar"));
        avatar.setElevation(sidebarDp(5));
    }

    // ================= TRANSLATIONS =================

    private String tr(String text) {

        boolean isArabic = getSharedPreferences(
                SETTINGS_PREFS, MODE_PRIVATE
        ).getBoolean("arabic_mode", true);

        if (!isArabic) return text;

        switch (text) {
            case "⚔️ YOUR LEARNING JOURNEY":
                return "⚔️ رحلتك التعليمية";
            case "Learn. Challenge. Level Up.":
                return "تعلم. تحدَّ نفسك. ارتقِ بمستواك.";
            case "📚 Your Learning":
                return "📚 رحلتك التعليمية";
            case "📈 Performance Overview":
                return "📈 نظرة عامة على الأداء";
            case "Your overall accuracy":
                return "دقتك الإجمالية";
            case "total questions":
                return "سؤالاً إجمالياً";
            case "🕒 Recent Activity":
                return "🕒 النشاط الأخير";
            case "My Results":
                return "نتائجي";
            case "👤 My Profile":
                return "👤 ملفي الشخصي";

            case "🎵 Sound & Music": return "🎵 الصوت والموسيقى";
            case "Fantasy ambient music and subtle game sound effects.":
                return "موسيقى خيالية هادئة ومؤثرات صوتية خفيفة للألعاب.";
            case "Background music": return "موسيقى الخلفية";
            case "Music volume": return "مستوى صوت الموسيقى";
            case "Play ambient music in the background while using the app.":
                return "شغّل الموسيقى الهادئة في الخلفية أثناء استخدام التطبيق.";
            case "Game sound effects": return "المؤثرات الصوتية";
            case "Dashboard":
    return "لوحة التحكم";

case "Create Quiz":
    return "إنشاء اختبار";

case "Your Learning":
    return "تعلّمك";

            case "📉 Quiz score trend":
                return "📉 منحنى درجات الاختبارات";
            case "Your last 7 quiz results":
                return "نتائج آخر 7 اختبارات";
            case "Score":
                return "الدرجة";
            case "Not enough data to show a trend yet.":
                return "لا توجد بيانات كافية لعرض المنحنى بعد.";
            case "📈 Performance comparison":
                return "📈 مقارنة الأداء";
            case "Overall average":
                return "المتوسط العام";
            case "Last quizzes average":
                return "متوسط آخر الاختبارات";
            case "Previous quizzes average":
                return "متوسط الاختبارات السابقة";
            case "Complete at least two quizzes to compare performance.":
                return "أكمل اختبارين على الأقل لمقارنة الأداء.";
            case "percentage points":
                return "نقطة مئوية";
            case "Improving":
                return "تحسن";
            case "Stable performance":
                return "أداء ثابت";
            case "Earn XP by unlocking badges":
                return "اكسب نقاط XP بفتح الشارات";
            case "Great Job!":
                return "أحسنت!";

            case "You answered all questions correctly!":
                return "أجبت عن جميع الأسئلة بشكل صحيح!";

            case "OK":
                return "حسناً";

            case "Correct answer:":
            case "Correct answer: ":
                return "الإجابة الصحيحة: ";

            case "Your answer is correct.":
                return "إجابتك صحيحة.";

            case "Incorrect — correct answer:":
                return "إجابة غير صحيحة — الإجابة الصحيحة:";

            case "Exit quiz?":
                return "الخروج من الاختبار؟";

            case "Your progress in this quiz will be lost.":
                return "سيتم فقدان تقدمك الحالي في هذا الاختبار.";

            case "Exit Quiz":
                return "الخروج من الاختبار";

            case "Not available":
                return "غير متاحة";

            case "Review Mistakes":
            case "Review mistakes":
                return "مراجعة الأخطاء";

            case "Review answers":
                return "مراجعة الإجابات";

            case "Close":
                return "إغلاق";

            case "Finish Quiz":
                return "إنهاء الاختبار";

            case "Your Score":
                return "نتيجتك";

            case "Quiz History":
                return "سجل الاختبارات";

            case "Profile":
            case "My Profile":
                return "الملف الشخصي";

            case "Settings":
                return "الإعدادات";

            case "Home":
                return "الرئيسية";

            case "Language":
                return "اللغة";

            case "Arabic":
                return "العربية";

            case "English":
                return "الإنجليزية";

            case "Turn Learning into Testing.":
                return "تعلم. تحدَّ نفسك. ارتقِ بمستواك.";

            case "Preparing your learning space...":
                return "جارٍ تجهيز مساحة التعلم...";

            case "Welcome Back!":
                return "أهلاً بعودتك!";

            case "Ready to test your knowledge?":
                return "هل أنت مستعد لاختبار معرفتك؟";
                        case "Create Your Quiz":
                return "أنشئ اختبارك";

            case "Choose Your Material":
                return "اختر مصدر الأسئلة";
            case "📚 Create Your Quiz":
                return "📚 أنشئ اختبارك";

            case "📄 Quiz from PDF":
                return "📄 اختبار من PDF";

            case "Upload a PDF and generate an AI quiz.":
                return "ارفع ملف PDF وأنشئ اختباراً بالذكاء الاصطناعي.";

            case "✍️ Quiz from Text":
                return "✍️ اختبار من نص";

            case "Enter your text and create questions.":
                return "أدخل النص وأنشئ الأسئلة.";

            case "📊 Your Learning":
                return "📊 إنجازاتك التعليمية";

            case "📈 My Results":
                return "📈 نتائجي";

            case "Track your quiz scores and progress.":
                return "تابع درجات اختباراتك وتقدمك.";

            case "📜 Quiz History":
                return "📜 سجل الاختبارات";

            case "Review your previous quizzes.":
                return "راجع اختباراتك السابقة.";

            case "👤 Account":
                return "👤 الحساب";

            case "Manage your personal information.":
                return "إدارة معلوماتك الشخصية.";

            case "⚙️ App Settings":
                return "⚙️ إعدادات التطبيق";

            case "🌙 Theme":
                return "🌙 المظهر";

            case "Switch between dark and light mode.":
                return "التبديل بين الوضع الداكن والفاتح.";

            case "🌐 Language":
                return "🌐 اللغة";

            case "Switch between Arabic and English":
                return "التبديل بين العربية والإنجليزية.";

            case "Examify AI • Learn Smarter":
                return "EXAMIFY AI • تعلم بذكاء";

            case "✨ Learning Dashboard":
                return "✨ لوحة المغامرة التعليمية";

            case "No activity yet":
                return "لا يوجد نشاط حتى الآن";

            case "Quizzes":
                return "الاختبارات";

            case "Accuracy":
                return "الدقة";

            case "Best score":
                return "أفضل نتيجة";

            case "Latest activity: ":
                return "آخر نشاط: ";

            case "Reading PDF...":
                return "جارٍ قراءة ملف PDF...";

            case "Could not read PDF text":
                return "تعذرت قراءة نص ملف PDF";

            case "This PDF may be scanned or contain no selectable text. Please try another PDF.":
                return "قد يكون الملف ممسوحاً ضوئياً أو لا يحتوي على نص قابل للتحديد. جرّب ملفاً آخر.";

            case "PDF text extracted. Creating your quiz...":
                return "تم استخراج النص. جارٍ إنشاء الاختبار...";

            case "PDF reading failed":
                return "فشلت قراءة ملف PDF";

            case "Could not extract text from this PDF: ":
                return "تعذر استخراج النص من هذا الملف: ";

            case "Enter your study text here...":
                return "أدخل نصك الدراسي هنا...";

            case "Create Quiz from Text":
                return "إنشاء اختبار من النص";

            case "Generate Quiz":
                return "إنشاء الاختبار";

            case "Please enter at least 80 characters.":
                return "يرجى إدخال 80 حرفاً على الأقل.";

            case "Cancel":
                return "إلغاء";

            case "Generating your quiz...":
                return "جارٍ إنشاء الاختبار...";

            case "Connection failed: ":
                return "فشل الاتصال: ";

            case "No questions available.":
                return "لا توجد أسئلة متاحة.";

            case "This question is invalid. Skipping it.":
                return "هذا السؤال غير صالح، سيتم تخطيه.";

            case "Unable to save this answer. Please try again.":
                return "تعذر حفظ هذه الإجابة. حاول مرة أخرى.";

            case "Question":
                return "السؤال";

            case "Next Question":
                return "السؤال التالي";

            case "Please select an answer.":
                return "يرجى اختيار إجابة.";

            case "Quiz Completed!":
                return "اكتمل الاختبار!";

            case "Your score: ":
                return "نتيجتك: ";

            case "Finish":
                return "إنهاء";

            case "No quizzes yet.":
                return "لا توجد اختبارات بعد.";

            case "Quiz":
                return "اختبار";

            case "Quiz Details":
                return "تفاصيل الاختبار";

            case "No review data available.":
                return "لا توجد بيانات للمراجعة.";

            case "Quiz Review":
                return "مراجعة الاختبار";

            case "Please sign in first.":
                return "يرجى تسجيل الدخول أولاً.";

            case "Full Name":
                return "الاسم الكامل";

            case "About Me":
                return "نبذة عني";

            case "Email Address":
                return "البريد الإلكتروني";

            case "Personal Information":
                return "المعلومات الشخصية";

            case "Account Information":
                return "معلومات الحساب";

            case "Created at: ":
                return "تاريخ الإنشاء: ";

            case "Updated at: ":
                return "تاريخ التحديث: ";

            case "Save Changes":
                return "حفظ التغييرات";

            case "Profile updated successfully":
                return "تم تحديث الملف الشخصي بنجاح";

            case "Profile Error":
                return "خطأ في الملف الشخصي";

            case "Unknown error":
                return "خطأ غير معروف";

            case "XP remaining for next rank":
                return "XP المتبقية للرتبة التالية";

            case "Progress to next rank":
                return "التقدم نحو الرتبة التالية";

            case "Maximum rank achieved":
                return "تم بلوغ أعلى رتبة";

            case "You reached the highest rank":
                return "لقد وصلت إلى أعلى رتبة";
            case "Navigation":
                return "التنقل";
            case "Preferences":
                return "التفضيلات";
            case "Rookie":
                return "المبتدئ";
            case "Apprentice":
                return "المتدرّب";
            case "Scholar":
                return "العالِم";
            case "Expert":
                return "الخبير";
            case "Master":
                return "الماستر";
            case "Grand Master":
                return "المعلّم الأكبر";
            case "Legend":
                return "الأسطورة";
            case "Mythic":
                return "الميثيك";
            case "Mythic Champion":
                return "البطل الميثيكي";
            case "Mythic Legend":
                return "الأسطورة الميثيكية";
            case "Player Avatar":
                return "أفتار اللاعب";
            case "AI Study Assistant":
                return "المساعد الدراسي الذكي";
            case "Ask questions, request explanations, or get help understanding a topic.":
                return "اسأل عن أي موضوع، واطلب شرحاً أو مساعدة في فهم الدروس.";
            case "Hello! I can explain lessons, clarify difficult questions, and help you study.":
                return "مرحباً! يمكنني شرح الدروس وتوضيح الأسئلة الصعبة ومساعدتك في المذاكرة.";
            case "Type your study question...":
                return "اكتب سؤالك الدراسي...";
            case "Send":
                return "إرسال";
            case "Thinking...":
                return "جارٍ التفكير...";
            case "Connection failed. Please try again.":
                return "فشل الاتصال. حاول مرة أخرى.";
            case "No response received.":
                return "لم يتم استلام رد.";
            case "Unable to read the assistant response.":
                return "تعذرت قراءة رد المساعد.";
            case "Unable to send your question.":
                return "تعذر إرسال سؤالك.";
            case "RANK UNLOCKED!":
                return "تم فتح رتبة جديدة!";
            case "Rank Reward":
                return "مكافأة الرتبة";
            case "Your new player avatar is now active across your profile and dashboard.":
                return "أصبح أفتارك الجديد مفعّلاً في الملف الشخصي ولوحة التحكم.";
            case "Awesome!":
                return "رائع!";
            case "Apprentice Avatar":
                return "أفتار المتدرّب";
            case "Scholar Avatar":
                return "أفتار العالِم";
            case "Expert Avatar":
                return "أفتار الخبير";
            case "Master Avatar":
                return "أفتار الماستر";
            case "Grand Master Avatar":
                return "أفتار المعلّم الأكبر";
            case "Legend Avatar":
                return "أفتار الأسطورة";
            case "Mythic Avatar":
                return "أفتار الميثيك";
            case "Mythic Champion Avatar":
                return "أفتار البطل الميثيكي";
            case "Mythic Legend Avatar":
                return "أفتار الأسطورة الميثيكية";
            case "Rookie Avatar":
                return "أفتار المبتدئ";
            case "LEVEL":
                return "المستوى";
            case "Rank Progress":
                return "التقدم في الرتبة";
            case "XP to next rank":
                return "XP للرتبة التالية";
            case "MAX RANK":
                return "أعلى رتبة";

            case "Your Smart Learning Companion":
                return "رفيقك الذكي للتعلم والتحدي";

            case "Your learning at a glance":
                return "ملخص رحلتك التعليمية";

            case "📊 Recent performance":
                return "📊 أداؤك الأخير";

            case "Complete your first quiz to see your progress here.":
                return "أكمل اختبارك الأول لعرض تقدمك هنا.";

            case "🏅 Achievements":
                return "🏅 الإنجازات";
            case "First Steps":
                return "البداية الأولى";
            case "Consistent Learner":
                return "متعلم مثابر";
            case "Dedicated Scholar":
                return "طالب مجتهد";
            case "Sharp Shooter":
                return "دقة التصويب";
            case "Perfect Run":
                return "النتيجة المثالية";
            case "Rising Hero":
                return "البطل الصاعد";
            case "Complete your first quiz":
                return "أكمل اختبارك الأول";
            case "Complete 5 quizzes":
                return "أكمل 5 اختبارات";
            case "Complete 10 quizzes":
                return "أكمل 10 اختبارات";
            case "Reach 80% overall accuracy":
                return "حقق دقة إجمالية تبلغ 80%";
            case "Get a 100% quiz score":
                return "احصل على نتيجة 100% في اختبار";
            case "Earn 100 XP":
                return "اجمع 100 XP";
            case "Unlocked":
                return "مفتوح";
            case "achievements unlocked":
                return "إنجازات مفتوحة";
            case "On Fire":
                return "على أوج الحماس";
            case "Study for 3 consecutive days":
                return "تعلّم لمدة 3 أيام متتالية";
            case "🔥 Learning Streak":
                return "🔥 سلسلة التعلم";
            case "Current streak":
                return "السلسلة الحالية";
            case "Best streak":
                return "أفضل سلسلة";
            case "days":
                return "أيام";
            case "Keep learning today to maintain your streak!":
                return "واصل التعلم اليوم للحفاظ على سلسلتك!";
            case "Complete a quiz to start your streak.":
                return "أكمل اختباراً لبدء سلسلة التعلم.";
            case "⚔️ Daily Quest":
                return "⚔️ تحدي اليوم";
            case "Complete 1 quiz today":
                return "أكمل اختباراً واحداً اليوم";
            case "Claim 15 XP":
                return "استلم 15 XP";
            case "Quest completed!":
                return "اكتمل التحدي!";
            case "Reward claimed":
                return "تم استلام المكافأة";
            case "Complete a quiz to unlock your reward.":
                return "أكمل اختباراً لفتح مكافأتك.";
            case "Daily Login Reward":
                return "مكافأة تسجيل الدخول اليومية";
            case "Claim your daily 5 XP":
                return "استلم مكافأتك اليومية: 5 XP";
            case "Daily Quest Complete!":
                return "اكتمل تحدي اليوم!";
            case "Claim":
                return "استلام";
            case "Claimed":
                return "تم الاستلام";

            case "Learning tools":
                return "أدوات التعلم";

            case "Total XP":
                return "إجمالي XP";

            case "Performance summary":
                return "ملخص الأداء";

            case "Overall accuracy":
                return "الدقة الإجمالية";

            case "Complete a quiz to calculate your accuracy.":
                return "أكمل اختباراً لحساب دقتك.";

            case "correct answers":
                return "إجابات صحيحة";

            case "Progress comparison":
                return "مقارنة التقدم";

            case "Your results will appear here after your first quiz.":
                return "ستظهر نتائجك هنا بعد إكمال أول اختبار.";

            case "Recent average":
                return "متوسط النتائج الأخيرة";

            case "Improvement":
                return "تحسن";

            case "Needs focus":
                return "يحتاج إلى تركيز";

            case "No change":
                return "لا يوجد تغيير";

            case "Compared with previous quizzes":
                return "مقارنة بالاختبارات السابقة";

            case "Complete at least six quizzes to compare recent and previous performance.":
                return "أكمل ستة اختبارات على الأقل لمقارنة أدائك الأخير بالسابق.";

            case "All":
                return "الكل";

            case "Strong":
                return "ممتاز";

            case "Practice":
                return "تدريب";

            case "Needs review":
                return "يحتاج مراجعة";

            case "of":
                return "من";

            case "quizzes":
                return "اختبارات";

            case "No quizzes match this filter.":
                return "لا توجد اختبارات تطابق هذا التصنيف.";

            case "Strong result":
                return "نتيجة ممتازة";

            case "Keep practicing":
                return "واصل التدريب";

            case "Tap to review answers":
                return "اضغط لمراجعة الإجابات";

            case "Light Mode":
                return "الوضع الفاتح";

            case "Dark Mode":
                return "الوضع الداكن";

            default:
                return text;
        }
    }

    // ================= ACTIVITY START =================

    @Override
protected void onCreate(Bundle savedInstanceState) {
    super.onCreate(savedInstanceState);

    if (savedInstanceState != null) {
        selectedPage = savedInstanceState.getInt("selected_page", 0);
    }

    loadAppSettings();
    initializeAssistantTts();
    loadCurrentUserId();
    showSplashScreen();
}

@Override
protected void onResume() {
    super.onResume();
    if (homeScreenReady) startAmbientMusic();
}

@Override
protected void onPause() {
    stopAmbientMusic();
    super.onPause();
}

@Override
protected void onDestroy() {
    homeScreenReady = false;
    stopAmbientMusic();
    if (speechRecognizer != null) { speechRecognizer.cancel(); speechRecognizer.destroy(); speechRecognizer = null; }
    if (assistantTts != null) { assistantTts.stop(); assistantTts.shutdown(); assistantTts = null; }
    releaseSoundGenerator();
    super.onDestroy();
}

@Override
protected void onSaveInstanceState(Bundle outState) {
    super.onSaveInstanceState(outState);

    outState.putInt("selected_page", selectedPage);
}

@Override
public void onBackPressed() {

    // Prevent accidental loss of answers while a quiz is in progress.
    if (currentQuestions != null
            && selectedAnswers != null
            && currentQuestionIndex < currentQuestions.length()) {

        new AlertDialog.Builder(this)
                .setTitle(tr("Exit quiz?"))
                .setMessage(tr("Your progress in this quiz will be lost."))
                .setNegativeButton(tr("Cancel"), null)
                .setPositiveButton(tr("Exit Quiz"), (dialog, which) -> {
                    currentQuestions = null;
                    selectedAnswers = null;
                    quizReview = new JSONArray();
                    currentQuestionIndex = 0;
                    selectedPage = 0;
                    buildHomeScreen();
                })
                .show();
        return;
    }

    // Standalone screens (profile, results, history, review, settings)
    // should return to the main dashboard instead of closing the app.
    if (mainRoot != null && mainRoot.getParent() == null) {
        selectedPage = 0;
        buildHomeScreen();
        return;
    }

    if (selectedPage != 0 && pageContainer != null) {
        selectedPage = 0;
        renderSelectedPage();
        return;
    }

    super.onBackPressed();
}

    private void loadCurrentUserId() {

    SharedPreferences sessionPrefs =
            getSharedPreferences(SESSION_PREFS, MODE_PRIVATE);
    currentUserId = sessionPrefs.getString("user_id", "");

    String token = getAccessToken();

    if (token == null || token.isEmpty()) {
        currentUserId = "";
        return;
    }

    Request request = new Request.Builder()
            .url(AUTH_USER_URL)
            .addHeader("apikey", SUPABASE_KEY)
            .addHeader("Authorization", "Bearer " + token)
            .get()
            .build();

    client.newCall(request).enqueue(new Callback() {

        @Override
        public void onFailure(Call call, IOException e) {
            e.printStackTrace();
        }

        @Override
        public void onResponse(
                Call call,
                Response response
        ) throws IOException {

            String responseText =
                    response.body() != null
                            ? response.body().string()
                            : "";

            response.close();

            if (!response.isSuccessful()) {
                int statusCode = response.code();
                if (statusCode == 401 || statusCode == 403) {
                    refreshSession();
                }
                return;
            }

            try {
                JSONObject user =
                        new JSONObject(responseText);

           currentUserId =
        user.optString("id", "");

String authenticatedEmail = user.optString("email", "");
if (!authenticatedEmail.isEmpty()) {
    getSharedPreferences(SESSION_PREFS, MODE_PRIVATE)
            .edit()
            .putString("email", authenticatedEmail)
            .apply();
}

if (!currentUserId.isEmpty()) {
    getSharedPreferences(SESSION_PREFS, MODE_PRIVATE)
            .edit()
            .putString("user_id", currentUserId)
            .apply();
    loadXPFromSupabase();
}

            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    });
    }
    private void refreshSession() {
        SharedPreferences sessionPrefs =
                getSharedPreferences(SESSION_PREFS, MODE_PRIVATE);
        String refreshToken = sessionPrefs.getString("refresh_token", "");

        if (refreshToken == null || refreshToken.isEmpty()) {
            runOnUiThread(() -> {
                if (!isFinishing() && !isDestroyed()) logout();
            });
            return;
        }

        try {
            JSONObject payload = new JSONObject();
            payload.put("refresh_token", refreshToken);

            Request request = new Request.Builder()
                    .url(SUPABASE_URL + "/auth/v1/token?grant_type=refresh_token")
                    .addHeader("apikey", SUPABASE_KEY)
                    .addHeader("Content-Type", "application/json")
                    .post(RequestBody.create(payload.toString(), JSON_MEDIA_TYPE))
                    .build();

            client.newCall(request).enqueue(new Callback() {
                @Override
                public void onFailure(Call call, IOException error) {
                    runOnUiThread(() -> {
                        if (!isFinishing() && !isDestroyed()) {
                            Toast.makeText(NativeHomeActivity.this,
                                    tr("Could not refresh your session. Check your connection."),
                                    Toast.LENGTH_LONG).show();
                        }
                    });
                }

                @Override
                public void onResponse(Call call, Response response) throws IOException {
                    String raw = response.body() != null ? response.body().string() : "";
                    boolean success = response.isSuccessful();
                    response.close();

                    if (!refreshToken.equals(sessionPrefs.getString("refresh_token", ""))) {
                        return; // The user has logged out or changed accounts.
                    }

                    if (!success) {
                        runOnUiThread(() -> {
                            if (!isFinishing() && !isDestroyed()) logout();
                        });
                        return;
                    }

                    try {
                        JSONObject result = new JSONObject(raw);
                        String newAccessToken = result.optString("access_token", "");
                        String newRefreshToken = result.optString("refresh_token", refreshToken);
                        JSONObject authUser = result.optJSONObject("user");
                        String refreshedUserId = authUser == null
                                ? currentUserId : authUser.optString("id", currentUserId);

                        if (newAccessToken.isEmpty()) {
                            runOnUiThread(() -> {
                                if (!isFinishing() && !isDestroyed()) logout();
                            });
                            return;
                        }

                        sessionPrefs.edit()
                                .putString("access_token", newAccessToken)
                                .putString("refresh_token", newRefreshToken)
                                .putString("user_id", refreshedUserId)
                                .apply();

                        currentUserId = refreshedUserId;
                        if (!currentUserId.isEmpty()) {
                            loadXPFromSupabase();
                        }
                    } catch (Exception error) {
                        runOnUiThread(() -> {
                            if (!isFinishing() && !isDestroyed()) logout();
                        });
                    }
                }
            });
        } catch (Exception error) {
            runOnUiThread(() -> {
                if (!isFinishing() && !isDestroyed()) {
                    Toast.makeText(NativeHomeActivity.this,
                            tr("Could not refresh your session."),
                            Toast.LENGTH_LONG).show();
                }
            });
        }
    }

    private void loadXPFromSupabase() {

    String token = getAccessToken();
    String requestUserId = currentUserId;

    if (token.isEmpty() || requestUserId.isEmpty()) {
        return;
    }

    Request request = new Request.Builder()
            .url(PROFILES_URL + "?id=eq." + requestUserId
                    + "&select=total_xp")
            .addHeader("apikey", SUPABASE_KEY)
            .addHeader("Authorization", "Bearer " + token)
            .get()
            .build();

    client.newCall(request).enqueue(new Callback() {

        @Override
        public void onFailure(Call call, IOException e) {
            e.printStackTrace();
        }

        @Override
        public void onResponse(Call call, Response response)
                throws IOException {

            String result = response.body() != null
                    ? response.body().string()
                    : "";

            boolean success = response.isSuccessful();
            response.close();

            if (!success || !requestUserId.equals(currentUserId)) {
                return;
            }

            try {
                JSONArray profiles = new JSONArray(result);

                if (profiles.length() == 0) {
                    // Older accounts may not have a profile row yet.
                    // Preserve this account's locally saved XP and create
                    // its cloud profile through the upsert below.
                    String localPrefsName = getAccountXPPreferencesName();
                    int localXP = localPrefsName == null ? 0
                            : getSharedPreferences(localPrefsName, MODE_PRIVATE)
                                    .getInt(XP_KEY, 0);
                    saveXPToSupabase(localXP);
                    return;
                }

                int serverXP = profiles
                        .getJSONObject(0)
                        .optInt("total_xp", 0);

                String prefsName = getAccountXPPreferencesName();

                if (prefsName == null) {
                    return;
                }

                // XP is cumulative: keep the higher value if the user
                // earned points locally before the server response arrived.
                SharedPreferences xpPreferences =
                        getSharedPreferences(prefsName, MODE_PRIVATE);
                int localXP = xpPreferences.getInt(XP_KEY, 0);
                int mergedXP = Math.max(serverXP, localXP);

                xpPreferences.edit()
                        .putInt(XP_KEY, mergedXP)
                        .apply();

                // Also upsert the account email so older profiles created
                // by the XP system are completed without touching name or bio.
                saveXPToSupabase(mergedXP);

     runOnUiThread(() -> {
    if (!isFinishing() && !isDestroyed()) {
        updateThemeColors();

        // XP and rank data are used on Dashboard and Learning pages.
        // Refresh whichever page is currently visible after server sync.
        if (pageContainer != null) {
            renderSelectedPage();
        }
    }
});

            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    });
    }
    private void saveXPToSupabase(int xp) {

        if (currentUserId == null || currentUserId.isEmpty()) {
            return;
        }

        String token = getAccessToken();
        if (token == null || token.isEmpty()) {
            return;
        }

        try {
            JSONObject json = new JSONObject();
            // Include the auth user id so a missing profile is created.
            // on_conflict=id keeps this safe for profiles that already exist.
            json.put("id", currentUserId);
            json.put("total_xp", Math.max(0, xp));
            String accountEmail = getSharedPreferences(
                    SESSION_PREFS, MODE_PRIVATE
            ).getString("email", "");
            if (accountEmail != null && !accountEmail.trim().isEmpty()) {
                json.put("email", accountEmail.trim());
            }

            RequestBody body = RequestBody.create(
                    json.toString(),
                    JSON_MEDIA_TYPE
            );

            Request request = new Request.Builder()
                    .url(PROFILES_URL + "?on_conflict=id")
                    .addHeader("apikey", SUPABASE_KEY)
                    .addHeader("Authorization", "Bearer " + token)
                    .addHeader("Content-Type", "application/json")
                    .addHeader("Prefer", "resolution=merge-duplicates,return=minimal")
                    .post(body)
                    .build();

            client.newCall(request).enqueue(new Callback() {

                @Override
                public void onFailure(Call call, IOException e) {
                    e.printStackTrace();
                }

                @Override
                public void onResponse(Call call, Response response)
                        throws IOException {
                    if (!response.isSuccessful()) {
                        android.util.Log.e(
                                "ExamifyXP",
                                "Cloud XP sync failed: HTTP " + response.code()
                        );
                    }
                    response.close();
                }
            });

        } catch (Exception e) {
            android.util.Log.e("ExamifyXP", "Could not sync XP", e);
        }
    }

    // ================= SPLASH SCREEN =================

    private void showSplashScreen() {

        LinearLayout splash = new LinearLayout(this);
        splash.setOrientation(LinearLayout.VERTICAL);
        splash.setGravity(Gravity.CENTER);
        splash.setBackgroundColor(COLOR_NAVY);

        TextView logo = new TextView(this);
        logo.setText("⚔️");
        logo.setTextSize(65);
        logo.setGravity(Gravity.CENTER);

        TextView title = new TextView(this);
        title.setText("EXAMIFY AI");
        title.setTextSize(31);
        title.setTextColor(Color.WHITE);
        title.setTypeface(null, Typeface.BOLD);
        title.setGravity(Gravity.CENTER);
        title.setPadding(0, 15, 0, 8);

        TextView slogan = new TextView(this);
        slogan.setText(tr("Turn Learning into Testing."));
        slogan.setTextSize(15);
        slogan.setTextColor(Color.rgb(203, 213, 225));
        slogan.setGravity(Gravity.CENTER);

        TextView loading = new TextView(this);
        loading.setText(tr("Preparing your learning space..."));
        loading.setTextSize(13);
        loading.setTextColor(COLOR_GOLD);
        loading.setGravity(Gravity.CENTER);
        loading.setPadding(0, 35, 0, 0);

        splash.addView(logo);
        splash.addView(title);
        splash.addView(slogan);
        splash.addView(loading);

        setContentView(splash);

        new Handler(Looper.getMainLooper()).postDelayed(
                this::buildHomeScreen,
                1200
        );
    }

    // ================= FIRST-LAUNCH ONBOARDING =================

    private void showFirstLaunchOnboarding() {

        SharedPreferences onboardingPrefs =
                getSharedPreferences(SETTINGS_PREFS, MODE_PRIVATE);

        if (onboardingPrefs.getBoolean("onboarding_completed", false)) {
            return;
        }

        // Mark it before showing to avoid duplicate dialogs after recreation.
        onboardingPrefs.edit()
                .putBoolean("onboarding_completed", true)
                .apply();

        String message = arabicMode
                ? "مرحباً بك في EXAMIFY AI!\n\n"
                    + "📚 1. اختر مصدر التعلم: ملف PDF أو نص تكتبه بنفسك.\n\n"
                    + "⚙️ 2. اضبط عدد الأسئلة ومستوى الصعوبة.\n\n"
                    + "🏆 3. أجب عن الاختبار، راجع أخطاءك، واجمع XP لفتح الرتب والشارات."
                : "Welcome to EXAMIFY AI!\n\n"
                    + "📚 1. Choose your study source: a PDF or your own text.\n\n"
                    + "⚙️ 2. Set the question count and difficulty.\n\n"
                    + "🏆 3. Take the quiz, review mistakes, and earn XP to unlock ranks and badges.";

        AlertDialog onboarding = new AlertDialog.Builder(this)
                .setTitle(arabicMode ? "⚔️ رحلتك تبدأ الآن" : "⚔️ Your journey starts here")
                .setMessage(message)
                .setCancelable(true)
                .setPositiveButton(
                        arabicMode ? "لنبدأ" : "Let's Start",
                        (dialog, which) -> {
                            selectedPage = 1;
                            renderSelectedPage();
                        }
                )
                .setNegativeButton(
                        arabicMode ? "لاحقاً" : "Maybe Later",
                        null
                )
                .create();

        onboarding.setOnShowListener(dialog -> {
            onboarding.getButton(AlertDialog.BUTTON_POSITIVE)
                    .setTextColor(Color.rgb(79, 70, 229));
            onboarding.getButton(AlertDialog.BUTTON_POSITIVE)
                    .setTypeface(null, Typeface.BOLD);
            onboarding.getButton(AlertDialog.BUTTON_NEGATIVE)
                    .setTextColor(secondaryTextColor);
        });

        onboarding.show();
    }

    // ================= HOME SCREEN =================

private void buildHomeScreen() {

    updateThemeColors();

    mainRoot = new LinearLayout(this);
    mainRoot.setOrientation(LinearLayout.VERTICAL);
    mainRoot.setBackground(createAnimatedStarfield());
    mainRoot.setPadding(0, 0, 0, 0);
    applyDirection(mainRoot);

    pageContainer = new LinearLayout(this);
    pageContainer.setOrientation(LinearLayout.VERTICAL);
    applyDirection(pageContainer);

    mainRoot.addView(
            pageContainer,
            new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    0,
                    1
            )
    );

    bottomNavigation = new LinearLayout(this);
    bottomNavigation.setOrientation(LinearLayout.HORIZONTAL);
    bottomNavigation.setGravity(Gravity.CENTER);
    bottomNavigation.setPadding(sidebarDp(7), sidebarDp(7), sidebarDp(7), sidebarDp(7));
    bottomNavigation.setElevation(sidebarDp(12));
    applyDirection(bottomNavigation);

    GradientDrawable navBackground = new GradientDrawable();
    navBackground.setColor(darkMode ? Color.rgb(15, 23, 42) : Color.WHITE);
    navBackground.setCornerRadius(sidebarDp(23));
    navBackground.setStroke(1, darkMode
            ? Color.rgb(51, 65, 85)
            : Color.rgb(226, 232, 240));
    bottomNavigation.setBackground(navBackground);

    LinearLayout.LayoutParams navParams = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            sidebarDp(76)
    );
    navParams.setMargins(sidebarDp(14), sidebarDp(7), sidebarDp(14), sidebarDp(14));
    mainRoot.addView(bottomNavigation, navParams);

    setContentView(mainRoot);

    renderSelectedPage();
    homeScreenReady = true;
    startAmbientMusic();
    showFirstLaunchOnboarding();
}


// ================= PAGE RENDERING =================

private void renderSelectedPage() {

    if (pageContainer == null) return;

    pageContainer.removeAllViews();

    ScrollView scrollView = new ScrollView(this);
    scrollView.setFillViewport(true);

    LinearLayout content = new LinearLayout(this);
    content.setOrientation(LinearLayout.VERTICAL);
    content.setPadding(20, 18, 20, 30);
    applyDirection(content);

    // HEADER

    LinearLayout header = new LinearLayout(this);
    header.setOrientation(LinearLayout.HORIZONTAL);
    header.setGravity(Gravity.CENTER_VERTICAL);
    applyDirection(header);

    TextView brand = new TextView(this);
    brand.setText("⚔️ EXAMIFY AI");
    brand.setTextSize(21);
    brand.setTextColor(textColor);
    brand.setTypeface(null, Typeface.BOLD);

    header.addView(
            brand,
            new LinearLayout.LayoutParams(
                    0,
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    1
            )
    );

    TextView menuButton = new TextView(this);
    menuButton.setText("☰");
    menuButton.setTextSize(27);
    menuButton.setTextColor(textColor);
    menuButton.setGravity(Gravity.CENTER);
    menuButton.setPadding(12, 5, 12, 5);
    menuButton.setOnClickListener(v -> showSidebar());

    header.addView(menuButton);
    content.addView(header);

    // DASHBOARD PAGE

    if (selectedPage == 0) {

        // DASHBOARD HERO
        LinearLayout welcomeCard = new LinearLayout(this);
        welcomeCard.setOrientation(LinearLayout.VERTICAL);
        welcomeCard.setPadding(22, 24, 22, 24);
        applyDirection(welcomeCard);

        GradientDrawable welcomeBackground = new GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                new int[]{
                        COLOR_NAVY,
                        Color.rgb(49, 46, 129),
                        Color.rgb(79, 70, 229)
                }
        );
        welcomeBackground.setCornerRadius(26);
        welcomeCard.setBackground(welcomeBackground);
        welcomeCard.setElevation(7);

        TextView welcomeEyebrow = new TextView(this);
        welcomeEyebrow.setText(tr("⚔️ YOUR LEARNING JOURNEY"));
        welcomeEyebrow.setTextSize(10);
        welcomeEyebrow.setLetterSpacing(0.08f);
        welcomeEyebrow.setTextColor(COLOR_GOLD);
        welcomeEyebrow.setTypeface(null, Typeface.BOLD);
        applyDirection(welcomeEyebrow);
        welcomeCard.addView(welcomeEyebrow);

        TextView welcome = new TextView(this);
        welcome.setText(tr("Welcome Back!"));
        welcome.setTextSize(26);
        welcome.setTextColor(Color.WHITE);
        welcome.setTypeface(null, Typeface.BOLD);
        welcome.setPadding(0, 10, 0, 5);
        applyDirection(welcome);
        welcomeCard.addView(welcome);

        TextView description = new TextView(this);
        description.setText(tr("Ready to test your knowledge?"));
        description.setTextSize(14);
        description.setTextColor(Color.rgb(226, 232, 255));
        description.setPadding(0, 2, 0, 12);
        applyDirection(description);
        welcomeCard.addView(description);

        TextView slogan = new TextView(this);
        slogan.setText(tr("Learn. Challenge. Level Up."));
        slogan.setTextSize(12);
        slogan.setTextColor(Color.WHITE);
        slogan.setTypeface(null, Typeface.BOLD);
        slogan.setPadding(0, 10, 0, 0);
        applyDirection(slogan);
        welcomeCard.addView(slogan);

        LinearLayout.LayoutParams welcomeParams =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                );
        welcomeParams.setMargins(0, 20, 0, 8);
        content.addView(welcomeCard, welcomeParams);

        addDashboard(content);
    }

    // CREATE QUIZ PAGE

   else if (selectedPage == 1) {

    // CREATE QUIZ HERO SECTION

    LinearLayout heroCard = new LinearLayout(this);
    heroCard.setOrientation(LinearLayout.VERTICAL);
    heroCard.setPadding(24, 28, 24, 28);
    applyDirection(heroCard);

    GradientDrawable heroBackground = new GradientDrawable();
    heroBackground.setColors(new int[]{
            Color.rgb(30, 41, 59),
            Color.rgb(49, 46, 129)
    });
    heroBackground.setCornerRadius(28);
    heroCard.setBackground(heroBackground);
    heroCard.setElevation(8);

    TextView heroIcon = new TextView(this);
    heroIcon.setText("⚔️");
    heroIcon.setTextSize(42);
    heroIcon.setGravity(Gravity.CENTER);
    heroIcon.setPadding(0, 0, 0, 6);
    heroCard.addView(heroIcon);

    TextView heroTitle = new TextView(this);
    heroTitle.setText(tr("Create Your Quiz"));
    heroTitle.setTextSize(25);
    heroTitle.setTextColor(Color.rgb(248, 250, 255));
    heroTitle.setTypeface(null, Typeface.BOLD);
    heroTitle.setGravity(Gravity.CENTER);
    heroTitle.setPadding(0, 14, 0, 10);
    heroCard.addView(heroTitle);

    TextView heroSubtitle = new TextView(this);
    heroSubtitle.setText(
            tr("Learn. Challenge. Level Up.")
    );
    heroSubtitle.setTextSize(15);
    heroSubtitle.setPadding(0, 4, 0, 0);
    heroSubtitle.setTextColor(Color.rgb(226, 232, 255));
    heroSubtitle.setGravity(Gravity.CENTER);
    heroCard.addView(heroSubtitle);

    LinearLayout.LayoutParams heroParams =
            new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
            );
    heroParams.setMargins(0, 22, 0, 22);
    content.addView(heroCard, heroParams);

    addSectionTitle(
            content,
            tr("Choose Your Material")
    );

    addActionCard(
            content,
            tr("📄 Quiz from PDF"),
            tr("Upload a PDF and generate an AI quiz.")
    );

    addActionCard(
            content,
            tr("✍️ Quiz from Text"),
            tr("Enter your text and create questions.")
    );
   }

    // YOUR LEARNING PAGE

    else if (selectedPage == 2) {

        addSectionTitle(
                content,
                tr("📚 Your Learning")
        );

        // LEARNING OVERVIEW

        JSONArray learningHistory = getSavedHistory();
        int learningCorrect = 0;
        int learningQuestions = 0;
        int learningBest = 0;

        for (int i = 0; i < learningHistory.length(); i++) {
            JSONObject learningItem = learningHistory.optJSONObject(i);
            if (learningItem == null) continue;

            learningCorrect += learningItem.optInt("score", 0);
            learningQuestions += learningItem.optInt("total", 0);
            learningBest = Math.max(
                    learningBest,
                    learningItem.optInt("percentage", 0)
            );
        }

        int learningAccuracy = learningQuestions == 0
                ? 0
                : learningCorrect * 100 / learningQuestions;

        TextView learningIntro = new TextView(this);
        learningIntro.setText(tr("Your learning at a glance"));
        learningIntro.setTextSize(14);
        learningIntro.setTextColor(secondaryTextColor);
        learningIntro.setPadding(0, 0, 0, 12);
        applyDirection(learningIntro);
        content.addView(learningIntro);

        LinearLayout learningStatsRow = new LinearLayout(this);
        learningStatsRow.setOrientation(LinearLayout.HORIZONTAL);
        applyDirection(learningStatsRow);

        addDashboardCard(
                learningStatsRow,
                "📝",
                String.valueOf(learningHistory.length()),
                tr("Quizzes"),
                COLOR_INDIGO
        );

        addDashboardCard(
                learningStatsRow,
                "🎯",
                learningAccuracy + "%",
                tr("Accuracy"),
                COLOR_SUCCESS
        );

        content.addView(learningStatsRow);

        LinearLayout learningSecondRow = new LinearLayout(this);
        learningSecondRow.setOrientation(LinearLayout.HORIZONTAL);
        applyDirection(learningSecondRow);

        addDashboardCard(
                learningSecondRow,
                "🏆",
                learningBest + "%",
                tr("Best score"),
                COLOR_GOLD
        );

        addDashboardCard(
                learningSecondRow,
                "⭐",
                getTotalXP() + " XP",
                tr("Total XP"),
                COLOR_INDIGO
        );

        content.addView(learningSecondRow);

        // LEARNING STREAK
        int[] streakStats = getLearningStreakStats(learningHistory);
        int currentStreak = streakStats[0];
        int bestStreak = streakStats[1];

        // ACHIEVEMENTS OVERVIEW
        addSectionTitle(
                content,
                tr("🏅 Achievements")
        );

        int achievementCount = learningHistory.length();
        int perfectQuizzes = 0;
        for (int i = 0; i < learningHistory.length(); i++) {
            JSONObject achievementItem = learningHistory.optJSONObject(i);
            if (achievementItem != null
                    && achievementItem.optInt("percentage", 0) >= 100) {
                perfectQuizzes++;
            }
        }

        String[] achievementIcons = {
                "🚀", "📚", "⚔️", "🎯", "💯", "⭐", "🔥"
        };
        String[] achievementTitles = {
                "First Steps", "Consistent Learner", "Dedicated Scholar",
                "Sharp Shooter", "Perfect Run", "Rising Hero", "On Fire"
        };
        String[] achievementDescriptions = {
                "Complete your first quiz",
                "Complete 5 quizzes",
                "Complete 10 quizzes",
                "Reach 80% overall accuracy",
                "Get a 100% quiz score",
                "Earn 100 XP",
                "Study for 3 consecutive days"
        };
        int[] achievementProgress = {
                Math.min(achievementCount, 1),
                Math.min(achievementCount, 5),
                Math.min(achievementCount, 10),
                learningAccuracy >= 80 ? 1 : 0,
                Math.min(perfectQuizzes, 1),
                Math.min(getTotalXP(), 100),
                Math.min(currentStreak, 3)
        };
        int[] achievementTargets = {1, 5, 10, 1, 1, 100, 3};
        int[] achievementRewards = {20, 30, 50, 40, 60, 50, 75};

        // Grant each achievement reward only once per signed-in account.
        String achievementPrefsName = currentUserId == null
                || currentUserId.isEmpty()
                ? null : "ExamifyAchievementRewards_" + currentUserId;
        SharedPreferences achievementPrefs = achievementPrefsName == null
                ? null : getSharedPreferences(
                        achievementPrefsName, MODE_PRIVATE);

        LinearLayout achievementCard = new LinearLayout(this);
        achievementCard.setOrientation(LinearLayout.VERTICAL);
        achievementCard.setPadding(16, 8, 16, 8);
        GradientDrawable achievementBackground = new GradientDrawable();
        achievementBackground.setColor(
                darkMode ? Color.rgb(30, 41, 59) : Color.WHITE
        );
        achievementBackground.setCornerRadius(20);
        achievementBackground.setStroke(
                1,
                darkMode ? Color.rgb(71, 85, 105) : Color.rgb(226, 232, 240)
        );
        achievementCard.setBackground(achievementBackground);
        achievementCard.setElevation(3);

        int unlockedAchievements = 0;
        for (int i = 0; i < achievementTitles.length; i++) {
            boolean unlocked = achievementProgress[i] >= achievementTargets[i];
            boolean rewardClaimed = achievementPrefs != null
                    && achievementPrefs.getBoolean("badge_" + i, false);

            if (unlocked) {
                unlockedAchievements++;
                if (achievementPrefs != null && !rewardClaimed) {
                    addXP(achievementRewards[i]);
                    achievementPrefs.edit()
                            .putBoolean("badge_" + i, true)
                            .apply();
                    rewardClaimed = true;
                }
            }

            LinearLayout achievementRow = new LinearLayout(this);
            achievementRow.setOrientation(LinearLayout.HORIZONTAL);
            achievementRow.setGravity(Gravity.CENTER_VERTICAL);
            achievementRow.setPadding(4, 12, 4, 12);
            applyDirection(achievementRow);

            TextView achievementIcon = new TextView(this);
            achievementIcon.setText(achievementIcons[i]);
            achievementIcon.setTextSize(25);
            achievementIcon.setGravity(Gravity.CENTER);
            achievementRow.addView(
                    achievementIcon,
                    new LinearLayout.LayoutParams(48, 48)
            );

            LinearLayout achievementInfo = new LinearLayout(this);
            achievementInfo.setOrientation(LinearLayout.VERTICAL);
            achievementInfo.setPadding(10, 0, 8, 0);

            TextView achievementName = new TextView(this);
            achievementName.setText(tr(achievementTitles[i]));
            achievementName.setTextSize(14);
            achievementName.setTypeface(null, Typeface.BOLD);
            achievementName.setTextColor(
                    unlocked ? COLOR_GOLD : textColor
            );
            achievementInfo.addView(achievementName);

            TextView achievementDescription = new TextView(this);
            achievementDescription.setText(
                    tr(achievementDescriptions[i])
            );
            achievementDescription.setTextSize(11);
            achievementDescription.setTextColor(secondaryTextColor);
            achievementInfo.addView(achievementDescription);

            TextView achievementStatus = new TextView(this);
            achievementStatus.setText(
                    unlocked
                            ? "✓ " + tr("Unlocked") + "  +" 
                                    + achievementRewards[i] + " XP"
                            : achievementProgress[i] + "/" + achievementTargets[i]
                                    + "  •  +" + achievementRewards[i] + " XP"
            );
            achievementStatus.setTextSize(11);
            achievementStatus.setTypeface(null, Typeface.BOLD);
            achievementStatus.setTextColor(
                    unlocked ? COLOR_SUCCESS : secondaryTextColor
            );
            achievementStatus.setGravity(Gravity.CENTER);

            achievementRow.addView(
                    achievementInfo,
                    new LinearLayout.LayoutParams(
                            0,
                            LinearLayout.LayoutParams.WRAP_CONTENT,
                            1
                    )
            );
            achievementRow.addView(achievementStatus);
            achievementCard.addView(achievementRow);
            achievementRow.setAlpha(0f);
            achievementRow.setTranslationY(12f);
            achievementRow.postDelayed(() -> achievementRow.animate()
                    .alpha(1f).translationY(0f).setDuration(260)
                    .start(), i * 45L);
            if (unlocked) {
                achievementIcon.setScaleX(0.85f);
                achievementIcon.setScaleY(0.85f);
                achievementIcon.animate().scaleX(1f).scaleY(1f)
                        .setDuration(380)
                        .setInterpolator(new android.view.animation.OvershootInterpolator())
                        .start();
            }

            if (i < achievementTitles.length - 1) {
                View divider = new View(this);
                divider.setBackgroundColor(
                        darkMode
                                ? Color.rgb(51, 65, 85)
                                : Color.rgb(241, 245, 249)
                );
                achievementCard.addView(
                        divider,
                        new LinearLayout.LayoutParams(
                                LinearLayout.LayoutParams.MATCH_PARENT,
                                1
                        )
                );
            }
        }

        TextView achievementSummary = new TextView(this);
        achievementSummary.setText(
                unlockedAchievements + " / " + achievementTitles.length
                        + " " + tr("achievements unlocked")
                        + "  •  " + tr("Earn XP by unlocking badges")
        );
        achievementSummary.setTextSize(12);
        achievementSummary.setTypeface(null, Typeface.BOLD);
        achievementSummary.setTextColor(COLOR_GOLD);
        achievementSummary.setGravity(Gravity.CENTER);
        achievementSummary.setPadding(0, 12, 0, 8);
        achievementCard.addView(achievementSummary);

        LinearLayout.LayoutParams achievementParams =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                );
        achievementParams.setMargins(0, 0, 0, 18);
        content.addView(achievementCard, achievementParams);

        // STREAK SUMMARY CARD
        LinearLayout streakCard = new LinearLayout(this);
        streakCard.setOrientation(LinearLayout.VERTICAL);
        streakCard.setPadding(18, 16, 18, 16);
        GradientDrawable streakBackground = new GradientDrawable();
        streakBackground.setColor(cardColor);
        streakBackground.setCornerRadius(18);
        streakBackground.setStroke(1, darkMode
                ? Color.rgb(71, 85, 105)
                : Color.rgb(226, 232, 240));
        streakCard.setBackground(streakBackground);
        streakCard.setElevation(2);

        TextView streakTitle = new TextView(this);
        streakTitle.setText(tr("🔥 Learning Streak"));
        streakTitle.setTextColor(textColor);
        streakTitle.setTextSize(16);
        streakTitle.setTypeface(null, Typeface.BOLD);
        streakCard.addView(streakTitle);

        LinearLayout streakValues = new LinearLayout(this);
        streakValues.setOrientation(LinearLayout.HORIZONTAL);
        streakValues.setPadding(0, 12, 0, 8);
        applyDirection(streakValues);

        addDashboardCard(streakValues, "🔥",
                String.valueOf(currentStreak) + " " + tr("days"),
                tr("Current streak"), COLOR_GOLD);
        addDashboardCard(streakValues, "🏆",
                String.valueOf(bestStreak) + " " + tr("days"),
                tr("Best streak"), COLOR_INDIGO);
        streakCard.addView(streakValues);

        TextView streakHint = new TextView(this);
        streakHint.setText(tr(currentStreak > 0
                ? "Keep learning today to maintain your streak!"
                : "Complete a quiz to start your streak."));
        streakHint.setTextColor(secondaryTextColor);
        streakHint.setTextSize(12);
        streakHint.setPadding(2, 5, 2, 0);
        streakCard.addView(streakHint);

        LinearLayout.LayoutParams streakParams =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT);
        streakParams.setMargins(0, 0, 0, 18);
        content.addView(streakCard, streakParams);

        // DAILY QUEST
        addDailyQuestCard(content, learningHistory);
        addDailyLoginRewardCard(content);

        addSectionTitle(
                content,
                tr("📉 Quiz score trend")
        );
        addAnalyticsChart(content, learningHistory);

        addSectionTitle(
                content,
                tr("📈 Performance comparison")
        );
        addPerformanceComparisonCard(content, learningHistory);

        addSectionTitle(
                content,
                tr("📊 Recent performance")
        );

        if (learningHistory.length() == 0) {
            TextView learningEmpty = new TextView(this);
            learningEmpty.setText(tr("Complete your first quiz to see your progress here."));
            learningEmpty.setTextSize(13);
            learningEmpty.setTextColor(secondaryTextColor);
            learningEmpty.setGravity(Gravity.CENTER);
            learningEmpty.setPadding(16, 24, 16, 24);
            content.addView(learningEmpty);
        } else {
            int trendCount = Math.min(5, learningHistory.length());

            for (int i = learningHistory.length() - trendCount;
                 i < learningHistory.length(); i++) {

                JSONObject trendItem = learningHistory.optJSONObject(i);
                if (trendItem == null) continue;

                int trendScore = trendItem.optInt("percentage", 0);

                LinearLayout trendRow = new LinearLayout(this);
                trendRow.setOrientation(LinearLayout.HORIZONTAL);
                trendRow.setGravity(Gravity.CENTER_VERTICAL);
                trendRow.setPadding(0, 7, 0, 7);
                applyDirection(trendRow);

                TextView trendLabel = new TextView(this);
                trendLabel.setText(tr("Quiz") + " " + (i + 1));
                trendLabel.setTextSize(12);
                trendLabel.setTextColor(secondaryTextColor);
                trendRow.addView(
                        trendLabel,
                        new LinearLayout.LayoutParams(
                                62,
                                LinearLayout.LayoutParams.WRAP_CONTENT
                        )
                );

                ProgressBar trendBar = new ProgressBar(
                        this,
                        null,
                        android.R.attr.progressBarStyleHorizontal
                );
                trendBar.setMax(100);
                trendBar.setProgress(Math.max(0, Math.min(100, trendScore)));

                if (android.os.Build.VERSION.SDK_INT >= 21) {
                    trendBar.setProgressTintList(
                            android.content.res.ColorStateList.valueOf(
                                    trendScore >= 70 ? COLOR_SUCCESS : COLOR_INDIGO
                            )
                    );
                    trendBar.setProgressBackgroundTintList(
                            android.content.res.ColorStateList.valueOf(
                                    darkMode
                                            ? Color.rgb(71, 85, 105)
                                            : Color.rgb(226, 232, 240)
                            )
                    );
                }

                LinearLayout.LayoutParams trendBarParams =
                        new LinearLayout.LayoutParams(
                                0,
                                9,
                                1
                        );
                trendBarParams.setMargins(8, 0, 8, 0);
                trendRow.addView(trendBar, trendBarParams);

                TextView trendValue = new TextView(this);
                trendValue.setText(trendScore + "%");
                trendValue.setTextSize(12);
                trendValue.setTextColor(textColor);
                trendValue.setTypeface(null, Typeface.BOLD);
                trendRow.addView(trendValue);

                content.addView(trendRow);
            }
        }

        addSectionTitle(
                content,
                tr("Learning tools")
        );

        addActionCard(
                content,
                tr("📈 My Results"),
                tr("Track your quiz scores and progress.")
        );

        addActionCard(
                content,
                tr("📜 Quiz History"),
                tr("Review your previous quizzes.")
        );
    }

    if (selectedPage == 0) {
        for (int i = 0; i < content.getChildCount(); i++) {
            animateEntrance(content.getChildAt(i), Math.min(i * 45L, 450L));
        }
    }
    scrollView.addView(content);

    pageContainer.addView(
            scrollView,
            new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.MATCH_PARENT
            )
    );

    // Soft page entrance: subtle upward motion with a quick fade.
    pageContainer.setAlpha(0f);
    pageContainer.setTranslationY(sidebarDp(10));
    pageContainer.animate()
            .alpha(1f)
            .translationY(0f)
            .setDuration(230)
            .setInterpolator(new android.view.animation.DecelerateInterpolator())
            .start();

    updateBottomNavigation();
}


// ================= FLOATING BOTTOM NAVIGATION =================

private void updateBottomNavigation() {
    if (bottomNavigation == null) return;
    bottomNavigation.removeAllViews();

    addNavigationItem("⌂", tr("Dashboard"), 0);
    addNavigationItem("⚔", tr("Create Quiz"), 1);
    addNavigationItem("▤", tr("Your Learning"), 2);
}

private void addNavigationItem(String icon, String title, int page) {
    boolean active = selectedPage == page;
    int accent = Color.rgb(79, 70, 229);
    int inactive = darkMode ? Color.rgb(148, 163, 184) : Color.rgb(100, 116, 139);

    LinearLayout item = new LinearLayout(this);
    item.setOrientation(LinearLayout.VERTICAL);
    item.setGravity(Gravity.CENTER);
    item.setPadding(sidebarDp(3), sidebarDp(5), sidebarDp(3), sidebarDp(4));
    item.setMinimumHeight(sidebarDp(60));
    item.setBackground(createRoundedBackground(
            active
                    ? (darkMode ? Color.rgb(67, 56, 202) : Color.rgb(238, 242, 255))
                    : (darkMode ? Color.rgb(15, 23, 42) : Color.WHITE),
            active
                    ? (darkMode ? Color.rgb(99, 102, 241) : Color.rgb(199, 210, 254))
                    : (darkMode ? Color.rgb(15, 23, 42) : Color.WHITE),
            17
    ));
    item.setClickable(true);
    item.setFocusable(true);

    TextView iconView = new TextView(this);
    iconView.setText(icon);
    iconView.setTextSize(23);
    iconView.setGravity(Gravity.CENTER);
    iconView.setTextColor(active ? (darkMode ? Color.WHITE : accent) : inactive);
    item.addView(iconView);

    TextView titleView = new TextView(this);
    titleView.setText(title);
    titleView.setTextSize(10);
    titleView.setGravity(Gravity.CENTER);
    titleView.setSingleLine(true);
    titleView.setEllipsize(android.text.TextUtils.TruncateAt.END);
    titleView.setTypeface(null, active ? Typeface.BOLD : Typeface.NORMAL);
    titleView.setTextColor(active ? (darkMode ? Color.WHITE : accent) : inactive);
    LinearLayout.LayoutParams titleParams = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, sidebarDp(17));
    titleParams.topMargin = sidebarDp(1);
    item.addView(titleView, titleParams);

    if (active) {
        item.setScaleX(0.92f);
        item.setScaleY(0.92f);
        item.setAlpha(0.75f);
        item.animate()
                .scaleX(1f)
                .scaleY(1f)
                .alpha(1f)
                .setDuration(210)
                .setInterpolator(new android.view.animation.OvershootInterpolator(1.15f))
                .start();
    }

    item.setOnClickListener(v -> {
        if (selectedPage == page) {
            v.animate().scaleX(0.96f).scaleY(0.96f).setDuration(75)
                    .withEndAction(() -> v.animate().scaleX(1f).scaleY(1f)
                            .setDuration(110).start()).start();
            return;
        }

        // Small tactile press feedback before switching the selected destination.
        v.animate().scaleX(0.94f).scaleY(0.94f).setDuration(75)
                .withEndAction(() -> {
                    selectedPage = page;
                    renderSelectedPage();
                }).start();
    });

    LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
            0, LinearLayout.LayoutParams.MATCH_PARENT, 1f);
    params.setMargins(sidebarDp(3), 0, sidebarDp(3), 0);
    bottomNavigation.addView(item, params);
}

    // ================= PLAYER DASHBOARD =================

    private void addDashboard(LinearLayout layout) {

        addSectionTitle(
                layout,
                tr("✨ Learning Dashboard")
        );

        // RANK CARD

        LinearLayout rankCard = new LinearLayout(this);
        rankCard.setOrientation(LinearLayout.VERTICAL);
        rankCard.setGravity(Gravity.CENTER);
        rankCard.setPadding(20, 22, 20, 22);

        GradientDrawable rankBackground =
                new GradientDrawable(
                        GradientDrawable.Orientation.TL_BR,
                        new int[]{
                                COLOR_NAVY,
                                Color.rgb(37, 52, 91),
                                Color.rgb(49, 46, 129)
                        }
                );

        rankBackground.setCornerRadius(25);
        rankCard.setBackground(rankBackground);
        rankCard.setElevation(5);
        rankCard.setOnClickListener(v -> showRankShowcaseDialog());

        // RANK AVATAR

        ImageView rankAvatar = new ImageView(this);
        rankAvatar.setImageResource(getRankAvatarResource());
        styleRankAvatar(rankAvatar);

        rankAvatar.setLayoutParams(
                new LinearLayout.LayoutParams(115, 115)
        );

        rankAvatar.setScaleType(
                ImageView.ScaleType.FIT_CENTER
        );

        rankAvatar.setAdjustViewBounds(true);

        rankCard.addView(rankAvatar);
        rankAvatar.post(() -> rankAvatar.animate().scaleX(1.045f).scaleY(1.045f)
                .setDuration(900).withEndAction(() -> rankAvatar.animate()
                        .scaleX(1f).scaleY(1f).setDuration(900).start()).start());

        // RANK NAME

        TextView rankTitle = new TextView(this);
        rankTitle.setText(getRankName());
        rankTitle.setTextSize(23);
        rankTitle.setTextColor(Color.WHITE);
        rankTitle.setTypeface(null, Typeface.BOLD);
        rankTitle.setGravity(Gravity.CENTER);
        rankTitle.setPadding(0, 12, 0, 5);

        rankCard.addView(rankTitle);

        // LEVEL

        TextView levelText = new TextView(this);
        levelText.setText(
                "LEVEL " + getPlayerLevel()
        );
        levelText.setTextSize(14);
        levelText.setTextColor(COLOR_GOLD);
        levelText.setTypeface(null, Typeface.BOLD);
        levelText.setGravity(Gravity.CENTER);

        rankCard.addView(levelText);

        // XP AND RANK PROGRESSION

        int totalXP = getTotalXP();
        boolean isMaxRank = getPlayerLevel() >= 10;
        int rankXP = getXPProgressInCurrentRank();
        int rankXPNeeded = getXPRequiredForNextRank();
        int remainingXP = getXPRemainingForNextRank();

        TextView xpText = new TextView(this);
        xpText.setText(
                "⭐  " + totalXP + " XP"
        );
        xpText.setTextSize(19);
        xpText.setTextColor(Color.WHITE);
        xpText.setTypeface(null, Typeface.BOLD);
        xpText.setGravity(Gravity.CENTER);
        xpText.setPadding(0, 12, 0, 8);
        rankCard.addView(xpText);

        TextView progressCaption = new TextView(this);
        progressCaption.setText(
                isMaxRank
                        ? tr("Maximum rank achieved")
                        : tr("Progress to next rank")
                                + "  •  " + rankXP + " / " + rankXPNeeded + " XP"
        );
        progressCaption.setTextSize(12);
        progressCaption.setTextColor(Color.rgb(226, 232, 240));
        progressCaption.setGravity(Gravity.CENTER);
        progressCaption.setPadding(0, 2, 0, 8);
        rankCard.addView(progressCaption);

        ProgressBar xpProgress = new ProgressBar(
                this,
                null,
                android.R.attr.progressBarStyleHorizontal
        );

        xpProgress.setMax(Math.max(1, rankXPNeeded));
        xpProgress.setProgress(isMaxRank ? 1 : rankXP);

        if (android.os.Build.VERSION.SDK_INT >= 21) {
            xpProgress.setProgressTintList(
                    android.content.res.ColorStateList.valueOf(COLOR_GOLD)
            );
            xpProgress.setProgressBackgroundTintList(
                    android.content.res.ColorStateList.valueOf(
                            Color.rgb(75, 85, 110)
                    )
            );
        }

        LinearLayout.LayoutParams progressParams =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        12
                );
        progressParams.setMargins(5, 4, 5, 10);
        rankCard.addView(xpProgress, progressParams);

        TextView nextRankText = new TextView(this);
        nextRankText.setText(
                isMaxRank
                        ? tr("You reached the highest rank")
                        : tr("XP remaining for next rank")
                                + ": " + remainingXP + " XP"
        );
        nextRankText.setTextSize(12);
        nextRankText.setTextColor(Color.rgb(203, 213, 225));
        nextRankText.setGravity(Gravity.CENTER);
        rankCard.addView(nextRankText);

        LinearLayout.LayoutParams rankParams =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                );

        rankParams.setMargins(0, 0, 0, 15);

        layout.addView(rankCard, rankParams);

        // STATISTICS

        JSONArray history = getSavedHistory();

        int quizzes = history.length();
        int correct = 0;
        int questions = 0;
        int bestScore = 0;

        String latestActivity =
                tr("No activity yet");

        for (int i = 0; i < history.length(); i++) {

            JSONObject item =
                    history.optJSONObject(i);

            if (item == null) continue;

            correct += item.optInt("score", 0);
            questions += item.optInt("total", 0);

            int percentage =
                    item.optInt("percentage", 0);

            if (percentage > bestScore) {
                bestScore = percentage;
            }

            if (i == history.length() - 1) {

                latestActivity = formatProfileDate(
                        item.optLong("date", 0)
                );
            }
        }

        int accuracy = questions == 0
                ? 0
                : correct * 100 / questions;

        // FIRST ROW

        LinearLayout rowOne = new LinearLayout(this);
        rowOne.setOrientation(LinearLayout.HORIZONTAL);
        applyDirection(rowOne);

        addDashboardCard(
                rowOne,
                "📝",
                String.valueOf(quizzes),
                tr("Quizzes"),
                COLOR_INDIGO
        );

        addDashboardCard(
                rowOne,
                "🎯",
                accuracy + "%",
                tr("Accuracy"),
                COLOR_SUCCESS
        );

        layout.addView(rowOne);

        // SECOND ROW

        LinearLayout rowTwo = new LinearLayout(this);
        rowTwo.setOrientation(LinearLayout.HORIZONTAL);
        applyDirection(rowTwo);

        addDashboardCard(
                rowTwo,
                "🏆",
                bestScore + "%",
                tr("Best score"),
                COLOR_GOLD
        );

        addDashboardCard(
                rowTwo,
                "📅",
                latestActivity,
                tr("Latest activity: "),
                COLOR_INDIGO
        );

        layout.addView(rowTwo);

        // PERFORMANCE SNAPSHOT

        addSectionTitle(
                layout,
                tr("📈 Performance Overview")
        );

        LinearLayout performanceCard = new LinearLayout(this);
        performanceCard.setOrientation(LinearLayout.VERTICAL);
        performanceCard.setPadding(20, 18, 20, 20);
        applyDirection(performanceCard);

        GradientDrawable performanceBackground = new GradientDrawable();
        performanceBackground.setColor(cardColor);
        performanceBackground.setCornerRadius(22);
        performanceBackground.setStroke(
                1,
                darkMode
                        ? Color.rgb(71, 85, 105)
                        : Color.rgb(226, 232, 240)
        );
        performanceCard.setBackground(performanceBackground);
        performanceCard.setElevation(3);

        TextView performanceTitle = new TextView(this);
        performanceTitle.setText(tr("Your overall accuracy"));
        performanceTitle.setTextSize(15);
        performanceTitle.setTextColor(textColor);
        performanceTitle.setTypeface(null, Typeface.BOLD);
        applyDirection(performanceTitle);
        performanceCard.addView(performanceTitle);

        TextView performanceValue = new TextView(this);
        performanceValue.setText(accuracy + "%");
        performanceValue.setTextSize(28);
        performanceValue.setTextColor(COLOR_SUCCESS);
        performanceValue.setTypeface(null, Typeface.BOLD);
        performanceValue.setPadding(0, 8, 0, 4);
        applyDirection(performanceValue);
        performanceCard.addView(performanceValue);

        ProgressBar accuracyProgress = new ProgressBar(
                this,
                null,
                android.R.attr.progressBarStyleHorizontal
        );
        accuracyProgress.setMax(100);
        accuracyProgress.setProgress(accuracy);

        if (android.os.Build.VERSION.SDK_INT >= 21) {
            accuracyProgress.setProgressTintList(
                    android.content.res.ColorStateList.valueOf(COLOR_SUCCESS)
            );
            accuracyProgress.setProgressBackgroundTintList(
                    android.content.res.ColorStateList.valueOf(
                            darkMode
                                    ? Color.rgb(71, 85, 105)
                                    : Color.rgb(226, 232, 240)
                    )
            );
        }

        LinearLayout.LayoutParams accuracyParams =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        10
                );
        accuracyParams.setMargins(0, 8, 0, 12);
        performanceCard.addView(accuracyProgress, accuracyParams);

        TextView performanceDetails = new TextView(this);
        performanceDetails.setText(
                correct + " " + tr("correct answers")
                        + " / " + questions + " " + tr("total questions")
        );
        performanceDetails.setTextSize(12);
        performanceDetails.setTextColor(secondaryTextColor);
        applyDirection(performanceDetails);
        performanceCard.addView(performanceDetails);

        LinearLayout.LayoutParams performanceParams =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                );
        performanceParams.setMargins(0, 0, 0, 18);
        layout.addView(performanceCard, performanceParams);

        // RECENT ACTIVITY

        addSectionTitle(
                layout,
                tr("🕒 Recent Activity")
        );

        if (history.length() == 0) {

            TextView emptyActivity = new TextView(this);
            emptyActivity.setText(tr("No quizzes yet."));
            emptyActivity.setTextSize(14);
            emptyActivity.setTextColor(secondaryTextColor);
            emptyActivity.setGravity(Gravity.CENTER);
            emptyActivity.setPadding(16, 28, 16, 28);

            layout.addView(
                    emptyActivity,
                    new LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.MATCH_PARENT,
                            LinearLayout.LayoutParams.WRAP_CONTENT
                    )
            );

        } else {

            int recentCount = Math.min(3, history.length());

            for (int i = history.length() - 1;
                 i >= history.length() - recentCount;
                 i--) {

                JSONObject recentItem = history.optJSONObject(i);
                if (recentItem == null) continue;

                final int recentIndex = i;

                LinearLayout activityCard = new LinearLayout(this);
                activityCard.setOrientation(LinearLayout.VERTICAL);
                activityCard.setPadding(18, 15, 18, 15);
                activityCard.setClickable(true);
                activityCard.setFocusable(true);
                applyDirection(activityCard);

                GradientDrawable activityBackground = new GradientDrawable();
                activityBackground.setColor(cardColor);
                activityBackground.setCornerRadius(18);
                activityBackground.setStroke(
                        1,
                        darkMode
                                ? Color.rgb(71, 85, 105)
                                : Color.rgb(226, 232, 240)
                );
                activityCard.setBackground(activityBackground);
                activityCard.setElevation(2);

                TextView activityTitle = new TextView(this);
                activityTitle.setText(
                        tr("Quiz") + " " + (recentIndex + 1)
                );
                activityTitle.setTextSize(15);
                activityTitle.setTextColor(textColor);
                activityTitle.setTypeface(null, Typeface.BOLD);
                applyDirection(activityTitle);
                activityCard.addView(activityTitle);

                TextView activityScore = new TextView(this);
                activityScore.setText(
                        recentItem.optInt("score", 0)
                                + " / "
                                + recentItem.optInt("total", 0)
                                + "   •   "
                                + recentItem.optInt("percentage", 0)
                                + "%"
                );
                activityScore.setTextSize(14);
                activityScore.setTextColor(COLOR_INDIGO);
                activityScore.setPadding(0, 7, 0, 4);
                applyDirection(activityScore);
                activityCard.addView(activityScore);

                TextView activityDate = new TextView(this);
                activityDate.setText(
                        formatProfileDate(
                                recentItem.optLong("date", 0)
                        )
                );
                activityDate.setTextSize(12);
                activityDate.setTextColor(secondaryTextColor);
                applyDirection(activityDate);
                activityCard.addView(activityDate);

                activityCard.setOnClickListener(
                        v -> showSavedQuizDetails(recentIndex)
                );

                LinearLayout.LayoutParams activityParams =
                        new LinearLayout.LayoutParams(
                                LinearLayout.LayoutParams.MATCH_PARENT,
                                LinearLayout.LayoutParams.WRAP_CONTENT
                        );
                activityParams.setMargins(0, 0, 0, 10);
                layout.addView(activityCard, activityParams);
            }
        }
    }



    // ================= DAILY QUEST =================

    private long getStartOfTodayMillis() {
        Calendar calendar = Calendar.getInstance();
        calendar.set(Calendar.HOUR_OF_DAY, 0);
        calendar.set(Calendar.MINUTE, 0);
        calendar.set(Calendar.SECOND, 0);
        calendar.set(Calendar.MILLISECOND, 0);
        return calendar.getTimeInMillis();
    }

    private String getDailyQuestDateKey() {
        return new SimpleDateFormat("yyyyMMdd", Locale.US)
                .format(new Date());
    }

    private void addDailyQuestCard(
            LinearLayout parent,
            JSONArray history
    ) {
        long todayStart = getStartOfTodayMillis();
        Calendar tomorrowCalendar = Calendar.getInstance();
        tomorrowCalendar.setTimeInMillis(todayStart);
        tomorrowCalendar.add(Calendar.DAY_OF_MONTH, 1);
        long tomorrowStart = tomorrowCalendar.getTimeInMillis();
        int completedToday = 0;

        for (int i = 0; i < history.length(); i++) {
            JSONObject item = history.optJSONObject(i);
            if (item != null) {
                long date = item.optLong("date", 0);
                if (date >= todayStart && date < tomorrowStart) {
                    completedToday++;
                }
            }
        }

        String prefsName = currentUserId == null || currentUserId.isEmpty()
                ? null : "ExamifyDailyQuests_" + currentUserId;
        SharedPreferences questPrefs = prefsName == null
                ? null : getSharedPreferences(prefsName, MODE_PRIVATE);
        String todayKey = getDailyQuestDateKey();
        boolean claimed = questPrefs != null
                && todayKey.equals(questPrefs.getString("claimed_date", ""));

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(18, 16, 18, 16);
        GradientDrawable shape = new GradientDrawable();
        shape.setColor(cardColor);
        shape.setCornerRadius(18);
        shape.setStroke(1, darkMode
                ? Color.rgb(71, 85, 105)
                : Color.rgb(226, 232, 240));
        card.setBackground(shape);
        card.setElevation(2);

        TextView title = new TextView(this);
        title.setText(tr("⚔️ Daily Quest") + "  🔥");
        title.post(() -> title.animate().scaleX(1.035f).scaleY(1.035f)
                .setDuration(750).withEndAction(() -> title.animate()
                        .scaleX(1f).scaleY(1f).setDuration(750).start()).start());
        title.setTextColor(textColor);
        title.setTextSize(16);
        title.setTypeface(null, Typeface.BOLD);
        card.addView(title);

        TextView description = new TextView(this);
        description.setText(tr("Complete 1 quiz today"));
        description.setTextColor(secondaryTextColor);
        description.setTextSize(13);
        description.setPadding(0, 8, 0, 8);
        card.addView(description);

        final int questProgress = Math.min(completedToday, 1);
        ProgressBar progress = new ProgressBar(
                this, null, android.R.attr.progressBarStyleHorizontal);
        progress.setMax(1);
        progress.setProgress(questProgress);
        progress.setProgressTintList(
                android.content.res.ColorStateList.valueOf(COLOR_GOLD));
        card.addView(progress, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 8));
        progress.setScaleY(1.35f);
        progress.setProgress(0);
        progress.post(() -> android.animation.ObjectAnimator.ofInt(
                progress, "progress", 0, questProgress)
                .setDuration(650).start());

        TextView status = new TextView(this);
        status.setText(completedToday > 0
                ? tr("Quest completed!") : tr("Complete a quiz to unlock your reward."));
        status.setTextColor(completedToday > 0 ? COLOR_SUCCESS : secondaryTextColor);
        status.setTextSize(12);
        status.setPadding(0, 8, 0, 8);
        card.addView(status);

        TextView claim = new TextView(this);
        claim.setGravity(Gravity.CENTER);
        claim.setTextSize(13);
        claim.setTypeface(null, Typeface.BOLD);
        claim.setPadding(14, 11, 14, 11);

        boolean canClaim = completedToday > 0 && !claimed;
        claim.setText(claimed ? tr("Reward claimed")
                : tr("Claim 15 XP"));
        claim.setTextColor(canClaim ? Color.WHITE : secondaryTextColor);
        GradientDrawable claimShape = new GradientDrawable();
        claimShape.setColor(canClaim ? COLOR_INDIGO
                : (darkMode ? Color.rgb(51, 65, 85) : Color.rgb(241, 245, 249)));
        claimShape.setCornerRadius(12);
        claim.setBackground(claimShape);
        claim.setEnabled(canClaim);

        claim.setOnClickListener(v -> {
            if (questPrefs == null) return;
            if (!todayKey.equals(questPrefs.getString("claimed_date", ""))) {
                questPrefs.edit().putString("claimed_date", todayKey).apply();
                addXP(15);
                showTreasureChestRewardDialog(15, tr("Daily Quest Complete!"));
                renderSelectedPage();
            }
        });
        card.addView(claim);

        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        params.setMargins(0, 0, 0, 18);
        parent.addView(card, params);
    }

    // ================= LEARNING ANALYTICS CHART =================

    private void addAnalyticsChart(
            LinearLayout parent,
            JSONArray history
    ) {
        LinearLayout chartCard = new LinearLayout(this);
        chartCard.setOrientation(LinearLayout.VERTICAL);
        chartCard.setPadding(16, 16, 16, 12);

        GradientDrawable chartBackground = new GradientDrawable();
        chartBackground.setColor(cardColor);
        chartBackground.setCornerRadius(20);
        chartBackground.setStroke(
                1,
                darkMode
                        ? Color.rgb(71, 85, 105)
                        : Color.rgb(226, 232, 240)
        );
        chartCard.setBackground(chartBackground);
        chartCard.setElevation(3);

        TextView chartSubtitle = new TextView(this);
        chartSubtitle.setText(tr("Your last 7 quiz results"));
        chartSubtitle.setTextSize(12);
        chartSubtitle.setTextColor(secondaryTextColor);
        chartSubtitle.setPadding(2, 0, 2, 8);
        applyDirection(chartSubtitle);
        chartCard.addView(chartSubtitle);

        if (history.length() < 2) {
            TextView empty = new TextView(this);
            empty.setText(tr("Not enough data to show a trend yet."));
            empty.setTextSize(13);
            empty.setTextColor(secondaryTextColor);
            empty.setGravity(Gravity.CENTER);
            empty.setPadding(8, 28, 8, 28);
            chartCard.addView(empty);
        } else {
            final int count = Math.min(7, history.length());
            final int[] scores = new int[count];
            for (int i = 0; i < count; i++) {
                JSONObject item = history.optJSONObject(
                        history.length() - count + i
                );
                scores[i] = item == null ? 0
                        : Math.max(0, Math.min(100,
                                item.optInt("percentage", 0)));
            }

            View graph = new View(this) {
                private final android.graphics.Paint paint =
                        new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);

                @Override
                protected void onDraw(android.graphics.Canvas canvas) {
                    super.onDraw(canvas);
                    float density = getResources().getDisplayMetrics().density;
                    float left = 30 * density;
                    float right = getWidth() - 14 * density;
                    float top = 18 * density;
                    float bottom = getHeight() - 28 * density;
                    float width = right - left;
                    float height = bottom - top;

                    paint.setStrokeWidth(1 * density);
                    paint.setColor(darkMode
                            ? Color.rgb(71, 85, 105)
                            : Color.rgb(226, 232, 240));
                    for (int step = 0; step <= 4; step++) {
                        float y = top + height * step / 4f;
                        canvas.drawLine(left, y, right, y, paint);
                    }

                    paint.setTextSize(10 * density);
                    paint.setColor(secondaryTextColor);
                    paint.setTextAlign(android.graphics.Paint.Align.RIGHT);
                    for (int step = 0; step <= 4; step++) {
                        float value = 100 - step * 25;
                        float y = top + height * step / 4f + 3 * density;
                        canvas.drawText(String.valueOf((int) value),
                                left - 7 * density, y, paint);
                    }

                    android.graphics.Path path = new android.graphics.Path();
                    for (int i = 0; i < count; i++) {
                        float x = count == 1 ? left
                                : left + width * i / (count - 1f);
                        float y = bottom - height * scores[i] / 100f;
                        if (i == 0) path.moveTo(x, y);
                        else path.lineTo(x, y);
                    }

                    paint.setColor(COLOR_INDIGO);
                    paint.setStyle(android.graphics.Paint.Style.STROKE);
                    paint.setStrokeWidth(3 * density);
                    paint.setStrokeCap(android.graphics.Paint.Cap.ROUND);
                    paint.setStrokeJoin(android.graphics.Paint.Join.ROUND);
                    canvas.drawPath(path, paint);

                    for (int i = 0; i < count; i++) {
                        float x = count == 1 ? left
                                : left + width * i / (count - 1f);
                        float y = bottom - height * scores[i] / 100f;
                        paint.setStyle(android.graphics.Paint.Style.FILL);
                        paint.setColor(COLOR_GOLD);
                        canvas.drawCircle(x, y, 4.5f * density, paint);
                        paint.setColor(COLOR_INDIGO);
                        canvas.drawCircle(x, y, 2.2f * density, paint);
                    }

                    paint.setTextAlign(android.graphics.Paint.Align.CENTER);
                    paint.setTextSize(10 * density);
                    paint.setColor(secondaryTextColor);
                    for (int i = 0; i < count; i++) {
                        float x = count == 1 ? left
                                : left + width * i / (count - 1f);
                        canvas.drawText(String.valueOf(i + 1),
                                x, getHeight() - 7 * density, paint);
                    }
                }
            };

            chartCard.addView(
                    graph,
                    new LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.MATCH_PARENT,
                            (int) (190 * getResources().getDisplayMetrics().density)
                    )
            );
            graph.setAlpha(0f);
            graph.setTranslationY(10f);
            graph.post(() -> graph.animate().alpha(1f).translationY(0f)
                    .setDuration(650)
                    .setInterpolator(new android.view.animation.DecelerateInterpolator())
                    .start());

            TextView chartLegend = new TextView(this);
            chartLegend.setText("● " + tr("Score") + " (%)");
            chartLegend.setTextSize(11);
            chartLegend.setTextColor(COLOR_INDIGO);
            chartLegend.setGravity(Gravity.CENTER);
            chartLegend.setPadding(0, 4, 0, 0);
            chartCard.addView(chartLegend);
        }

        LinearLayout.LayoutParams chartParams =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                );
        chartParams.setMargins(0, 0, 0, 16);
        parent.addView(chartCard, chartParams);
    }

    // ================= PERFORMANCE COMPARISON =================

    private void addPerformanceComparisonCard(
            LinearLayout parent,
            JSONArray history
    ) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(16, 16, 16, 16);

        GradientDrawable background = new GradientDrawable();
        background.setColor(cardColor);
        background.setCornerRadius(20);
        background.setStroke(1, darkMode
                ? Color.rgb(71, 85, 105)
                : Color.rgb(226, 232, 240));
        card.setBackground(background);
        card.setElevation(3);

        int count = history == null ? 0 : history.length();
        int recentCount = Math.min(5, count);
        int previousCount = Math.min(5, Math.max(0, count - recentCount));
        int recentTotal = 0;
        int previousTotal = 0;
        int allTotal = 0;
        int best = 0;

        for (int i = 0; i < count; i++) {
            JSONObject item = history.optJSONObject(i);
            if (item == null) continue;
            int score = Math.max(0, Math.min(100,
                    item.optInt("percentage", 0)));
            allTotal += score;
            best = Math.max(best, score);
            if (i >= count - recentCount) recentTotal += score;
            else if (i >= count - recentCount - previousCount) {
                previousTotal += score;
            }
        }

        int overallAverage = count == 0 ? 0 : allTotal / count;
        TextView overview = new TextView(this);
        overview.setText(tr("Overall average") + ": "
                + overallAverage + "%   •   "
                + tr("Best score") + ": " + best + "%");
        overview.setTextSize(13);
        overview.setTextColor(textColor);
        overview.setTypeface(null, Typeface.BOLD);
        applyDirection(overview);
        card.addView(overview);

        TextView recent = new TextView(this);
        int recentAverage = recentCount == 0 ? 0 : recentTotal / recentCount;
        recent.setText(tr("Last quizzes average") + ": "
                + recentAverage + "% (" + recentCount + ")");
        recent.setTextSize(13);
        recent.setTextColor(COLOR_INDIGO);
        recent.setPadding(0, 14, 0, 8);
        applyDirection(recent);
        card.addView(recent);

        TextView comparison = new TextView(this);
        comparison.setTextSize(14);
        comparison.setTypeface(null, Typeface.BOLD);
        comparison.setPadding(0, 4, 0, 4);
        applyDirection(comparison);

        if (previousCount == 0) {
            comparison.setText(tr("Complete at least two quizzes to compare performance."));
            comparison.setTextColor(secondaryTextColor);
        } else {
            int previousAverage = previousTotal / previousCount;
            int difference = recentAverage - previousAverage;
            String change;
            if (difference > 0) {
                change = "↑ +" + difference + " " + tr("percentage points")
                        + " · " + tr("Improving");
                comparison.setTextColor(COLOR_SUCCESS);
            } else if (difference < 0) {
                change = "↓ " + difference + " " + tr("percentage points")
                        + " · " + tr("Needs focus");
                comparison.setTextColor(Color.rgb(220, 38, 38));
            } else {
                change = "→ 0 " + tr("percentage points")
                        + " · " + tr("Stable performance");
                comparison.setTextColor(COLOR_GOLD);
            }
            comparison.setText(change);
            TextView previous = new TextView(this);
            previous.setText(tr("Previous quizzes average") + ": "
                    + previousAverage + "% (" + previousCount + ")");
            previous.setTextSize(12);
            previous.setTextColor(secondaryTextColor);
            previous.setPadding(0, 2, 0, 4);
            applyDirection(previous);
            card.addView(previous);
        }
        card.addView(comparison);

        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        params.setMargins(0, 0, 0, 16);
        parent.addView(card, params);
    }

    // ================= LEARNING STREAK CALCULATION =================

    private int[] getLearningStreakStats(JSONArray history) {

        Set<Long> studyDays = new TreeSet<>();
        Calendar calendar = Calendar.getInstance();

        for (int i = 0; i < history.length(); i++) {
            JSONObject item = history.optJSONObject(i);
            if (item == null) continue;

            long timestamp = item.optLong("date", 0);
            if (timestamp <= 0) continue;

            calendar.setTimeInMillis(timestamp);
            calendar.set(Calendar.HOUR_OF_DAY, 0);
            calendar.set(Calendar.MINUTE, 0);
            calendar.set(Calendar.SECOND, 0);
            calendar.set(Calendar.MILLISECOND, 0);
            studyDays.add(calendar.getTimeInMillis());
        }

        if (studyDays.isEmpty()) return new int[]{0, 0};

        calendar = Calendar.getInstance();
        calendar.set(Calendar.HOUR_OF_DAY, 0);
        calendar.set(Calendar.MINUTE, 0);
        calendar.set(Calendar.SECOND, 0);
        calendar.set(Calendar.MILLISECOND, 0);
        long today = calendar.getTimeInMillis();

        long latestDay = ((TreeSet<Long>) studyDays).last();
        Calendar latestCalendar = Calendar.getInstance();
        latestCalendar.setTimeInMillis(latestDay);

        Calendar yesterday = (Calendar) calendar.clone();
        yesterday.add(Calendar.DAY_OF_MONTH, -1);
        if (latestDay < yesterday.getTimeInMillis()
                || latestDay > today) {
            return new int[]{0, calculateBestStreak(studyDays)};
        }

        Calendar expectedDay = (Calendar) latestCalendar.clone();
        int current = 0;
        while (studyDays.contains(expectedDay.getTimeInMillis())) {
            current++;
            expectedDay.add(Calendar.DAY_OF_MONTH, -1);
        }

        return new int[]{current, calculateBestStreak(studyDays)};
    }

    private int calculateBestStreak(Set<Long> studyDays) {
        int best = 0;
        int run = 0;
        Calendar previousDay = null;

        for (Long day : new TreeSet<>(studyDays)) {
            Calendar currentDay = Calendar.getInstance();
            currentDay.setTimeInMillis(day);

            if (previousDay != null) {
                Calendar expectedNext = (Calendar) previousDay.clone();
                expectedNext.add(Calendar.DAY_OF_MONTH, 1);
                run = expectedNext.getTimeInMillis() == day ? run + 1 : 1;
            } else {
                run = 1;
            }

            best = Math.max(best, run);
            previousDay = currentDay;
        }
        return best;
    }

    // ================= STATISTIC CARD =================

    private void addDashboardCard(
            LinearLayout row,
            String icon,
            String value,
            String label,
            int accentColor
    ) {

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setGravity(Gravity.CENTER);
        card.setPadding(10, 16, 10, 16);
        card.setMinimumHeight(132);

        GradientDrawable shape = new GradientDrawable();
        shape.setColor(cardColor);
        shape.setCornerRadius(20);
        shape.setStroke(
                1,
                darkMode
                        ? Color.rgb(71, 85, 105)
                        : Color.rgb(226, 232, 240)
        );
        card.setBackground(shape);
        card.setElevation(3);

        TextView iconView = new TextView(this);
        iconView.setText(icon);
        iconView.setTextSize(22);
        iconView.setGravity(Gravity.CENTER);
        iconView.setPadding(0, 0, 0, 3);

        TextView valueView = new TextView(this);
        valueView.setText(value);
        valueView.setTextSize(19);
        valueView.setTextColor(accentColor);
        valueView.setTypeface(null, Typeface.BOLD);
        valueView.setGravity(Gravity.CENTER);
        valueView.setSingleLine(true);
        valueView.setTextScaleX(0.96f);
        valueView.setPadding(0, 7, 0, 5);

        TextView labelView = new TextView(this);
        labelView.setText(label);
        labelView.setTextSize(11);
        labelView.setTextColor(secondaryTextColor);
        labelView.setGravity(Gravity.CENTER);
        labelView.setMaxLines(2);
        labelView.setLineSpacing(1, 1.0f);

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

    // ================= UI HELPERS =================

    private void addSectionTitle(
            LinearLayout layout,
            String title
    ) {

                TextView text = new TextView(this);
        text.setText(title);
        text.setTextSize(19);
        text.setTextColor(textColor);
        text.setTypeface(null, Typeface.BOLD);
        text.setPadding(0, 26, 0, 16);
        text.setLetterSpacing(0.01f);
        applyDirection(text);

        layout.addView(text);
    }

    private void addActionCard(
            LinearLayout layout,
            String title,
            String subtitle
    ) {

                LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(22, 22, 22, 22);
        card.setClickable(true);
        card.setFocusable(true);
        card.setContentDescription(title + ". " + subtitle);

        applyDirection(card);

                GradientDrawable shape = new GradientDrawable();
        shape.setColor(cardColor);
        shape.setCornerRadius(23);

        shape.setStroke(
                1,
                darkMode
                        ? Color.rgb(71, 85, 105)
                        : Color.rgb(219, 226, 240)
        );

        card.setBackground(shape);
        card.setElevation(5);
        card.setClipToOutline(true);

card.setForeground(
        new android.graphics.drawable.RippleDrawable(
                android.content.res.ColorStateList.valueOf(
                        Color.argb(45, 79, 70, 229)
                ),
                null,
                null
        )
);
        TextView heading = new TextView(this);
        heading.setText(title);
        heading.setTextSize(18);
        heading.setPadding(0, 0, 0, 3);
        heading.setTextColor(textColor);
        heading.setTypeface(null, Typeface.BOLD);

        applyDirection(heading);

        TextView detail = new TextView(this);
        detail.setText(subtitle);
        detail.setTextSize(14);
        detail.setTextColor(secondaryTextColor);
        detail.setPadding(0, 8, 0, 0);
        detail.setLineSpacing(2, 1.0f);

        applyDirection(detail);

        card.addView(heading);
        card.addView(detail);

        if (title.contains("PDF")
                || title.contains("ملف PDF")) {

            card.setOnClickListener(
                    v -> openPdfPicker()
            );

        } else if (title.contains("Text")
                || title.contains("نص")) {

            card.setOnClickListener(
                    v -> showTextDialog()
            );

        } else if (title.contains("My Results")
                || title.contains("نتائجي")) {

            card.setOnClickListener(
                    v -> showResults()
            );

        } else if (title.contains("Quiz History")
                || title.contains("سجل الاختبارات")) {

            card.setOnClickListener(
                    v -> showHistory()
            );

        } else if (title.contains("Profile")
                || title.contains("الملف الشخصي")) {

            card.setOnClickListener(
                    v -> showProfile()
            );

        }

        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                );

        params.setMargins(0, 0, 0, 16);

        layout.addView(card, params);
    }


    // ================= VOICE AND RPG AUDIO =================
    private boolean isSoundEffectsEnabled() {
        return getSharedPreferences(SETTINGS_PREFS, MODE_PRIVATE).getBoolean("sound_effects_enabled", true);
    }
    private boolean isVoiceReplyEnabled() {
        return getSharedPreferences(SETTINGS_PREFS, MODE_PRIVATE).getBoolean("assistant_voice_replies", false);
    }
    private void releaseSoundGenerator() {
        if (soundToneGenerator != null) {
            try { soundToneGenerator.release(); } catch (Exception ignored) { }
            soundToneGenerator = null;
        }
    }
    private void playUiSound(int tone) {
        if (!isSoundEffectsEnabled() || isFinishing() || isDestroyed()) return;
        try {
            if (soundToneGenerator == null) soundToneGenerator = new ToneGenerator(AudioManager.STREAM_MUSIC, 72);
            soundToneGenerator.startTone(tone, 115);
        } catch (Exception ignored) { }
    }
    private void playRankUpSound() {
        if (!isSoundEffectsEnabled() || isFinishing() || isDestroyed()) return;
        final ToneGenerator player;
        try { player = new ToneGenerator(AudioManager.STREAM_MUSIC, 82); }
        catch (Exception error) { return; }
        player.startTone(ToneGenerator.TONE_PROP_BEEP, 180);
        new Handler(Looper.getMainLooper()).postDelayed(() ->
                player.startTone(ToneGenerator.TONE_PROP_ACK, 210), 190);
        new Handler(Looper.getMainLooper()).postDelayed(() -> {
            player.startTone(ToneGenerator.TONE_PROP_PROMPT, 420);
            new Handler(Looper.getMainLooper()).postDelayed(() -> {
                try { player.release(); } catch (Exception ignored) { }
            }, 460);
        }, 430);
    }
    private void initializeAssistantTts() {
        assistantTts = new TextToSpeech(this, status -> {
            if (status == TextToSpeech.SUCCESS && assistantTts != null) {
                int result = assistantTts.setLanguage(arabicMode ? new Locale("ar") : Locale.US);
                ttsReady = result != TextToSpeech.LANG_MISSING_DATA
                        && result != TextToSpeech.LANG_NOT_SUPPORTED;
                assistantTts.setSpeechRate(0.96f);
            }
        });
    }
    private void speakAssistantText(String text) {
        if (text == null || text.trim().isEmpty()) return;
        if (assistantTts == null) {
            initializeAssistantTts();
            Toast.makeText(this, tr("Voice is preparing. Try again."), Toast.LENGTH_SHORT).show();
            return;
        }
        if (!ttsReady) {
            Toast.makeText(this, tr("Text-to-speech language is unavailable on this device."), Toast.LENGTH_LONG).show();
            return;
        }
        try {
            assistantTts.setLanguage(arabicMode ? new Locale("ar") : Locale.US);
            assistantTts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "examify_assistant_reply");
        } catch (Exception ignored) { }
    }
    private void speakLatestAssistantReply(JSONArray conversation) {
        if (conversation == null) return;
        for (int i = conversation.length() - 1; i >= 0; i--) {
            JSONObject turn = conversation.optJSONObject(i);
            if (turn != null && "assistant".equals(turn.optString("role"))) {
                speakAssistantText(turn.optString("content", ""));
                return;
            }
        }
        Toast.makeText(this, tr("No assistant reply to read yet."), Toast.LENGTH_SHORT).show();
    }
    private void startVoiceInput(EditText target) {
        voiceInputTarget = target;
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            Toast.makeText(this, tr("Speech recognition is not available on this device."), Toast.LENGTH_LONG).show();
            return;
        }
        if (checkSelfPermission(android.Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{android.Manifest.permission.RECORD_AUDIO}, AUDIO_PERMISSION_REQUEST);
            return;
        }
        launchSpeechRecognition();
    }
    private void launchSpeechRecognition() {
        try {
            if (speechRecognizer != null) {
                speechRecognizer.cancel();
                speechRecognizer.destroy();
            }
            speechRecognizer = SpeechRecognizer.createSpeechRecognizer(this);
            speechRecognizer.setRecognitionListener(new RecognitionListener() {
                @Override public void onReadyForSpeech(Bundle params) {
                    Toast.makeText(NativeHomeActivity.this, tr("Listening..."), Toast.LENGTH_SHORT).show();
                }
                @Override public void onBeginningOfSpeech() { }
                @Override public void onRmsChanged(float rmsdB) { }
                @Override public void onBufferReceived(byte[] buffer) { }
                @Override public void onEndOfSpeech() { }
                @Override public void onError(int error) {
                    Toast.makeText(NativeHomeActivity.this, tr("Voice input could not be completed. Try again."), Toast.LENGTH_SHORT).show();
                }
                @Override public void onResults(Bundle results) {
                    if (voiceInputTarget == null || results == null) return;
                    java.util.ArrayList<String> matches = results.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
                    if (matches != null && !matches.isEmpty()) {
                        String existing = voiceInputTarget.getText().toString().trim();
                        String recognized = matches.get(0);
                        voiceInputTarget.setText(existing.isEmpty() ? recognized : existing + " " + recognized);
                        voiceInputTarget.setSelection(voiceInputTarget.getText().length());
                    }
                }
                @Override public void onPartialResults(Bundle partialResults) { }
                @Override public void onEvent(int eventType, Bundle params) { }
            });
            Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
            intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
            intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, arabicMode ? "ar" : "en-US");
            intent.putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true);
            intent.putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3);
            intent.putExtra(RecognizerIntent.EXTRA_PROMPT, arabicMode ? "تحدث الآن..." : "Speak now...");
            speechRecognizer.startListening(intent);
        } catch (Exception error) {
            Toast.makeText(this, tr("Unable to start voice input."), Toast.LENGTH_LONG).show();
        }
    }
    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == AUDIO_PERMISSION_REQUEST) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                launchSpeechRecognition();
            } else {
                Toast.makeText(this, tr("Microphone permission is required for voice input."), Toast.LENGTH_LONG).show();
            }
        }
    }

    // ================= BACKGROUND MUSIC =================

    private File getAmbientMusicFile() {
        return new File(getFilesDir(), MUSIC_FILE_NAME);
    }

    private boolean isMusicEnabled() {
        return getSharedPreferences(SETTINGS_PREFS, MODE_PRIVATE)
                .getBoolean("background_music_enabled", true);
    }

    private float getMusicVolume() {
        return getSharedPreferences(SETTINGS_PREFS, MODE_PRIVATE)
                .getInt("background_music_volume", 65) / 100f;
    }

    private void startAmbientMusic() {
        if (!homeScreenReady || isFinishing() || isDestroyed()
                || !isMusicEnabled() || ambientMusicPlayer != null
                || musicDownloadInProgress) {
            return;
        }

        File musicFile = getAmbientMusicFile();
        if (musicFile.exists() && musicFile.length() > 1024) {
            prepareAndPlayAmbientMusic(musicFile);
            return;
        }

        musicDownloadInProgress = true;
        Request request = new Request.Builder().url(MUSIC_URL).get().build();
        client.newCall(request).enqueue(new Callback() {
            @Override
            public void onFailure(Call call, IOException e) {
                musicDownloadInProgress = false;
            }

            @Override
            public void onResponse(Call call, Response response) throws IOException {
                try (Response closeable = response) {
                    if (!closeable.isSuccessful() || closeable.body() == null) {
                        return;
                    }
                    File temporary = new File(getFilesDir(), MUSIC_FILE_NAME + ".tmp");
                    try (InputStream input = closeable.body().byteStream();
                         FileOutputStream output = new FileOutputStream(temporary)) {
                        byte[] buffer = new byte[8192];
                        int count;
                        while ((count = input.read(buffer)) != -1) {
                            output.write(buffer, 0, count);
                        }
                        output.flush();
                    }
                    if (temporary.length() > 1024) {
                        File destination = getAmbientMusicFile();
                        if (destination.exists()) destination.delete();
                        if (!temporary.renameTo(destination)) {
                            try (InputStream input = new java.io.FileInputStream(temporary);
                                 FileOutputStream output = new FileOutputStream(destination)) {
                                byte[] buffer = new byte[8192];
                                int count;
                                while ((count = input.read(buffer)) != -1) {
                                    output.write(buffer, 0, count);
                                }
                            }
                            temporary.delete();
                        }
                    } else {
                        temporary.delete();
                    }
                } finally {
                    musicDownloadInProgress = false;
                }

                runOnUiThread(() -> {
                    if (homeScreenReady && isMusicEnabled() && !isFinishing()) {
                        File downloaded = getAmbientMusicFile();
                        if (downloaded.exists() && downloaded.length() > 1024) {
                            prepareAndPlayAmbientMusic(downloaded);
                        }
                    }
                });
            }
        });
    }

    private void prepareAndPlayAmbientMusic(File musicFile) {
        if (!homeScreenReady || !isMusicEnabled() || isFinishing()
                || ambientMusicPlayer != null) return;

        try {
            MediaPlayer player = new MediaPlayer();
            ambientMusicPlayer = player;
            player.setDataSource(musicFile.getAbsolutePath());
            player.setLooping(true);
            float volume = getMusicVolume();
            player.setVolume(volume, volume);
            player.setOnPreparedListener(mp -> {
                if (ambientMusicPlayer == mp && homeScreenReady && isMusicEnabled()) {
                    mp.start();
                } else {
                    mp.release();
                    if (ambientMusicPlayer == mp) ambientMusicPlayer = null;
                }
            });
            player.setOnErrorListener((mp, what, extra) -> {
                mp.release();
                if (ambientMusicPlayer == mp) ambientMusicPlayer = null;
                return true;
            });
            player.prepareAsync();
        } catch (Exception e) {
            if (ambientMusicPlayer != null) {
                try { ambientMusicPlayer.release(); } catch (Exception ignored) { }
                ambientMusicPlayer = null;
            }
        }
    }

    private void stopAmbientMusic() {
        MediaPlayer player = ambientMusicPlayer;
        ambientMusicPlayer = null;
        if (player != null) {
            try {
                if (player.isPlaying()) player.stop();
            } catch (Exception ignored) { }
            try { player.release(); } catch (Exception ignored) { }
        }
    }

    private void addSoundSettings(LinearLayout root) {
        addSectionTitle(root, tr("🎵 Sound & Music"));

        TextView info = new TextView(this);
        info.setText(tr("Play ambient music in the background while using the app."));
        info.setTextColor(secondaryTextColor);
        info.setTextSize(13);
        info.setPadding(0, 0, 0, 12);
        root.addView(info);

        Switch effectsSwitch = new Switch(this);
        effectsSwitch.setText(tr("RPG sound effects"));
        effectsSwitch.setTextColor(textColor);
        effectsSwitch.setChecked(isSoundEffectsEnabled());
        effectsSwitch.setPadding(0, 8, 0, 8);
        root.addView(effectsSwitch);
        effectsSwitch.setOnCheckedChangeListener((button, enabled) ->
                getSharedPreferences(SETTINGS_PREFS, MODE_PRIVATE).edit()
                        .putBoolean("sound_effects_enabled", enabled).apply());

        Switch voiceSwitch = new Switch(this);
        voiceSwitch.setText(tr("Speak assistant replies"));
        voiceSwitch.setTextColor(textColor);
        voiceSwitch.setChecked(isVoiceReplyEnabled());
        voiceSwitch.setPadding(0, 8, 0, 8);
        root.addView(voiceSwitch);
        voiceSwitch.setOnCheckedChangeListener((button, enabled) ->
                getSharedPreferences(SETTINGS_PREFS, MODE_PRIVATE).edit()
                        .putBoolean("assistant_voice_replies", enabled).apply());

        Switch musicSwitch = new Switch(this);
        musicSwitch.setText(tr("Background music"));
        musicSwitch.setTextColor(textColor);
        musicSwitch.setChecked(isMusicEnabled());
        musicSwitch.setPadding(0, 8, 0, 8);
        root.addView(musicSwitch);

        TextView volumeLabel = new TextView(this);
        volumeLabel.setText(tr("Music volume") + " • "
                + Math.round(getMusicVolume() * 100) + "%");
        volumeLabel.setTextColor(textColor);
        volumeLabel.setTextSize(14);
        volumeLabel.setPadding(0, 12, 0, 4);
        root.addView(volumeLabel);

        SeekBar volumeBar = new SeekBar(this);
        volumeBar.setMax(100);
        volumeBar.setProgress(Math.round(getMusicVolume() * 100));
        root.addView(volumeBar);

        musicSwitch.setOnCheckedChangeListener((button, enabled) -> {
            getSharedPreferences(SETTINGS_PREFS, MODE_PRIVATE).edit()
                    .putBoolean("background_music_enabled", enabled).apply();
            if (enabled) {
                startAmbientMusic();
            } else {
                stopAmbientMusic();
            }
        });

        volumeBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                int safeProgress = Math.max(0, progress);
                volumeLabel.setText(tr("Music volume") + " • " + safeProgress + "%");
                float volume = safeProgress / 100f;
                if (ambientMusicPlayer != null) {
                    try { ambientMusicPlayer.setVolume(volume, volume); } catch (Exception ignored) { }
                }
            }
            @Override public void onStartTrackingTouch(SeekBar seekBar) { }
            @Override public void onStopTrackingTouch(SeekBar seekBar) {
                getSharedPreferences(SETTINGS_PREFS, MODE_PRIVATE).edit()
                        .putInt("background_music_volume", seekBar.getProgress()).apply();
            }
        });
    }

    // ================= THEME AND LANGUAGE =================

    private void loadAppSettings() {

        SharedPreferences prefs =
                getSharedPreferences(
                        SETTINGS_PREFS,
                        MODE_PRIVATE
                );

        // Light Mode is the default.
        darkMode = prefs.getBoolean(
                "dark_mode",
                false
        );

        // Arabic is the default language.
        arabicMode = prefs.getBoolean(
                "arabic_mode",
                true
        );

        // Restore saved quiz defaults.
        questionCount = prefs.getInt(
                "default_question_count",
                10
        );
        currentDifficulty = prefs.getString(
                "default_difficulty",
                "Medium"
        );

        updateThemeColors();
    }

    private void updateThemeColors() {

        if (darkMode) {

            backgroundColor = COLOR_DARK_BG;
            cardColor = COLOR_DARK_CARD;
            textColor = Color.WHITE;

            secondaryTextColor =
                    Color.rgb(203, 213, 225);

        } else {

            backgroundColor = COLOR_LIGHT_BG;
            cardColor = COLOR_LIGHT_CARD;
            textColor = COLOR_NAVY;

            secondaryTextColor =
                    Color.rgb(100, 116, 139);
        }
    }

    private void applyDirection(View view) {

        view.setLayoutDirection(
                arabicMode
                        ? View.LAYOUT_DIRECTION_RTL
                        : View.LAYOUT_DIRECTION_LTR
        );

        if (view instanceof TextView) {

            ((TextView) view).setTextAlignment(
                    arabicMode
                            ? View.TEXT_ALIGNMENT_VIEW_START
                            : View.TEXT_ALIGNMENT_VIEW_START
            );
        }
    }

    private void toggleTheme() {

        darkMode = !darkMode;

        getSharedPreferences(
                SETTINGS_PREFS,
                MODE_PRIVATE
        ).edit()
                .putBoolean("dark_mode", darkMode)
                .apply();

        updateThemeColors();
        recreate();
    }

    private void toggleLanguage() {

        arabicMode = !arabicMode;

        getSharedPreferences(
                SETTINGS_PREFS,
                MODE_PRIVATE
        ).edit()
                .putBoolean("arabic_mode", arabicMode)
                .apply();

        recreate();
    }

        // =====================================================
    // PART 2: PDF - QUIZ GENERATION - QUESTIONS - RESULTS
    // =====================================================

    private String currentMaterial = "";
    private String currentQuizKind = "text";
    private String currentDifficulty = "Medium";
    private int questionCount = 10;

    private JSONArray quizReview = new JSONArray();

    private int currentScore = 0;

    // ================= PDF PICKER =================

    private void openPdfPicker() {

        Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
        intent.setType("application/pdf");
        intent.addCategory(Intent.CATEGORY_OPENABLE);

        startActivityForResult(
                Intent.createChooser(intent, "Select PDF"),
                PDF_REQUEST
        );
    }

    @Override
    protected void onActivityResult(
            int requestCode,
            int resultCode,
            Intent data
    ) {

        super.onActivityResult(
                requestCode,
                resultCode,
                data
        );

        if (requestCode == PDF_REQUEST
                && resultCode == RESULT_OK
                && data != null) {

            Uri pdfUri = data.getData();

            if (pdfUri != null) {

                extractPdfTextAndGenerateQuiz(pdfUri);
            }
        }
    }

    // ================= EXTRACT PDF TEXT =================

    private void extractPdfTextAndGenerateQuiz(Uri uri) {

        Toast.makeText(
                this,
                tr("Reading PDF..."),
                Toast.LENGTH_SHORT
        ).show();

        new Thread(() -> {

            PDDocument document = null;
            InputStream inputStream = null;

            try {

                PDFBoxResourceLoader.init(
                        getApplicationContext()
                );

                inputStream =
                        getContentResolver().openInputStream(uri);

                if (inputStream == null) {
                    throw new IOException("Unable to open PDF");
                }

                document = PDDocument.load(inputStream);

                PDFTextStripper stripper =
                        new PDFTextStripper();

                String extractedText =
                        stripper.getText(document);

                document.close();
                document = null;
                inputStream.close();
                inputStream = null;

                if (extractedText == null
                        || extractedText.trim().length() < 80) {

                    runOnUiThread(() -> {

                        new AlertDialog.Builder(this)
                                .setTitle(tr("Could not read PDF text"))
                                .setMessage(
                                        tr("This PDF may be scanned or contain no selectable text. Please try another PDF.")
                                )
                                .setPositiveButton(
                                        tr("OK"),
                                        null
                                )
                                .show();
                    });

                    return;
                }

                String finalText = extractedText.trim();

                runOnUiThread(() -> {

                    currentMaterial = finalText;
                    currentQuizKind = "pdf";

                    Toast.makeText(
                            this,
                            tr("PDF text extracted. Creating your quiz..."),
                            Toast.LENGTH_SHORT
                    ).show();

                    showQuizSetupDialog();
                });

            } catch (Exception e) {

                if (document != null) {
                    try {
                        document.close();
                    } catch (Exception ignored) {}
                }
                if (inputStream != null) {
                    try {
                        inputStream.close();
                    } catch (Exception ignored) {}
                }

                runOnUiThread(() -> {

                    Toast.makeText(
                            this,
                            tr("PDF reading failed") + ": "
                                    + e.getMessage(),
                            Toast.LENGTH_LONG
                    ).show();
                });
            }

        }).start();
    }

    // ================= TEXT INPUT =================

    private void showTextDialog() {

        LinearLayout container = new LinearLayout(this);
        container.setOrientation(LinearLayout.VERTICAL);
        container.setPadding(20, 15, 20, 10);
        applyDirection(container);

        EditText textInput = new EditText(this);

        textInput.setHint(
                tr("Enter your study text here...")
        );

        textInput.setMinLines(7);
        textInput.setGravity(
                Gravity.TOP | Gravity.START
        );

        textInput.setTextSize(15);
        textInput.setTextColor(textColor);
        textInput.setHintTextColor(secondaryTextColor);
        textInput.setPadding(15, 15, 15, 15);
        textInput.setLineSpacing(3, 1.05f);

        textInput.setBackground(
                createRoundedBackground(
                        cardColor,
                        Color.rgb(203, 213, 225),
                        15
                )
        );

        applyDirection(textInput);

        container.addView(
                textInput,
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        220
                )
        );

        AlertDialog dialog =
                new AlertDialog.Builder(this)
                        .setTitle(tr("Create Quiz from Text"))
                        .setView(container)
                        .setNegativeButton(
                                tr("Cancel"),
                                null
                        )
                        .setPositiveButton(
                                tr("Generate Quiz"),
                                null
                        )
                        .create();

        dialog.setOnShowListener(d -> {

            dialog.getButton(
                    AlertDialog.BUTTON_POSITIVE
            ).setOnClickListener(v -> {

                String material =
                        textInput.getText()
                                .toString()
                                .trim();

                if (material.length() < 80) {

                    textInput.setError(
                            tr("Please enter at least 80 characters.")
                    );
                    textInput.requestFocus();
                    return;
                }

                textInput.setError(null);
                currentMaterial = material;
                currentQuizKind = "text";

                dialog.dismiss();

                showQuizSetupDialog();
            });
        });

        dialog.show();
    }

    // ================= ROUNDED BACKGROUND =================

    private GradientDrawable createRoundedBackground(
            int color,
            int strokeColor,
            int radius
    ) {

        GradientDrawable drawable =
                new GradientDrawable();

        drawable.setColor(color);
        drawable.setCornerRadius(radius);
        drawable.setStroke(1, strokeColor);

        return drawable;
    }

    // ================= QUIZ SETUP =================

    private void showQuizSetupDialog() {

        LinearLayout container = new LinearLayout(this);
        container.setOrientation(LinearLayout.VERTICAL);
        container.setPadding(22, 15, 22, 10);
        applyDirection(container);

        TextView stepLabel = new TextView(this);
        stepLabel.setText(arabicMode
                ? "الخطوة 2 من 3  •  إعداد الاختبار"
                : "STEP 2 OF 3  •  QUIZ SETUP");
        stepLabel.setTextColor(Color.rgb(79, 70, 229));
        stepLabel.setTextSize(12);
        stepLabel.setTypeface(null, Typeface.BOLD);
        stepLabel.setPadding(0, 0, 0, 10);
        applyDirection(stepLabel);
        container.addView(stepLabel);

        TextView sourceSummary = new TextView(this);
        sourceSummary.setText(
                (arabicMode ? "المصدر: " : "SOURCE: ")
                        + (currentQuizKind.equals("pdf") ? "PDF" : (arabicMode ? "نص" : "Text"))
                        + "  •  "
                        + currentMaterial.trim().length()
                        + (arabicMode ? " حرف" : " characters")
        );
        sourceSummary.setTextColor(secondaryTextColor);
        sourceSummary.setTextSize(12);
        sourceSummary.setPadding(0, 0, 0, 14);
        applyDirection(sourceSummary);
        container.addView(sourceSummary);

        TextView countLabel = new TextView(this);
        countLabel.setText(
                arabicMode
                        ? "عدد الأسئلة"
                        : "Number of Questions"
        );

        countLabel.setTextColor(
        darkMode
                ? Color.WHITE
                : Color.rgb(30, 41, 59)
);
        countLabel.setTextSize(16);
        countLabel.setTypeface(null, Typeface.BOLD);
        applyDirection(countLabel);

        container.addView(countLabel);

        RadioGroup countGroup = new RadioGroup(this);
        countGroup.setOrientation(RadioGroup.HORIZONTAL);

        int[] counts = {5, 10, 15, 20, 30};

        for (int count : counts) {

            RadioButton button = new RadioButton(this);
            button.setText(String.valueOf(count));
            button.setTextColor(
        darkMode
                ? Color.WHITE
                : Color.rgb(30, 41, 59)
);
            button.setButtonTintList(
        android.content.res.ColorStateList.valueOf(
                Color.rgb(79, 70, 229)
        )
);
            button.setId(count);
            applyDirection(button);

            countGroup.addView(button);

            if (count == questionCount) {
                button.setChecked(true);
            }
        }

        applyDirection(countGroup);
        container.addView(countGroup);

        TextView difficultyLabel = new TextView(this);
        difficultyLabel.setText(
                arabicMode
                        ? "مستوى الصعوبة"
                        : "Difficulty"
        );

        difficultyLabel.setTextColor(
        darkMode
                ? Color.WHITE
                : Color.rgb(30, 41, 59)
);
        difficultyLabel.setTextSize(16);
        difficultyLabel.setTypeface(null, Typeface.BOLD);
        difficultyLabel.setPadding(0, 20, 0, 8);
        applyDirection(difficultyLabel);

        container.addView(difficultyLabel);

        RadioGroup difficultyGroup = new RadioGroup(this);
        difficultyGroup.setOrientation(RadioGroup.VERTICAL);

        String[] difficulties = {
                "Easy",
                "Medium",
                "Hard"
        };

        for (String difficulty : difficulties) {

            RadioButton button = new RadioButton(this);

            button.setText(
                    arabicMode
                            ? difficulty.equals("Easy")
                                ? "سهل"
                                : difficulty.equals("Medium")
                                    ? "متوسط"
                                    : "صعب"
                            : difficulty
            );

            button.setTag(difficulty);
            button.setTextColor(
        darkMode
                ? Color.WHITE
                : Color.rgb(30, 41, 59)
);
            button.setButtonTintList(
        android.content.res.ColorStateList.valueOf(
                Color.rgb(79, 70, 229)
        )
);
            applyDirection(button);

            difficultyGroup.addView(button);

            if (difficulty.equals(currentDifficulty)) {
                button.setChecked(true);
            }
        }

        applyDirection(difficultyGroup);
        container.addView(difficultyGroup);

        ScrollView setupScroll = new ScrollView(this);
        setupScroll.setFillViewport(true);
        setupScroll.addView(container);

        AlertDialog dialog =
                new AlertDialog.Builder(this)
                        .setTitle(
                                arabicMode
                                        ? "إعداد الاختبار"
                                        : "Quiz Setup"
                        )
                        .setView(setupScroll)
                        .setNegativeButton(
                                tr("Cancel"),
                                null
                        )
                        .setPositiveButton(
                                tr("Generate Quiz"),
                                null
                        )
                        .create();

        dialog.setOnShowListener(d -> {

            dialog.getButton(
                    AlertDialog.BUTTON_POSITIVE
            ).setOnClickListener(v -> {

                int selectedCount =
                        countGroup.getCheckedRadioButtonId();

                if (selectedCount > 0) {
                    questionCount = selectedCount;
                }

                int selectedDifficulty =
                        difficultyGroup.getCheckedRadioButtonId();

                if (selectedDifficulty != -1) {

                    RadioButton selected =
                            difficultyGroup.findViewById(
                                    selectedDifficulty
                            );

                    currentDifficulty =
                            selected.getTag().toString();
                }

                dialog.dismiss();

                generateQuiz();
            });
        });

        dialog.show();

if (dialog.getWindow() != null) {
        dialog.getWindow().setBackgroundDrawable(
            new android.graphics.drawable.ColorDrawable(
                    darkMode
                            ? Color.rgb(30, 41, 59)
                            : Color.WHITE
            )
    );
}
    
dialog.getButton(
        AlertDialog.BUTTON_POSITIVE
).setTextColor(
        darkMode
                ? Color.rgb(165, 180, 252)
                : Color.rgb(79, 70, 229)
);
        dialog.getButton(AlertDialog.BUTTON_POSITIVE)
        .setTextSize(14);

dialog.getButton(AlertDialog.BUTTON_POSITIVE)
        .setTypeface(null, Typeface.BOLD);

dialog.getButton(
        AlertDialog.BUTTON_NEGATIVE
).setTextColor(
        darkMode
                ? Color.rgb(203, 213, 225)
                : Color.rgb(100, 116, 139)
);
        dialog.getButton(AlertDialog.BUTTON_NEGATIVE)
        .setTextSize(14);

dialog.getButton(AlertDialog.BUTTON_NEGATIVE)
        .setTypeface(null, Typeface.BOLD);
    }
    // ================= GENERATE QUIZ =================

    private boolean isGeneratingQuiz = false;

    private void generateQuiz() {
        quizCorrectStreak = 0;

        if (isGeneratingQuiz) {
            return;
        }

        if (currentMaterial == null
                || currentMaterial.trim().length() < 80) {

            Toast.makeText(
                    this,
                    tr("Please enter at least 80 characters."),
                    Toast.LENGTH_LONG
            ).show();

            return;
        }

        String accessToken = getAccessToken();
        if (accessToken == null || accessToken.trim().isEmpty()) {
            Toast.makeText(
                    this,
                    tr("Please sign in first."),
                    Toast.LENGTH_LONG
            ).show();
            return;
        }

        isGeneratingQuiz = true;
        showLoadingDialog();

        try {

            JSONObject requestJson = new JSONObject();

            requestJson.put(
                    "material",
                    currentMaterial
            );

            requestJson.put(
                    "count",
                    questionCount
            );

            requestJson.put(
                    "difficulty",
                    currentDifficulty
            );

            requestJson.put(
                    "kind",
                    currentQuizKind
            );

            requestJson.put(
                    "language",
                    arabicMode ? "Arabic" : "English"
            );

            RequestBody body = RequestBody.create(
                    requestJson.toString(),
                    JSON_MEDIA_TYPE
            );

            Request request = new Request.Builder()
                    .url(FUNCTION_URL)
                    .addHeader(
                            "apikey",
                            SUPABASE_KEY
                    )
                    .addHeader(
                            "Content-Type",
                            "application/json"
                    )
                    .addHeader(
                            "Authorization",
                            "Bearer " + accessToken
                    )
                    .post(body)
                    .build();

            client.newCall(request).enqueue(
                    new Callback() {

                        @Override
                        public void onFailure(
                                Call call,
                                IOException e
                        ) {

                            runOnUiThread(() -> {

                                dismissLoadingDialog();
                                isGeneratingQuiz = false;

                                Toast.makeText(
                                        NativeHomeActivity.this,
                                        tr("Connection failed: ")
                                                + e.getMessage(),
                                        Toast.LENGTH_LONG
                                ).show();
                            });
                        }

                        @Override
                        public void onResponse(
                                Call call,
                                Response response
                        ) throws IOException {

                            String responseText =
                                    response.body() != null
                                            ? response.body().string()
                                            : "";
                            boolean responseSuccessful = response.isSuccessful();
                            response.close();

                            runOnUiThread(() -> {

                                dismissLoadingDialog();
                                isGeneratingQuiz = false;

                                try {

                                    if (!responseSuccessful) {

                                        Toast.makeText(
                                                NativeHomeActivity.this,
                                                "Server error: "
                                                        + responseText,
                                                Toast.LENGTH_LONG
                                        ).show();

                                        return;
                                    }

                                    JSONObject result =
                                            new JSONObject(responseText);

                                    JSONArray questions =
                                            result.optJSONArray("questions");

                                    if (questions == null) {

                                        Toast.makeText(
                                                NativeHomeActivity.this,
                                                tr("No questions available."),
                                                Toast.LENGTH_LONG
                                        ).show();

                                        return;
                                    }

                                    if (questions.length() == 0) {

                                        Toast.makeText(
                                                NativeHomeActivity.this,
                                                tr("No questions available."),
                                                Toast.LENGTH_LONG
                                        ).show();

                                        return;
                                    }

                                    currentQuestions = questions;

                                    selectedAnswers =
                                            new String[questions.length()];

                                    quizReview = new JSONArray();

                                    currentQuestionIndex = 0;
                                    currentScore = 0;
                                    quizResultSaved = false;

                                    showQuizQuestions();

                                } catch (Exception e) {

                                    Toast.makeText(
                                            NativeHomeActivity.this,
                                            "Invalid response: "
                                                    + e.getMessage(),
                                            Toast.LENGTH_LONG
                                    ).show();
                                }
                            });
                        }
                    }
            );

        } catch (Exception e) {

            dismissLoadingDialog();
            isGeneratingQuiz = false;

            Toast.makeText(
                    this,
                    e.getMessage(),
                    Toast.LENGTH_LONG
            ).show();
        }
    }

    // ================= LOADING DIALOG =================

    private Dialog loadingDialog;

    private void showLoadingDialog() {

        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER);
        box.setPadding(35, 30, 35, 30);

        ProgressBar progress = new ProgressBar(this);

        TextView message = new TextView(this);
        message.setText(tr("Generating your quiz..."));
        message.setTextColor(textColor);
        message.setTextSize(15);
        message.setGravity(Gravity.CENTER);
        message.setPadding(0, 20, 0, 0);

        box.addView(progress);
        box.addView(message);

        loadingDialog = new Dialog(this);

        loadingDialog.requestWindowFeature(
                Window.FEATURE_NO_TITLE
        );

        loadingDialog.setContentView(box);
        loadingDialog.setCancelable(false);

        Window window = loadingDialog.getWindow();

        if (window != null) {

            window.setBackgroundDrawableResource(
                    android.R.color.transparent
            );

            window.setLayout(
                    WindowManager.LayoutParams.MATCH_PARENT,
                    WindowManager.LayoutParams.WRAP_CONTENT
            );
        }

        loadingDialog.show();
    }

    private void dismissLoadingDialog() {

        if (loadingDialog != null
                && loadingDialog.isShowing()) {

            loadingDialog.dismiss();
        }
    }

    // ================= QUIZ QUESTIONS =================

    private void showQuizQuestions() {

        if (currentQuestions == null
                || currentQuestions.length() == 0) {

            Toast.makeText(
                    this,
                    tr("No questions available."),
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }

        if (currentQuestionIndex >= currentQuestions.length()) {

            showQuizScore();
            return;
        }

        renderQuizPage();
    }

    // ================= RENDER QUIZ PAGE =================

    private void renderQuizPage() {

        if (selectedAnswers == null
                || selectedAnswers.length != currentQuestions.length()) {
            selectedAnswers = new String[currentQuestions.length()];
        }

        JSONObject question =
                currentQuestions.optJSONObject(
                        currentQuestionIndex
                );

        if (question == null) {
            currentQuestionIndex++;
            showQuizQuestions();
            return;
        }

        JSONArray questionOptions = question.optJSONArray("options");
        if (question.optString("question", "").trim().isEmpty()
                || questionOptions == null
                || questionOptions.length() < 2) {
            Toast.makeText(
                    this,
                    tr("This question is invalid. Skipping it."),
                    Toast.LENGTH_SHORT
            ).show();
            currentQuestionIndex++;
            showQuizQuestions();
            return;
        }

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackground(createAnimatedStarfield());
        root.setPadding(20, 20, 20, 20);

        applyDirection(root);

        // TOP BAR

        LinearLayout topBar = new LinearLayout(this);
        topBar.setGravity(Gravity.CENTER_VERTICAL);
        topBar.setOrientation(LinearLayout.HORIZONTAL);
        applyDirection(topBar);

        TextView back = new TextView(this);
        back.setText("✕");
        back.setTextSize(23);
        back.setTextColor(textColor);
        back.setPadding(10, 5, 15, 5);

        back.setOnClickListener(v -> {

            new AlertDialog.Builder(this)
                    .setMessage(
                            arabicMode
                                    ? "هل تريد مغادرة الاختبار؟"
                                    : "Do you want to leave the quiz?"
                    )
                    .setNegativeButton(
                            tr("Cancel"),
                            null
                    )
                    .setPositiveButton(
                            arabicMode ? "خروج" : "Exit",
                            (dialog, which) -> {
                                currentQuestions = null;
                                selectedAnswers = null;
                                quizReview = new JSONArray();
                                currentQuestionIndex = 0;
                                selectedPage = 0;
                                buildHomeScreen();
                            }
                    )
                    .show();
        });

        topBar.addView(back);

        TextView progressText = new TextView(this);

        progressText.setText(
                tr("Question") + " "
                        + (currentQuestionIndex + 1)
                        + " / "
                        + currentQuestions.length()
        );

        progressText.setTextColor(textColor);
        progressText.setTextSize(15);
        progressText.setTypeface(null, Typeface.BOLD);

        topBar.addView(
                progressText,
                new LinearLayout.LayoutParams(
                        0,
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                        1
                )
        );

        root.addView(topBar);

        // PROGRESS BAR

        ProgressBar progress = new ProgressBar(
                this,
                null,
                android.R.attr.progressBarStyleHorizontal
        );

        progress.setMax(currentQuestions.length());

        progress.setProgress(
                currentQuestionIndex + 1
        );

        if (android.os.Build.VERSION.SDK_INT >= 21) {

            progress.setProgressTintList(
                    android.content.res.ColorStateList.valueOf(
                            COLOR_INDIGO
                    )
            );
        }

        LinearLayout.LayoutParams progressParams =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        10
                );

        progressParams.setMargins(0, 18, 0, 25);

        root.addView(progress, progressParams);

        // QUESTION CARD

        LinearLayout questionCard =
                new LinearLayout(this);

        questionCard.setOrientation(
                LinearLayout.VERTICAL
        );
        applyDirection(questionCard);

        questionCard.setPadding(
                20, 25, 20, 25
        );

        questionCard.setBackground(
                createRoundedBackground(
                        cardColor,
                        darkMode
                                ? Color.rgb(71, 85, 105)
                                : Color.rgb(226, 232, 240),
                        22
                )
        );

        TextView questionTitle =
                new TextView(this);

        questionTitle.setText(
                question.optString("question", "")
        );

        questionTitle.setTextColor(textColor);
        questionTitle.setTextSize(19);
        questionTitle.setTypeface(null, Typeface.BOLD);
        questionTitle.setLineSpacing(7, 1);

        applyDirection(questionTitle);

        questionCard.addView(questionTitle);

        LinearLayout.LayoutParams questionParams =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                );

        root.addView(questionCard, questionParams);

        // OPTIONS

        JSONArray options = questionOptions;

        RadioGroup optionsGroup =
                new RadioGroup(this);

        optionsGroup.setOrientation(
                RadioGroup.VERTICAL
        );
        applyDirection(optionsGroup);

        optionsGroup.setPadding(0, 20, 0, 10);

        String previousAnswer =
                selectedAnswers != null
                        && currentQuestionIndex < selectedAnswers.length
                        ? selectedAnswers[currentQuestionIndex]
                        : null;

        for (int i = 0; i < options.length(); i++) {

            String optionText =
                    options.optString(i);

            RadioButton option =
                    new RadioButton(this);

            option.setText(optionText);
            option.setTextColor(textColor);
            option.setTextSize(15);
            option.setPadding(15, 13, 15, 13);

            option.setId(i + 1);

            option.setBackground(
                    createRoundedBackground(
                            cardColor,
                            darkMode
                                    ? Color.rgb(71, 85, 105)
                                    : Color.rgb(226, 232, 240),
                            15
                    )
            );

            LinearLayout.LayoutParams optionParams =
                    new LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.MATCH_PARENT,
                            LinearLayout.LayoutParams.WRAP_CONTENT
                    );

            optionParams.setMargins(0, 5, 0, 5);

            optionsGroup.addView(option, optionParams);

            if (optionText.equals(previousAnswer)) {
                option.setChecked(true);
            }
        }

        ScrollView optionsScroll = new ScrollView(this);
        optionsScroll.addView(optionsGroup);

        root.addView(
                optionsScroll,
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        0,
                        1
                )
        );

        // NEXT BUTTON

        TextView nextButton = new TextView(this);

        boolean lastQuestion =
                currentQuestionIndex
                        == currentQuestions.length() - 1;

        nextButton.setText(
                lastQuestion
                        ? tr("Finish Quiz")
                        : tr("Next Question")
        );

        nextButton.setTextColor(Color.WHITE);
        nextButton.setTextSize(16);
        nextButton.setTypeface(null, Typeface.BOLD);
        nextButton.setGravity(Gravity.CENTER);
        nextButton.setPadding(20, 17, 20, 17);

        nextButton.setBackground(
                createRoundedBackground(
                        COLOR_INDIGO,
                        COLOR_INDIGO,
                        16
                )
        );

        nextButton.setOnClickListener(v -> {

            int selectedId =
                    optionsGroup.getCheckedRadioButtonId();

            if (selectedId == -1) {

                Toast.makeText(
                        this,
                        tr("Please select an answer."),
                        Toast.LENGTH_SHORT
                ).show();

                return;
            }

            nextButton.setEnabled(false);

            RadioButton selected =
                    optionsGroup.findViewById(selectedId);

            if (selectedAnswers == null
                    || currentQuestionIndex >= selectedAnswers.length) {
                Toast.makeText(
                        this,
                        tr("Unable to save this answer. Please try again."),
                        Toast.LENGTH_SHORT
                ).show();
                nextButton.setEnabled(true);
                return;
            }

            selectedAnswers[currentQuestionIndex] = selected.getText().toString();
            JSONObject activeQuestion = currentQuestions.optJSONObject(currentQuestionIndex);
            int answerIndex = activeQuestion == null ? -1 : getCorrectAnswerIndex(activeQuestion);
            JSONArray activeOptions = activeQuestion == null ? null : activeQuestion.optJSONArray("options");
            boolean correctNow = activeOptions != null && answerIndex >= 0 && answerIndex < activeOptions.length()
                    && selected.getText().toString().trim().equalsIgnoreCase(activeOptions.optString(answerIndex).trim());
            if (correctNow) {
                playUiSound(ToneGenerator.TONE_PROP_ACK);
                quizCorrectStreak++;
                if (quizCorrectStreak >= 3) showCriticalAnswerAnimation();
            } else {
                playUiSound(ToneGenerator.TONE_PROP_NACK);
                quizCorrectStreak = 0;
                selected.animate().translationX(sidebarDp(5)).setDuration(55)
                        .withEndAction(() -> selected.animate().translationX(0).setDuration(55).start()).start();
            }
            currentQuestionIndex++;

            showQuizQuestions();
        });

        LinearLayout.LayoutParams buttonParams =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                );

        buttonParams.setMargins(0, 15, 0, 5);

        root.addView(nextButton, buttonParams);

        setContentView(root);
        root.setAlpha(0f);
        root.setTranslationX(sidebarDp(arabicMode ? -24 : 24));
        root.animate().alpha(1f).translationX(0f).setDuration(260)
                .setInterpolator(new android.view.animation.DecelerateInterpolator()).start();
    }

    // ================= QUIZ SCORE =================

    private void showQuizScore() {

        if (currentQuestions == null || currentQuestions.length() == 0) {
            Toast.makeText(
                    this,
                    tr("No questions available."),
                    Toast.LENGTH_SHORT
            ).show();
            return;
        }

        if (quizResultSaved) {
            return;
        }

        quizResultSaved = true;
        currentScore = 0;
        quizReview = new JSONArray();

        for (int i = 0; i < currentQuestions.length(); i++) {

            JSONObject question =
                    currentQuestions.optJSONObject(i);

            if (question == null) {
                // Preserve the question count and review alignment even if
                // the AI response contains a malformed/null question item.
                JSONObject unavailableItem = new JSONObject();
                try {
                    unavailableItem.put(
                            "question",
                            arabicMode ? "سؤال غير متاح" : "Question unavailable"
                    );
                    unavailableItem.put("options", new JSONArray());
                    unavailableItem.put("selected", "");
                    unavailableItem.put("correct", -1);
                    unavailableItem.put("correct_text", "");
                    unavailableItem.put("is_correct", false);
                    unavailableItem.put("explanation", "");
                    quizReview.put(unavailableItem);
                } catch (Exception ignored) {}
                continue;
            }

            String selected =
                    selectedAnswers == null || i >= selectedAnswers.length
                            || selectedAnswers[i] == null
                            ? ""
                            : selectedAnswers[i].trim();

            int correctIndex =
                    getCorrectAnswerIndex(question);

            JSONArray options =
                    question.optJSONArray("options");

            String correctText = "";

            if (options != null
                    && correctIndex >= 0
                    && correctIndex < options.length()) {

                correctText =
                        options.optString(correctIndex);
            }

            // An unanswered question or an unresolved answer key
            // must never be counted as a correct answer.
            boolean isCorrect =
                    correctIndex >= 0
                            && !selected.isEmpty()
                            && !correctText.isEmpty()
                            && selected.equalsIgnoreCase(correctText);

            if (isCorrect) {
                currentScore++;
            }

            JSONObject reviewItem = new JSONObject();

            try {

                reviewItem.put(
                        "question",
                        question.optString("question", "")
                );

                reviewItem.put(
                        "options",
                        options == null
                                ? new JSONArray()
                                : options
                );

                reviewItem.put(
                        "selected",
                        selected
                );

                reviewItem.put(
                        "correct",
                        correctIndex
                );

                reviewItem.put(
                        "correct_text",
                        correctText
                );

                reviewItem.put(
                        "is_correct",
                        isCorrect
                );

                reviewItem.put(
                        "explanation",
                        question.optString("explanation", "")
                );

                quizReview.put(reviewItem);

            } catch (Exception ignored) {}
        }

        saveQuizResult();

        showScoreScreen();
    }

    // ================= FIND CORRECT ANSWER =================

    private int getCorrectAnswerIndex(
            JSONObject question
    ) {

        Object answer =
                question.opt("answer");

        JSONArray options =
                question.optJSONArray("options");

        if (answer == null || options == null) {
            return -1;
        }

        if (answer instanceof Number) {

            int index =
                    ((Number) answer).intValue();

            if (index >= 0 && index < options.length()) {
                return index;
            }

            if (index > 0 && index <= options.length()) {
                return index - 1;
            }

            return -1;
        }

        String answerText = String.valueOf(answer).trim();

        // Support answers such as A, B, C, D.

        if (answerText.matches("(?i)^[A-Z]$")) {

            int index =
                    Character.toUpperCase(
                            answerText.charAt(0)
                    ) - 'A';

            if (index >= 0 && index < options.length()) {
                return index;
            }
        }

        // Support numeric answers stored as strings.

        try {

            int index = Integer.parseInt(answerText);

            if (index >= 0 && index < options.length()) {
                return index;
            }

            if (index > 0 && index <= options.length()) {
                return index - 1;
            }

        } catch (Exception ignored) {}

        // Support answers stored as option text.

        for (int i = 0; i < options.length(); i++) {

            if (options.optString(i)
                    .equalsIgnoreCase(answerText)) {

                return i;
            }
        }

        return -1;
    }

    // ================= SAVE QUIZ RESULT =================

    private void saveQuizResult() {

        JSONArray history = getSavedHistory();

        JSONObject result = new JSONObject();

        try {

            int total = currentQuestions.length();

            int percentage =
                    total == 0
                            ? 0
                            : currentScore * 100 / total;

            result.put("score", currentScore);
            result.put("total", total);
            result.put("percentage", percentage);
            result.put("date", System.currentTimeMillis());

            result.put(
                    "difficulty",
                    currentDifficulty
            );

            result.put(
                    "kind",
                    currentQuizKind
            );

            result.put(
                    "review",
                    quizReview
            );

            history.put(result);

            if (currentUserId != null && !currentUserId.isEmpty()) {
                getSharedPreferences(
                        HISTORY_PREFS + "_" + currentUserId,
                        MODE_PRIVATE
                ).edit()
                        .putString(
                                HISTORY_KEY,
                                history.toString()
                        )
                        .apply();
            }

            int earnedXP =
                    10 + (currentScore * 5);

            addXP(earnedXP);

        } catch (Exception e) {

            e.printStackTrace();
        }
    }

    // ================= SCORE SCREEN =================

    private void showScoreScreen() {

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER);
        root.setPadding(25, 30, 25, 30);
        root.setBackgroundColor(backgroundColor);

        TextView trophy = new TextView(this);
        trophy.setText("🏆");
        trophy.setTextSize(65);
        trophy.setGravity(Gravity.CENTER);

        root.addView(trophy);
        trophy.setScaleX(.55f); trophy.setScaleY(.55f); trophy.setRotation(-12f);
        trophy.animate().scaleX(1f).scaleY(1f).rotation(0f).setDuration(650)
                .setInterpolator(new android.view.animation.OvershootInterpolator()).start();

        TextView title = new TextView(this);
        title.setText(tr("Quiz Completed!"));
        title.setTextSize(26);
        title.setTextColor(textColor);
        title.setTypeface(null, Typeface.BOLD);
        title.setGravity(Gravity.CENTER);
        title.setPadding(0, 20, 0, 10);

        root.addView(title);

        int total = currentQuestions.length();

        int percentage =
                total == 0
                        ? 0
                        : currentScore * 100 / total;

        TextView score = new TextView(this);

        score.setText(
                currentScore + " / " + total
        );

        score.setTextSize(42);
        score.setScaleX(.8f); score.setScaleY(.8f);
        score.animate().scaleX(1f).scaleY(1f).setStartDelay(180).setDuration(420).start();
        score.setTextColor(COLOR_INDIGO);
        score.setTypeface(null, Typeface.BOLD);
        score.setGravity(Gravity.CENTER);
        score.setPadding(0, 15, 0, 5);

        root.addView(score);

        TextView percentageText = new TextView(this);

        percentageText.setText(
                percentage + "%"
        );

        percentageText.setTextSize(23);
        percentageText.setTextColor(COLOR_GOLD);
        percentageText.setTypeface(null, Typeface.BOLD);
        percentageText.setGravity(Gravity.CENTER);

        root.addView(percentageText);
        percentageText.setAlpha(0f);
        percentageText.animate().alpha(1f).setStartDelay(260).setDuration(500).start();
        if (percentage == 100) {
            title.setText(arabicMode ? "🏆 اختبار مثالي!" : "🏆 PERFECT QUIZ!");
            title.setTextColor(COLOR_GOLD);
            trophy.animate().rotationBy(12f).setDuration(180)
                    .withEndAction(() -> trophy.animate().rotationBy(-12f).setDuration(180).start()).start();
        }

        TextView xp = new TextView(this);

        xp.setText(
                "⭐ " + (10 + currentScore * 5) + " XP"
        );

        xp.setTextSize(19);
        xp.setTextColor(COLOR_GOLD);
        xp.setGravity(Gravity.CENTER);
        xp.setPadding(0, 15, 0, 25);

        root.addView(xp);

        TextView rank = new TextView(this);

        rank.setText(
                getRankName()
                        + " • LEVEL "
                        + getPlayerLevel()
        );

        rank.setTextSize(16);
        rank.setTextColor(textColor);
        rank.setGravity(Gravity.CENTER);

        root.addView(rank);

        TextView reviewButton = createPrimaryButton(
                tr("Review answers")
        );

        reviewButton.setOnClickListener(
                v -> showMistakes(quizReview)
        );

        LinearLayout.LayoutParams reviewParams =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                );

        reviewParams.setMargins(0, 30, 0, 10);

        root.addView(reviewButton, reviewParams);

        TextView homeButton = createSecondaryButton(
                tr("Home")
        );

        homeButton.setOnClickListener(v -> {
            selectedPage = 0;
            currentQuestions = null;
            selectedAnswers = null;
            quizReview = new JSONArray();
            currentQuestionIndex = 0;
            buildHomeScreen();
        });

        root.addView(
                homeButton,
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                )
        );

        setContentView(root);
        root.setAlpha(0f);
        root.animate().alpha(1f).setDuration(280).start();
    }

    // ================= BUTTON HELPERS =================

    private TextView createPrimaryButton(String text) {

        TextView button = new TextView(this);

        button.setText(text);
        button.setTextColor(Color.WHITE);
        button.setTextSize(16);
        button.setTypeface(null, Typeface.BOLD);
        button.setGravity(Gravity.CENTER);
        button.setPadding(18, 17, 18, 17);

        button.setBackground(
                createRoundedBackground(
                        COLOR_INDIGO,
                        COLOR_INDIGO,
                        16
                )
        );

        return button;
    }

    private TextView createSecondaryButton(String text) {

        TextView button = new TextView(this);

        button.setText(text);
        button.setTextColor(textColor);
        button.setTextSize(16);
        button.setGravity(Gravity.CENTER);
        button.setPadding(18, 17, 18, 17);

        button.setBackground(
                createRoundedBackground(
                        cardColor,
                        darkMode
                                ? Color.rgb(71, 85, 105)
                                : Color.rgb(203, 213, 225),
                        16
                )
        );

        return button;
    }

    // ================= QUIZ HISTORY DATA =================

    private JSONArray getSavedHistory() {

        // Keep quiz history isolated between signed-in accounts.
        if (currentUserId == null || currentUserId.isEmpty()) {
            return new JSONArray();
        }

        String accountHistoryPrefs = HISTORY_PREFS + "_" + currentUserId;
        String saved = getSharedPreferences(
                accountHistoryPrefs,
                MODE_PRIVATE
        ).getString(
                HISTORY_KEY,
                "[]"
        );

        try {

            return new JSONArray(saved);

        } catch (Exception e) {

            return new JSONArray();
        }
    }

    // ================= RESULTS =================

    private void showResults() {

        JSONArray history = getSavedHistory();

        LinearLayout root = createPageRoot();

        addPageHeader(
                root,
                tr("📈 My Results")
        );

        int totalQuizzes = history.length();
        int totalCorrect = 0;
        int totalQuestions = 0;
        int best = 0;

        for (int i = 0; i < history.length(); i++) {
            JSONObject item = history.optJSONObject(i);
            if (item == null) continue;

            totalCorrect += item.optInt("score", 0);
            totalQuestions += item.optInt("total", 0);
            best = Math.max(best, item.optInt("percentage", 0));
        }

        int accuracy = totalQuestions == 0
                ? 0
                : totalCorrect * 100 / totalQuestions;

        addSectionTitle(root, tr("Performance summary"));

        addResultRow(
                root,
                "📝",
                tr("Quizzes"),
                String.valueOf(totalQuizzes)
        );

        addResultRow(
                root,
                "🎯",
                tr("Accuracy"),
                accuracy + "%"
        );

        addResultRow(
                root,
                "🏆",
                tr("Best score"),
                best + "%"
        );

        addResultRow(
                root,
                "⭐",
                tr("Total XP"),
                getTotalXP() + " XP"
        );

        // OVERALL ACCURACY PROGRESS
        LinearLayout accuracyCard = new LinearLayout(this);
        accuracyCard.setOrientation(LinearLayout.VERTICAL);
        accuracyCard.setPadding(18, 18, 18, 18);
        accuracyCard.setBackground(
                createRoundedBackground(
                        cardColor,
                        darkMode
                                ? Color.rgb(71, 85, 105)
                                : Color.rgb(226, 232, 240),
                        18
                )
        );

        TextView accuracyTitle = new TextView(this);
        accuracyTitle.setText(tr("Overall accuracy"));
        accuracyTitle.setTextSize(15);
        accuracyTitle.setTextColor(textColor);
        accuracyTitle.setTypeface(null, Typeface.BOLD);
        accuracyCard.addView(accuracyTitle);

        ProgressBar accuracyProgress = new ProgressBar(
                this,
                null,
                android.R.attr.progressBarStyleHorizontal
        );
        accuracyProgress.setMax(100);
        accuracyProgress.setProgress(accuracy);

        if (android.os.Build.VERSION.SDK_INT >= 21) {
            accuracyProgress.setProgressTintList(
                    android.content.res.ColorStateList.valueOf(COLOR_INDIGO)
            );
            accuracyProgress.setProgressBackgroundTintList(
                    android.content.res.ColorStateList.valueOf(
                            darkMode
                                    ? Color.rgb(71, 85, 105)
                                    : Color.rgb(226, 232, 240)
                    )
            );
        }

        LinearLayout.LayoutParams accuracyProgressParams =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        12
                );
        accuracyProgressParams.setMargins(0, 14, 0, 8);
        accuracyCard.addView(accuracyProgress, accuracyProgressParams);

        TextView accuracyCaption = new TextView(this);
        accuracyCaption.setText(
                totalQuestions == 0
                        ? tr("Complete a quiz to calculate your accuracy.")
                        : totalCorrect + " / " + totalQuestions
                                + " " + tr("correct answers")
        );
        accuracyCaption.setTextSize(12);
        accuracyCaption.setTextColor(secondaryTextColor);
        accuracyCard.addView(accuracyCaption);

        LinearLayout.LayoutParams accuracyCardParams =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                );
        accuracyCardParams.setMargins(0, 4, 0, 18);
        root.addView(accuracyCard, accuracyCardParams);

        // COMPARE THE MOST RECENT FIVE QUIZZES WITH THE PREVIOUS FIVE
        addSectionTitle(root, tr("Progress comparison"));

        if (totalQuizzes == 0) {
            TextView empty = new TextView(this);
            empty.setText(tr("Your results will appear here after your first quiz."));
            empty.setTextSize(14);
            empty.setTextColor(secondaryTextColor);
            empty.setGravity(Gravity.CENTER);
            empty.setPadding(16, 24, 16, 24);
            root.addView(empty);
        } else {
            int recentStart = Math.max(0, totalQuizzes - 5);
            int recentCount = totalQuizzes - recentStart;
            int recentTotal = 0;

            for (int i = recentStart; i < totalQuizzes; i++) {
                JSONObject item = history.optJSONObject(i);
                if (item != null) {
                    recentTotal += item.optInt("percentage", 0);
                }
            }

            int recentAverage = recentCount == 0
                    ? 0
                    : recentTotal / recentCount;

            addResultRow(
                    root,
                    "📌",
                    tr("Recent average"),
                    recentAverage + "%"
            );

            int previousStart = Math.max(0, recentStart - 5);
            int previousCount = recentStart - previousStart;

            if (previousCount > 0) {
                int previousTotal = 0;

                for (int i = previousStart; i < recentStart; i++) {
                    JSONObject item = history.optJSONObject(i);
                    if (item != null) {
                        previousTotal += item.optInt("percentage", 0);
                    }
                }

                int previousAverage = previousTotal / previousCount;
                int difference = recentAverage - previousAverage;

                String comparison;
                if (difference > 0) {
                    comparison = "+" + difference + "% " + tr("Improvement");
                } else if (difference < 0) {
                    comparison = difference + "% " + tr("Needs focus");
                } else {
                    comparison = tr("No change");
                }

                addResultRow(
                        root,
                        difference > 0 ? "📈" : difference < 0 ? "📉" : "➖",
                        tr("Compared with previous quizzes"),
                        comparison
                );
            } else {
                TextView comparisonHint = new TextView(this);
                comparisonHint.setText(
                        tr("Complete at least six quizzes to compare recent and previous performance.")
                );
                comparisonHint.setTextSize(12);
                comparisonHint.setTextColor(secondaryTextColor);
                comparisonHint.setPadding(4, 4, 4, 16);
                root.addView(comparisonHint);
            }
        }

        TextView historyButton = createPrimaryButton(
                tr("Quiz History")
        );

        historyButton.setOnClickListener(
                v -> showHistory()
        );

        root.addView(historyButton, pageButtonParams());

        setScrollablePage(root);
    }

    private void addResultRow(
            LinearLayout root,
            String icon,
            String label,
            String value
    ) {

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setPadding(18, 20, 18, 20);

        card.setBackground(
                createRoundedBackground(
                        cardColor,
                        darkMode
                                ? Color.rgb(71, 85, 105)
                                : Color.rgb(226, 232, 240),
                        17
                )
        );

        TextView iconView = new TextView(this);
        iconView.setText(icon);
        iconView.setTextSize(25);

        card.addView(iconView);

        TextView labelView = new TextView(this);
        labelView.setText(label);
        labelView.setTextSize(15);
        labelView.setTextColor(textColor);
        labelView.setPadding(15, 0, 10, 0);

        card.addView(
                labelView,
                new LinearLayout.LayoutParams(
                        0,
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                        1
                )
        );

        TextView valueView = new TextView(this);
        valueView.setText(value);
        valueView.setTextSize(17);
        valueView.setTextColor(COLOR_INDIGO);
        valueView.setTypeface(null, Typeface.BOLD);

        card.addView(valueView);

        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                );

        params.setMargins(0, 0, 0, 12);

        root.addView(card, params);
    }

    // ================= HISTORY SCREEN =================

    private void showHistory() {
        showHistory(0);
    }

    // Filter: 0 = all, 1 = strong (80%+), 2 = practice (50-79%), 3 = needs review (<50%)
    private void showHistory(int filter) {

        JSONArray history = getSavedHistory();

        LinearLayout root = createPageRoot();

        addPageHeader(
                root,
                tr("📜 Quiz History")
        );

        LinearLayout filters = new LinearLayout(this);
        filters.setOrientation(LinearLayout.HORIZONTAL);
        filters.setGravity(Gravity.CENTER);
        applyDirection(filters);

        String[] filterLabels = {
                tr("All"),
                tr("Strong"),
                tr("Practice"),
                tr("Needs review")
        };

        for (int f = 0; f < filterLabels.length; f++) {
            final int selectedFilter = f;
            TextView filterButton = f == filter
                    ? createPrimaryButton(filterLabels[f])
                    : createSecondaryButton(filterLabels[f]);

            filterButton.setTextSize(11);
            filterButton.setPadding(5, 12, 5, 12);
            LinearLayout.LayoutParams filterParams =
                    new LinearLayout.LayoutParams(
                            0,
                            LinearLayout.LayoutParams.WRAP_CONTENT,
                            1
                    );
            filterParams.setMargins(3, 0, 3, 14);
            filters.addView(filterButton, filterParams);

            filterButton.setOnClickListener(
                    v -> showHistory(selectedFilter)
            );
        }

        root.addView(filters);

        int matchingCount = 0;
        for (int i = 0; i < history.length(); i++) {
            JSONObject item = history.optJSONObject(i);
            if (item == null) continue;

            int percentage = item.optInt("percentage", 0);
            boolean matches = filter == 0
                    || (filter == 1 && percentage >= 80)
                    || (filter == 2 && percentage >= 50 && percentage < 80)
                    || (filter == 3 && percentage < 50);

            if (matches) matchingCount++;
        }

        TextView countLabel = new TextView(this);
        countLabel.setText(
                matchingCount + " " + tr("of") + " " + history.length()
                        + " " + tr("quizzes")
        );
        countLabel.setTextSize(12);
        countLabel.setTextColor(secondaryTextColor);
        countLabel.setPadding(3, 0, 3, 12);
        root.addView(countLabel);

        if (history.length() == 0) {

            TextView empty = new TextView(this);
            empty.setText(tr("No quizzes yet."));
            empty.setTextColor(secondaryTextColor);
            empty.setTextSize(16);
            empty.setGravity(Gravity.CENTER);
            empty.setPadding(15, 50, 15, 50);
            root.addView(empty);

        } else if (matchingCount == 0) {

            TextView emptyFilter = new TextView(this);
            emptyFilter.setText(tr("No quizzes match this filter."));
            emptyFilter.setTextColor(secondaryTextColor);
            emptyFilter.setTextSize(14);
            emptyFilter.setGravity(Gravity.CENTER);
            emptyFilter.setPadding(15, 35, 15, 35);
            root.addView(emptyFilter);

        } else {

            for (int i = history.length() - 1; i >= 0; i--) {

                JSONObject item = history.optJSONObject(i);
                if (item == null) continue;

                final int index = i;
                int score = item.optInt("score", 0);
                int total = item.optInt("total", 0);
                int percentage = item.optInt("percentage", 0);

                boolean matches = filter == 0
                        || (filter == 1 && percentage >= 80)
                        || (filter == 2 && percentage >= 50 && percentage < 80)
                        || (filter == 3 && percentage < 50);

                if (!matches) continue;

                int statusColor = percentage >= 80
                        ? COLOR_SUCCESS
                        : percentage >= 50
                                ? COLOR_GOLD
                                : Color.rgb(220, 70, 70);

                String statusText = percentage >= 80
                        ? tr("Strong result")
                        : percentage >= 50
                                ? tr("Keep practicing")
                                : tr("Needs review");

                LinearLayout card = new LinearLayout(this);
                card.setOrientation(LinearLayout.VERTICAL);
                card.setPadding(18, 18, 18, 18);
                card.setClickable(true);
                card.setFocusable(true);
                applyDirection(card);

                card.setBackground(
                        createRoundedBackground(
                                cardColor,
                                darkMode
                                        ? Color.rgb(71, 85, 105)
                                        : Color.rgb(226, 232, 240),
                                18
                        )
                );
                card.setElevation(2);

                TextView title = new TextView(this);
                title.setText(tr("Quiz") + " " + (index + 1));
                title.setTextColor(textColor);
                title.setTextSize(16);
                title.setTypeface(null, Typeface.BOLD);
                applyDirection(title);
                card.addView(title);

                TextView scoreText = new TextView(this);
                scoreText.setText(
                        score + " / " + total + "   •   " + percentage + "%"
                );
                scoreText.setTextColor(COLOR_INDIGO);
                scoreText.setTextSize(15);
                scoreText.setTypeface(null, Typeface.BOLD);
                scoreText.setPadding(0, 8, 0, 5);
                applyDirection(scoreText);
                card.addView(scoreText);

                ProgressBar resultProgress = new ProgressBar(
                        this,
                        null,
                        android.R.attr.progressBarStyleHorizontal
                );
                resultProgress.setMax(100);
                resultProgress.setProgress(Math.max(0, Math.min(100, percentage)));

                if (android.os.Build.VERSION.SDK_INT >= 21) {
                    resultProgress.setProgressTintList(
                            android.content.res.ColorStateList.valueOf(statusColor)
                    );
                    resultProgress.setProgressBackgroundTintList(
                            android.content.res.ColorStateList.valueOf(
                                    darkMode
                                            ? Color.rgb(71, 85, 105)
                                            : Color.rgb(226, 232, 240)
                            )
                    );
                }

                LinearLayout.LayoutParams progressParams =
                        new LinearLayout.LayoutParams(
                                LinearLayout.LayoutParams.MATCH_PARENT,
                                9
                        );
                progressParams.setMargins(0, 5, 0, 8);
                card.addView(resultProgress, progressParams);

                TextView status = new TextView(this);
                status.setText(statusText);
                status.setTextColor(statusColor);
                status.setTextSize(12);
                status.setTypeface(null, Typeface.BOLD);
                applyDirection(status);
                card.addView(status);

                TextView date = new TextView(this);
                date.setText(
                        formatProfileDate(item.optLong("date", 0))
                );
                date.setTextColor(secondaryTextColor);
                date.setTextSize(12);
                date.setPadding(0, 7, 0, 0);
                applyDirection(date);
                card.addView(date);

                TextView openHint = new TextView(this);
                openHint.setText(tr("Tap to review answers"));
                openHint.setTextColor(secondaryTextColor);
                openHint.setTextSize(11);
                openHint.setPadding(0, 8, 0, 0);
                applyDirection(openHint);
                card.addView(openHint);

                card.setOnClickListener(
                        v -> showSavedQuizDetails(index)
                );

                LinearLayout.LayoutParams params =
                        new LinearLayout.LayoutParams(
                                LinearLayout.LayoutParams.MATCH_PARENT,
                                LinearLayout.LayoutParams.WRAP_CONTENT
                        );
                params.setMargins(0, 0, 0, 12);
                root.addView(card, params);
            }
        }

        setScrollablePage(root);
    }

    // ================= SAVED QUIZ DETAILS =================

    private void showSavedQuizDetails(int index) {

        JSONArray history = getSavedHistory();

        JSONObject item =
                history.optJSONObject(index);

        if (item == null) return;

        JSONArray review =
                item.optJSONArray("review");

        if (review == null || review.length() == 0) {

            Toast.makeText(
                    this,
                    tr("No review data available."),
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }

        showMistakes(review);
    }

    // ================= REVIEW ANSWERS =================

    private void showMistakes(JSONArray review) {

        if (review == null || review.length() == 0) {

            Toast.makeText(
                    this,
                    tr("No review data available."),
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }

        LinearLayout root = createPageRoot();

        addPageHeader(
                root,
                tr("Quiz Review")
        );

        for (int i = 0; i < review.length(); i++) {

            JSONObject item =
                    review.optJSONObject(i);

            if (item == null) continue;

            LinearLayout card =
                    new LinearLayout(this);

            card.setOrientation(
                    LinearLayout.VERTICAL
            );

            card.setPadding(18, 18, 18, 18);

            card.setBackground(
                    createRoundedBackground(
                            cardColor,
                            darkMode
                                    ? Color.rgb(71, 85, 105)
                                    : Color.rgb(226, 232, 240),
                            18
                    )
            );

            TextView question = new TextView(this);

            question.setText(
                    (i + 1) + ". "
                            + item.optString("question", "")
            );

            question.setTextColor(textColor);
            question.setTextSize(16);
            question.setTypeface(null, Typeface.BOLD);

            applyDirection(question);

            card.addView(question);

            String selectedText =
                    item.optString("selected", "");

            int correct =
                    item.optInt("correct", -1);

            JSONArray options =
                    item.optJSONArray("options");

            if (options != null) {

                for (int j = 0; j < options.length(); j++) {

                    String optionText =
                            options.optString(j);

                    String prefix = "• ";
                    int optionColor = secondaryTextColor;

                    if (j == correct) {

                        prefix = "✓ ";
                        optionColor = COLOR_SUCCESS;

                    } else if (
                            optionText.equalsIgnoreCase(selectedText)
                    ) {

                        prefix = "✗ ";
                        optionColor = Color.rgb(220, 38, 38);
                    }

                    TextView option = new TextView(this);

                    option.setText(
                            prefix + optionText
                    );

                    option.setTextColor(optionColor);
                    option.setTextSize(14);
                    option.setPadding(0, 8, 0, 0);

                    applyDirection(option);

                    card.addView(option);
                }
            }

            boolean isCorrect =
                    item.optBoolean("is_correct", false);

            TextView status = new TextView(this);

            status.setText(
                    isCorrect
                            ? "✓ " + tr("Your answer is correct.")
                            : "✗ " + tr("Incorrect — correct answer:")
            );

            status.setTextColor(
                    isCorrect
                            ? COLOR_SUCCESS
                            : Color.rgb(220, 38, 38)
            );

            status.setTextSize(14);
            status.setTypeface(null, Typeface.BOLD);
            status.setPadding(0, 15, 0, 5);

            card.addView(status);

            String explanation =
                    item.optString("explanation", "");

            if (!explanation.isEmpty()) {

                TextView explanationView =
                        new TextView(this);

                explanationView.setText(
                        explanation
                );

                explanationView.setTextColor(
                        secondaryTextColor
                );

                explanationView.setTextSize(13);
                explanationView.setPadding(0, 8, 0, 0);

                applyDirection(explanationView);

                card.addView(explanationView);
            }

            LinearLayout.LayoutParams params =
                    new LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.MATCH_PARENT,
                            LinearLayout.LayoutParams.WRAP_CONTENT
                    );

            params.setMargins(0, 0, 0, 13);

            root.addView(card, params);
        }

        TextView backButton =
                createPrimaryButton(tr("Home"));

        backButton.setOnClickListener(v -> {
            selectedPage = 0;
            currentQuestions = null;
            selectedAnswers = null;
            quizReview = new JSONArray();
            currentQuestionIndex = 0;
            buildHomeScreen();
        });

        root.addView(
                backButton,
                pageButtonParams()
        );

        setScrollablePage(root);
    }

    // ================= COMMON PAGE HELPERS =================



    private void addPageHeader(
            LinearLayout root,
            String title
    ) {

        TextView heading = new TextView(this);

        heading.setText(title);
        heading.setTextSize(23);
        heading.setTextColor(textColor);
        heading.setTypeface(null, Typeface.BOLD);
        heading.setPadding(0, 10, 0, 25);

        applyDirection(heading);

        root.addView(heading);
    }

    private LinearLayout.LayoutParams pageButtonParams() {

        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                );

        params.setMargins(0, 15, 0, 5);

        return params;
    }

    // ================= DATE FORMAT =================

    private String formatProfileDate(long timestamp) {

        if (timestamp <= 0) {
            return tr("Not available");
        }

        try {

            SimpleDateFormat format =
                    new SimpleDateFormat(
                            "dd MMM yyyy • hh:mm a",
                            Locale.getDefault()
                    );

            return format.format(
                    new Date(timestamp)
            );

        } catch (Exception e) {

            return tr("Not available");
        }
    }

        // =====================================================
    // PART 3: PROFILE - SUPABASE - SIDEBAR - SETTINGS
    // =====================================================

    // ================= CORRECTED PAGE ROOT =================

    private LinearLayout createPageRoot() {

        LinearLayout root = new LinearLayout(this);

        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(20, 20, 20, 25);
        root.setBackground(createAnimatedStarfield());
        applyDirection(root);

        return root;
    }
    private void setScrollablePage(LinearLayout content) {

    ScrollView scrollView = new ScrollView(this);

    scrollView.setFillViewport(true);
    scrollView.setVerticalScrollBarEnabled(false);

    scrollView.addView(
            content,
            new ScrollView.LayoutParams(
                    ScrollView.LayoutParams.MATCH_PARENT,
                    ScrollView.LayoutParams.WRAP_CONTENT
            )
    );

    setContentView(scrollView);
    }
    // ================= AI STUDY ASSISTANT =================

    private String getAssistantChatPreferencesName() {
        if (currentUserId == null || currentUserId.isEmpty()) {
            return null;
        }
        return "ExamifyAssistantChats_" + currentUserId;
    }

    private void showStudyAssistant() {
        // Keep the message composer visible and resize the conversation when the keyboard opens.
        getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);

        String assistantPrefsName = getAssistantChatPreferencesName();
        if (assistantPrefsName == null) {
            Toast.makeText(this, tr("Please sign in first."), Toast.LENGTH_LONG).show();
            return;
        }

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackground(createAnimatedStarfield());
        root.setPadding(16, 14, 16, 12);
        applyDirection(root);

        LinearLayout header = new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setOrientation(LinearLayout.HORIZONTAL);

        TextView back = new TextView(this);
        back.setText("‹");
        back.setTextSize(32);
        back.setTextColor(textColor);
        back.setGravity(Gravity.CENTER);
        header.addView(back, new LinearLayout.LayoutParams(44, 48));
        back.setOnClickListener(v -> buildHomeScreen());

        LinearLayout heading = new LinearLayout(this);
        heading.setOrientation(LinearLayout.VERTICAL);
        TextView title = new TextView(this);
        title.setText("🤖 " + tr("AI Study Assistant"));
        title.setTextColor(textColor);
        title.setTextSize(18);
        title.setTypeface(null, Typeface.BOLD);
        heading.addView(title);
        TextView subtitle = new TextView(this);
        subtitle.setText(tr("Your personal learning companion"));
        subtitle.setTextColor(secondaryTextColor);
        subtitle.setTextSize(11);
        heading.addView(subtitle);
        header.addView(heading, new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1));

        TextView historyButton = createPrimaryButton(tr("History"));
        header.addView(historyButton);
        root.addView(header);

        LinearLayout actions = new LinearLayout(this);
        actions.setGravity(Gravity.END);
        actions.setPadding(0, 8, 0, 8);
        TextView newChat = createPrimaryButton("＋ " + tr("New chat"));
        actions.addView(newChat);
        root.addView(actions);

        ScrollView chatScroll = new ScrollView(this);
        chatScroll.setFillViewport(true);
        chatScroll.setVerticalScrollBarEnabled(false);
        chatScroll.setSmoothScrollingEnabled(true);
        chatScroll.setClipToPadding(false);
        LinearLayout messages = new LinearLayout(this);
        messages.setOrientation(LinearLayout.VERTICAL);
        messages.setPadding(2, 8, 2, 12);
        chatScroll.addView(messages);
        root.addView(chatScroll, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1));

        final JSONArray[] conversation = new JSONArray[]{new JSONArray()};
        SharedPreferences chatPrefs = getSharedPreferences(assistantPrefsName, MODE_PRIVATE);
        try {
            String saved = chatPrefs.getString("active_chat", "[]");
            conversation[0] = new JSONArray(saved);
        } catch (Exception ignored) {}
        renderAssistantConversation(messages, conversation[0]);

        LinearLayout composer = new LinearLayout(this);
        composer.setOrientation(LinearLayout.HORIZONTAL);
        composer.setGravity(Gravity.CENTER_VERTICAL);
        composer.setPadding(0, 10, 0, 0);

        EditText input = new EditText(this);
        input.setSingleLine(false);
        input.setMinLines(1);
        input.setMaxLines(4);
        input.setTextSize(14);
        input.setTextColor(textColor);
        input.setHintTextColor(secondaryTextColor);
        input.setHint(tr("Type your study question..."));
        input.setVerticalScrollBarEnabled(true);
        input.setPadding(13, 10, 13, 10);
        input.setBackground(createRoundedBackground(backgroundColor,
                darkMode ? Color.rgb(71,85,105) : Color.rgb(203,213,225), 16));
        composer.addView(input, new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        TextView microphone = createSecondaryButton("🎙");
        microphone.setContentDescription(tr("Voice input"));
        LinearLayout.LayoutParams micParams = new LinearLayout.LayoutParams(-2, -2);
        micParams.setMargins(6, 0, 0, 0);
        composer.addView(microphone, micParams);
        microphone.setOnClickListener(v -> startVoiceInput(input));

        TextView speakLast = createSecondaryButton("🔊");
        speakLast.setContentDescription(tr("Read latest reply aloud"));
        LinearLayout.LayoutParams speakParams = new LinearLayout.LayoutParams(-2, -2);
        speakParams.setMargins(6, 0, 0, 0);
        composer.addView(speakLast, speakParams);
        speakLast.setOnClickListener(v -> speakLatestAssistantReply(conversation[0]));

        TextView send = createPrimaryButton(tr("Send"));
        LinearLayout.LayoutParams sendParams = new LinearLayout.LayoutParams(-2, -2);
        sendParams.setMargins(6, 0, 0, 0);
        composer.addView(send, sendParams);
        root.addView(composer);

        // When the input receives focus, keep the latest messages in view above the keyboard.
        input.setOnFocusChangeListener((view, hasFocus) -> {
            if (hasFocus) {
                chatScroll.post(() -> chatScroll.fullScroll(View.FOCUS_DOWN));
            }
        });

        Runnable persist = () -> chatPrefs.edit()
                .putString("active_chat", conversation[0].toString()).apply();

        newChat.setOnClickListener(v -> {
            if (conversation[0].length() > 0) {
                try {
                    JSONArray archive = new JSONArray(chatPrefs.getString("chat_history", "[]"));
                    JSONObject item = new JSONObject();
                    item.put("title", conversation[0].optJSONObject(0) != null
                            ? conversation[0].optJSONObject(0).optString("content", tr("Previous chat"))
                            : tr("Previous chat"));
                    item.put("messages", conversation[0]);
                    item.put("saved_at", System.currentTimeMillis());
                    archive.put(item);
                    while (archive.length() > 20) archive.remove(0);
                    chatPrefs.edit().putString("chat_history", archive.toString()).apply();
                } catch (Exception ignored) {}
            }
            conversation[0] = new JSONArray();
            chatPrefs.edit().putString("active_chat", "[]").apply();
            messages.removeAllViews();
            addAssistantWelcome(messages);
        });

        historyButton.setOnClickListener(v -> {
            try {
                JSONArray archive = new JSONArray(chatPrefs.getString("chat_history", "[]"));
                if (archive.length() == 0) {
                    Toast.makeText(this, tr("No saved conversations yet."), Toast.LENGTH_SHORT).show();
                    return;
                }
                String[] titles = new String[archive.length()];
                for (int i = archive.length() - 1, j = 0; i >= 0; i--, j++) {
                    titles[j] = archive.optJSONObject(i) != null
                            ? archive.optJSONObject(i).optString("title", tr("Previous chat"))
                            : tr("Previous chat");
                }
                new AlertDialog.Builder(this).setTitle(tr("Conversation history"))
                        .setItems(titles, (d, which) -> {
                            JSONObject selected = archive.optJSONObject(archive.length() - 1 - which);
                            if (selected == null) return;
                            JSONArray restored = selected.optJSONArray("messages");
                            if (restored == null) return;
                            conversation[0] = restored;
                            persist.run();
                            messages.removeAllViews();
                            renderAssistantConversation(messages, conversation[0]);
                            chatScroll.post(() -> chatScroll.fullScroll(View.FOCUS_DOWN));
                        }).setNegativeButton(tr("Close"), null).show();
            } catch (Exception ignored) {}
        });

        send.setOnClickListener(v -> {
            String question = input.getText().toString().trim();
            if (question.isEmpty()) return;
            input.setText("");
            JSONObject userTurn = new JSONObject();
            try {
                userTurn.put("role", "user");
                userTurn.put("content", question);
                conversation[0].put(userTurn);
            } catch (Exception ignored) {}
            appendAssistantBubble(messages, "🧑  " + question, true);
            persist.run();
            TextView pending = appendAssistantBubble(messages, tr("Thinking..."), false);
            chatScroll.post(() -> chatScroll.fullScroll(View.FOCUS_DOWN));
            send.setEnabled(false);
            requestAssistantReply(question, conversation[0], pending, send, chatScroll);
        });

        setContentView(root);
        chatScroll.post(() -> chatScroll.fullScroll(View.FOCUS_DOWN));
    }

    private void requestAssistantReply(
            String question,
            JSONArray conversation,
            TextView pending,
            TextView send,
            ScrollView chatScroll
    ) {
        String token = getAccessToken();
        if (token == null || token.trim().isEmpty()) {
            pending.setText(tr("Your session has expired. Please sign in again."));
            pending.setOnClickListener(null);
            send.setEnabled(true);
            return;
        }

        try {
            JSONObject payload = new JSONObject();
            payload.put("message", question);
            JSONArray priorHistory = new JSONArray();
            for (int i = 0; i < conversation.length() - 1; i++) {
                priorHistory.put(conversation.get(i));
            }
            payload.put("history", priorHistory);

            RequestBody body = RequestBody.create(payload.toString(), JSON_MEDIA_TYPE);
            Request request = new Request.Builder()
                    .url(STUDY_ASSISTANT_URL)
                    .addHeader("apikey", SUPABASE_KEY)
                    .addHeader("Authorization", "Bearer " + token)
                    .post(body)
                    .build();

            send.setEnabled(false);
            pending.setText(tr("Thinking..."));
            pending.setOnClickListener(null);

            client.newCall(request).enqueue(new Callback() {
                @Override
                public void onFailure(Call call, IOException error) {
                    runOnUiThread(() -> {
                        pending.setText(tr("Connection failed. Tap here to retry."));
                        pending.setOnClickListener(v ->
                                requestAssistantReply(question, conversation, pending, send, chatScroll));
                        send.setEnabled(true);
                        chatScroll.post(() -> chatScroll.fullScroll(View.FOCUS_DOWN));
                    });
                }

                @Override
                public void onResponse(Call call, Response response) throws IOException {
                    int statusCode = response.code();
                    String raw = response.body() != null ? response.body().string() : "";
                    boolean ok = response.isSuccessful();
                    response.close();

                    String answer;
                    try {
                        JSONObject result = new JSONObject(raw);
                        answer = ok
                                ? result.optString("reply", tr("No response received."))
                                : result.optString("error", tr("The assistant is temporarily unavailable."));
                    } catch (Exception error) {
                        answer = ok
                                ? tr("Unable to read the assistant response.")
                                : tr("The assistant is temporarily unavailable.");
                    }

                    final String finalAnswer = answer;
                    final boolean canRetry = !ok && (statusCode == 408 || statusCode == 429 || statusCode >= 500);
                    runOnUiThread(() -> {
                        pending.setText(canRetry
                                ? finalAnswer + "\n\n" + tr("Tap here to retry.")
                                : finalAnswer);
                        pending.setOnClickListener(canRetry ? v ->
                                requestAssistantReply(question, conversation, pending, send, chatScroll) : null);
                        send.setEnabled(true);

                        if (ok) {
                            if (isVoiceReplyEnabled()) speakAssistantText(finalAnswer);
                            playUiSound(ToneGenerator.TONE_PROP_PROMPT);
                            try {
                                JSONObject assistantTurn = new JSONObject();
                                assistantTurn.put("role", "assistant");
                                assistantTurn.put("content", finalAnswer);
                                conversation.put(assistantTurn);
                                while (conversation.length() > 20) conversation.remove(0);
                                String assistantPrefsName = getAssistantChatPreferencesName();
                                if (assistantPrefsName != null) {
                                    getSharedPreferences(assistantPrefsName, MODE_PRIVATE)
                                            .edit().putString("active_chat", conversation.toString()).apply();
                                }
                            } catch (Exception ignored) {}
                        }
                        chatScroll.post(() -> chatScroll.fullScroll(View.FOCUS_DOWN));
                    });
                }
            });
        } catch (Exception error) {
            pending.setText(tr("Unable to send your question. Tap here to retry."));
            pending.setOnClickListener(v ->
                    requestAssistantReply(question, conversation, pending, send, chatScroll));
            send.setEnabled(true);
        }
    }

    private void renderAssistantConversation(LinearLayout messages, JSONArray conversation) {
        if (conversation == null || conversation.length() == 0) {
            addAssistantWelcome(messages);
            return;
        }
        for (int i = 0; i < conversation.length(); i++) {
            JSONObject turn = conversation.optJSONObject(i);
            if (turn == null) continue;
            boolean fromUser = "user".equals(turn.optString("role"));
            appendAssistantBubble(messages,
                    (fromUser ? "🧑  " : "🤖  ") + turn.optString("content", ""), fromUser);
        }
    }

    private void addAssistantWelcome(LinearLayout messages) {
        TextView welcome = new TextView(this);
        welcome.setText(tr("Hello! I can explain lessons, clarify difficult questions, and help you study."));
        welcome.setTextColor(textColor);
        welcome.setTextSize(14);
        welcome.setPadding(15, 14, 15, 14);
        welcome.setBackground(createRoundedBackground(
                darkMode ? Color.rgb(51,65,85) : Color.rgb(238,242,255),
                darkMode ? Color.rgb(71,85,105) : Color.rgb(224,231,255), 16));
        messages.addView(welcome);
    }

    private TextView appendAssistantBubble(
            LinearLayout messages, String content, boolean fromUser
    ) {
        TextView bubble = new TextView(this);
        bubble.setText(content);
        bubble.setTextSize(14);
        bubble.setTextColor(textColor);
        bubble.setPadding(13, 11, 13, 11);
        bubble.setBackground(createRoundedBackground(
                fromUser
                        ? (darkMode ? Color.rgb(55, 48, 163) : Color.rgb(224, 231, 255))
                        : (darkMode ? Color.rgb(51, 65, 85) : Color.rgb(248, 250, 252)),
                darkMode ? Color.rgb(71, 85, 105) : Color.rgb(226, 232, 240),
                15
        ));
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                fromUser ? (int) (getResources().getDisplayMetrics().widthPixels * 0.68f)
                        : LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        params.setMargins(0, 5, 0, 7);
        if (fromUser) params.gravity = Gravity.END;
        messages.addView(bubble, params);
        return bubble;
    }

    // ================= SIDEBAR =================

    private void showSidebar() {
        final Dialog dialog = new Dialog(this);

        final int navy = Color.rgb(15, 23, 42);
        final int navySoft = Color.rgb(30, 41, 59);
        final int indigo = Color.rgb(79, 70, 229);
        final int muted = darkMode ? Color.rgb(148, 163, 184) : Color.rgb(100, 116, 139);
        final int surface = darkMode ? Color.rgb(30, 41, 59) : Color.WHITE;
        final int border = darkMode ? Color.rgb(51, 65, 85) : Color.rgb(226, 232, 240);

        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(sidebarDp(18), sidebarDp(18), sidebarDp(18), sidebarDp(14));
        panel.setBackgroundColor(darkMode ? Color.rgb(15, 23, 42) : Color.rgb(248, 250, 252));
        applyDirection(panel);

        // Brand header
        LinearLayout brand = new LinearLayout(this);
        brand.setOrientation(LinearLayout.VERTICAL);
        brand.setPadding(sidebarDp(18), sidebarDp(20), sidebarDp(18), sidebarDp(18));
        brand.setBackground(createRoundedBackground(navy, navy, 22));

        LinearLayout brandTop = new LinearLayout(this);
        brandTop.setGravity(Gravity.CENTER_VERTICAL);
        applyDirection(brandTop);

        TextView brandMark = new TextView(this);
        brandMark.setText("⚔");
        brandMark.setTextSize(27);
        brandMark.setGravity(Gravity.CENTER);
        brandMark.setTextColor(Color.WHITE);
        brandMark.setBackground(createRoundedBackground(indigo, indigo, 14));
        brandTop.addView(brandMark, new LinearLayout.LayoutParams(sidebarDp(48), sidebarDp(48)));

        LinearLayout brandWords = new LinearLayout(this);
        brandWords.setOrientation(LinearLayout.VERTICAL);
        brandWords.setPadding(sidebarDp(12), 0, 0, 0);

        TextView brandName = new TextView(this);
        brandName.setText("EXAMIFY AI");
        brandName.setTextColor(Color.WHITE);
        brandName.setTextSize(19);
        brandName.setTypeface(null, Typeface.BOLD);
        brandWords.addView(brandName);

        TextView brandCaption = new TextView(this);
        brandCaption.setText(arabicMode ? "أكاديمية التحدّي والتعلّم" : "THE LEARNING ADVENTURE");
        brandCaption.setTextColor(Color.rgb(165, 180, 252));
        brandCaption.setTextSize(10);
        brandCaption.setPadding(0, sidebarDp(3), 0, 0);
        brandWords.addView(brandCaption);
        brandTop.addView(brandWords, new LinearLayout.LayoutParams(0, -2, 1));
        brand.addView(brandTop);

        TextView slogan = new TextView(this);
        slogan.setText(arabicMode ? "تعلّم. تحدَّ نفسك. ارتقِ بمستواك." : "LEARN. CHALLENGE. LEVEL UP.");
        slogan.setTextColor(Color.rgb(203, 213, 225));
        slogan.setTextSize(10);
        slogan.setPadding(0, sidebarDp(14), 0, 0);
        brand.addView(slogan);
        panel.addView(brand);

        // Player profile and XP progress
        LinearLayout playerCard = new LinearLayout(this);
        playerCard.setOrientation(LinearLayout.VERTICAL);
        playerCard.setPadding(sidebarDp(14), sidebarDp(14), sidebarDp(14), sidebarDp(13));
        playerCard.setBackground(createRoundedBackground(surface, border, 19));
        LinearLayout.LayoutParams playerParams = new LinearLayout.LayoutParams(-1, -2);
        playerParams.topMargin = sidebarDp(15);
        panel.addView(playerCard, playerParams);

        LinearLayout playerTop = new LinearLayout(this);
        playerTop.setGravity(Gravity.CENTER_VERTICAL);
        applyDirection(playerTop);

        ImageView avatar = new ImageView(this);
        avatar.setImageResource(getRankAvatarResource());
        styleRankAvatar(avatar);
        playerTop.addView(avatar, new LinearLayout.LayoutParams(sidebarDp(62), sidebarDp(62)));

        LinearLayout playerInfo = new LinearLayout(this);
        playerInfo.setOrientation(LinearLayout.VERTICAL);
        playerInfo.setPadding(sidebarDp(12), 0, 0, 0);

        TextView rank = new TextView(this);
        rank.setText(tr(getRankName()));
        rank.setTextColor(textColor);
        rank.setTextSize(15);
        rank.setTypeface(null, Typeface.BOLD);
        playerInfo.addView(rank);

        TextView level = new TextView(this);
        level.setText(tr("LEVEL") + " " + getPlayerLevel());
        level.setTextColor(muted);
        level.setTextSize(11);
        level.setPadding(0, sidebarDp(3), 0, 0);
        playerInfo.addView(level);
        playerTop.addView(playerInfo, new LinearLayout.LayoutParams(0, -2, 1));

        TextView xpValue = new TextView(this);
        xpValue.setText(getTotalXP() + " XP");
        xpValue.setTextColor(COLOR_GOLD);
        xpValue.setTextSize(12);
        xpValue.setTypeface(null, Typeface.BOLD);
        playerTop.addView(xpValue);
        playerCard.addView(playerTop);

        ProgressBar xpProgress = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        int sidebarRankXPNeeded = getXPRequiredForNextRank();
        xpProgress.setMax(Math.max(1, sidebarRankXPNeeded));
        xpProgress.setProgress(getPlayerLevel() >= 10 ? 1
                : Math.max(0, Math.min(sidebarRankXPNeeded, getXPProgressInCurrentRank())));
        xpProgress.setProgressTintList(android.content.res.ColorStateList.valueOf(indigo));
        xpProgress.setProgressBackgroundTintList(android.content.res.ColorStateList.valueOf(
                darkMode ? Color.rgb(51, 65, 85) : Color.rgb(226, 232, 240)));
        LinearLayout.LayoutParams progressParams = new LinearLayout.LayoutParams(-1, sidebarDp(6));
        progressParams.topMargin = sidebarDp(13);
        playerCard.addView(xpProgress, progressParams);

        TextView xpHint = new TextView(this);
        xpHint.setText(arabicMode ? "تقدّمك نحو الرتبة التالية" : "PROGRESS TO NEXT RANK");
        xpHint.setTextColor(muted);
        xpHint.setTextSize(9);
        xpHint.setPadding(0, sidebarDp(6), 0, 0);
        playerCard.addView(xpHint);

        addSidebarSectionLabel(panel, tr("Navigation"));
        addSidebarItem(panel, "⌂", tr("Home"), () -> {
            dialog.dismiss();
            selectedPage = 0;
            buildHomeScreen();
        });
        addSidebarItem(panel, "✦", tr("AI Study Assistant"), () -> {
            dialog.dismiss();
            showStudyAssistant();
        });
        addSidebarItem(panel, "◉", tr("Profile"), () -> {
            dialog.dismiss();
            showProfile();
        });
        addSidebarItem(panel, "▥", tr("My Results"), () -> {
            dialog.dismiss();
            showResults();
        });
        addSidebarItem(panel, "◷", tr("Quiz History"), () -> {
            dialog.dismiss();
            showHistory();
        });

        addSidebarSectionLabel(panel, tr("Preferences"));
        addSidebarItem(panel, "⚙", tr("Settings"), () -> {
            dialog.dismiss();
            showAppSettings();
        });
        addSidebarItem(panel, darkMode ? "☼" : "☾",
                darkMode ? tr("Light Mode") : tr("Dark Mode"), () -> {
                    dialog.dismiss();
                    toggleTheme();
                });
        addSidebarItem(panel, "文", tr("Language"), () -> {
            dialog.dismiss();
            toggleLanguage();
        });

        // Keep logout visually separate from navigation.
        View divider = new View(this);
        divider.setBackgroundColor(border);
        LinearLayout.LayoutParams dividerParams = new LinearLayout.LayoutParams(-1, sidebarDp(1));
        dividerParams.topMargin = sidebarDp(12);
        dividerParams.bottomMargin = sidebarDp(12);
        panel.addView(divider, dividerParams);

        addSidebarItem(panel, "↪", arabicMode ? "تسجيل الخروج" : "Logout", () -> {
            dialog.dismiss();
            confirmLogout();
        });

        TextView footer = new TextView(this);
        footer.setText("EXAMIFY AI  •  LEARN & LEVEL UP");
        footer.setTextColor(muted);
        footer.setTextSize(9);
        footer.setGravity(Gravity.CENTER);
        footer.setPadding(0, sidebarDp(18), 0, sidebarDp(5));
        panel.addView(footer);

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setClipToPadding(false);
        scroll.addView(panel);
        dialog.setContentView(scroll);
        dialog.setCancelable(true);

        dialog.show();
        Window window = dialog.getWindow();
        if (window != null) {
            window.setBackgroundDrawableResource(android.R.color.transparent);
            window.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
            window.setDimAmount(0.48f);
            window.setLayout(
                    (int) (getResources().getDisplayMetrics().widthPixels * 0.88f),
                    WindowManager.LayoutParams.MATCH_PARENT
            );
            window.setGravity(arabicMode ? Gravity.RIGHT : Gravity.LEFT);
        }
    }

    private int sidebarDp(float value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }

    private void addSidebarSectionLabel(LinearLayout sidebar, String title) {
        TextView label = new TextView(this);
        label.setText(title.toUpperCase(Locale.ROOT));
        label.setTextColor(secondaryTextColor);
        label.setTextSize(10);
        label.setTypeface(null, Typeface.BOLD);
        label.setLetterSpacing(0.1f);
        label.setPadding(sidebarDp(5), sidebarDp(20), sidebarDp(5), sidebarDp(9));
        sidebar.addView(label);
    }

    private void addSidebarItem(
            LinearLayout sidebar,
            String icon,
            String title,
            Runnable action
    ) {
        boolean isLogout = title.equals("Logout") || title.equals("تسجيل الخروج");
        int accent = isLogout ? Color.rgb(220, 68, 68) : Color.rgb(79, 70, 229);
        int rowSurface = darkMode ? Color.rgb(30, 41, 59) : Color.WHITE;
        int rowBorder = darkMode ? Color.rgb(51, 65, 85) : Color.rgb(226, 232, 240);

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(sidebarDp(12), sidebarDp(10), sidebarDp(12), sidebarDp(10));
        applyDirection(row);
        row.setBackground(createRoundedBackground(rowSurface, rowBorder, 15));
        row.setClickable(true);
        row.setFocusable(true);

        TextView iconBox = new TextView(this);
        iconBox.setText(icon);
        iconBox.setTextSize(19);
        iconBox.setTextColor(isLogout ? accent : (darkMode ? Color.rgb(199, 210, 254) : accent));
        iconBox.setGravity(Gravity.CENTER);
        iconBox.setBackground(createRoundedBackground(
                darkMode ? Color.rgb(49, 46, 129) : Color.rgb(238, 242, 255),
                darkMode ? Color.rgb(67, 56, 202) : Color.rgb(224, 231, 255), 11));
        row.addView(iconBox, new LinearLayout.LayoutParams(sidebarDp(40), sidebarDp(40)));

        TextView label = new TextView(this);
        label.setText(title);
        label.setTextColor(isLogout ? accent : textColor);
        label.setTextSize(14);
        label.setTypeface(null, Typeface.BOLD);
        label.setGravity(Gravity.CENTER_VERTICAL);
        label.setPadding(sidebarDp(13), 0, sidebarDp(5), 0);
        applyDirection(label);
        row.addView(label, new LinearLayout.LayoutParams(0, -1, 1));

        TextView arrow = new TextView(this);
        arrow.setText(arabicMode ? "‹" : "›");
        arrow.setTextColor(secondaryTextColor);
        arrow.setTextSize(22);
        arrow.setGravity(Gravity.CENTER);
        row.addView(arrow, new LinearLayout.LayoutParams(sidebarDp(20), -1));

        row.setOnClickListener(v -> action.run());
        LinearLayout.LayoutParams rowParams = new LinearLayout.LayoutParams(-1, -2);
        rowParams.bottomMargin = sidebarDp(7);
        sidebar.addView(row, rowParams);
    }

    // ================= PROFILE =================

    private void showProfile() {

        String token = getAccessToken();

        if (token == null || token.isEmpty()) {

            Toast.makeText(
                    this,
                    tr("Please sign in first."),
                    Toast.LENGTH_LONG
            ).show();

            return;
        }

        LinearLayout root = createPageRoot();

        addPageHeader(
                root,
                tr("👤 My Profile")
        );

        TextView loading = new TextView(this);

        loading.setText(
                arabicMode
                        ? "جارٍ تحميل الملف الشخصي..."
                        : "Loading profile..."
        );

        loading.setTextColor(secondaryTextColor);
        loading.setTextSize(15);

        root.addView(loading);

        setContentView(root);

        if (currentUserId == null || currentUserId.isEmpty()) {
            Toast.makeText(
                    this,
                    tr("Please sign in first."),
                    Toast.LENGTH_SHORT
            ).show();
            return;
        }

        Request request = new Request.Builder()
                .url(PROFILES_URL + "?id=eq." + currentUserId + "&select=*")
                .addHeader("apikey", SUPABASE_KEY)
                .addHeader("Authorization", "Bearer " + token)
                .addHeader("Accept", "application/json")
                .build();

        client.newCall(request).enqueue(new Callback() {

            @Override
            public void onFailure(
                    Call call,
                    IOException e
            ) {

                runOnUiThread(() -> {

                    Toast.makeText(
                            NativeHomeActivity.this,
                            e.getMessage(),
                            Toast.LENGTH_LONG
                    ).show();
                });
            }

            @Override
            public void onResponse(
                    Call call,
                    Response response
            ) throws IOException {

                String responseText =
                        response.body() != null
                                ? response.body().string()
                                : "";
                boolean requestSuccessful = response.isSuccessful();
                response.close();

                runOnUiThread(() -> {

                    try {

                        if (!requestSuccessful) {

                            Toast.makeText(
                                    NativeHomeActivity.this,
                                    responseText,
                                    Toast.LENGTH_LONG
                            ).show();

                            return;
                        }

                        JSONArray profiles =
                                new JSONArray(responseText);

                        JSONObject profile =
                                profiles.length() > 0
                                        ? profiles.getJSONObject(0)
                                        : new JSONObject();

                        displayProfile(profile);

                    } catch (Exception e) {

                        Toast.makeText(
                                NativeHomeActivity.this,
                                e.getMessage(),
                                Toast.LENGTH_LONG
                        ).show();
                    }
                });
            }
        });
    }

    // ================= DISPLAY PROFILE =================

    private void displayProfile(JSONObject profile) {

        LinearLayout root = createPageRoot();

        addPageHeader(
                root,
                tr("👤 My Profile")
        );

        // RANK CARD

        LinearLayout rankCard = new LinearLayout(this);

        rankCard.setOrientation(LinearLayout.VERTICAL);
        rankCard.setGravity(Gravity.CENTER);
        rankCard.setPadding(20, 20, 20, 20);

        rankCard.setBackground(
                createRoundedBackground(
                        COLOR_NAVY,
                        COLOR_NAVY,
                        20
                )
        );

        ImageView avatar = new ImageView(this);

        avatar.setImageResource(getRankAvatarResource());
        avatar.setLayoutParams(new LinearLayout.LayoutParams(116, 116));
        styleRankAvatar(avatar);

        rankCard.addView(avatar);

        TextView rankName = new TextView(this);

        rankName.setText(tr(getRankName()));
        rankName.setTextColor(Color.WHITE);
        rankName.setTextSize(20);
        rankName.setTypeface(null, Typeface.BOLD);
        rankName.setGravity(Gravity.CENTER);
        rankName.setPadding(0, 10, 0, 5);

        rankCard.addView(rankName);

        TextView xp = new TextView(this);

        xp.setText(
                "LEVEL " + getPlayerLevel()
                        + "  •  " + getTotalXP() + " XP"
        );

        xp.setTextColor(COLOR_GOLD);
        xp.setTextSize(15);
        xp.setGravity(Gravity.CENTER);

        rankCard.addView(xp);

        int profileXP = getTotalXP();
        boolean profileMaxRank = getPlayerLevel() >= 10;
        int profileRankProgress = getXPProgressInCurrentRank();
        int profileRankXPNeeded = getXPRequiredForNextRank();
        int profileRemainingXP = getXPRemainingForNextRank();

        TextView level = new TextView(this);
        level.setText(tr("LEVEL") + " " + getPlayerLevel());
        level.setTextColor(COLOR_GOLD);
        level.setTextSize(14);
        level.setTypeface(null, Typeface.BOLD);
        level.setGravity(Gravity.CENTER);
        level.setPadding(0, 5, 0, 12);
        rankCard.addView(level);

        TextView rankProgressTitle = new TextView(this);
        rankProgressTitle.setText(
                profileMaxRank ? tr("MAX RANK")
                        : tr("Rank Progress") + "  •  "
                        + profileRankProgress + " / " + profileRankXPNeeded + " XP"
        );
        rankProgressTitle.setTextColor(Color.WHITE);
        rankProgressTitle.setTextSize(12);
        rankProgressTitle.setGravity(Gravity.CENTER);
        rankProgressTitle.setPadding(0, 4, 0, 7);
        rankCard.addView(rankProgressTitle);

        ProgressBar profileProgress = new ProgressBar(
                this, null, android.R.attr.progressBarStyleHorizontal);
        profileProgress.setMax(100);
        profileProgress.setProgress(0);
        if (android.os.Build.VERSION.SDK_INT >= 21) {
            profileProgress.setProgressTintList(
                    android.content.res.ColorStateList.valueOf(COLOR_GOLD));
            profileProgress.setProgressBackgroundTintList(
                    android.content.res.ColorStateList.valueOf(
                            Color.rgb(75, 85, 110)));
        }
        LinearLayout.LayoutParams profileProgressParams =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, 11);
        profileProgressParams.setMargins(8, 2, 8, 8);
        rankCard.addView(profileProgress, profileProgressParams);
        profileProgress.post(() ->
                android.animation.ObjectAnimator.ofInt(
                        profileProgress, "progress", 0, profileRankProgress)
                        .setDuration(850).start());

        TextView remaining = new TextView(this);
        remaining.setText(profileMaxRank
                ? tr("You reached the highest rank")
                : tr("XP to next rank") + ": " + profileRemainingXP + " XP");
        remaining.setTextColor(Color.rgb(203, 213, 225));
        remaining.setTextSize(12);
        remaining.setGravity(Gravity.CENTER);
        remaining.setPadding(0, 2, 0, 6);
        rankCard.addView(remaining);

        root.addView(
                rankCard,
                pageButtonParams()
        );

        // RPG player statistics
        JSONArray profileHistory = getSavedHistory();
        int profileCorrect = 0;
        int profileQuestions = 0;
        for (int i = 0; i < profileHistory.length(); i++) {
            JSONObject item = profileHistory.optJSONObject(i);
            if (item == null) continue;
            profileCorrect += item.optInt("score", 0);
            profileQuestions += item.optInt("total", 0);
        }
        int profileAccuracy = profileQuestions == 0 ? 0
                : profileCorrect * 100 / profileQuestions;
        int[] profileStreak = getLearningStreakStats(profileHistory);
        LinearLayout profileStats = new LinearLayout(this);
        profileStats.setOrientation(LinearLayout.HORIZONTAL);
        applyDirection(profileStats);
        addDashboardCard(profileStats, "📝",
                String.valueOf(profileHistory.length()), tr("Quizzes"), COLOR_INDIGO);
        addDashboardCard(profileStats, "🎯",
                profileAccuracy + "%", tr("Accuracy"), COLOR_SUCCESS);
        addDashboardCard(profileStats, "🔥",
                profileStreak[0] + " " + tr("days"), tr("Current streak"), COLOR_GOLD);
        root.addView(profileStats);

        // PROFILE FIELDS

        EditText nameInput = createProfileField(
                tr("Full Name"),
                profile.optString("name", "")
        );

        EditText bioInput = createProfileField(
                tr("About Me"),
                profile.optString("bio", "")
        );

        EditText emailInput = createProfileField(
                tr("Email Address"),
                profile.optString("email", "")
        );

        emailInput.setEnabled(false);

        addProfileField(
                root,
                tr("Full Name"),
                nameInput
        );

        addProfileField(
                root,
                tr("About Me"),
                bioInput
        );

        addProfileField(
                root,
                tr("Email Address"),
                emailInput
        );

        TextView created = new TextView(this);

        created.setText(
                tr("Created at: ")
                        + profile.optString(
                                "created_at",
                                tr("Not available")
                        )
        );

        created.setTextColor(secondaryTextColor);
        created.setTextSize(12);
        created.setPadding(0, 15, 0, 8);

        root.addView(created);

        TextView updated = new TextView(this);

        updated.setText(
                tr("Updated at: ")
                        + profile.optString(
                                "updated_at",
                                tr("Not available")
                        )
        );

        updated.setTextColor(secondaryTextColor);
        updated.setTextSize(12);

        root.addView(updated);

        addSoundSettings(root);

        TextView save = createPrimaryButton(
                tr("Save Changes")
        );

        save.setOnClickListener(v -> {

            saveProfile(
                    nameInput.getText().toString().trim(),
                    bioInput.getText().toString().trim()
            );
        });

        root.addView(
                save,
                pageButtonParams()
        );

        TextView back = createSecondaryButton(
                tr("Home")
        );

        back.setOnClickListener(
                v -> buildHomeScreen()
        );

        root.addView(
                back,
                pageButtonParams()
        );

        setScrollablePage(root);
    }

    // ================= PROFILE FIELD =================

    private EditText createProfileField(
            String hint,
            String value
    ) {

        EditText field = new EditText(this);

        field.setHint(hint);
        field.setText(value);
        field.setTextColor(textColor);
        field.setHintTextColor(secondaryTextColor);
        field.setTextSize(14);
        field.setPadding(15, 12, 15, 12);

        field.setBackground(
                createRoundedBackground(
                        cardColor,
                        darkMode
                                ? Color.rgb(71, 85, 105)
                                : Color.rgb(203, 213, 225),
                        12
                )
        );

        applyDirection(field);

        return field;
    }

    private void addProfileField(
            LinearLayout root,
            String label,
            EditText field
    ) {

        TextView title = new TextView(this);

        title.setText(label);
        title.setTextColor(textColor);
        title.setTextSize(14);
        title.setTypeface(null, Typeface.BOLD);
        title.setPadding(0, 15, 0, 7);

        root.addView(title);

        root.addView(
                field,
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                )
        );
    }

    // ================= SAVE PROFILE =================

    private void saveProfile(
            String name,
            String bio
    ) {

        if (name.isEmpty()) {

            Toast.makeText(
                    this,
                    arabicMode
                            ? "يرجى إدخال الاسم."
                            : "Please enter your name.",
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }

        try {

            JSONObject bodyJson = new JSONObject();

            bodyJson.put("name", name);
            bodyJson.put("bio", bio);
            SimpleDateFormat updatedAtFormat = new SimpleDateFormat(
                    "yyyy-MM-dd'T'HH:mm:ss'Z'",
                    Locale.US
            );
            updatedAtFormat.setTimeZone(TimeZone.getTimeZone("UTC"));
            bodyJson.put("updated_at", updatedAtFormat.format(new Date()));

            RequestBody body = RequestBody.create(
                    bodyJson.toString(),
                    JSON_MEDIA_TYPE
            );

            String token = getAccessToken();

            Request request = new Request.Builder()
                    .url(PROFILES_URL + "?id=eq." + currentUserId)
                    .addHeader("apikey", SUPABASE_KEY)
                    .addHeader("Authorization", "Bearer " + token)
                    .addHeader("Content-Type", "application/json")
                    .addHeader("Prefer", "return=minimal")
                    .patch(body)
                    .build();

            client.newCall(request).enqueue(new Callback() {

                @Override
                public void onFailure(
                        Call call,
                        IOException e
                ) {

                    runOnUiThread(() -> {

                        Toast.makeText(
                                NativeHomeActivity.this,
                                e.getMessage(),
                                Toast.LENGTH_LONG
                        ).show();
                    });
                }

                @Override
                public void onResponse(
                        Call call,
                        Response response
                ) throws IOException {

                    boolean success =
                            response.isSuccessful();

                    response.close();

                    runOnUiThread(() -> {

                        Toast.makeText(
                                NativeHomeActivity.this,
                                success
                                        ? tr("Profile updated successfully")
                                        : tr("Profile Error"),
                                Toast.LENGTH_LONG
                        ).show();

                        if (success) {
                            showProfile();
                        }
                    });
                }
            });

        } catch (Exception e) {

            Toast.makeText(
                    this,
                    e.getMessage(),
                    Toast.LENGTH_LONG
            ).show();
        }
    }

    // ================= APP SETTINGS =================

    private void showAppSettings() {

        LinearLayout root = createPageRoot();

        addPageHeader(
                root,
                tr("⚙️ App Settings")
        );

        TextView questionTitle = new TextView(this);

        questionTitle.setText(
                arabicMode
                        ? "عدد الأسئلة الافتراضي"
                        : "Default Question Count"
        );

        questionTitle.setTextColor(textColor);
        questionTitle.setTextSize(16);
        questionTitle.setTypeface(null, Typeface.BOLD);
        questionTitle.setPadding(0, 15, 0, 10);

        root.addView(questionTitle);

        RadioGroup countGroup = new RadioGroup(this);

        countGroup.setOrientation(
                RadioGroup.VERTICAL
        );
        applyDirection(countGroup);

        int[] counts = {5, 10, 15, 20, 30};

        for (int count : counts) {

            RadioButton option = new RadioButton(this);

            option.setText(String.valueOf(count));
            option.setTextColor(textColor);
            option.setId(count);

            countGroup.addView(option);

            if (questionCount == count) {
                option.setChecked(true);
            }
        }

        root.addView(countGroup);

        TextView difficultyTitle = new TextView(this);

        difficultyTitle.setText(
                arabicMode
                        ? "مستوى الصعوبة الافتراضي"
                        : "Default Difficulty"
        );

        difficultyTitle.setTextColor(textColor);
        difficultyTitle.setTextSize(16);
        difficultyTitle.setTypeface(null, Typeface.BOLD);
        difficultyTitle.setPadding(0, 20, 0, 10);

        root.addView(difficultyTitle);

        RadioGroup difficultyGroup =
                new RadioGroup(this);

        difficultyGroup.setOrientation(
                RadioGroup.VERTICAL
        );
        applyDirection(difficultyGroup);

        String[] difficulties = {
                "Easy",
                "Medium",
                "Hard"
        };

        for (String difficulty : difficulties) {

            RadioButton option = new RadioButton(this);

            option.setText(
                    arabicMode
                            ? difficulty.equals("Easy")
                                ? "سهل"
                                : difficulty.equals("Medium")
                                    ? "متوسط"
                                    : "صعب"
                            : difficulty
            );

            option.setTag(difficulty);
            option.setTextColor(textColor);

            difficultyGroup.addView(option);

            if (currentDifficulty.equals(difficulty)) {
                option.setChecked(true);
            }
        }

        root.addView(difficultyGroup);

        addSoundSettings(root);

        TextView save = createPrimaryButton(
                tr("Save Changes")
        );

        save.setOnClickListener(v -> {

            int selectedCount =
                    countGroup.getCheckedRadioButtonId();

            if (selectedCount > 0) {
                questionCount = selectedCount;
            }

            int selectedDifficulty =
                    difficultyGroup.getCheckedRadioButtonId();

            if (selectedDifficulty != -1) {

                RadioButton selected =
                        difficultyGroup.findViewById(
                                selectedDifficulty
                        );

                currentDifficulty =
                        selected.getTag().toString();
            }

            getSharedPreferences(SETTINGS_PREFS, MODE_PRIVATE)
                    .edit()
                    .putInt("default_question_count", questionCount)
                    .putString("default_difficulty", currentDifficulty)
                    .apply();

            Toast.makeText(
                    this,
                    arabicMode
                            ? "تم حفظ الإعدادات."
                            : "Settings saved.",
                    Toast.LENGTH_SHORT
            ).show();
        });

        root.addView(
                save,
                pageButtonParams()
        );

        TextView themeButton = createSecondaryButton(
                darkMode
                        ? tr("Light Mode")
                        : tr("Dark Mode")
        );

        themeButton.setOnClickListener(
                v -> toggleTheme()
        );

        root.addView(
                themeButton,
                pageButtonParams()
        );

        TextView languageButton = createSecondaryButton(
                tr("Language")
        );

        languageButton.setOnClickListener(
                v -> toggleLanguage()
        );

        root.addView(
                languageButton,
                pageButtonParams()
        );

        TextView back = createSecondaryButton(
                tr("Home")
        );

        back.setOnClickListener(
                v -> buildHomeScreen()
        );

        root.addView(
                back,
                pageButtonParams()
        );

        setScrollablePage(root);
    }

    // ================= ACCESS TOKEN =================

    private String getAccessToken() {

        SharedPreferences prefs =
                getSharedPreferences(
                        SESSION_PREFS,
                        MODE_PRIVATE
                );

        String token =
                prefs.getString("access_token", "");

        return token == null ? "" : token;
    }

    // ================= LOGOUT =================

    private void confirmLogout() {

        new AlertDialog.Builder(this)
                .setTitle(
                        arabicMode
                                ? "تسجيل الخروج"
                                : "Logout"
                )
                .setMessage(
                        arabicMode
                                ? "هل تريد تسجيل الخروج من حسابك؟"
                                : "Are you sure you want to log out?"
                )
                .setNegativeButton(
                        tr("Cancel"),
                        null
                )
                .setPositiveButton(
                        arabicMode ? "خروج" : "Logout",
                        (dialog, which) -> logout()
                )
                .show();
    }

    private void logout() {

        getSharedPreferences(
                SESSION_PREFS,
                MODE_PRIVATE
        ).edit().clear().apply();

        currentUserId = "";

        Toast.makeText(
                this,
                arabicMode
                        ? "تم تسجيل الخروج."
                        : "Logged out.",
                Toast.LENGTH_SHORT
        ).show();

        // Return to the existing login screen.
        Intent intent = new Intent();

        try {

            Class<?> loginClass =
                    Class.forName(
                            "com.examifyai.mobile.LoginActivity"
                    );

            intent.setClass(
                    this,
                    loginClass
            );

            intent.setFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK
                            | Intent.FLAG_ACTIVITY_CLEAR_TASK
            );

            startActivity(intent);
            finish();

        } catch (Exception e) {

            Toast.makeText(
                    this,
                    arabicMode
                            ? "تعذر فتح شاشة تسجيل الدخول."
                            : "Could not open login screen.",
                    Toast.LENGTH_LONG
            ).show();
        }
    }

}
