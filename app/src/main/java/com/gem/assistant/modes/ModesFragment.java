package com.gem.assistant.modes;

import android.app.NotificationManager;
import android.media.AudioManager;
import android.os.Bundle;
import android.provider.Settings;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.gem.assistant.R;

public class ModesFragment extends Fragment {
    private TextView tvActiveMode;
    private TextView tvActiveDesc;
    private View permWarningBar;
    private LinearLayout[] cards;
    private TextView[] titles;
    private TextView[] specs;
    private ModeProfile[] profiles;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_modes, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        tvActiveMode = view.findViewById(R.id.tv_active_mode);
        tvActiveDesc = view.findViewById(R.id.tv_active_mode_desc);
        permWarningBar = view.findViewById(R.id.perm_warning_bar);

        profiles = new ModeProfile[]{
                new ModeProfile("SLEEP", "SLEEP", NotificationManager.INTERRUPTION_FILTER_PRIORITY,
                        AudioManager.RINGER_MODE_SILENT, 0, 0, 10, false, "DND: PRIORITY / SILENT / BRIGHT: 10%"),
                new ModeProfile("WORK", "WORK", NotificationManager.INTERRUPTION_FILTER_ALARMS,
                        AudioManager.RINGER_MODE_VIBRATE, 20, 0, 50, false, "DND: ALARMS / VIB / MEDIA: 20% / BRIGHT: 50%"),
                new ModeProfile("SPRINT", "SPRINT", NotificationManager.INTERRUPTION_FILTER_ALL,
                        AudioManager.RINGER_MODE_VIBRATE, 50, 0, 70, false, "DND: OFF / VIB / MEDIA: 50% / BRIGHT: 70%"),
                new ModeProfile("NORMAL", "NORMAL", NotificationManager.INTERRUPTION_FILTER_ALL,
                        AudioManager.RINGER_MODE_NORMAL, 70, 70, 0, true, "DND: ALL / NORMAL / VOL: 70% / BRIGHT: AUTO")
        };

        cards = new LinearLayout[]{
                view.findViewById(R.id.card_sleep),
                view.findViewById(R.id.card_work),
                view.findViewById(R.id.card_sprint),
                view.findViewById(R.id.card_normal)
        };
        titles = new TextView[]{
                view.findViewById(R.id.tv_sleep_title),
                view.findViewById(R.id.tv_work_title),
                view.findViewById(R.id.tv_sprint_title),
                view.findViewById(R.id.tv_normal_title)
        };
        specs = new TextView[]{
                view.findViewById(R.id.tv_sleep_spec),
                view.findViewById(R.id.tv_work_spec),
                view.findViewById(R.id.tv_sprint_spec),
                view.findViewById(R.id.tv_normal_spec)
        };

        for (int i = 0; i < cards.length; i++) {
            final ModeProfile p = profiles[i];
            cards[i].setOnClickListener(v -> onModeClicked(p));
        }

        view.findViewById(R.id.btn_grant_permissions).setOnClickListener(v -> {
            NotificationManager nm = requireContext().getSystemService(NotificationManager.class);
            if (nm != null && !nm.isNotificationPolicyAccessGranted()) {
                ModeController.requestDndPermission(requireContext());
            } else if (!Settings.System.canWrite(requireContext())) {
                ModeController.requestWriteSettingsPermission(requireContext());
            }
        });

        refreshUi();
    }

    @Override
    public void onResume() {
        super.onResume();
        refreshUi();
    }

    private void onModeClicked(ModeProfile profile) {
        NotificationManager nm = requireContext().getSystemService(NotificationManager.class);
        if (nm != null && !nm.isNotificationPolicyAccessGranted()) {
            permWarningBar.setVisibility(View.VISIBLE);
            tvActiveDesc.setText("TAP GRANT PERMISSIONS FOR DND ACCESS");
            ModeController.requestDndPermission(requireContext());
            return;
        }
        if (!Settings.System.canWrite(requireContext())) {
            permWarningBar.setVisibility(View.VISIBLE);
            tvActiveDesc.setText("TAP GRANT PERMISSIONS FOR BRIGHTNESS ACCESS");
            ModeController.requestWriteSettingsPermission(requireContext());
            return;
        }
        ModeController.applyProfile(requireContext(), profile);
        refreshUi();
    }

    private void refreshUi() {
        if (getContext() == null) return;
        boolean hasPerms = ModeController.hasRequiredPermissions(requireContext());
        permWarningBar.setVisibility(hasPerms ? View.GONE : View.VISIBLE);

        String activeId = ModeController.getActiveModeId(requireContext());
        int bgPrimary = ContextCompat.getColor(requireContext(), R.color.bg_primary);
        int inkPrimary = ContextCompat.getColor(requireContext(), R.color.ink_primary);
        int inkSecondary = ContextCompat.getColor(requireContext(), R.color.ink_secondary);

        for (int i = 0; i < profiles.length; i++) {
            boolean isActive = profiles[i].id.equals(activeId);
            if (isActive) {
                cards[i].setBackgroundResource(R.drawable.bg_eink_box_active);
                titles[i].setTextColor(bgPrimary);
                specs[i].setTextColor(bgPrimary);
                tvActiveMode.setText("ACTIVE MODE: " + profiles[i].name);
                tvActiveDesc.setText(profiles[i].summary);
            } else {
                cards[i].setBackgroundResource(R.drawable.bg_eink_box);
                titles[i].setTextColor(inkPrimary);
                specs[i].setTextColor(inkSecondary);
            }
        }
    }
}
