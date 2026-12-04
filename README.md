# McSettings

A configurable Minecraft player-settings plugin with a chest GUI.

## Build

Requires Java 21 and Maven.

```bash
mvn clean package
```

The plugin JAR is generated in `target/`.

## Commands

- `/settings` — open the player settings menu.

## Initial settings

The first GUI provides configurable toggles for player visibility, private messages, chat, sounds, particles, scoreboard, and action bar. Player preferences are stored per UUID in `plugins/McSettings/players/`.
