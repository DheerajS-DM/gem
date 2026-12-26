package com.gem.assistant;

import android.os.Bundle;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.gem.assistant.calendar.CalendarFragment;
import com.gem.assistant.chat.ChatFragment;
import com.gem.assistant.modes.ModesFragment;
import com.gem.assistant.settings.SettingsFragment;

public class MainActivity extends AppCompatActivity {
    private TextView tvTopTitle;
    private TextView[] tabs;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        ThemeHelper.applySavedTheme(this);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        ThemeHelper.applyImmersiveMode(this);

        tvTopTitle = findViewById(R.id.tv_top_title);
        tabs = new TextView[]{
                findViewById(R.id.tab_modes),
                findViewById(R.id.tab_calendar),
                findViewById(R.id.tab_chat),
                findViewById(R.id.tab_settings)
        };

        tabs[0].setOnClickListener(v -> switchFragment(new ModesFragment(), "MODES", 0));
        tabs[1].setOnClickListener(v -> switchFragment(new CalendarFragment(), "CALENDAR", 1));
        tabs[2].setOnClickListener(v -> switchFragment(new ChatFragment(), "CHAT", 2));
        tabs[3].setOnClickListener(v -> switchFragment(new SettingsFragment(), "SETTINGS", 3));

        if (savedInstanceState == null) {
            switchFragment(new ModesFragment(), "MODES", 0);
        }
    }

    private void switchFragment(Fragment target, String title, int activeIndex) {
        tvTopTitle.setText(title);
        updateTabStyles(activeIndex);
        getSupportFragmentManager()
                .beginTransaction()
                .setCustomAnimations(android.R.anim.fade_in, android.R.anim.fade_out)
                .replace(R.id.fragment_container, target)
                .commit();
    }

    private void updateTabStyles(int activeIndex) {
        int bgPrimary = ContextCompat.getColor(this, R.color.bg_primary);
        int inkPrimary = ContextCompat.getColor(this, R.color.ink_primary);
        for (int i = 0; i < tabs.length; i++) {
            if (i == activeIndex) {
                tabs[i].setBackgroundResource(R.drawable.bg_eink_box_active);
                tabs[i].setTextColor(bgPrimary);
            } else {
                tabs[i].setBackgroundColor(bgPrimary);
                tabs[i].setTextColor(inkPrimary);
            }
        }
    }
}
