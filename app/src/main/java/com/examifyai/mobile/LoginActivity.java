// From Uiverse.io by Priyanshu02020 - https://uiverse.io/Priyanshu02020/fluffy-treefrog-31
// MIT License, Copyright (c) Priyanshu02020
// Native Android adaptation for EXAMIFY AI. Supabase authentication flow is preserved.

package com.examifyai.mobile;

import android.animation.ValueAnimator;
import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.SweepGradient;
import android.graphics.Typeface;
import android.graphics.Shader;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.LinearInterpolator;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONObject;

import java.io.IOException;

import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

public class LoginActivity extends Activity {
    private static final String SUPABASE_URL = "https://kecfjawuemctzqvwpakk.supabase.co";
    private static final String SUPABASE_KEY = "sb_publishable_9Rt9FRQbiCMBcgimoCDQnA_Ey_ZGLC0";
    private static final MediaType JSON = MediaType.parse("application/json; charset=utf-8");
    private final OkHttpClient client = new OkHttpClient();

    private EditText emailInput, nameInput, passwordInput;
    private Button loginButton;
    private TextView title, switchMode;
    private boolean isRegisterMode = false;
    private final int pageColor = Color.rgb(15, 18, 30);
    private final int cardColor = Color.rgb(39, 39, 39);
    private final int inputColor = Color.rgb(58, 58, 58);
    private final int buttonColor = Color.rgb(55, 55, 55);
    private FrameLayout cardFrame;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().setStatusBarColor(pageColor);
        getWindow().setNavigationBarColor(Color.BLACK);

        if (handleGoogleCallback(getIntent())) return;

