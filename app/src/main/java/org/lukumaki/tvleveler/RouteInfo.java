package org.lukumaki.tvleveler;

import android.media.AudioDeviceInfo;

/** Pure: picks the audio route name from listed output device types. */
final class RouteInfo {
    // Index = priority, highest first. The policy lists the speaker and ARC at once, so the first listed is not the route.
    private static final String[] NAMES = {
            "HDMI eARC", "HDMI ARC", "HDMI", "Bluetooth", "USB", "Line / SPDIF", "TV speakers"};

    final String routeName;
    final boolean tunerNotCovered;

    private RouteInfo(String routeName, boolean tunerNotCovered) {
        this.routeName = routeName;
        this.tunerNotCovered = tunerNotCovered;
    }

    static RouteInfo from(int[] outputTypes, String socMaker) {
        int best = NAMES.length;
        if (outputTypes != null) for (int t : outputTypes) best = Math.min(best, rank(t));
        String name = best < NAMES.length ? NAMES[best] : "No output detected";
        // Verified with the soundbar on HDMI ARC: built-in tuner channels bypass this effect. TV-speaker output not tested.
        boolean tuner = socMaker != null && socMaker.toLowerCase(java.util.Locale.ROOT).contains("mediatek");
        return new RouteInfo(name, tuner);
    }

    private static int rank(int type) {
        switch (type) {
            case AudioDeviceInfo.TYPE_HDMI_EARC: return 0;
            case AudioDeviceInfo.TYPE_HDMI_ARC: return 1;
            case AudioDeviceInfo.TYPE_HDMI: return 2;
            case AudioDeviceInfo.TYPE_BLUETOOTH_A2DP:
            case AudioDeviceInfo.TYPE_BLE_HEADSET:
            case AudioDeviceInfo.TYPE_BLE_SPEAKER: return 3;
            case AudioDeviceInfo.TYPE_USB_DEVICE:
            case AudioDeviceInfo.TYPE_USB_HEADSET:
            case AudioDeviceInfo.TYPE_USB_ACCESSORY: return 4;
            case AudioDeviceInfo.TYPE_LINE_ANALOG:
            case AudioDeviceInfo.TYPE_LINE_DIGITAL:
            case AudioDeviceInfo.TYPE_AUX_LINE: return 5;
            case AudioDeviceInfo.TYPE_BUILTIN_SPEAKER: return 6;
            default: return NAMES.length;
        }
    }
}
