package app.funkychicken.mcgbb;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.ServerMetadata;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

public class MotdManager {
    private final ConfigManager configManager;
    private final ScheduleManager scheduleManager;
    private Thread motdThread;
    private volatile boolean running = false;
    private String originalMotd = null;

    public MotdManager(ConfigManager configManager, ScheduleManager scheduleManager) {
        this.configManager = configManager;
        this.scheduleManager = scheduleManager;
    }

    public void startMotdUpdater(MinecraftServer server) {
        // Store the original MOTD
        ServerMetadata metadata = server.getServerMetadata();
        if (metadata != null && metadata.description() != null) {
            originalMotd = metadata.description().getString();
        } else {
            originalMotd = "A Minecraft Server";
        }

        running = true;
        motdThread = new Thread(() -> {
            while (running) {
                try {
                    Thread.sleep(1000); // Update every second

                    if (!configManager.isMotdEnabled()) {
                        // Restore original MOTD if disabled
                        server.execute(() -> updateServerMotd(server, originalMotd));
                        continue;
                    }

                    String newMotd = buildMotd();
                    server.execute(() -> updateServerMotd(server, newMotd));

                } catch (InterruptedException e) {
                    break;
                } catch (Exception e) {
                    McgbbMod.LOGGER.error("Error in MOTD thread", e);
                }
            }
        });
        motdThread.setDaemon(true);
        motdThread.setName("McgbbMotdUpdater");
        motdThread.start();
    }

    private String buildMotd() {
        if (originalMotd == null) {
            originalMotd = "A Minecraft Server";
        }

        if (!configManager.isEnabled()) {
            return originalMotd + " " + configManager.getMotdSeparator() + " Schedule Disabled";
        }

        boolean isOpen = scheduleManager.isAllowedToJoin();
        String appendText;

        if (isOpen) {
            // Server is open
            switch (configManager.getMotdMode()) {
                case OPEN_STATUS:
                    appendText = "Server Open";
                    break;
                case TIME_UNTIL_CLOSE:
                    appendText = getTimeUntilClose();
                    break;
                case CLOSE_TIME:
                    appendText = getCloseTime();
                    break;
                default:
                    appendText = "Server Open";
            }
        } else {
            // Server is closed
            switch (configManager.getMotdMode()) {
                case OPEN_STATUS:
                    appendText = getNextOpenDay();
                    break;
                case TIME_UNTIL_OPEN:
                    appendText = getTimeUntilOpen();
                    break;
                case OPEN_TIME:
                    appendText = getNextOpenTime();
                    break;
                default:
                    appendText = getNextOpenDay();
            }
        }

        return originalMotd + " " + configManager.getMotdSeparator() + " " + appendText;
    }

    private String getTimeUntilClose() {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime closeTime = scheduleManager.getNextCloseTime();

        if (closeTime == null) {
            return "Open indefinitely";
        }

        return "Closes in " + formatTimeDifference(now, closeTime);
    }

    private String getCloseTime() {
        LocalDateTime closeTime = scheduleManager.getNextCloseTime();

        if (closeTime == null) {
            return "Open indefinitely";
        }

        return String.format("Closes at %02d:%02d", closeTime.getHour(), closeTime.getMinute());
    }

    private String getTimeUntilOpen() {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime openTime = scheduleManager.getNextOpenTime();

        if (openTime == null) {
            return "No schedule set";
        }

        return "Opens in " + formatTimeDifference(now, openTime);
    }

    private String getNextOpenTime() {
        LocalDateTime openTime = scheduleManager.getNextOpenTime();

        if (openTime == null) {
            return "No schedule set";
        }

        String dayName = openTime.getDayOfWeek().toString();
        dayName = dayName.charAt(0) + dayName.substring(1).toLowerCase();

        return String.format("Opens %s %02d:%02d", dayName, openTime.getHour(), openTime.getMinute());
    }

    private String getNextOpenDay() {
        LocalDateTime openTime = scheduleManager.getNextOpenTime();

        if (openTime == null) {
            return "No schedule set";
        }

        String dayName = openTime.getDayOfWeek().toString();
        dayName = dayName.charAt(0) + dayName.substring(1).toLowerCase();

        return String.format("Opens %s %02d:%02d", dayName, openTime.getHour(), openTime.getMinute());
    }

    private String formatTimeDifference(LocalDateTime from, LocalDateTime to) {
        long minutesUntil = ChronoUnit.MINUTES.between(from, to);

        if (minutesUntil < 0) {
            minutesUntil = 0;
        }

        long hours = minutesUntil / 60;
        long minutes = minutesUntil % 60;
        long days = hours / 24;
        long remainingHours = hours % 24;

        if (days > 0) {
            return String.format("%dd %dh", days, remainingHours);
        } else if (hours > 0) {
            return String.format("%dh %dm", hours, minutes);
        } else {
            return String.format("%dm", minutes);
        }
    }

    private void updateServerMotd(MinecraftServer server, String newMotd) {
        try {
                server.setMotd(newMotd);
        } catch (Exception e) {
            McgbbMod.LOGGER.error("Failed to update MOTD", e);
        }
    }

    public void stop() {
        running = false;
        if (motdThread != null) {
            motdThread.interrupt();
        }
    }
}