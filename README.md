# McSettings

A configurable Minecraft player-settings plugin with a Java native dialog and chest-GUI fallback.

## Interface behavior

- Java players use the native Minecraft dialog on Paper builds that provide the Dialog API (Paper 1.21.7+).
- Bedrock players detected through Floodgate or the Geyser client brand keep the chest GUI.
- Java players on older Paper builds without the Dialog API automatically fall back to the chest GUI.
- Both interfaces use the same UUID-based saved preferences.

## Compatibility

- Designed for Paper-based servers from Minecraft 1.21.x through 26.3, subject to testing on the exact server build.
- Compiled to Java 21 bytecode for broad runtime compatibility.
- The build pipeline checks compilation with both Java 21 and Java 25.
- Uses Paper API 1.21.8 for the native Dialog API. The dialog implementation is isolated in its own class and loaded reflectively so older servers can use the chest GUI fallback.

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

The settings menu provides configurable toggles for player visibility, private messages, TPA requests, TPAHere requests, TPA auto-accept preference, sounds, particles, and night vision. Player preferences are stored per UUID in `plugins/McSettings/players/`.

TPA-related entries are preference storage/API hooks; they require integration with the teleport-request plugin to enforce the behavior.
