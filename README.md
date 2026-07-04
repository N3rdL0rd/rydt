# RYDT — Remember Your Damn Turn

An unofficial Android companion app for [Play Your Damn Turn](https://www.playyourdamnturn.com/) (PYDT). It's a read-only client: no game creation, no save uploads, no turn-playing — just player/turn status and notifications, reusing the same backend the desktop Electron client talks to.

## Features

- Log in by pasting your PYDT client token (same token, same flow as the desktop app).
- See your games: whose turn it is, round number, human player avatars, smack-talk activity.
- Turn/smack-talk notifications delivered two ways:
  - A foreground service holds an AWS IoT MQTT-over-WebSocket connection open to the same per-user topic the desktop client subscribes to, for near-real-time pushes.
  - A `WorkManager` periodic job polls the REST API every ~15 minutes as a fallback if the socket drops.
- Tapping a game opens it on playyourdamnturn.com in your browser.

## Why a hand-rolled MQTT client

AWS's own IoT device SDK for Java (`aws-iot-device-sdk-java-v2` / `aws-crt`) only ships native libraries built for Linux glibc/musl — there's no Android (Bionic) build, so it crashes immediately with `ExceptionInInitializerError: Unable to unpack AWS CRT library`. RYDT instead uses [HiveMQ's pure-Java MQTT client](https://github.com/hivemq/hivemq-mqtt-client) with a hand-signed AWS SigV4 WebSocket URL (see `push/AwsSigV4.kt`) — the same signing scheme `aws-iot-device-sdk-js` uses under the hood, just implemented directly since no off-the-shelf Android library does it for you.

## Building

You need the AWS IoT access key/secret pair the desktop client is built with (baked into official desktop builds at CI time, not present in that repo's source). Copy `local.properties.example` to `local.properties` and fill in:

```
sdk.dir=/path/to/Android/Sdk
IOT_ACCESS_KEY=...
IOT_SECRET_KEY=...
```

Then:

```
./gradlew assembleDebug    # debug build
./gradlew assembleRelease  # release build
```

`local.properties` is gitignored and never committed.

## Project layout

- `data/` — Retrofit API client, models, token storage (encrypted), local read-state tracking.
- `push/` — the foreground MQTT watcher service, SigV4 signer, and the WorkManager sync fallback.
- `notify/` — notification channel setup and builders.
- `ui/` — Compose screens (login, games list) and theme.
