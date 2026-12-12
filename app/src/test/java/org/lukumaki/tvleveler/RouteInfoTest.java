package org.lukumaki.tvleveler;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.media.AudioDeviceInfo;
import org.junit.Test;

public class RouteInfoTest {
    private static String route(int... types) {
        return RouteInfo.from(types, null).routeName;
    }

    @Test
    public void routeIsHighestPriorityNotFirst() {
        assertEquals("HDMI ARC", route(AudioDeviceInfo.TYPE_BUILTIN_SPEAKER, AudioDeviceInfo.TYPE_HDMI_ARC));
        assertEquals("HDMI eARC", route(AudioDeviceInfo.TYPE_HDMI_EARC, AudioDeviceInfo.TYPE_HDMI_ARC));
        assertEquals("HDMI", route(AudioDeviceInfo.TYPE_BLUETOOTH_A2DP, AudioDeviceInfo.TYPE_HDMI));
        assertEquals("Bluetooth", route(AudioDeviceInfo.TYPE_USB_HEADSET, AudioDeviceInfo.TYPE_BLE_SPEAKER));
        assertEquals("USB", route(AudioDeviceInfo.TYPE_AUX_LINE, AudioDeviceInfo.TYPE_USB_DEVICE));
        assertEquals("Line / SPDIF", route(AudioDeviceInfo.TYPE_BUILTIN_SPEAKER, AudioDeviceInfo.TYPE_LINE_DIGITAL));
    }

    @Test
    public void speakerAndEmpty() {
        assertEquals("TV speakers", route(AudioDeviceInfo.TYPE_BUILTIN_SPEAKER));
        assertEquals("No output detected", route());
        assertEquals("No output detected", route(AudioDeviceInfo.TYPE_TELEPHONY, 9999));
    }

    @Test
    public void tunerNotCoveredOnlyOnMediatek() {
        int[] t = {AudioDeviceInfo.TYPE_BUILTIN_SPEAKER};
        assertTrue(RouteInfo.from(t, "MediaTek").tunerNotCovered);
        assertTrue(RouteInfo.from(t, "mediatek inc").tunerNotCovered);
        assertFalse(RouteInfo.from(t, "Amlogic").tunerNotCovered);
        assertFalse(RouteInfo.from(t, null).tunerNotCovered);
    }

    @Test
    public void nullArrayGivesNoOutput() {
        RouteInfo r = RouteInfo.from(null, "MediaTek");
        assertEquals("No output detected", r.routeName);
        assertTrue(r.tunerNotCovered);
    }
}
