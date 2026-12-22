package com.rashadooz.space;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;

public class MainActivity extends Activity {
    private GameView game;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        GameView.en = getPreferences(0).getBoolean("en", false);
        showMenu();
    }

    void showMenu() {
        game = null;
        LinearLayout root = new LinearLayout(this);
        root.setBackgroundColor(0xFF05030C);
        root.setPadding(48, 32, 48, 32);
        ImageView logo = new ImageView(this);
        logo.setImageResource(R.drawable.logo);
        root.addView(logo, new LinearLayout.LayoutParams(0, -1, 1));
        LinearLayout menu = new LinearLayout(this);
        menu.setOrientation(LinearLayout.VERTICAL);
        menu.setGravity(Gravity.CENTER);
        String[] names = {GameView.t("لعبة جديدة~START NEW GAME"), GameView.t("متابعة اللعب~LOAD SAVED GAME"), GameView.t("الإعدادات~SETTINGS"), GameView.t("حساب المطور~DEVELOPER")};
        int[] colors = {0xFF006C99, 0xFF4B1D7A, 0xFF2A1248, 0xFF6E0F1F};
        for (int i = 0; i < 4; i++) {
            final int n = i;
            Button b = new Button(this);
            b.setText(names[i]);
            b.setTextColor(0xFF7DF9FF);
            android.graphics.drawable.GradientDrawable bg = new android.graphics.drawable.GradientDrawable(
                    android.graphics.drawable.GradientDrawable.Orientation.LEFT_RIGHT, new int[]{colors[i], 0xFF0A0620});
            bg.setStroke(4, 0xFF00E5FF);
            bg.setCornerRadii(new float[]{36, 36, 0, 0, 36, 36, 0, 0});
            b.setBackground(bg);
            b.setOnClickListener(v -> click(n));
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
            p.setMargins(0, 8, 0, 8);
            menu.addView(b, p);
        }
        root.addView(menu, new LinearLayout.LayoutParams(0, -1, 1));
        setContentView(root);
    }

    private void click(int n) {
        if (n == 0) play(1);
        else if (n == 1) play(getPreferences(0).getInt("level", 1));
        else if (n == 2) new AlertDialog.Builder(this, android.R.style.Theme_Material_Dialog)
                .setTitle(GameView.t("الإعدادات~Settings"))
                .setItems(new String[]{"العربية (ARA)", "English (ENG)", "Source Code"}, (d, w) -> {
                    if (w == 2) { open("https://github.com/omar-rashadooz/A.S.M"); return; }
                    GameView.en = w == 1;
                    getPreferences(0).edit().putBoolean("en", GameView.en).apply();
                    showMenu();
                }).show();
        else open("https://github.com/omar-rashadooz");
    }

    private void open(String url) {
        startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
    }

    private void play(int level) {
        getPreferences(0).edit().putInt("level", level).apply();
        game = new GameView(this, level);
        setContentView(game);
    }

    void save(int level) {
        getPreferences(0).edit().putInt("level", level).apply();
    }

    @Override
    public void onBackPressed() {
        if (game != null) showMenu();
        else super.onBackPressed();
    }
}
