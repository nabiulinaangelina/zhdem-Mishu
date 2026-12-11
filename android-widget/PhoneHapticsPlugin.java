package com.zhduparnya.app;

import android.content.Context;
import android.os.Build;
import android.os.VibrationEffect;
import android.os.Vibrator;

import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.CapacitorPlugin;

@CapacitorPlugin(name = "PhoneHaptics")
public class PhoneHapticsPlugin extends Plugin {
    @PluginMethod
    public void tap(PluginCall call) {
        try {
            Vibrator vibrator = (Vibrator) getContext().getSystemService(Context.VIBRATOR_SERVICE);
            if (vibrator == null || !vibrator.hasVibrator()) {
                call.reject("Вибрация на этом устройстве недоступна.");
                return;
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createOneShot(35, VibrationEffect.DEFAULT_AMPLITUDE));
            } else {
                //noinspection deprecation
                vibrator.vibrate(35);
            }
            call.resolve();
        } catch (Exception error) {
            call.reject("Не удалось включить вибрацию.", error);
        }
    }

    @PluginMethod
    public void pulse(PluginCall call) {
        try {
            Vibrator vibrator = (Vibrator) getContext().getSystemService(Context.VIBRATOR_SERVICE);
            if (vibrator == null || !vibrator.hasVibrator()) {
                call.reject("Вибрация на этом устройстве недоступна.");
                return;
            }

            long[] heartbeat = new long[]{0, 70, 45, 115, 55, 150};
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createWaveform(heartbeat, -1));
            } else {
                //noinspection deprecation
                vibrator.vibrate(heartbeat, -1);
            }
            call.resolve();
        } catch (Exception error) {
            call.reject("Не удалось включить вибрацию.", error);
        }
    }
}
