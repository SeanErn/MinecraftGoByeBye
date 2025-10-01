# Minecraft Go Bye Bye

Inspired by:
https://www.youtube.com/watch?v=dRv28cAEOVk

## Why?

Tired of that two week minecraft phase? Well you can prolong it! Minecraft Go Bye Bye or MCGBB is a schedule manager
that allows the user to set when people are allowed to join the server. This can greatly increase the longevity of your
server by keeping the excitement fresh!

## A Warning

I may be a Java developer, but I am most definitely not a fabric developer. This entire project was vibe-coded using
Claude 4.5 sonnet. Use at your own risk! Should be fine though :)
## Features

- **Scheduled Access Control**: Set specific time windows for each day of the week when non-operators can join
- **Automatic Kicking**: Players are automatically kicked when the server closes (outside allowed hours)
- **Dynamic MOTD Updates**: Automatically updates the server MOTD with schedule information
- **Operator Bypass**: Server operators (permission level 2+) can always join regardless of schedule
- **Custom Kick Messages**: Players see a friendly "Bye Bye!" message with countdown to next opening
- **In-Game Configuration**: Fully configurable through commands (no need to edit files manually)
- **Enable/Disable Toggle**: Easily disable the mod without removing schedules
- **Server Local Time**: Uses the server's local timezone for all scheduling
- **Configurable MOTD Modes**: Choose what information to display in the server list

## Installation

1. Download and install [Fabric Loader](https://fabricmc.net/use/server/) for Minecraft 1.21.8
2. Download [Fabric API](https://modrinth.com/mod/fabric-api) for 1.21.8
3. Place both Fabric API and MinecraftGoByeBye JAR files in your server's `mods` folder
4. Start the server

## Commands

All commands require operator permission (level 2).

### `/mcgbb enable`
Enables the schedule restrictions.

### `/mcgbb disable`
Disables the schedule restrictions (all players can join).

### `/mcgbb status`
Shows the current status of the mod and whether players can currently join.

### `/mcgbb schedule set <day> <start_time> <end_time>`
Sets the allowed time window for a specific day.

**Parameters:**
- `day`: Full day name (monday, tuesday, etc.) or abbreviation (mon, tue, wed, thu, fri, sat, sun)
- `start_time`: Start time in HHMM format (24-hour, e.g., 0500 for 5:00 AM, 1730 for 5:30 PM)
- `end_time`: End time in HHMM format (24-hour, e.g., 1200 for 12:00 PM, 2300 for 11:00 PM)

**Examples:**
```
/mcgbb schedule set monday 0500 1200
/mcgbb schedule set tue 0830 2000
/mcgbb schedule set fri 0000 2359
```

### `/mcgbb schedule clear <day>`
Removes the schedule for a specific day (server will be closed that day).

**Example:**
```
/mcgbb schedule clear saturday
/mcgbb schedule clear sun
```

### `/mcgbb schedule list`
Displays the current schedule for all days of the week.

### `/mcgbb reload`
Reloads the configuration from the config file.

## MOTD Configuration

The MOTD feature is configured entirely through the config file. Edit `config/mcgbb.json` to customize:

## MOTD Configuration

The MOTD feature is configured entirely through the config file. Edit `config/mcgbb.json` to customize:

**MOTD Settings:**
- `motd_enabled`: Set to `true` to enable dynamic MOTD updates, `false` to disable (default: `false`)
- `motd_separator`: The separator between original MOTD and schedule info (default: `"|"`)
- `motd_mode`: Display mode for the MOTD (default: `"open_status"`)

**Available MOTD modes:**
- `open_status` - Shows "Server Open" when open, "Opens Thursday 03:00" when closed
- `time_until_open` - Shows "Opens in 2h 30m" when closed
- `time_until_close` - Shows "Closes in 5h 15m" when open
- `open_time` - Shows "Opens Thursday 03:00" when closed
- `close_time` - Shows "Closes at 12:00" when open

After editing the config file, use `/mcgbb reload` to apply changes.

## MOTD Examples

If your original MOTD is "Hello there!" the dynamic MOTD will show:

**When server is open (open_status mode):**
```
Hello there! | Server Open
```

**When server is closed (open_status mode):**
```
Hello there! | Opens Thursday 03:00
```

**When server is open (time_until_close mode):**
```
Hello there! | Closes in 5h 15m
```

**When server is closed (time_until_open mode):**
```
Hello there! | Opens in 2h 30m
```

## Configuration File

The mod automatically creates a configuration file at `config/mcgbb.json`.

While you can edit this file manually, it's recommended to use the in-game commands instead. The file will be automatically saved whenever you make changes through commands.

**Example config:**
```json
{
  "enabled": true,
  "motd_enabled": false,
  "motd_separator": "|",
  "motd_mode": "open_status",
  "schedule": {
    "monday": {
      "start_hour": 5,
      "start_minute": 0,
      "end_hour": 12,
      "end_minute": 0
    },
    "tuesday": {
      "start_hour": 8,
      "start_minute": 30,
      "end_hour": 20,
      "end_minute": 0
    },
    "wednesday": null,
    "thursday": null,
    "friday": {
      "start_hour": 0,
      "start_minute": 0,
      "end_hour": 23,
      "end_minute": 59
    },
    "saturday": null,
    "sunday": null
  }
}
```

In this example:
- Monday: Open 5:00 AM - 12:00 PM
- Tuesday: Open 8:30 AM - 8:00 PM
- Wednesday: Closed (null schedule)
- Thursday: Closed
- Friday: Open all day
- Saturday: Closed
- Sunday: Closed

## Kick Message

When players are kicked (either when trying to join or when online during closing time), they see:

```
Bye Bye!
Server reopens in X days, Y hours, Z minutes
at DayName HH:MM
```

## Building from Source

1. Clone the repository
2. Run `./gradlew build` (Linux/Mac) or `gradlew.bat build` (Windows)
3. The compiled JAR will be in `build/libs/`

## Requirements

- Minecraft 1.21.8
- Fabric Loader 0.16.9 or higher
- Fabric API
- Java 21 or higher

## License

MIT License - Feel free to use and modify as needed!

## Support

If you encounter any issues or have suggestions, please open an issue on the GitHub repository.