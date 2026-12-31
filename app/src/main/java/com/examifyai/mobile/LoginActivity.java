package com.examifyai.mobile;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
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

    private static final String SUPABASE_URL =
            "https://kecfjawuemctzqvwpakk.supabase.co";

    private static final String SUPABASE_KEY =
            "sb_publishable_9Rt9FRQbiCMBcgimoCDQnA_Ey_ZGLC0";

    private static final MediaType JSON =
            MediaType.parse("application/json; charset=utf-8");

    private final OkHttpClient client = new OkHttpClient();

    private EditText emailInput;
    private EditText nameInput;
    private EditText passwordInput;
    private Button loginButton;
    private TextView title;
    private TextView switchMode;

    private boolean isRegisterMode = false;

    private final int backgroundColor = Color.rgb(15, 23, 42);
    private final int cardColor = Color.rgb(30, 41, 59);
    private final int purpleColor = Color.rgb(124, 77, 255);

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        getWindow().setStatusBarColor(backgroundColor);
        getWindow().setNavigationBarColor(Color.BLACK);

        SharedPreferences preferences =
                getSharedPreferences("ExamifySession", MODE_PRIVATE);

        String token = preferences.getString("access_token", null);

        if (token != null && !token.isEmpty()) {
            openHome();
            return;
        }

        showLoginScreen();
    }

    private void showLoginScreen() {
        ScrollView scrollView = new ScrollView(this);
        scrollView.setFillViewport(true);
        scrollView.setBackgroundColor(backgroundColor);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER_HORIZONTAL);
        root.setPadding(dp(22), dp(35), dp(22), dp(30));
        scrollView.addView(root);

        TextView logo = new TextView(this);
        logo.setText("🎓 Examify AI");
        logo.setTextColor(Color.WHITE);
        logo.setTextSize(32);
        logo.setTypeface(null, Typeface.BOLD);
        logo.setGravity(Gravity.CENTER);
        root.addView(logo);

        TextView subtitle = new TextView(this);
        subtitle.setText("Learn Smarter. Test Better.");
        subtitle.setTextColor(Color.LTGRAY);
        subtitle.setTextSize(15);
        subtitle.setGravity(Gravity.CENTER);
        subtitle.setPadding(0, dp(8), 0, dp(35));
        root.addView(subtitle);
        // From Uiverse.io by mamyapro123 - https://uiverse.io/mamyapro123/curvy-bear-51
// MIT License, Copyright (c) mamyapro123 (Hari Bro)

LinearLayout card = new LinearLayout(this);
card.setOrientation(LinearLayout.VERTICAL);
card.setGravity(Gravity.CENTER_HORIZONTAL);
card.setPadding(dp(26), dp(30), dp(26), dp(30));
GradientDrawable cardBackground = new GradientDrawable();
cardBackground.setColor(Color.rgb(255, 249, 230));
cardBackground.setCornerRadius(dp(24));
cardBackground.setStroke(dp(2), Color.rgb(50, 50, 50));

card.setBackground(cardBackground);
        card.setElevation(dp(8));
        card.setCameraDistance(12000 * getResources().getDisplayMetrics().density);
        LinearLayout.LayoutParams cardParams =
        new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );

cardParams.setMargins(0, dp(5), 0, dp(20));
root.addView(card, cardParams);
        TextView doodleStars = new TextView(this);
        doodleStars.setText("✦   ✧   ✦");
        doodleStars.setTextSize(24);
        doodleStars.setTextColor(Color.rgb(255, 107, 107));
        doodleStars.setGravity(Gravity.CENTER);
        doodleStars.setPadding(0, 0, 0, dp(10));
        card.addView(doodleStars);
        TextView cornerStar = new TextView(this);
        cornerStar.setText("✧");
        cornerStar.setTextSize(30);
        cornerStar.setTextColor(Color.rgb(255, 107, 107));
        cornerStar.setGravity(Gravity.END);
        cornerStar.setPadding(0, 0, dp(5), dp(5));
        card.addView(cornerStar);
        title = new TextView(this);
        title.setText("Welcome Back!");
        title.setTextColor(Color.rgb(50, 50, 50));
        title.setTextSize(27);
        title.setTypeface(null, Typeface.BOLD);
        title.setPadding(0, 0, 0, dp(15));
        card.addView(title);
        TextView doodleLine = new TextView(this);
