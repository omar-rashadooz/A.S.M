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
        String[] names = {"Start New Game", "Load Saved Game", "Settings", "Developer Account"};
        int[] colors = {0xFF006C99, 0xFF4B1D7A, 0xFF2A1248, 0xFF6E0F1F};
        for (int i = 0; i < 4; i++) {
            final int n = i;
            Button b = new Button(this);
            b.setText(names[i]);
            b.setTextColor(0xFF7DF9FF);
            b.setBackgroundColor(colors[i]);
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
        else if (n == 2) new AlertDialog.Builder(this).setTitle("Settings")
                .setPositiveButton("Source Code", (d, w) -> open("https://github.com/omar-rashadooz/A.S.M"))
                .setNegativeButton("Close", null).show();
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
