package app.funkychicken.mcgbb;

import app.funkychicken.mcgbb.ConfigManager.DayOfWeek;
import app.funkychicken.mcgbb.ConfigManager.TimeWindow;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;

import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

public class ScheduleManager {
    private final ConfigManager configManager;
    private Thread kickThread;
    private volatile boolean running = false;

    public ScheduleManager(ConfigManager configManager) {
        this.configManager = configManager;
        startKickThread();
    }

    public boolean isAllowedToJoin() {
        if (!configManager.isEnabled()) {
            return true;
        }

        LocalDateTime now = LocalDateTime.now();
        DayOfWeek currentDay = getCurrentDay();
        TimeWindow window = configManager.getSchedule(currentDay);

        if (window == null) {
            return false;
        }

        return window.isWithinWindow(now.getHour(), now.getMinute());
    }

    public String getKickMessage() {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime nextOpen = getNextOpenTime();

        if (nextOpen == null) {
            return "§c§lBye Bye!§r\n§7The server is currently closed.\n§7No schedule has been set.";
        }

        long minutesUntil = ChronoUnit.MINUTES.between(now, nextOpen);
        long hoursUntil = minutesUntil / 60;
        long remainingMinutes = minutesUntil % 60;
        long daysUntil = hoursUntil / 24;
        long remainingHours = hoursUntil % 24;

        StringBuilder timeStr = new StringBuilder();
        if (daysUntil > 0) {
            timeStr.append(daysUntil).append(" day");
            if (daysUntil > 1) timeStr.append("s");
            timeStr.append(", ");
        }
        if (remainingHours > 0 || daysUntil > 0) {
            timeStr.append(remainingHours).append(" hour");
            if (remainingHours != 1) timeStr.append("s");
            if (remainingMinutes > 0) timeStr.append(", ");
        }
        if (remainingMinutes > 0 || (daysUntil == 0 && remainingHours == 0)) {
            timeStr.append(remainingMinutes).append(" minute");
            if (remainingMinutes != 1) timeStr.append("s");
        }

        String dayName = nextOpen.getDayOfWeek().toString();
        dayName = dayName.charAt(0) + dayName.substring(1).toLowerCase();

        return String.format(
                "§c§lBye Bye!§r\n§7Server reopens in §e%s§7\n§7at §e%s %02d:%02d§7",
                timeStr.toString(),
                dayName,
                nextOpen.getHour(),
                nextOpen.getMinute()
        );
    }

    public LocalDateTime getNextOpenTime() {
        LocalDateTime now = LocalDateTime.now();

        for (int i = 0; i < 7; i++) {
            LocalDateTime checkDate = now.plusDays(i);
            DayOfWeek day = getDayOfWeek(checkDate.getDayOfWeek());
            TimeWindow window = configManager.getSchedule(day);

            if (window != null) {
                LocalDateTime openTime = checkDate.withHour(window.startHour).withMinute(window.startMinute).withSecond(0).withNano(0);

                if (i == 0) {
                    if (openTime.isAfter(now)) {
                        return openTime;
                    }
                } else {
                    return openTime;
                }
            }
        }

        return null;
    }

    public LocalDateTime getNextCloseTime() {
        LocalDateTime now = LocalDateTime.now();
        DayOfWeek currentDay = getCurrentDay();
        TimeWindow currentWindow = configManager.getSchedule(currentDay);

        // If we're currently in an open window, return when it closes
        if (currentWindow != null && currentWindow.isWithinWindow(now.getHour(), now.getMinute())) {
            LocalDateTime closeTime = now.withHour(currentWindow.endHour)
                    .withMinute(currentWindow.endMinute)
                    .withSecond(0)
                    .withNano(0);

            // Handle windows that span midnight
            if (currentWindow.endHour < currentWindow.startHour ||
                    (currentWindow.endHour == currentWindow.startHour && currentWindow.endMinute < currentWindow.startMinute)) {
                if (now.getHour() >= currentWindow.startHour) {
                    closeTime = closeTime.plusDays(1);
                }
            }

            if (closeTime.isAfter(now)) {
                return closeTime;
            }
        }

        return null;
    }

    private DayOfWeek getCurrentDay() {
        return getDayOfWeek(LocalDateTime.now().getDayOfWeek());
    }

    private DayOfWeek getDayOfWeek(java.time.DayOfWeek javaDow) {
        switch (javaDow) {
            case MONDAY: return DayOfWeek.MONDAY;
            case TUESDAY: return DayOfWeek.TUESDAY;
            case WEDNESDAY: return DayOfWeek.WEDNESDAY;
            case THURSDAY: return DayOfWeek.THURSDAY;
            case FRIDAY: return DayOfWeek.FRIDAY;
            case SATURDAY: return DayOfWeek.SATURDAY;
            case SUNDAY: return DayOfWeek.SUNDAY;
            default: return DayOfWeek.MONDAY;
        }
    }

    private void startKickThread() {
        running = true;
        kickThread = new Thread(() -> {
            while (running) {
                try {
                    Thread.sleep(5000);

                    if (!configManager.isEnabled()) {
                        continue;
                    }

                    if (!isAllowedToJoin()) {
                        var server = McgbbMod.getServer();
                        if (server != null) {
                            List<ServerPlayerEntity> toKick = new ArrayList<>();

                            for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
                                if (!player.hasPermissionLevel(2)) {
                                    toKick.add(player);
                                }
                            }

                            server.execute(() -> {
                                for (ServerPlayerEntity player : toKick) {
                                    String message = getKickMessage();
                                    player.networkHandler.disconnect(Text.literal(message));
                                }
                            });
                        }
                    }
                } catch (InterruptedException e) {
                    break;
                } catch (Exception e) {
                    McgbbMod.LOGGER.error("Error in kick thread", e);
                }
            }
        });
        kickThread.setDaemon(true);
        kickThread.setName("MinecraftGoByeBye-KickThread");
        kickThread.start();
    }

    public void stop() {
        running = false;
        if (kickThread != null) {
            kickThread.interrupt();
        }
    }
}