        SharedPreferences preferences = getSharedPreferences("ExamifySession", MODE_PRIVATE);
        String token = preferences.getString("access_token", null);
        if (token != null && !token.isEmpty()) {
            openHome();
            return;
        }
        showLoginScreen();
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        handleGoogleCallback(intent);
    }

    private void startGoogleOAuth() {
        try {
            String redirect = "com.examifyai.mobile://auth-callback";
            String url = SUPABASE_URL + "/auth/v1/authorize?provider=google&redirect_to="
                    + Uri.encode(redirect);
            Intent browser = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
            startActivity(browser);
        } catch (Exception e) {
            Toast.makeText(this, "Unable to open Google sign-in.", Toast.LENGTH_LONG).show();
        }
    }

    private boolean handleGoogleCallback(Intent intent) {
        Uri uri = intent == null ? null : intent.getData();
        if (uri == null || !"com.examifyai.mobile".equals(uri.getScheme())
                || !"auth-callback".equals(uri.getHost())) return false;

        String fragment = uri.getFragment();
        String accessToken = null;
        String refreshToken = null;
        if (fragment != null) {
            for (String part : fragment.split("&")) {
                String[] pair = part.split("=", 2);
                if (pair.length != 2) continue;
                if ("access_token".equals(pair[0])) accessToken = Uri.decode(pair[1]);
                if ("refresh_token".equals(pair[0])) refreshToken = Uri.decode(pair[1]);
                if ("error_description".equals(pair[0])) {
                    Toast.makeText(this, Uri.decode(pair[1]), Toast.LENGTH_LONG).show();
                    return true;
                }
            }
        }
        if (accessToken == null || accessToken.isEmpty()) {
            String error = uri.getQueryParameter("error_description");
            Toast.makeText(this, error == null ? "Google sign-in was not completed." : error,
                    Toast.LENGTH_LONG).show();
            return true;
        }

        final String token = accessToken;
        final String refresh = refreshToken == null ? "" : refreshToken;
        Toast.makeText(this, "Finishing Google sign-in...", Toast.LENGTH_SHORT).show();
        Request request = new Request.Builder()
                .url(SUPABASE_URL + "/auth/v1/user")
                .get()
                .addHeader("apikey", SUPABASE_KEY)
                .addHeader("Authorization", "Bearer " + token)
                .build();
        client.newCall(request).enqueue(new Callback() {
            @Override public void onFailure(Call call, IOException e) {
                runOnUiThread(() -> Toast.makeText(LoginActivity.this,
                        "Could not verify Google account. Please try again.", Toast.LENGTH_LONG).show());
            }
            @Override public void onResponse(Call call, Response response) throws IOException {
                String body = response.body() == null ? "" : response.body().string();
                boolean ok = response.isSuccessful();
                response.close();
                runOnUiThread(() -> {
                    if (!ok) {
                        Toast.makeText(LoginActivity.this,
                                "Google authentication could not be verified.", Toast.LENGTH_LONG).show();
                        return;
                    }
                    try {
                        JSONObject user = new JSONObject(body);
                        getSharedPreferences("ExamifySession", MODE_PRIVATE).edit()
                                .putString("access_token", token)
                                .putString("refresh_token", refresh)
                                .putString("email", user.optString("email", ""))
                                .putString("user_id", user.optString("id", ""))
                                .apply();
                        openHome();
                    } catch (Exception e) {
                        Toast.makeText(LoginActivity.this,
                                "Invalid response from authentication server.", Toast.LENGTH_LONG).show();
                    }
                });
            }
        });
        return true;
    }

    private void showLoginScreen() {
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(pageColor);

        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setGravity(Gravity.CENTER);
        page.setPadding(dp(22), dp(28), dp(22), dp(24));
        scroll.addView(page, new ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        TextView brand = new TextView(this);
        brand.setText("EXAMIFY AI");
        brand.setTextColor(Color.WHITE);
        brand.setTextSize(25);
        brand.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        brand.setGravity(Gravity.CENTER);
        page.addView(brand);

        TextView tagline = new TextView(this);
        tagline.setText("Learn. Challenge. Level Up.");
        tagline.setTextColor(Color.rgb(172, 178, 198));
        tagline.setTextSize(13);
        tagline.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams tagParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        tagParams.setMargins(0, dp(7), 0, dp(25));
        page.addView(tagline, tagParams);

        cardFrame = new FrameLayout(this);
        int screenWidth = getResources().getDisplayMetrics().widthPixels;
        int cardWidth = Math.min(dp(360), screenWidth - dp(36));
        LinearLayout.LayoutParams frameParams = new LinearLayout.LayoutParams(
                cardWidth, ViewGroup.LayoutParams.WRAP_CONTENT);
        page.addView(cardFrame, frameParams);

        AnimatedBorderView border = new AnimatedBorderView(this);
        cardFrame.addView(border, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setGravity(Gravity.CENTER_HORIZONTAL);
        card.setPadding(dp(25), dp(25), dp(25), dp(22));
        GradientDrawable cardBg = new GradientDrawable();
        cardBg.setColor(cardColor);
        cardBg.setCornerRadius(dp(22));
        card.setBackground(cardBg);
        card.setElevation(dp(4));
        FrameLayout.LayoutParams cardParams = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        cardParams.setMargins(dp(2), dp(2), dp(2), dp(2));
        cardFrame.addView(card, cardParams);

        TextView logo = new TextView(this);
        logo.setText("✦");
        logo.setTextSize(34);
        logo.setTextColor(Color.WHITE);
        logo.setGravity(Gravity.CENTER);
        GradientDrawable logoBg = new GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                new int[]{Color.rgb(85, 75, 130), Color.rgb(38, 42, 65)});
        logoBg.setCornerRadius(dp(18));
        logoBg.setStroke(dp(1), Color.argb(190, 255, 255, 255));
        logo.setBackground(logoBg);
        LinearLayout.LayoutParams logoParams = new LinearLayout.LayoutParams(dp(65), dp(65));
        logoParams.setMargins(0, 0, 0, dp(12));
        card.addView(logo, logoParams);

        title = new TextView(this);
        title.setText("Welcome Back!");
        title.setTextColor(Color.WHITE);
        title.setTextSize(23);
        title.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        title.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams titleParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        titleParams.setMargins(0, 0, 0, dp(17));
        card.addView(title, titleParams);

        emailInput = createInput("Email", InputType.TYPE_CLASS_TEXT |
                InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);
        card.addView(emailInput);

        nameInput = createInput("Full Name", InputType.TYPE_CLASS_TEXT |
                InputType.TYPE_TEXT_VARIATION_PERSON_NAME);
        nameInput.setVisibility(View.GONE);
        card.addView(nameInput);

        passwordInput = createInput("Password", InputType.TYPE_CLASS_TEXT |
                InputType.TYPE_TEXT_VARIATION_PASSWORD);
        card.addView(passwordInput);

        loginButton = new Button(this);
        loginButton.setText("Sign In");
        loginButton.setTextColor(Color.WHITE);
        loginButton.setTextSize(15);
        loginButton.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        loginButton.setAllCaps(false);
        GradientDrawable actionBg = new GradientDrawable();
        actionBg.setColor(Color.rgb(79, 70, 229));
        actionBg.setCornerRadius(dp(22));
        loginButton.setBackground(actionBg);
        loginButton.setElevation(dp(3));
        LinearLayout.LayoutParams actionParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(48));
        actionParams.setMargins(0, dp(14), 0, dp(9));
        card.addView(loginButton, actionParams);

        LinearLayout googleButton = new LinearLayout(this);
        googleButton.setOrientation(LinearLayout.HORIZONTAL);
        googleButton.setGravity(Gravity.CENTER);
        googleButton.setClickable(true);
        googleButton.setFocusable(true);
        googleButton.setPadding(dp(12), 0, dp(12), 0);
        GradientDrawable googleBg = new GradientDrawable();
        googleBg.setColor(Color.WHITE);
        googleBg.setCornerRadius(dp(20));
        googleBg.setStroke(dp(1), Color.rgb(215, 215, 225));
        googleButton.setBackground(googleBg);
        LinearLayout.LayoutParams googleParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(46));
        googleParams.setMargins(0, dp(5), 0, dp(9));
        card.addView(googleButton, googleParams);

        TextView googleG = new TextView(this);
        googleG.setText("G");
        googleG.setTextColor(Color.rgb(66, 133, 244));
        googleG.setTextSize(21);
        googleG.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        googleButton.addView(googleG);

        TextView googleLabel = new TextView(this);
        googleLabel.setText("Continue with Google");
        googleLabel.setTextColor(Color.rgb(45, 45, 55));
        googleLabel.setTextSize(14);
        googleLabel.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        LinearLayout.LayoutParams googleLabelParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        googleLabelParams.setMargins(dp(12), 0, 0, 0);
        googleButton.addView(googleLabel, googleLabelParams);
        googleButton.setOnClickListener(v -> startGoogleOAuth());

        TextView forgot = new TextView(this);
        forgot.setText("Forgot password?");
        forgot.setTextColor(Color.rgb(190, 190, 205));
        forgot.setTextSize(12);
        forgot.setGravity(Gravity.CENTER);
        forgot.setPadding(0, dp(7), 0, dp(10));
        card.addView(forgot);

        switchMode = new TextView(this);
        switchMode.setText("Don't have an account? Sign up");
        switchMode.setTextColor(Color.WHITE);
        switchMode.setTextSize(12);
        switchMode.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        switchMode.setGravity(Gravity.CENTER);
        switchMode.setPadding(0, dp(8), 0, dp(3));
        card.addView(switchMode);

        TextView footer = new TextView(this);
        footer.setText("SECURE LEARNING • EXAMIFY AI");
        footer.setTextColor(Color.rgb(115, 121, 143));
        footer.setTextSize(10);
        footer.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams footerParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        footerParams.setMargins(0, dp(22), 0, 0);
        page.addView(footer, footerParams);

        loginButton.setOnClickListener(v -> authenticate());
        switchMode.setOnClickListener(v -> toggleMode(card));
        forgot.setOnClickListener(v -> sendPasswordReset());

        setContentView(scroll);
    }

    private EditText createInput(String hint, int inputType) {
        EditText input = new EditText(this);
        input.setHint(hint);
        input.setTextColor(Color.WHITE);
        input.setHintTextColor(Color.rgb(175, 175, 180));
        input.setTextSize(14);
        input.setSingleLine(true);
        input.setInputType(inputType);
        input.setPadding(dp(14), dp(10), dp(14), dp(10));
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(inputColor);
        bg.setCornerRadius(dp(12));
        input.setBackground(bg);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(48));
        params.setMargins(0, dp(5), 0, dp(5));
        input.setLayoutParams(params);
        return input;
    }

    private void toggleMode(LinearLayout card) {
        card.animate().rotationY(90f).setDuration(160).withEndAction(() -> {
            isRegisterMode = !isRegisterMode;
            title.setText(isRegisterMode ? "Create Account" : "Welcome Back!");
            loginButton.setText(isRegisterMode ? "Create Account" : "Sign In");
            switchMode.setText(isRegisterMode
                    ? "Already have an account? Sign in"
                    : "Don't have an account? Sign up");
            nameInput.setVisibility(isRegisterMode ? View.VISIBLE : View.GONE);
            card.setRotationY(-90f);
            card.animate().rotationY(0f).setDuration(160).start();
        }).start();
    }

    private void authenticate() {
        String email = emailInput.getText().toString().trim();
        String password = passwordInput.getText().toString();
        String fullName = nameInput.getText().toString().trim();

        if (isRegisterMode && fullName.isEmpty()) {
            nameInput.setError("Please enter your full name");
            return;
        }
        if (email.isEmpty() || password.isEmpty()) {
            Toast.makeText(this, "Please enter email and password.", Toast.LENGTH_LONG).show();
            return;
        }
        if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            emailInput.setError("Enter a valid email address");
            return;
        }
        if (password.length() < 6) {
            passwordInput.setError("Password must be at least 6 characters");
            return;
        }

        loginButton.setEnabled(false);
        loginButton.setText("Please wait...");
        try {
            JSONObject data = new JSONObject();
            data.put("email", email);
            data.put("password", password);
            if (isRegisterMode) {
                JSONObject userData = new JSONObject();
                userData.put("full_name", fullName);
                data.put("data", userData);
            }
            String endpoint = isRegisterMode
                    ? "/auth/v1/signup"
                    : "/auth/v1/token?grant_type=password";
            Request request = new Request.Builder()
                    .url(SUPABASE_URL + endpoint)
                    .post(RequestBody.create(data.toString(), JSON))
                    .addHeader("apikey", SUPABASE_KEY)
                    .addHeader("Content-Type", "application/json")
                    .build();

            client.newCall(request).enqueue(new Callback() {
                @Override public void onFailure(Call call, IOException e) {
                    runOnUiThread(() -> {
                        resetButton();
                        Toast.makeText(LoginActivity.this,
                                "Connection failed. Check your internet.", Toast.LENGTH_LONG).show();
                    });
                }

                @Override public void onResponse(Call call, Response response) throws IOException {
                    String result = response.body() != null ? response.body().string() : "";
                    boolean successful = response.isSuccessful();
                    response.close();
                    runOnUiThread(() -> {
                        resetButton();
                        try {
                            JSONObject json = new JSONObject(result);
                            if (!successful) {
                                String message = json.optString("msg",
                                        json.optString("message", "Authentication failed."));
                                Toast.makeText(LoginActivity.this, message, Toast.LENGTH_LONG).show();
                                return;
                            }
                            String token = json.optString("access_token", "");
                            if (token.isEmpty()) {
                                Toast.makeText(LoginActivity.this,
                                        "Account created! Please check your email to confirm your account.",
                                        Toast.LENGTH_LONG).show();
                                return;
                            }
                            SharedPreferences preferences =
                                    getSharedPreferences("ExamifySession", MODE_PRIVATE);
                            JSONObject authUser = json.optJSONObject("user");
                            String userId = authUser == null ? "" : authUser.optString("id", "");
                            preferences.edit()
                                    .putString("access_token", token)
                                    .putString("refresh_token", json.optString("refresh_token"))
                                    .putString("email", email)
                                    .putString("user_id", userId)
                                    .apply();
                            Toast.makeText(LoginActivity.this,
                                    isRegisterMode ? "Account created successfully!" : "Login successful!",
                                    Toast.LENGTH_SHORT).show();
                            openHome();
                        } catch (Exception e) {
                            Toast.makeText(LoginActivity.this,
                                    "Unexpected server response.", Toast.LENGTH_LONG).show();
                        }
                    });
                }
            });
        } catch (Exception e) {
            resetButton();
            Toast.makeText(this, "Error: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    private void sendPasswordReset() {
        String email = emailInput.getText().toString().trim();
        if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            emailInput.setError("Enter your email first");
            return;
        }
        try {
            JSONObject bodyJson = new JSONObject();
            bodyJson.put("email", email);
            Request request = new Request.Builder()
                    .url(SUPABASE_URL + "/auth/v1/recover")
                    .post(RequestBody.create(bodyJson.toString(), JSON))
                    .addHeader("apikey", SUPABASE_KEY)
                    .addHeader("Content-Type", "application/json")
                    .build();
            client.newCall(request).enqueue(new Callback() {
                @Override public void onFailure(Call call, IOException e) {
                    runOnUiThread(() -> Toast.makeText(LoginActivity.this,
                            "Could not send reset email. Check your connection.", Toast.LENGTH_LONG).show());
                }
                @Override public void onResponse(Call call, Response response) throws IOException {
                    boolean ok = response.isSuccessful();
                    response.close();
                    runOnUiThread(() -> Toast.makeText(LoginActivity.this,
                            ok ? "Password reset email sent. Check your inbox."
                                    : "Could not send reset email. Check your email and try again.",
                            Toast.LENGTH_LONG).show());
                }
            });
        } catch (Exception e) {
            Toast.makeText(this, "Unable to request password reset.", Toast.LENGTH_LONG).show();
        }
    }

    private void resetButton() {
        loginButton.setEnabled(true);
        loginButton.setText(isRegisterMode ? "Create Account" : "Sign In");
    }

    private void openHome() {
        startActivity(new Intent(LoginActivity.this, NativeHomeActivity.class));
        finish();
    }

    private int dp(float value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }

    private class AnimatedBorderView extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private float rotation = 0f;
        private final float radius;
        AnimatedBorderView(Activity context) {
            super(context);
            radius = dp(24);
            ValueAnimator animator = ValueAnimator.ofFloat(0f, 360f);
            animator.setDuration(4000);
            animator.setRepeatCount(ValueAnimator.INFINITE);
            animator.setInterpolator(new LinearInterpolator());
            animator.addUpdateListener(a -> {
                rotation = (float) a.getAnimatedValue();
                invalidate();
            });
            animator.start();
        }
        @Override protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            float cx = getWidth() / 2f, cy = getHeight() / 2f;
            int save = canvas.save();
            canvas.rotate(rotation, cx, cy);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(dp(2));
            paint.setShader(new SweepGradient(cx, cy,
                    new int[]{Color.TRANSPARENT, Color.WHITE, Color.TRANSPARENT},
                    new float[]{0f, 0.78f, 1f}));
            RectF rect = new RectF(dp(1), dp(1), getWidth() - dp(1), getHeight() - dp(1));
            canvas.drawRoundRect(rect, radius, radius, paint);
            paint.setShader(null);
            canvas.restoreToCount(save);
        }
    }
}
