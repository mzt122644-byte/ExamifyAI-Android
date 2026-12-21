package com.examifyai.mobile;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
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
private EditText passwordInput;
private Button loginButton;

private boolean isRegisterMode = false;

@Override
protected void onCreate(Bundle savedInstanceState) {
    super.onCreate(savedInstanceState);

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

    LinearLayout root = new LinearLayout(this);
    root.setOrientation(LinearLayout.VERTICAL);
    root.setGravity(Gravity.CENTER);
    root.setPadding(28, 30, 28, 30);
    root.setBackgroundColor(Color.rgb(15, 23, 42));

    TextView logo = new TextView(this);
    logo.setText("🎓 Examify AI");
    logo.setTextColor(Color.WHITE);
    logo.setTextSize(30);
    logo.setTypeface(null, Typeface.BOLD);
    logo.setGravity(Gravity.CENTER);

    root.addView(logo);

    TextView subtitle = new TextView(this);
    subtitle.setText("Learn Smarter. Test Better.");
    subtitle.setTextColor(Color.LTGRAY);
    subtitle.setTextSize(14);
    subtitle.setGravity(Gravity.CENTER);
    subtitle.setPadding(0, 10, 0, 35);

    root.addView(subtitle);

    TextView title = new TextView(this);
    title.setText("Welcome Back!");
    title.setTextColor(Color.WHITE);
    title.setTextSize(25);
    title.setTypeface(null, Typeface.BOLD);

    root.addView(title);

    emailInput = new EditText(this);
    emailInput.setHint("Email Address");
    emailInput.setSingleLine(true);
    emailInput.setTextColor(Color.WHITE);
    emailInput.setHintTextColor(Color.LTGRAY);
    emailInput.setInputType(33);
    styleInput(emailInput);

    root.addView(emailInput);

    passwordInput = new EditText(this);
    passwordInput.setHint("Password");
    passwordInput.setSingleLine(true);
    passwordInput.setTextColor(Color.WHITE);
    passwordInput.setHintTextColor(Color.LTGRAY);
    passwordInput.setInputType(129);
    styleInput(passwordInput);

    root.addView(passwordInput);

    loginButton = new Button(this);
    loginButton.setText("Login");
    loginButton.setTextColor(Color.WHITE);
    loginButton.setBackgroundColor(Color.rgb(124, 77, 255));

    LinearLayout.LayoutParams buttonParams =
            new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    55
            );

    buttonParams.setMargins(0, 25, 0, 10);

    root.addView(loginButton, buttonParams);

    TextView switchMode = new TextView(this);
    switchMode.setText("Don't have an account? Sign Up");
    switchMode.setTextColor(Color.rgb(0, 212, 255));
    switchMode.setGravity(Gravity.CENTER);
    switchMode.setPadding(0, 20, 0, 0);

    root.addView(switchMode);

    loginButton.setOnClickListener(v -> authenticate());

    switchMode.setOnClickListener(v -> {

        isRegisterMode = !isRegisterMode;

        if (isRegisterMode) {
            loginButton.setText("Create Account");
            title.setText("Create Account");
            switchMode.setText("Already have an account? Login");
        } else {
            loginButton.setText("Login");
            title.setText("Welcome Back!");
            switchMode.setText("Don't have an account? Sign Up");
        }
    });

    setContentView(root);
}

private void styleInput(EditText input) {

    input.setPadding(20, 15, 20, 15);

    GradientDrawable background = new GradientDrawable();
    background.setColor(Color.rgb(30, 41, 59));
    background.setCornerRadius(18);

    input.setBackground(background);

    LinearLayout.LayoutParams params =
            new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    58
            );

    params.setMargins(0, 12, 0, 5);

    input.setLayoutParams(params);
}

private void authenticate() {

    String email = emailInput.getText().toString().trim();
    String password = passwordInput.getText().toString();

    if (email.isEmpty() || password.isEmpty()) {
        Toast.makeText(this,
                "Please enter email and password.",
                Toast.LENGTH_SHORT).show();
        return;
    }

    if (password.length() < 6) {
        Toast.makeText(this,
                "Password must be at least 6 characters.",
                Toast.LENGTH_SHORT).show();
        return;
    }

    loginButton.setEnabled(false);
    loginButton.setText("Please wait...");

    try {

        JSONObject data = new JSONObject();
        data.put("email", email);
        data.put("password", password);

        String endpoint = isRegisterMode
                ? "/auth/v1/signup"
                : "/auth/v1/token?grant_type=password";

        RequestBody body = RequestBody.create(
                data.toString(), JSON);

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
                    Toast.makeText(LoginActivity.this,
                            "Connection failed.",
                            Toast.LENGTH_LONG).show();
                });
            }

            @Override
            public void onResponse(Call call, Response response)
                    throws IOException {

                String result = response.body() != null
                        ? response.body().string() : "";

                runOnUiThread(() -> {

                    resetButton();

                    try {

                        JSONObject json = new JSONObject(result);

                        if (!response.isSuccessful()) {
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

                        String token = json.optString(
                                "access_token", "");

                        if (token.isEmpty()) {
                            Toast.makeText(
                                    LoginActivity.this,
                                    "Check your email to confirm your account.",
                                    Toast.LENGTH_LONG
                            ).show();
                            return;
                        }

                        SharedPreferences preferences =
                                getSharedPreferences(
                                        "ExamifySession",
                                        MODE_PRIVATE
                                );

                        preferences.edit()
                                .putString("access_token", token)
                                .putString(
                                        "refresh_token",
                                        json.optString("refresh_token")
                                )
                                .putString("email", email)
                                .apply();

                        Toast.makeText(
                                LoginActivity.this,
                                "Login successful!",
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
        Toast.makeText(this,
                "Error: " + e.getMessage(),
                Toast.LENGTH_LONG).show();
    }
}

private void resetButton() {
    loginButton.setEnabled(true);
    loginButton.setText(
            isRegisterMode ? "Create Account" : "Login"
    );
}

private void openHome() {

    Intent intent = new Intent(
            LoginActivity.this,
            NativeHomeActivity.class
    );

    startActivity(intent);
    finish();
}

}
