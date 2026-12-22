package com.rashadooz.space;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.Toast;

public class MainActivity extends Activity {
    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        LinearLayout menu = new LinearLayout(this);
        menu.setOrientation(LinearLayout.VERTICAL);
        menu.setGravity(Gravity.CENTER);
        menu.setPadding(64, 64, 64, 64);
        for (String name : new String[]{"Start New Game", "Load Saved Game", "Settings", "Developer Account"}) {
            Button b = new Button(this);
            b.setText(name);
            b.setOnClickListener(v -> {
                if (name.equals("Developer Account")) {
                    startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/omar-rashadooz")));
                } else {
                    Toast.makeText(this, "Coming soon", Toast.LENGTH_SHORT).show();
                }
            });
            menu.addView(b);
        }
        setContentView(menu);
    }
}
