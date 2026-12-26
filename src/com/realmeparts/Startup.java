/*
 * Copyright (C) 2013 The OmniROM Project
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

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Environment;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;

import androidx.preference.PreferenceManager;

import com.realmeparts.doze.DozeUtils;

public class Startup extends BroadcastReceiver {

    private static final String TAG = "BootReceiver";
    private static final String ONE_TIME_TUNABLE_RESTORE = "hardware_tunable_restored";

    private void restore(String file, boolean enabled) {
        if (file == null) {
            return;
        }
        if (enabled) {
            Utils.writeValue(file, "1");
        }
    }

    private void restore(String file, String value) {
        if (file == null) {
            return;
        }
        Utils.writeValue(file, value);
    }

    @Override
    public void onReceive(final Context context, final Intent bootintent) {
        DozeUtils.checkDozeService(context);
        DozeUtils.checkAodDt2w(context);
        boolean enabled = false;
        SharedPreferences sharedPrefs = PreferenceManager.getDefaultSharedPreferences(context);
        enabled = sharedPrefs.getBoolean(DeviceSettings.KEY_DC_SWITCH, false);
        restore(DCModeSwitch.getFile(), enabled);
        enabled = sharedPrefs.getBoolean(DeviceSettings.KEY_SRGB_SWITCH, false);
        restore(SRGBModeSwitch.getFile(), enabled);
        enabled = sharedPrefs.getBoolean(DeviceSettings.KEY_OTG_SWITCH, false);
        restore(OTGModeSwitch.getFile(), enabled);
        enabled = sharedPrefs.getBoolean(DeviceSettings.KEY_GAME_SWITCH, false);
        restore(GameModeSwitch.getFile(), enabled);
        enabled = sharedPrefs.getBoolean(DeviceSettings.KEY_HBM_SWITCH, false);
        restore(HBMModeSwitch.getFile(), enabled);
        enabled = sharedPrefs.getBoolean(DeviceSettings.KEY_CHARGING_SWITCH, false);
        if (enabled) {
            Utils.startService(context, SmartChargingService.class);
        }
        enabled = sharedPrefs.getBoolean(DeviceSettings.KEY_FPS_INFO, false);
        if (enabled) {
            Utils.startService(context, FPSInfoService.class);
        }
        enabled = sharedPrefs.getBoolean("refresh_rate_90Forced", false);
        if (enabled) {
            RefreshRateSwitch.setForcedRefreshRate(0);
        }
        enabled = sharedPrefs.getBoolean(DeviceSettings.KEY_HBM_SWITCH, false);
        if (enabled) {
            Utils.startService(context, HBMService.class);
        }
        String seedMode = sharedPrefs.getString(DeviceSettings.KEY_AMOLED_COLOR_MODE, "0");
        if (!"0".equals(seedMode) && Utils.fileWritable(DeviceSettings.SEED_NODE)) {
            restore(DeviceSettings.SEED_NODE, seedMode);
        }
        if (sharedPrefs.getBoolean(DeviceSettings.KEY_HDR10_MODE, false)
                && Utils.fileWritable(DeviceSettings.HDR10_NODE)) {
            restore(DeviceSettings.HDR10_NODE, true);
        }
        if (sharedPrefs.getBoolean(DeviceSettings.KEY_AOD_LOW_BRIGHTNESS, false)
                && Utils.fileWritable(DeviceSettings.AOD_LIGHT_NODE)) {
            restore(DeviceSettings.AOD_LIGHT_NODE, true);
        }
        if (sharedPrefs.getBoolean(DeviceSettings.KEY_EDGE_TOUCH, false)
                && Utils.fileWritable(DeviceSettings.TP_LIMIT_ENABLE)) {
            restore(DeviceSettings.TP_LIMIT_ENABLE, true);
        }
        String touchFilter = sharedPrefs.getString(DeviceSettings.KEY_TOUCH_FILTER, "0");
        if (!"0".equals(touchFilter) && Utils.fileWritable(DeviceSettings.TP_TOUCH_FILTER)) {
            restore(DeviceSettings.TP_TOUCH_FILTER, touchFilter);
        }
        String hapticGain = sharedPrefs.getString(DeviceSettings.KEY_HAPTIC_STRENGTH, "0x60");
        if (Utils.fileWritable(DeviceSettings.HAPTIC_GAIN_NODE)) {
            restore(DeviceSettings.HAPTIC_GAIN_NODE, hapticGain);
        }
        String perfProfile = sharedPrefs.getString(DeviceSettings.KEY_PERF_PROFILE, "0");
        if (!"0".equals(perfProfile)) {
            Utils.setStringProp("perf_profile", perfProfile);
        }
        String gpuProfile = sharedPrefs.getString(DeviceSettings.KEY_GPU_PROFILE, "turbo");
        if (Utils.fileWritable(DeviceSettings.GPU_MAX_CLK_NODE)) {
            DeviceSettings.applyGpuProfile(gpuProfile);
        }
        if (Utils.fileWritable(DeviceSettings.WL_BLOCKER_NODE)) {
            boolean wlOn = sharedPrefs.getBoolean(DeviceSettings.KEY_WL_BLOCKER, true);
            restore(DeviceSettings.WL_BLOCKER_NODE, wlOn ? DeviceSettings.WL_BLOCKER_DEFAULT_LIST : "");
        }
        String tcpCc = sharedPrefs.getString(DeviceSettings.KEY_TCP_CC, "bbr");
        if (Utils.fileWritable(DeviceSettings.TCP_CC_NODE)) {
            restore(DeviceSettings.TCP_CC_NODE, tcpCc);
        }
        copyDefaultGcamConfig();
    }

    private void copyDefaultGcamConfig() {
        File src = new File("/product/etc/jikka/JikkaOS-X2Pro.xml");
        File dstDir = new File(Environment.getExternalStorageDirectory(), "LMC8.4");
        File dst = new File(dstDir, "JikkaOS-X2Pro.xml");
        if (!src.exists() || dst.exists()) return;
        try {
            if (!dstDir.exists()) dstDir.mkdirs();
            try (FileInputStream in = new FileInputStream(src);
                 FileOutputStream out = new FileOutputStream(dst)) {
                byte[] buf = new byte[4096];
                int n;
                while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
            }
        } catch (Exception ignored) {}
    }

    private boolean hasRestoredTunable(Context context) {
        SharedPreferences preferences = PreferenceManager.getDefaultSharedPreferences(context);
        return preferences.getBoolean(ONE_TIME_TUNABLE_RESTORE, false);
    }

    private void setRestoredTunable(Context context) {
        SharedPreferences preferences = PreferenceManager.getDefaultSharedPreferences(context);
        preferences.edit().putBoolean(ONE_TIME_TUNABLE_RESTORE, true).apply();
    }
}
