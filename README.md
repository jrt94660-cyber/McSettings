# McSettings

A configurable Minecraft player-settings plugin with a chest GUI.

## Compatibility

- Designed for Paper-based servers from Minecraft 1.21.x through 26.3.
- Compiled to Java 21 bytecode for broad runtime compatibility.
- The build pipeline checks compilation with both Java 21 and Java 25.
- Uses the Paper/Bukkit API baseline from 1.21.4 and avoids newer-version-only API calls.

The workflow verifies compilation, not live runtime behavior on every Minecraft release. Test the JAR on your exact server build before deploying it to production.

## Build

Requires Java 21 or newer and Maven.

```bash
mvn clean package
```

The plugin JAR is generated in `target/`.

## Commands

- `/settings` — open the player settings menu.

## Settings

The chest GUI currently provides configurable toggles for player visibility, private messages, TPA requests, TPAHere requests, TPA auto-accept preference, sounds, particles, and night vision. Player preferences are stored per UUID in `plugins/McSettings/players/`.

TPA-related entries are preference storage/API hooks; they require integration with the teleport-request plugin to enforce the behavior.
