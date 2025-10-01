package app.funkychicken.mcgbb;

import app.funkychicken.mcgbb.ConfigManager.DayOfWeek;
import app.funkychicken.mcgbb.ConfigManager.TimeWindow;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.command.CommandRegistryAccess;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.text.Text;

import java.util.Map;

    public class ModCommands {

        public static void register(CommandDispatcher<ServerCommandSource> dispatcher) {
            dispatcher.register(CommandManager.literal("mcgbb")
                    .requires(source -> source.hasPermissionLevel(2))
                    .then(CommandManager.literal("enable")
                            .executes(ModCommands::enable))
                    .then(CommandManager.literal("disable")
                            .executes(ModCommands::disable))
                    .then(CommandManager.literal("status")
                            .executes(ModCommands::status))
                    .then(CommandManager.literal("reload")
                            .executes(ModCommands::reload))
                    .then(CommandManager.literal("schedule")
                            .then(CommandManager.literal("set")
                                    .then(CommandManager.argument("day", StringArgumentType.word())
                                            .then(CommandManager.argument("start_time", StringArgumentType.word())
                                                    .then(CommandManager.argument("end_time", StringArgumentType.word())
                                                            .executes(ModCommands::setSchedule)))))
                            .then(CommandManager.literal("clear")
                                    .then(CommandManager.argument("day", StringArgumentType.word())
                                            .executes(ModCommands::clearSchedule)))
                            .then(CommandManager.literal("list")
                                    .executes(ModCommands::listSchedule))));
        }

        private static int enable(CommandContext<ServerCommandSource> context) {
            McgbbMod.getConfigManager().setEnabled(true);
            context.getSource().sendFeedback(() -> Text.literal("§a§lMinecraftGoByeBye enabled!"), true);
            return 1;
        }

        private static int disable(CommandContext<ServerCommandSource> context) {
            McgbbMod.getConfigManager().setEnabled(false);
            context.getSource().sendFeedback(() -> Text.literal("§c§lMinecraftGoByeBye disabled!"), true);
            return 1;
        }

        private static int status(CommandContext<ServerCommandSource> context) {
            ConfigManager config = McgbbMod.getConfigManager();
            ScheduleManager schedule = McgbbMod.getScheduleManager();

            boolean enabled = config.isEnabled();
            boolean canJoin = schedule.isAllowedToJoin();
            boolean motdEnabled = config.isMotdEnabled();

            String statusColor = enabled ? "§a" : "§c";
            String joinColor = canJoin ? "§a" : "§c";
            String motdColor = motdEnabled ? "§a" : "§c";

            context.getSource().sendFeedback(() -> Text.literal(
                    "§6§l=== MinecraftGoByeBye Status ===\n" +
                            statusColor + "Enabled: " + enabled + "\n" +
                            joinColor + "Players can currently join: " + canJoin + "\n" +
                            motdColor + "MOTD updates: " + motdEnabled + "\n" +
                            "§7MOTD mode: " + config.getMotdMode().name().toLowerCase() + "\n" +
                            "§7MOTD separator: " + config.getMotdSeparator()
            ), false);

            return 1;
        }

        private static int reload(CommandContext<ServerCommandSource> context) {
            McgbbMod.getConfigManager().loadConfig();
            context.getSource().sendFeedback(() -> Text.literal("§a§lConfiguration reloaded!"), true);
            return 1;
        }

        private static int setSchedule(CommandContext<ServerCommandSource> context) throws CommandSyntaxException {
            String dayStr = StringArgumentType.getString(context, "day");
            String startTimeStr = StringArgumentType.getString(context, "start_time");
            String endTimeStr = StringArgumentType.getString(context, "end_time");

            DayOfWeek day = DayOfWeek.fromString(dayStr);
            if (day == null) {
                context.getSource().sendError(Text.literal("§cInvalid day: " + dayStr));
                context.getSource().sendError(Text.literal("§7Valid days: monday/mon, tuesday/tue, wednesday/wed, thursday/thu, friday/fri, saturday/sat, sunday/sun"));
                return 0;
            }

            int[] startTime = parseTime(startTimeStr);
            int[] endTime = parseTime(endTimeStr);

            if (startTime == null) {
                context.getSource().sendError(Text.literal("§cInvalid start time format: " + startTimeStr));
                context.getSource().sendError(Text.literal("§7Use format HHMM (e.g., 0500, 1730, 2300)"));
                return 0;
            }

            if (endTime == null) {
                context.getSource().sendError(Text.literal("§cInvalid end time format: " + endTimeStr));
                context.getSource().sendError(Text.literal("§7Use format HHMM (e.g., 0500, 1730, 2300)"));
                return 0;
            }

            if (startTime[0] < 0 || startTime[0] > 23 || startTime[1] < 0 || startTime[1] > 59) {
                context.getSource().sendError(Text.literal("§cInvalid start time values (hour must be 0-23, minute must be 0-59)"));
                return 0;
            }

            if (endTime[0] < 0 || endTime[0] > 23 || endTime[1] < 0 || endTime[1] > 59) {
                context.getSource().sendError(Text.literal("§cInvalid end time values (hour must be 0-23, minute must be 0-59)"));
                return 0;
            }

            TimeWindow window = new TimeWindow(startTime[0], startTime[1], endTime[0], endTime[1]);
            McgbbMod.getConfigManager().setSchedule(day, window);

            String dayName = day.name().charAt(0) + day.name().substring(1).toLowerCase();
            context.getSource().sendFeedback(() -> Text.literal(
                    String.format("§a§lSchedule set for %s: %02d:%02d - %02d:%02d",
                            dayName, startTime[0], startTime[1], endTime[0], endTime[1])
            ), true);

            return 1;
        }

        private static int clearSchedule(CommandContext<ServerCommandSource> context) throws CommandSyntaxException {
            String dayStr = StringArgumentType.getString(context, "day");

            DayOfWeek day = DayOfWeek.fromString(dayStr);
            if (day == null) {
                context.getSource().sendError(Text.literal("§cInvalid day: " + dayStr));
                context.getSource().sendError(Text.literal("§7Valid days: monday/mon, tuesday/tue, wednesday/wed, thursday/thu, friday/fri, saturday/sat, sunday/sun"));
                return 0;
            }

            McgbbMod.getConfigManager().clearSchedule(day);

            String dayName = day.name().charAt(0) + day.name().substring(1).toLowerCase();
            context.getSource().sendFeedback(() -> Text.literal("§a§lSchedule cleared for " + dayName), true);

            return 1;
        }

        private static int listSchedule(CommandContext<ServerCommandSource> context) {
            Map<DayOfWeek, TimeWindow> schedules = McgbbMod.getConfigManager().getAllSchedules();

            StringBuilder message = new StringBuilder("§6§l=== Server Schedule ===\n");

            for (DayOfWeek day : DayOfWeek.values()) {
                TimeWindow window = schedules.get(day);
                String dayName = day.name().charAt(0) + day.name().substring(1).toLowerCase();

                if (window != null) {
                    message.append(String.format("§a%s: §7%s\n", dayName, window.toString()));
                } else {
                    message.append(String.format("§c%s: §7Closed\n", dayName));
                }
            }

            context.getSource().sendFeedback(() -> Text.literal(message.toString()), false);
            return 1;
        }

        private static int[] parseTime(String timeStr) {
            try {
                // Remove any colons if present for backwards compatibility
                timeStr = timeStr.replace(":", "");

                // Must be 3 or 4 digits (e.g., 500, 0500, 1730, 2359)
                if (timeStr.length() < 3 || timeStr.length() > 4) {
                    return null;
                }

                int timeValue = Integer.parseInt(timeStr);

                // Pad to 4 digits if needed (500 -> 0500)
                if (timeStr.length() == 3) {
                    timeStr = "0" + timeStr;
                }

                int hour = Integer.parseInt(timeStr.substring(0, 2));
                int minute = Integer.parseInt(timeStr.substring(2, 4));

                return new int[]{hour, minute};
            } catch (NumberFormatException | StringIndexOutOfBoundsException e) {
                return null;
            }
        }
    }