doodleLine.setText("﹏﹏﹏﹏﹏﹏﹏");
doodleLine.setTextSize(22);
doodleLine.setTextColor(Color.rgb(255, 107, 107));
doodleLine.setGravity(Gravity.CENTER);
doodleLine.setPadding(0, 0, 0, dp(12));
card.addView(doodleLine);

        emailInput = new EditText(this);
        emailInput.setHint("Email Address");
        emailInput.setTextColor(Color.rgb(50, 50, 50));
        emailInput.setHintTextColor(Color.GRAY);
        emailInput.setTextSize(16);
        emailInput.setSingleLine(true);
        emailInput.setInputType(
                InputType.TYPE_CLASS_TEXT |
                InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS
        );
        styleInput(emailInput);
        card.addView(emailInput);
        nameInput = new EditText(this);
        nameInput.setHint("Full Name");
        nameInput.setTextColor(Color.rgb(50, 50, 50));
        nameInput.setHintTextColor(Color.GRAY);
        nameInput.setTextSize(16);
        nameInput.setSingleLine(true);
        nameInput.setVisibility(View.GONE);
        styleInput(nameInput);
        card.addView(nameInput);

        passwordInput = new EditText(this);
        passwordInput.setHint("Password");
        passwordInput.setTextColor(Color.rgb(50, 50, 50));
        passwordInput.setHintTextColor(Color.GRAY);
        passwordInput.setTextSize(16);
        passwordInput.setSingleLine(true);
        passwordInput.setInputType(
                InputType.TYPE_CLASS_TEXT |
                InputType.TYPE_TEXT_VARIATION_PASSWORD
        );
        styleInput(passwordInput);
        card.addView(passwordInput);
        TextView doodleHeart = new TextView(this);
doodleHeart.setText("♡  ✦  ♡");
doodleHeart.setTextSize(22);
doodleHeart.setTextColor(Color.rgb(255, 107, 107));
doodleHeart.setGravity(Gravity.CENTER);
doodleHeart.setPadding(0, dp(5), 0, dp(5));
card.addView(doodleHeart);

        loginButton = new Button(this);
        loginButton.setText("Login");
        loginButton.setTextColor(Color.WHITE);
        loginButton.setTextSize(17);
        loginButton.setTypeface(null, Typeface.BOLD);
        loginButton.setAllCaps(false);
        loginButton.setGravity(Gravity.CENTER);
        loginButton.setMinHeight(dp(58));
        loginButton.setPadding(dp(15), dp(8), dp(15), dp(8));

        GradientDrawable buttonBackground = new GradientDrawable();
        buttonBackground.setColor(Color.rgb(255, 107, 107));
        buttonBackground.setCornerRadius(dp(22));
        buttonBackground.setStroke(dp(2), Color.rgb(50, 50, 50));
        loginButton.setElevation(dp(5));
        loginButton.setBackground(buttonBackground);
