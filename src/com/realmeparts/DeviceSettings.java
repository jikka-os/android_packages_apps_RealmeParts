/*
 * Copyright (C) 2016 The OmniROM Project
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 2 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program. If not, see <http://www.gnu.org/licenses/>.
 *
 */
package com.realmeparts;

import android.app.NotificationManager;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.hardware.display.DisplayManager;
import android.os.Bundle;
import android.util.Log;
import android.view.Display;

import androidx.preference.ListPreference;
import androidx.preference.Preference;
import androidx.preference.PreferenceCategory;
import androidx.preference.PreferenceManager;
import androidx.preference.SwitchPreferenceCompat;
import androidx.preference.TwoStatePreference;
import android.content.pm.PackageManager;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.IOException;
import java.text.DecimalFormat;

import com.android.settingslib.widget.SettingsBasePreferenceFragment;
import com.android.settingslib.widget.SettingsBasePreferenceFragment;

public class DeviceSettings extends SettingsBasePreferenceFragment
        implements Preference.OnPreferenceChangeListener {

    public static final String KEY_SRGB_SWITCH = "srgb";
    public static final String KEY_HBM_SWITCH = "hbm";
    public static final String KEY_DC_SWITCH = "dc";
    public static final String KEY_OTG_SWITCH = "otg";
    public static final String KEY_GAME_SWITCH = "game";
    public static final String KEY_CHARGING_SWITCH = "smart_charging";
    public static final String KEY_CHARGING_SPEED = "charging_speed";
    public static final String KEY_RESET_STATS = "reset_stats";
    public static final String KEY_DND_SWITCH = "dnd";
    public static final String KEY_CABC = "cabc";
    public static final String CABC_SYSTEM_PROPERTY = "persist.cabc_profile";
    public static final String KEY_FPS_INFO = "fps_info";
    public static final String KEY_SETTINGS_PREFIX = "device_setting_";
    public static final String TP_LIMIT_ENABLE = "/proc/touchpanel/oplus_tp_limit_enable";
    public static final String TP_DIRECTION = "/proc/touchpanel/oplus_tp_direction";
    public static final String TP_TOUCH_FILTER = "/proc/touchpanel/touch_filter";
    public static final String SEED_NODE = "/sys/kernel/oppo_display/seed";
    public static final String HDR10_NODE = "/sys/kernel/oppo_display/hdr10";
    public static final String AOD_LIGHT_NODE = "/sys/kernel/oppo_display/aod_light_mode_set";
    public static final String PANEL_SERIAL_NODE = "/sys/kernel/oppo_display/panel_serial_number";
    public static final String HAPTIC_GAIN_NODE = "/sys/class/leds/vibrator/gain";
    public static final String KEY_HAPTIC_STRENGTH = "haptic_strength";
    public static final String WL_BLOCKER_NODE = "/sys/module/wakeup/parameters/wl_blocker";
    public static final String WL_BLOCKER_DEFAULT_LIST = "DIAG_WS;qcom_rx_wakelock;wlan_pno_wl;wlan_ipa";
    public static final String TCP_CC_NODE = "/proc/sys/net/ipv4/tcp_congestion_control";
    public static final String GPU_MAX_CLK_NODE = "/sys/class/kgsl/kgsl-3d0/max_gpuclk";
    public static final String GPU_THROTTLE_NODE = "/sys/class/kgsl/kgsl-3d0/throttling";
    public static final String KEY_CATEGORY_KERNEL_PERF = "kernel_perf";
    public static final String KEY_PERF_PROFILE = "perf_profile";
    public static final String KEY_GPU_PROFILE = "gpu_profile";
    public static final String KEY_WL_BLOCKER = "wl_blocker";
    public static final String KEY_TCP_CC = "tcp_cc";

    public static final String KEY_AMOLED_COLOR_MODE = "amoled_color_mode";
    public static final String KEY_HDR10_MODE = "hdr10_mode";
    public static final String KEY_AOD_LOW_BRIGHTNESS = "aod_low_brightness";
    public static final String KEY_EDGE_TOUCH = "edge_touch";
    public static final String KEY_TOUCH_FILTER = "touch_filter";
    public static final String KEY_DOLBY_ATMOS = "dolby_atmos";
    public static final String KEY_CATEGORY_AUDIO = "audio";
    public static final String KEY_CATEGORY_TOUCH = "touch";
    public static final String KEY_HW_BATTERY = "hw_battery_status";
    public static final String KEY_HW_PANEL = "hw_panel_info";
    private static final String ProductName = Utils.ProductName();
    private static final String KEY_CATEGORY_CHARGING = "charging";
    private static final String KEY_CATEGORY_GRAPHICS = "graphics";
    private static final String KEY_CATEGORY_REFRESH_RATE = "refresh_rate";
    public static SecureSettingListPreference mChargingSpeed;
    public static TwoStatePreference mResetStats;
    public static TwoStatePreference mRefreshRate90Forced;
    public static RadioButtonPreference mRefreshRate90;
    public static RadioButtonPreference mRefreshRate60;
    public static SeekBarPreference mSeekBarPreference;
    public static DisplayManager mDisplayManager;
    private static NotificationManager mNotificationManager;
    public TwoStatePreference mDNDSwitch;
    public PreferenceCategory mPreferenceCategory;
    private TwoStatePreference mDCModeSwitch;
    private TwoStatePreference mSRGBModeSwitch;
    private TwoStatePreference mHBMModeSwitch;
    private TwoStatePreference mOTGModeSwitch;
    private TwoStatePreference mGameModeSwitch;
    private TwoStatePreference mSmartChargingSwitch;
    private SwitchPreferenceCompat mFpsInfo;
    private boolean CABC_DeviceMatched;
    private boolean DC_DeviceMatched;
    private boolean HBM_DeviceMatched;
    private boolean sRGB_DeviceMatched;
    private SecureSettingListPreference mCABC;
    private ListPreference mAmoledColorMode;
    private TwoStatePreference mHdr10Switch;
    private TwoStatePreference mAodLowBrightnessSwitch;
    private TwoStatePreference mEdgeTouchSwitch;
    private ListPreference mTouchFilter;
    private ListPreference mHapticStrength;
    private ListPreference mPerfProfile;
    private ListPreference mGpuProfile;
    private TwoStatePreference mWlBlockerSwitch;
    private ListPreference mTcpCc;
    private Preference mHwBatteryPref;
    private Preference mHwPanelPref;

    @Override
    public void onCreatePreferences(Bundle savedInstanceState, String rootKey) {
        final SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(this.getContext());
        prefs.edit().putString("ProductName", ProductName).apply();

        setPreferencesFromResource(R.xml.main, rootKey);

        mDCModeSwitch = findPreference(KEY_DC_SWITCH);
        mDCModeSwitch.setEnabled(DCModeSwitch.isSupported());
        mDCModeSwitch.setChecked(DCModeSwitch.isCurrentlyEnabled(this.getContext()));
        mDCModeSwitch.setOnPreferenceChangeListener(new DCModeSwitch());

        mSRGBModeSwitch = findPreference(KEY_SRGB_SWITCH);
        mSRGBModeSwitch.setEnabled(SRGBModeSwitch.isSupported());
        mSRGBModeSwitch.setChecked(SRGBModeSwitch.isCurrentlyEnabled(this.getContext()));
        mSRGBModeSwitch.setOnPreferenceChangeListener(new SRGBModeSwitch());

        mHBMModeSwitch = (TwoStatePreference) findPreference(KEY_HBM_SWITCH);
        mHBMModeSwitch.setEnabled(HBMModeSwitch.isSupported());
        mHBMModeSwitch.setChecked(HBMModeSwitch.isCurrentlyEnabled(this.getContext()));
        mHBMModeSwitch.setOnPreferenceChangeListener(new HBMModeSwitch(getContext()));

        mOTGModeSwitch = (TwoStatePreference) findPreference(KEY_OTG_SWITCH);
        mOTGModeSwitch.setEnabled(OTGModeSwitch.isSupported());
        mOTGModeSwitch.setChecked(OTGModeSwitch.isCurrentlyEnabled(this.getContext()));
        mOTGModeSwitch.setOnPreferenceChangeListener(new OTGModeSwitch());

        mGameModeSwitch = findPreference(KEY_GAME_SWITCH);
        mGameModeSwitch.setEnabled(GameModeSwitch.isSupported());
        mGameModeSwitch.setChecked(GameModeSwitch.isCurrentlyEnabled(this.getContext()));
        mGameModeSwitch.setOnPreferenceChangeListener(new GameModeSwitch(getContext()));

        mDNDSwitch = findPreference(KEY_DND_SWITCH);
        mDNDSwitch.setChecked(prefs.getBoolean(KEY_DND_SWITCH, false));
        mDNDSwitch.setOnPreferenceChangeListener(this);

        mSmartChargingSwitch = findPreference(KEY_CHARGING_SWITCH);
        mSmartChargingSwitch.setChecked(prefs.getBoolean(KEY_CHARGING_SWITCH, false));
        mSmartChargingSwitch.setOnPreferenceChangeListener(new SmartChargingSwitch(getContext()));

        mChargingSpeed = findPreference(KEY_CHARGING_SPEED);
        mChargingSpeed.setEnabled(mSmartChargingSwitch.isChecked());
        mChargingSpeed.setOnPreferenceChangeListener(this);

        mResetStats = findPreference(KEY_RESET_STATS);
        mResetStats.setChecked(prefs.getBoolean(KEY_RESET_STATS, false));
        mResetStats.setEnabled(mSmartChargingSwitch.isChecked());
        mResetStats.setOnPreferenceChangeListener(this);

        mSeekBarPreference = findPreference("seek_bar");
        mSeekBarPreference.setEnabled(mSmartChargingSwitch.isChecked());
        SeekBarPreference.mProgress = prefs.getInt("seek_bar", 95);

        mRefreshRate90Forced = findPreference("refresh_rate_90Forced");
        mRefreshRate90Forced.setChecked(prefs.getBoolean("refresh_rate_90Forced", false));
        mRefreshRate90Forced.setOnPreferenceChangeListener(new RefreshRateSwitch(getContext()));

        mRefreshRate90 = findPreference("refresh_rate_90");
        mRefreshRate90.setChecked(RefreshRateSwitch.isCurrentlyEnabled(this.getContext()));
        mRefreshRate90.setOnPreferenceChangeListener(new RefreshRateSwitch(getContext()));

        mRefreshRate60 = findPreference("refresh_rate_60");
        mRefreshRate60.setChecked(!RefreshRateSwitch.isCurrentlyEnabled(this.getContext()));
        mRefreshRate60.setOnPreferenceChangeListener(new RefreshRateSwitch(getContext()));

        mFpsInfo = findPreference(KEY_FPS_INFO);
        mFpsInfo.setChecked(prefs.getBoolean(KEY_FPS_INFO, false));
        mFpsInfo.setOnPreferenceChangeListener(this);

        mCABC = (SecureSettingListPreference) findPreference(KEY_CABC);
        mCABC.setValue(Utils.getStringProp(CABC_SYSTEM_PROPERTY, "0"));
        mCABC.setSummary(mCABC.getEntry());
        mCABC.setOnPreferenceChangeListener(this);

        // AMOLED Color Profile (full seed modes 0-4)
        PreferenceCategory graphicsCat = findPreference(KEY_CATEGORY_GRAPHICS);
        mAmoledColorMode = findPreference(KEY_AMOLED_COLOR_MODE);
        if (mAmoledColorMode != null) {
            if (Utils.fileWritable(SEED_NODE)) {
                String currentSeed = Utils.getFileValue(SEED_NODE, "0").trim();
                if (mAmoledColorMode.findIndexOfValue(currentSeed) < 0) {
                    currentSeed = prefs.getString(KEY_AMOLED_COLOR_MODE, "0");
                }
                mAmoledColorMode.setValue(currentSeed);
                mAmoledColorMode.setSummary(mAmoledColorMode.getEntry());
                mAmoledColorMode.setOnPreferenceChangeListener(this);
            } else if (graphicsCat != null) {
                graphicsCat.removePreference(mAmoledColorMode);
            }
        }

        // Hardware HDR10 Mode
        mHdr10Switch = findPreference(KEY_HDR10_MODE);
        if (mHdr10Switch != null) {
            if (Utils.fileWritable(HDR10_NODE)) {
                mHdr10Switch.setChecked(Utils.getFileValueAsBoolean(HDR10_NODE, false));
                mHdr10Switch.setOnPreferenceChangeListener(this);
            } else if (graphicsCat != null) {
                graphicsCat.removePreference(mHdr10Switch);
            }
        }

        // AOD Low-Brightness Mode
        mAodLowBrightnessSwitch = findPreference(KEY_AOD_LOW_BRIGHTNESS);
        if (mAodLowBrightnessSwitch != null) {
            if (Utils.fileWritable(AOD_LIGHT_NODE)) {
                mAodLowBrightnessSwitch.setChecked(Utils.getFileValueAsBoolean(AOD_LIGHT_NODE, false));
                mAodLowBrightnessSwitch.setOnPreferenceChangeListener(this);
            } else if (graphicsCat != null) {
                graphicsCat.removePreference(mAodLowBrightnessSwitch);
            }
        }

        // Dolby Atmos shortcut + AW8697 Haptic Strength
        PreferenceCategory audioCat = findPreference(KEY_CATEGORY_AUDIO);
        boolean hasAudioItems = false;
        if (audioCat != null) {
            if (!isPackageInstalled("org.lunaris.dolby")) {
                Preference dolbyPref = findPreference(KEY_DOLBY_ATMOS);
                if (dolbyPref != null) audioCat.removePreference(dolbyPref);
            } else {
                hasAudioItems = true;
            }
            mHapticStrength = findPreference(KEY_HAPTIC_STRENGTH);
            if (mHapticStrength != null) {
                String val = Utils.getStringProp("persist.jikka.haptic_gain",
                        prefs.getString(KEY_HAPTIC_STRENGTH, "0x60"));
                if (mHapticStrength.findIndexOfValue(val) < 0) val = "0x60";
                mHapticStrength.setValue(val);
                mHapticStrength.setSummary(mHapticStrength.getEntry());
                mHapticStrength.setOnPreferenceChangeListener(this);
                hasAudioItems = true;
            }
            if (!hasAudioItems) {
                getPreferenceScreen().removePreference(audioCat);
            }
        }

        // Touchscreen controls (Edge palm rejection & Touch filter)
        PreferenceCategory touchCat = findPreference(KEY_CATEGORY_TOUCH);
        boolean hasTouchControls = false;
        mEdgeTouchSwitch = findPreference(KEY_EDGE_TOUCH);
        if (mEdgeTouchSwitch != null) {
            if (Utils.fileWritable(TP_LIMIT_ENABLE)) {
                mEdgeTouchSwitch.setChecked(Utils.getFileValueAsBoolean(TP_LIMIT_ENABLE, false));
                mEdgeTouchSwitch.setOnPreferenceChangeListener(this);
                hasTouchControls = true;
            } else if (touchCat != null) {
                touchCat.removePreference(mEdgeTouchSwitch);
            }
        }
        mTouchFilter = findPreference(KEY_TOUCH_FILTER);
        if (mTouchFilter != null) {
            if (Utils.fileWritable(TP_TOUCH_FILTER)) {
                String currentFilter = prefs.getString(KEY_TOUCH_FILTER, "0");
                mTouchFilter.setValue(currentFilter);
                mTouchFilter.setSummary(mTouchFilter.getEntry());
                mTouchFilter.setOnPreferenceChangeListener(this);
                hasTouchControls = true;
            } else if (touchCat != null) {
                touchCat.removePreference(mTouchFilter);
            }
        }
        if (touchCat != null && !hasTouchControls) {
            getPreferenceScreen().removePreference(touchCat);
        }

        // JikkaOS Kernel & Performance Controls
        PreferenceCategory kernelCat = findPreference(KEY_CATEGORY_KERNEL_PERF);
        mPerfProfile = findPreference(KEY_PERF_PROFILE);
        if (mPerfProfile != null) {
            String curPerf = Utils.getStringProp("perf_profile", prefs.getString(KEY_PERF_PROFILE, "0"));
            if (mPerfProfile.findIndexOfValue(curPerf) < 0) curPerf = "0";
            mPerfProfile.setValue(curPerf);
            mPerfProfile.setSummary(mPerfProfile.getEntry());
            mPerfProfile.setOnPreferenceChangeListener(this);
        }
        mGpuProfile = findPreference(KEY_GPU_PROFILE);
        if (mGpuProfile != null) {
            String curGpu = Utils.getStringProp("persist.jikka.gpu_profile",
                    prefs.getString(KEY_GPU_PROFILE, "turbo"));
            if (mGpuProfile.findIndexOfValue(curGpu) < 0) curGpu = "turbo";
            mGpuProfile.setValue(curGpu);
            mGpuProfile.setSummary(mGpuProfile.getEntry());
            mGpuProfile.setOnPreferenceChangeListener(this);
        }
        mWlBlockerSwitch = findPreference(KEY_WL_BLOCKER);
        if (mWlBlockerSwitch != null) {
            String wlProp = Utils.getStringProp("persist.jikka.wl_blocker", "1");
            mWlBlockerSwitch.setChecked(!"0".equals(wlProp));
            mWlBlockerSwitch.setOnPreferenceChangeListener(this);
        }
        mTcpCc = findPreference(KEY_TCP_CC);
        if (mTcpCc != null) {
            String curCc = Utils.getStringProp("persist.jikka.tcp_cc",
                    prefs.getString(KEY_TCP_CC, "bbr"));
            if (mTcpCc.findIndexOfValue(curCc) < 0) curCc = "bbr";
            mTcpCc.setValue(curCc);
            mTcpCc.setSummary(mTcpCc.getEntry());
            mTcpCc.setOnPreferenceChangeListener(this);
        }

        // Hardware & Battery Telemetry
        mHwBatteryPref = findPreference(KEY_HW_BATTERY);
        mHwPanelPref = findPreference(KEY_HW_PANEL);
        updateHardwareTelemetry();

        // Few checks to enable/disable options when activity is launched
        if ((prefs.getBoolean("refresh_rate_90", false) && prefs.getBoolean("refresh_rate_90Forced", false))) {
            mRefreshRate60.setEnabled(false);
            mRefreshRate90.setEnabled(false);
        } else if ((prefs.getBoolean("refresh_rate_60", false))) {
            mRefreshRate90Forced.setEnabled(false);
        }

        isCoolDownAvailable();
        DisplayRefreshRateModes();
        try {
            ParseJson();
        } catch (Exception e) {
            Log.d("DeviceSettings", e.toString());
        }
    }

    @Override
    public void onResume() {
        super.onResume();
        updateHardwareTelemetry();
    }

    @Override
    public boolean onPreferenceTreeClick(Preference preference) {
        if (preference == mHwBatteryPref || preference == mHwPanelPref) {
            updateHardwareTelemetry();
            return true;
        }
        if (preference == mRefreshRate90) {
            mRefreshRate60.setChecked(false);
            mRefreshRate90.setChecked(true);
            mRefreshRate90Forced.setEnabled(true);
            return true;
        } else if (preference == mRefreshRate60) {
            mRefreshRate60.setChecked(true);
            mRefreshRate90.setChecked(false);
            mRefreshRate90Forced.setEnabled(false);
            return true;
        }
        return super.onPreferenceTreeClick(preference);
    }

    @Override
    public boolean onPreferenceChange(Preference preference, Object newValue) {
        if (preference == mFpsInfo) {
            boolean enabled = (Boolean) newValue;
            if (enabled) {
                Utils.startService(this.getContext(), com.realmeparts.FPSInfoService.class);
            } else {
                Utils.stopService(this.getContext(), com.realmeparts.FPSInfoService.class);
            }
        }

        if (preference == mChargingSpeed) {
            mChargingSpeed.setValue((String) newValue);
            mChargingSpeed.setSummary(mChargingSpeed.getEntry());
        }

        if (preference == mCABC) {
            mCABC.setValue((String) newValue);
            mCABC.setSummary(mCABC.getEntry());
            Utils.setStringProp(CABC_SYSTEM_PROPERTY, (String) newValue);
        }

        if (preference == mAmoledColorMode) {
            String val = (String) newValue;
            mAmoledColorMode.setValue(val);
            mAmoledColorMode.setSummary(mAmoledColorMode.getEntry());
            Utils.writeValue(SEED_NODE, val);
            if (mSRGBModeSwitch != null) {
                mSRGBModeSwitch.setChecked("1".equals(val));
            }
        }

        if (preference == mHdr10Switch) {
            boolean enabled = (Boolean) newValue;
            Utils.writeValue(HDR10_NODE, enabled ? "1" : "0");
        }

        if (preference == mAodLowBrightnessSwitch) {
            boolean enabled = (Boolean) newValue;
            Utils.writeValue(AOD_LIGHT_NODE, enabled ? "1" : "0");
        }

        if (preference == mEdgeTouchSwitch) {
            boolean enabled = (Boolean) newValue;
            Utils.writeValue(TP_LIMIT_ENABLE, enabled ? "1" : "0");
        }

        if (preference == mTouchFilter) {
            String val = (String) newValue;
            mTouchFilter.setValue(val);
            mTouchFilter.setSummary(mTouchFilter.getEntry());
            Utils.writeValue(TP_TOUCH_FILTER, val);
        }

        if (preference == mHapticStrength) {
            String val = (String) newValue;
            mHapticStrength.setValue(val);
            mHapticStrength.setSummary(mHapticStrength.getEntry());
            Utils.setStringProp("persist.jikka.haptic_gain", val);
        }

        if (preference == mPerfProfile) {
            String val = (String) newValue;
            mPerfProfile.setValue(val);
            mPerfProfile.setSummary(mPerfProfile.getEntry());
            Utils.setStringProp("perf_profile", val);
        }

        if (preference == mGpuProfile) {
            String val = (String) newValue;
            mGpuProfile.setValue(val);
            mGpuProfile.setSummary(mGpuProfile.getEntry());
            Utils.setStringProp("persist.jikka.gpu_profile", val);
        }

        if (preference == mWlBlockerSwitch) {
            boolean enabled = (Boolean) newValue;
            Utils.setStringProp("persist.jikka.wl_blocker", enabled ? "1" : "0");
        }

        if (preference == mTcpCc) {
            String val = (String) newValue;
            mTcpCc.setValue(val);
            mTcpCc.setSummary(mTcpCc.getEntry());
            Utils.setStringProp("persist.jikka.tcp_cc", val);
        }
        return true;
    }

    public static void applyGpuProfile(String profile) {
        if ("cool".equals(profile)) {
            Utils.writeValue(GPU_MAX_CLK_NODE, "585000000");
            Utils.writeValue(GPU_THROTTLE_NODE, "1");
        } else if ("gaming".equals(profile)) {
            Utils.writeValue(GPU_MAX_CLK_NODE, "675000000");
            Utils.writeValue(GPU_THROTTLE_NODE, "0");
        } else {
            Utils.writeValue(GPU_MAX_CLK_NODE, "675000000");
            Utils.writeValue(GPU_THROTTLE_NODE, "1");
        }
    }

    private boolean isPackageInstalled(String pkg) {
        try {
            getContext().getPackageManager().getPackageInfo(pkg, 0);
            return true;
        } catch (PackageManager.NameNotFoundException e) {
            return false;
        }
    }

    private void updateHardwareTelemetry() {
        if (mHwBatteryPref != null) {
            String tempRaw = Utils.readLine("/sys/class/power_supply/battery/temp");
            String currRaw = Utils.readLine("/sys/class/power_supply/battery/current_now");
            String voltRaw = Utils.readLine("/sys/class/power_supply/battery/voltage_now");
            String cyclesRaw = Utils.readLine("/sys/class/power_supply/battery/cycle_count");
            StringBuilder sb = new StringBuilder();
            double volts = 0.0;
            double amps = 0.0;
            if (tempRaw != null) {
                try {
                    sb.append(String.format("%.1f°C", Integer.parseInt(tempRaw.trim()) / 10.0));
                } catch (NumberFormatException ignored) {}
            }
            if (voltRaw != null) {
                try {
                    int v = Integer.parseInt(voltRaw.trim());
                    if (v > 100000) v /= 1000;
                    volts = v / 1000.0;
                    if (sb.length() > 0) sb.append(" • ");
                    sb.append(String.format("%.2fV", volts));
                } catch (NumberFormatException ignored) {}
            }
            if (currRaw != null) {
                try {
                    int c = Integer.parseInt(currRaw.trim());
                    if (Math.abs(c) > 10000) c /= 1000;
                    amps = Math.abs(c) / 1000.0;
                    if (sb.length() > 0) sb.append(" • ");
                    sb.append(c + " mA");
                } catch (NumberFormatException ignored) {}
            }
            if (volts > 0.0 && amps > 0.0) {
                sb.append(String.format(" (%.1fW)", volts * amps));
            }
            if (cyclesRaw != null) {
                try {
                    int cyc = Integer.parseInt(cyclesRaw.trim());
                    if (sb.length() > 0) sb.append(" • ");
                    sb.append(cyc + " cycles");
                } catch (NumberFormatException ignored) {}
            }
            mHwBatteryPref.setSummary(sb.length() > 0 ? sb.toString() : getString(R.string.hw_unavailable));
        }
        if (mHwPanelPref != null) {
            String serial = Utils.readLine(PANEL_SERIAL_NODE);
            mHwPanelPref.setSummary(serial != null && !serial.trim().isEmpty()
                    ? serial.trim() : getString(R.string.hw_unavailable));
        }
    }

    // Remove Charging Speed preference if cool_down node is unavailable
    private void isCoolDownAvailable() {
        mPreferenceCategory = (PreferenceCategory) findPreference(KEY_CATEGORY_CHARGING);

        if (Utils.fileWritable(SmartChargingService.mmi_charging_enable)) {
            if (!Utils.fileWritable(SmartChargingService.cool_down)) {
                mPreferenceCategory.removePreference(findPreference(KEY_CHARGING_SPEED));
            }
        } else {
            getPreferenceScreen().removePreference(mPreferenceCategory);
        }
    }

    // Remove display refresh rate modes category if display doesn't support 90hz
    private void DisplayRefreshRateModes() {
        final SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(this.getContext());
        String refreshRate = "";
        mDisplayManager = (DisplayManager) this.getContext().getSystemService(Context.DISPLAY_SERVICE);
        Display.Mode[] DisplayModes = mDisplayManager.getDisplay(Display.DEFAULT_DISPLAY).getSupportedModes();
        for (Display.Mode mDisplayMode : DisplayModes) {
            DecimalFormat df = new DecimalFormat("0.##");
            refreshRate += df.format(mDisplayMode.getRefreshRate()) + "Hz, ";
        }
        Log.d("DeviceSettings", "Device supports " + refreshRate + "refresh rate modes");

        if (!refreshRate.contains("90")) {
            prefs.edit().putBoolean("refresh_rate_90_device", false).apply();
            mPreferenceCategory = (PreferenceCategory) findPreference(KEY_CATEGORY_REFRESH_RATE);
            getPreferenceScreen().removePreference(mPreferenceCategory);
        } else prefs.edit().putBoolean("refresh_rate_90_device", true).apply();
    }

    private void ParseJson() throws JSONException {
        final SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(this.getContext());
        mPreferenceCategory = (PreferenceCategory) findPreference(KEY_CATEGORY_GRAPHICS);
        String features_json = Utils.InputStreamToString(getResources().openRawResource(R.raw.realmeparts_features));
        JSONObject jsonOB = new JSONObject(features_json);

        JSONArray CABC = jsonOB.getJSONArray(KEY_CABC);
        for (int i = 0; i < CABC.length(); i++) {
            if (ProductName.toUpperCase().contains(CABC.getString(i))) {
                {
                    CABC_DeviceMatched = true;
                }
            }
        }

        DC_DeviceMatched = true;

        HBM_DeviceMatched = true;

        sRGB_DeviceMatched = true;

        // Remove CABC preference if device is unsupported
        if (!CABC_DeviceMatched) {
            mPreferenceCategory.removePreference(findPreference(KEY_CABC));
            prefs.edit().putBoolean("CABC_DeviceMatched", false).apply();
        } else prefs.edit().putBoolean("CABC_DeviceMatched", true).apply();

        // Remove DC-Dimming preference if device is unsupported
        if (!DC_DeviceMatched) {
            mPreferenceCategory.removePreference(findPreference(KEY_DC_SWITCH));
            prefs.edit().putBoolean("DC_DeviceMatched", false).apply();
        } else prefs.edit().putBoolean("DC_DeviceMatched", true).apply();

        // Remove HBM preference if device is unsupported
        if (!HBM_DeviceMatched) {
            mPreferenceCategory.removePreference(findPreference(KEY_HBM_SWITCH));
            prefs.edit().putBoolean("HBM_DeviceMatched", false).apply();
        } else prefs.edit().putBoolean("HBM_DeviceMatched", true).apply();

        // Remove sRGB preference if device is unsupported
        if (!sRGB_DeviceMatched) {
            mPreferenceCategory.removePreference(findPreference(KEY_SRGB_SWITCH));
            prefs.edit().putBoolean("sRGB_DeviceMatched", false).apply();
        } else prefs.edit().putBoolean("sRGB_DeviceMatched", true).apply();
    }
}
