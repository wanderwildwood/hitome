<img src="screenshots/icon-512.png" width="96" alt="">

# Glance

Today's events, the next dose, the weather, pinned notes and what is unread, on the lock screen, so you can see the day without unlocking the phone. For the [Mudita Kompakt](https://mudita.com/products/kompakt/).

| | | | |
|---|---|---|---|
| ![What the lock screen shows](screenshots/1-app.png) | ![Sound and the flashlight](screenshots/2-more.png) | ![Preview](screenshots/3-preview.png) | ![About](screenshots/4-about.png) |

## Features

- **Your day:** events, the next dose, weather, pinned notes, tickets and unread counts from the apps that hand them over.
- **Your order:** each part has its own switch, and you choose what comes first.
- **Other apps:** count the notifications of apps you choose, and show their words only if you want.
- **Sound:** ring for calls only, or set quiet hours for sleeping.
- **Flashlight:** turn it on with two presses of the power key, if you switch that on.
- **Sleep screen:** on KompaktOS 1.4 or later, keep the time and your lines on screen while the phone sleeps.

Everything it does, in detail: [the guide](docs/GUIDE.md).

## Good to know

- The phone needs a screen lock, even Swipe, and Glance needs its switch in Accessibility settings.
- Anyone holding the phone can read what is on the lock screen.
- On MuditaOS, allow Glance in DuraSpeed, or the counts can stop changing. The guide shows how.

## Install

Download [hitome.apk](https://github.com/wanderwildwood/hitome/releases/latest/download/hitome.apk) and open it on the phone. For updates, use [InkWell](https://github.com/kongeskog/inkwell) or [Obtainium](https://github.com/ImranR98/Obtainium).

## Privacy

The app has no internet permission and sends nothing anywhere. Calendar and notification access are used only for the features you turn on. The full list is in the [privacy policy](PRIVACY.md).

## Building

```
./gradlew assembleRelease
```

Without a signing key of your own in `signing/`, the APK comes out unsigned.

## Credits and license

The way the panel is drawn above the lock screen follows [Katapult](https://github.com/gezimos/Katapult) by gezimos (GPL 3.0). The sleep screen uses [SleepKit](https://github.com/gezimos/SleepKit) by gezimos (MIT). Interface with Mudita's [MMD](https://github.com/mudita/MMD), icons from [Material Symbols](https://fonts.google.com/icons) (Apache 2.0).

[GPL-3.0-only](LICENSE). Questions and ideas: [Discord](https://discord.gg/UMW8yJg7dQ).
