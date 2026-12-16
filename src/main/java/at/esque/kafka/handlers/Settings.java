package at.esque.kafka.handlers;

import at.esque.kafka.MessageType;
import at.esque.kafka.dialogs.TraceInputDialog;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

public class Settings {
    private static final Logger logger = LoggerFactory.getLogger(TraceInputDialog.class);

    private Settings() {
    }

    public static final String USE_SYSTEM_MENU_BAR = "use.system.menubar";
    public static final String USE_SYSTEM_MENU_BAR_DEFAULT = "true";
    public static final String TRACE_QUICK_SELECT_DURATION_LIST = "trace.quick.select.duration.list";
    public static final String TRACE_QUICK_SELECT_DURATION_LIST_DEFAULT = "PT2H, P1D, P7D";
    public static final String TRACE_QUICK_SELECT_ENABLED = "trace.quick.select.enabled";
    public static final String TRACE_QUICK_SELECT_ENABLED_DEFAULT = "true";
    public static final String SYNTAX_HIGHLIGHT_THRESHOLD_ENABLED = "syntax.highlight.threshold.enabled";
    public static final String SYNTAX_HIGHLIGHT_THRESHOLD_ENABLED_DEFAULT = "true";
    public static final String SYNTAX_HIGHLIGHT_THRESHOLD_CHARACTERS = "syntax.highlight.threshold.characters";
    public static final String SYNTAX_HIGHLIGHT_THRESHOLD_CHARACTERS_DEFAULT = "50000";
    public static final String RECENT_TRACE_MAX_ENTRIES = "recent.trace.max.entries";
    public static final String RECENT_TRACE_MAX_ENTRIES_DEFAULT = "10";
    public static final String DEFAULT_KEY_MESSAGE_TYPE = "default.key.messagetype";
    public static final String DEFAULT_KEY_MESSAGE_TYPE_DEFAULT = "STRING";
    public static final String DEFAULT_VALUE_MESSAGE_TYPE = "default.value.messagetype";
    public static final String DEFAULT_VALUE_MESSAGE_TYPE_DEFAULT = "STRING";
    public static final String CHECK_FOR_UPDATES_ENABLED = "check.for.updates.enabled";
    public static final String CHECK_FOR_UPDATES_ENABLED_DEFAULT = "true";
    public static final String CHECK_FOR_UPDATES_DURATION_BETWEEN_HOURS = "check.for.updates.duration.between.hours";
    public static final String CHECK_FOR_UPDATES_DURATION_BETWEEN_HOURS_DEFAULT = "24";
    public static final String ENABLE_AVRO_LOGICAL_TYPE_CONVERSIONS = "avro.logical.type.conversions.enabled";
    public static final String ENABLE_AVRO_LOGICAL_TYPE_CONVERSIONS_DEFAULT = "true";
    public static final String UI_SCALE = "ui.scale";
    public static final String UI_SCALE_SYSTEM_DEFAULT = "System";
    public static final List<String> UI_SCALE_OPTIONS = List.of(
            UI_SCALE_SYSTEM_DEFAULT, "75%", "85%", "90%", "100%", "110%", "125%", "150%", "175%", "200%");

    public static void applyUiScale(String configuredScale, String osName) {
        if (UI_SCALE_SYSTEM_DEFAULT.equals(configuredScale)) {
            return;
        }
        String scaleFactor = glassUiScaleFactor(configuredScale);
        if (!supportsCustomUiScale(osName)) {
            logger.warn("Ignoring configured UI scale {} because JavaFX does not support a custom UI scale on {}", configuredScale, osName);
            return;
        }
        System.setProperty(glassUiScalePropertyName(osName), scaleFactor);
    }

    public static boolean supportsCustomUiScale(String osName) {
        String normalizedOsName = osName.toLowerCase(Locale.ROOT);
        return normalizedOsName.contains("win") || normalizedOsName.contains("linux");
    }

    public static List<String> uiScaleOptionsForOs(String osName) {
        return supportsCustomUiScale(osName) ? UI_SCALE_OPTIONS : List.of(UI_SCALE_SYSTEM_DEFAULT);
    }

    static String glassUiScalePropertyName(String osName) {
        String normalizedOsName = osName.toLowerCase(Locale.ROOT);
        if (normalizedOsName.contains("win")) {
            return "glass.win.uiScale";
        }
        if (normalizedOsName.contains("linux")) {
            return "glass.gtk.uiScale";
        }
        throw new IllegalArgumentException("UI scaling is not supported on operating system: " + osName);
    }

    static String glassUiScaleFactor(String configuredScale) {
        if (!UI_SCALE_OPTIONS.contains(configuredScale) || UI_SCALE_SYSTEM_DEFAULT.equals(configuredScale)) {
            throw new IllegalArgumentException("Unsupported UI scale: " + configuredScale);
        }
        int percentage = Integer.parseInt(configuredScale.substring(0, configuredScale.length() - 1));
        return String.format(Locale.ROOT, "%.2f", percentage / 100.0);
    }

    public static List<Duration> readDurationSetting(Map<String, String> settings) {
        return readDurationSetting(settings.get(TRACE_QUICK_SELECT_DURATION_LIST));
    }

    public static boolean isTraceQuickSelectEnabled(Map<String, String> settings) {
        if (settings == null) {
            return false;
        }
        return Boolean.parseBoolean(settings.get(TRACE_QUICK_SELECT_ENABLED));
    }

    public static boolean isCheckForUpdatesEnabled(Map<String, String> settings) {
        if (settings == null) {
            return false;
        }
        return Boolean.parseBoolean(settings.get(CHECK_FOR_UPDATES_ENABLED));
    }

    public static List<Duration> readDurationSetting(String setting) {
        if (setting == null) {
            return new ArrayList<>();
        }
        String[] split = setting.split(",");
        return Arrays.stream(split)
                .map(s -> {
                    try {
                        return Duration.parse(s.trim());
                    } catch (Exception e) {
                        logger.error("Failed to parse Duration", e);
                    }
                    return null;
                })
                .filter(Objects::nonNull)
                .filter(duration -> !duration.isNegative())
                .collect(Collectors.toList());
    }

    public static MessageType readDefaultKeyMessageType(Map<String, String> settings) {
        return readDefaultMessageTypeSetting(settings.get(DEFAULT_KEY_MESSAGE_TYPE));
    }

    public static MessageType readDefaultValueMessageType(Map<String, String> settings) {
        return readDefaultMessageTypeSetting(settings.get(DEFAULT_VALUE_MESSAGE_TYPE));
    }

    public static MessageType readDefaultMessageTypeSetting(String setting) {
        return Arrays.stream(MessageType.values())
                .filter(messageType -> messageType.name().equals(setting))
                .findFirst()
                .orElse(MessageType.STRING);
    }


}
