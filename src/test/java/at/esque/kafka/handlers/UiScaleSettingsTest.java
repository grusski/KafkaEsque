package at.esque.kafka.handlers;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class UiScaleSettingsTest {

    @Test
    public void mapsSupportedOperatingSystemsToGlassScaleProperties() {
        assertEquals("glass.win.uiScale", Settings.glassUiScalePropertyName("Windows 11"));
        assertEquals("glass.gtk.uiScale", Settings.glassUiScalePropertyName("Linux"));
    }

    @Test
    public void onlyOffersSystemScalingOnMacOs() {
        assertEquals(java.util.List.of(Settings.UI_SCALE_SYSTEM_DEFAULT), Settings.uiScaleOptionsForOs("Mac OS X"));
    }

    @Test
    public void convertsSelectedPercentagesToGlassScaleFactors() {
        assertEquals("0.75", Settings.glassUiScaleFactor("75%"));
        assertEquals("1.00", Settings.glassUiScaleFactor("100%"));
        assertEquals("1.25", Settings.glassUiScaleFactor("125%"));
        assertEquals("2.00", Settings.glassUiScaleFactor("200%"));
    }

    @Test(expected = IllegalArgumentException.class)
    public void rejectsUnsupportedScaleValues() {
        Settings.glassUiScaleFactor("300%");
    }
}