loginButton.setOnTouchListener((v, event) -> {
    if (event.getAction() == android.view.MotionEvent.ACTION_DOWN) {
        v.animate().scaleX(0.94f).scaleY(0.94f)
            .setDuration(100).start();
    } else if (event.getAction() == android.view.MotionEvent.ACTION_UP ||
               event.getAction() == android.view.MotionEvent.ACTION_CANCEL) {
        v.animate().scaleX(1f).scaleY(1f)
            .setDuration(150).start();
    }
    return false;
});

        LinearLayout.LayoutParams buttonParams =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        dp(58)
                );
        buttonParams.setMargins(0, dp(22), 0, dp(12));
        card.addView(loginButton, buttonParams);

        switchMode = new TextView(this);
        switchMode.setText("Don't have an account? Sign Up");
        switchMode.setTextColor(Color.rgb(50, 50, 50));
        switchMode.setTextSize(16);
        switchMode.setTypeface(null, Typeface.BOLD);
        switchMode.setGravity(Gravity.CENTER);
        switchMode.setBackgroundResource(android.R.drawable.list_selector_background);
        switchMode.setPadding(0, dp(18), 0, dp(18));
        switchMode.setOnTouchListener((v, event) -> {
    if (event.getAction() == android.view.MotionEvent.ACTION_DOWN) {
        v.animate().scaleX(0.96f).scaleY(0.96f).setDuration(100).start();
    } else if (event.getAction() == android.view.MotionEvent.ACTION_UP ||
               event.getAction() == android.view.MotionEvent.ACTION_CANCEL) {
        v.animate().scaleX(1f).scaleY(1f).setDuration(150).start();
    }
    return false;
});
        card.addView(switchMode);

        TextView footer = new TextView(this);
        footer.setText("Examify AI • Learn Smarter");
        footer.setTextColor(Color.GRAY);
        footer.setTextSize(12);
        footer.setGravity(Gravity.CENTER);
        footer.setPadding(0, dp(30), 0, dp(10));
        root.addView(footer);

        loginButton.setOnClickListener(v -> authenticate());

        switchMode.setOnClickListener(v -> {
    card.animate()
        .rotationY(90f)
        .setDuration(180)
        .withEndAction(() -> {
            isRegisterMode = !isRegisterMode;
            if (isRegisterMode) {
                title.setText("Create Account");
                loginButton.setText("Create Account");
                switchMode.setText("Already have an account? Login");
                nameInput.setVisibility(View.VISIBLE);
            } else {
                title.setText("Welcome Back!");
                loginButton.setText("Login");
                switchMode.setText("Don't have an account? Sign Up");
                nameInput.setVisibility(View.GONE);
            }
            card.setRotationY(-90f);
            card.animate().rotationY(0f).setDuration(180).start();
        }).start();
});


        setContentView(scrollView);
    }

    private void styleInput(EditText input) {
        input.setPadding(dp(18), dp(12), dp(18), dp(12));
        input.setGravity(Gravity.CENTER_VERTICAL);
        input.setIncludeFontPadding(true);
        input.setTextSize(16);
        input.setMinHeight(dp(60));

        GradientDrawable background = new GradientDrawable();
        background.setColor(Color.WHITE);
        background.setCornerRadius(dp(20));
        background.setStroke(dp(1), Color.rgb(50, 50, 50));
        input.setBackground(background);

        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        dp(60)
                );
        params.setMargins(0, dp(10), 0, dp(10));
        input.setLayoutParams(params);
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
            Toast.makeText(this,
                    "Please enter email and password.",
                    Toast.LENGTH_LONG).show();
            return;
        }

        if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            emailInput.setError("Enter a valid email address");
            return;
        }

        if (password.length() < 6) {
            passwordInput.setError(
                    "Password must be at least 6 characters"
            );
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

            RequestBody body = RequestBody.create(data.toString(), JSON);

            Request request = new Request.Builder()
                    .url(SUPABASE_URL + endpoint)
                    .post(body)
                    .addHeader("apikey", SUPABASE_KEY)
                    .addHeader("Content-Type", "application/json")
                    .build();

            client.newCall(request).enqueue(new Callback() {
                @Override
                public void onFailure(Call call, IOException e) {
                    runOnUiThread(() -> {
                        resetButton();
                        Toast.makeText(
                                LoginActivity.this,
                                "Connection failed. Check your internet.",
                                Toast.LENGTH_LONG
                        ).show();
                    });
                }

                @Override
                public void onResponse(Call call, Response response)
                        throws IOException {
                    String result = response.body() != null
                            ? response.body().string() : "";
                    boolean successful = response.isSuccessful();
                    response.close();

                    runOnUiThread(() -> {
                        resetButton();

                        try {
                            JSONObject json = new JSONObject(result);

                            if (!successful) {
                                String message = json.optString(
                                        "msg",
                                        json.optString(
                                                "message",
                                                "Authentication failed."
                                        )
                                );
                                Toast.makeText(
                                        LoginActivity.this,
                                        message,
                                        Toast.LENGTH_LONG
                                ).show();
                                return;
                            }

                            String token = json.optString("access_token", "");

                            if (token.isEmpty()) {
                                Toast.makeText(
                                        LoginActivity.this,
                                        "Account created! Please check your email to confirm your account.",
                                        Toast.LENGTH_LONG
                                ).show();
                                return;
                            }

                            SharedPreferences preferences =
                                    getSharedPreferences(
                                            "ExamifySession",
                                            MODE_PRIVATE
                                    );

                            JSONObject authUser = json.optJSONObject("user");
                            String authenticatedUserId = authUser == null
                                    ? "" : authUser.optString("id", "");

                            preferences.edit()
                                    .putString("access_token", token)
                                    .putString(
                                            "refresh_token",
                                            json.optString("refresh_token")
                                    )
                                    .putString("email", email)
                                    .putString("user_id", authenticatedUserId)
                                    .apply();

                            Toast.makeText(
                                    LoginActivity.this,
                                    isRegisterMode
                                            ? "Account created successfully!"
                                            : "Login successful!",
                                    Toast.LENGTH_SHORT
                            ).show();

                            openHome();
                        } catch (Exception e) {
                            Toast.makeText(
                                    LoginActivity.this,
                                    "Unexpected server response.",
                                    Toast.LENGTH_LONG
                            ).show();
                        }
                    });
                }
            });
        } catch (Exception e) {
            resetButton();
            Toast.makeText(
                    this,
                    "Error: " + e.getMessage(),
                    Toast.LENGTH_LONG
            ).show();
        }
    }

    private void resetButton() {
        loginButton.setEnabled(true);
        loginButton.setText(isRegisterMode ? "Create Account" : "Login");
    }

    private void openHome() {
        Intent intent = new Intent(
                LoginActivity.this,
                NativeHomeActivity.class
        );
        startActivity(intent);
        finish();
    }

    private int dp(float value) {
        return (int) (value * getResources()
                .getDisplayMetrics().density + 0.5f);
    }
}
