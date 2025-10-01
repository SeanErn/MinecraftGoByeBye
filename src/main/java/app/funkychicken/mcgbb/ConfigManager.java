package app.funkychicken.mcgbb;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

public class ConfigManager {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final File CONFIG_FILE = new File("config/mcgbb.json");

    private boolean enabled = true;
    private boolean motdEnabled = false;
    private String motdSeparator = "|";
    private MotdMode motdMode = MotdMode.OPEN_STATUS;
    private Map<DayOfWeek, TimeWindow> schedule = new HashMap<>();

    public ConfigManager() {
        for (DayOfWeek day : DayOfWeek.values()) {
            schedule.put(day, null);
        }
    }

    public void loadConfig() {
        if (!CONFIG_FILE.exists()) {
            saveConfig();
            return;
        }

        try (FileReader reader = new FileReader(CONFIG_FILE)) {
            JsonObject json = JsonParser.parseReader(reader).getAsJsonObject();

            if (json.has("enabled")) {
                enabled = json.get("enabled").getAsBoolean();
            }

            if (json.has("motd_enabled")) {
                motdEnabled = json.get("motd_enabled").getAsBoolean();
            }

            if (json.has("motd_separator")) {
                motdSeparator = json.get("motd_separator").getAsString();
            }

            if (json.has("motd_mode")) {
                try {
                    motdMode = MotdMode.valueOf(json.get("motd_mode").getAsString().toUpperCase());
                } catch (IllegalArgumentException e) {
                    motdMode = MotdMode.OPEN_STATUS;
                }
            }

            if (json.has("schedule")) {
                JsonObject scheduleJson = json.getAsJsonObject("schedule");
                for (DayOfWeek day : DayOfWeek.values()) {
                    String dayKey = day.name().toLowerCase();
                    if (scheduleJson.has(dayKey) && !scheduleJson.get(dayKey).isJsonNull()) {
                        JsonObject windowJson = scheduleJson.getAsJsonObject(dayKey);
                        int startHour = windowJson.get("start_hour").getAsInt();
                        int startMinute = windowJson.get("start_minute").getAsInt();
                        int endHour = windowJson.get("end_hour").getAsInt();
                        int endMinute = windowJson.get("end_minute").getAsInt();
                        schedule.put(day, new TimeWindow(startHour, startMinute, endHour, endMinute));
                    }
                }
            }

            McgbbMod.LOGGER.info("Configuration loaded successfully");
        } catch (IOException e) {
            McgbbMod.LOGGER.error("Failed to load config", e);
        }
    }

    public void saveConfig() {
        try {
            CONFIG_FILE.getParentFile().mkdirs();

            JsonObject json = new JsonObject();
            json.addProperty("enabled", enabled);
            json.addProperty("motd_enabled", motdEnabled);
            json.addProperty("motd_separator", motdSeparator);
            json.addProperty("motd_mode", motdMode.name().toLowerCase());

            JsonObject scheduleJson = new JsonObject();
            for (Map.Entry<DayOfWeek, TimeWindow> entry : schedule.entrySet()) {
                String dayKey = entry.getKey().name().toLowerCase();
                if (entry.getValue() != null) {
                    JsonObject windowJson = new JsonObject();
                    windowJson.addProperty("start_hour", entry.getValue().startHour);
                    windowJson.addProperty("start_minute", entry.getValue().startMinute);
                    windowJson.addProperty("end_hour", entry.getValue().endHour);
                    windowJson.addProperty("end_minute", entry.getValue().endMinute);
                    scheduleJson.add(dayKey, windowJson);
                } else {
                    scheduleJson.add(dayKey, null);
                }
            }
            json.add("schedule", scheduleJson);

            try (FileWriter writer = new FileWriter(CONFIG_FILE)) {
                GSON.toJson(json, writer);
            }

            McgbbMod.LOGGER.info("Configuration saved successfully");
        } catch (IOException e) {
            McgbbMod.LOGGER.error("Failed to save config", e);
        }
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
        saveConfig();
    }

    public boolean isMotdEnabled() {
        return motdEnabled;
    }

    public void setMotdEnabled(boolean motdEnabled) {
        this.motdEnabled = motdEnabled;
    }

    public String getMotdSeparator() {
        return motdSeparator;
    }

    public void setMotdSeparator(String motdSeparator) {
        this.motdSeparator = motdSeparator;
    }

    public MotdMode getMotdMode() {
        return motdMode;
    }

    public void setMotdMode(MotdMode motdMode) {
        this.motdMode = motdMode;
    }

    public TimeWindow getSchedule(DayOfWeek day) {
        return schedule.get(day);
    }

    public void setSchedule(DayOfWeek day, TimeWindow window) {
        schedule.put(day, window);
        saveConfig();
    }

    public void clearSchedule(DayOfWeek day) {
        schedule.put(day, null);
        saveConfig();
    }

    public Map<DayOfWeek, TimeWindow> getAllSchedules() {
        return new HashMap<>(schedule);
    }

    public enum MotdMode {
        OPEN_STATUS,        // "Server Open" / "Opens Thursday 03:00"
        TIME_UNTIL_OPEN,    // "Opens in 2h 30m" (when closed)
        TIME_UNTIL_CLOSE,   // "Closes in 5h 15m" (when open)
        OPEN_TIME,          // "Opens Thursday 03:00" (when closed)
        CLOSE_TIME          // "Closes at 12:00" (when open)
    }

    public static class TimeWindow {
        public final int startHour;
        public final int startMinute;
        public final int endHour;
        public final int endMinute;

        public TimeWindow(int startHour, int startMinute, int endHour, int endMinute) {
            this.startHour = startHour;
            this.startMinute = startMinute;
            this.endHour = endHour;
            this.endMinute = endMinute;
        }

        public boolean isWithinWindow(int hour, int minute) {
            int currentMinutes = hour * 60 + minute;
            int startMinutes = startHour * 60 + startMinute;
            int endMinutes = endHour * 60 + endMinute;

            if (startMinutes <= endMinutes) {
                return currentMinutes >= startMinutes && currentMinutes < endMinutes;
            } else {
                return currentMinutes >= startMinutes || currentMinutes < endMinutes;
            }
        }

        @Override
        public String toString() {
            return String.format("%02d:%02d - %02d:%02d", startHour, startMinute, endHour, endMinute);
        }
    }

    public enum DayOfWeek {
        MONDAY, TUESDAY, WEDNESDAY, THURSDAY, FRIDAY, SATURDAY, SUNDAY;

        public static DayOfWeek fromString(String day) {
            String upper = day.toUpperCase();

            switch (upper) {
                case "MON": return MONDAY;
                case "TUE": case "TUES": return TUESDAY;
                case "WED": return WEDNESDAY;
                case "THU": case "THUR": case "THURS": return THURSDAY;
                case "FRI": return FRIDAY;
                case "SAT": return SATURDAY;
                case "SUN": return SUNDAY;
                default:
                    try {
                        return valueOf(upper);
                    } catch (IllegalArgumentException e) {
                        return null;
                    }
            }
        }
    }
}