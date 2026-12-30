# 一目 hitome — Glance

Today's events, the next dose, the weather, pinned notes and what is unread, on the lock screen of
a Mudita Kompakt, so the day can be seen without unlocking the phone. Each line is handed over by
the app it belongs to, and each has its own switch.

*Hitome* is 一目 — one look, a glance.

Dark mode, a switch in Settings, reaches the lock-screen panel too; the panel also follows the
phone's dark setting and Home's dark switch.

| | |
|---|---|
| ![Glance: what the lock screen shows](../screenshots/1-app.png) | ![Sound, and the flashlight](../screenshots/2-more.png) |
| ![Preview](../screenshots/3-preview.png) | ![About: Privacy](../screenshots/4-about.png) |

## What it shows

A panel under the clock and date, in the lock screen's own dotted rules, in this order until you
change it:

- **The emergency card**, from Field Kit, once its "Show on the lock screen" is on: the
  fields left ticked on the card, allergies and conditions in bold.
- **Today**, from [Datebook](https://github.com/wanderwildwood/koyomi): all-day events first,
  then what is still to come, with times. When there is not room for them all, it shows the
  first and how many more. Once today's are over, Datebook can name the next event, with its
  day, if that is switched on in its settings. Without Datebook, turn on **Today's events** in Glance and it reads
  today itself: from Mudita's own Calendar, and from the phone's other calendars if you allow
  calendar access.
- **The next dose**, from [Medicine](https://github.com/wanderwildwood/fukuyaku), once
  "Next dose on the lock screen" is on in its settings: a dose that rang and is not marked yet,
  in bold, then the next one due.
- **The weather**, from [Sky](https://github.com/wanderwildwood/soramoyo): the temperature
  now, the day's high and low, and a line when rain or snow is likely soon.
- **Pinned notes**, from [Memo](https://github.com/wanderwildwood/oboegaki): each by its title,
  and a list with how much of it is left, "Groceries · 3 to do".
- **Today's tickets**, from [Wallet](https://github.com/wanderwildwood/satsuire): the names of
  the cards good for today, a boarding pass on the day of the flight. Never the barcode.
- **What is playing**, from [Music Box](https://github.com/wanderwildwood/jimeikin) and
  [Audio Reader](https://github.com/wanderwildwood/mimidoku): the song and who sings it, or the
  book and its chapter (or the time left in a book with no chapters), and whether it is paused.
  Nothing once playback stops, and nothing while that app's own lock-screen controls are on,
  since they already say it. Music Box K, the store edition, answers in the same place; when both
  are installed, the one that is playing is shown.
- **The bitcoin price**, from [Bitcoin](https://github.com/wanderwildwood/zeni), off until
  switched on in both Bitcoin's App Settings and Glance: the price and how it moved in a day.
  Never a balance.
- **Unread**, from [Messaging](https://github.com/wanderwildwood/kotozute) and
  [Mailbox](https://github.com/wanderwildwood/tayori): "2 messages · 1 email", and nothing when
  nothing is unread.
- **Other apps**, if you want them: the name of each app you choose and how many notifications
  it has waiting - "Signal 2 · Clock 1" - on up to two lines. What they say stays off the lock
  screen unless you turn on **Show what they say**; then each app gets a line with its newest
  notification, "Signal 2  Mom: see you at five", except where Android itself would hide it.
  Messaging and Mailbox then get a line of their words too, under their counts. While
  Messaging is the phone's texting app, the phone's own texting app (Mudita's SMS, Google
  Messages) is not counted here even if chosen: its texts are already on Messaging's line.

Pressing a section, or an app's name, unlocks the phone and opens that app.

Glance knows nothing on its own. Each app hands it its own lines and has its own switch, in its
own settings, to stop. An app that is not installed, has nothing to say, or has its switch off
simply leaves no line. Field Kit, Medicine and Wallet also wait for a switch in Glance, under
**On the lock screen**, then **Apps**, which is there once the app is installed and off until
you turn it on. Other apps are the exception: Glance counts their notifications itself, and only
for the apps you switch on in the same list.

## While the phone sleeps, on KompaktOS

KompaktOS 1.4 or later can keep an app's picture on the screen while the phone sleeps, and Glance
can be that app: the date and time on one line, and under them the same lines as on the lock
screen, in your order and with your switches. The time is redrawn each minute. Other apps'
notifications are not part of it, and what there is no room for is counted at the foot. Memo's
pinned notes grow into the room that is left, with more of their open items.

Press **Sleep screen** in Glance's settings, turn on **Dynamic**, and choose Glance as the
**Screen**. It is a still picture, so pressing it does nothing: wake the phone, and the panel on
the lock screen opens the apps as always. The row is not there on MuditaOS, which has no such
screen.

## Where it sits

It measures where the lock screen's own items end - the date, the charging line, Mudita's music
player - and starts below the lowest, each time the screen wakes. It stops above the strip Music
Box and Audio Reader draw near the foot of the screen, and above the padlock.

The parts are drawn in the order they are listed under **Order** in Glance, which is the order
above until you change it with the up and down arrows beside each part. Unread and other apps'
counts move as one. When there is
not room for all of it, the parts nearest the top are kept, and today's events give up lines
before anything else.

It works with Mudita's own launcher, with inkOS, and with Katapult. When Katapult draws its own
lock-screen widgets, Glance fits around them, above or below, wherever it fits whole. If it fits
nowhere, it does not show; dragging Katapult's notifications lower makes room.

## Turning it on

1. The phone needs a screen lock, even just **Swipe**. With the lock set to None there is no lock
   screen to draw on.
2. Open Glance and press **The panel is off**: it opens Android's Accessibility settings. Turn on
   **Glance on the lock screen**.
   Installed from a file on Android 13 or later, Android may refuse that switch (and notification
   access) at first: open App info, tap ⋮, then **Allow restricted settings**, and try again.
   Glance says so, with an App info button, when the switch came back off.

3. **Preview** shows what the lock screen would show now, so each switch can be tried without
   locking the phone.
   **Text size** draws the panel at Normal, Large or Larger: the words, headings and rules grow
   together, and the panel still stops above the music strip and the padlock.
   On KompaktOS this and the dark switch are not shown: the phone sets both.
4. For other apps: open **Apps** and switch on the ones to count. Glance then asks for
   notification access (or shows a **Notification access** row until it has it). Nothing is
   counted until you switch on at least one.

**Ring for calls only**, under **Sound**, lets calls and alarms ring and brings every other
notification in silent; they still show on the lock screen and on the panel. It is a Do Not
Disturb rule of Glance's own, listed with the phone's other Do Not Disturb rules, and it leaves
the phone's own Do Not Disturb settings alone. It needs notification access. Turning on the
phone's own Do Not Disturb and off again also turns this off; press it again to bring it back.

**Quiet hours**, under **Sound**, is Do Not Disturb on a schedule, for sleeping: from the start
to the end on the days you choose, alarms ring, media plays when you play it, and every other call
and notification comes in silent (notifications still show). With **Let repeat callers ring** on,
which it is unless you turn it off, a second call from the same number within 15 minutes rings,
as Android's own Do Not Disturb defines a repeat caller. The phone's notification light stays dark;
on KompaktOS, where apps use it, **Light during quiet hours** lets it blink. An end at or before the start is the next
morning, and a night belongs to the day it starts. It is a second Do Not Disturb rule of Glance's
own, turned on and off by an alarm at each start and end. Turning the phone's own Do Not Disturb
off during quiet hours ends that night's; the next night's comes as usual. It needs notification
access.

**Power pressed twice**, under **Flashlight**, turns the flashlight on or off with two quick presses of the
power key, locked or not. The Kompakt has Android's own double press switched off, and no app can
hear the power key, so Glance watches the screen go on and off instead: two changes within about
half a second are two presses. It is the white light, the camera's flashlight: Mudita's warm light
answers only Mudita's own apps, and Mudita's control panel does not show this one as on. So while
it is on, the panel says **Flashlight on** at the top; press it to turn the flashlight off. (KompaktOS has its own
gestures for the warm light.) It is off until you turn it on, and works while Glance is on in Accessibility. With fingerprint unlock on, press with a
finger that is not enrolled: the power key reads fingerprints, and an enrolled one unlocks the
phone.

An overlay above the lock screen is a window only an accessibility service is allowed to add,
which is why it needs that switch. Counting notifications needs notification access, which
Android grants to all of them; Glance counts only the ones you chose. See [PRIVACY.md](../PRIVACY.md) for what it reads.

## On a Mudita Kompakt

DuraSpeed, a MediaTek service on the Kompakt, closes installed apps a few minutes after the
screen goes dark and keeps them closed until they are opened again. For Glance that means the
counts on the lock screen can stop changing. Mudita's own apps are on its allow list; this one
has to be added, once.

Kompakt's Settings has no way in to DuraSpeed: no menu entry, and no search box to look for it
in. Its own screen will not open for another app either, but its App info page will, and Glance
has a row that goes there: **Open DuraSpeed**, at the foot of Glance's settings on a Kompakt.

Then, on the phone:

1. Tap **Open** on DuraSpeed's App info page.
2. Switch **Glance** on in the list. **On means allowed** to run in the background, which is
   easy to read the wrong way round. Switching DuraSpeed off at the top works too, for every app.

## Getting it, and keeping it

Download <https://github.com/wanderwildwood/hitome/releases/latest/download/hitome.apk> and
sideload it. That address always points at the newest release, with a `.sha256` beside it.

For updates, add this repository to [Obtainium](https://github.com/ImranR98/Obtainium):

    https://github.com/wanderwildwood/hitome

Questions, ideas, or just saying hello: the wander the dev Discord, <https://discord.gg/UMW8yJg7dQ>

## Building

```
./gradlew assembleRelease
```

A release is signed by a keystore in `signing/`, which is not in this repository. Without it the
release APK builds **unsigned** and will not install anywhere; there is no fallback key.

## For other apps

Any app can take part: a read-only provider at `<package>.glance/lines` with the columns
`heading`, `lead`, `text` and `bold`, answering only `com.wanderwildwood.hitome`. The file the
apps share is `glance/GlanceProvider.kt` in any of them. Glance finds such an app by itself,
among the apps with a launcher icon, when the provider is the app's own. An app it finds this
way is listed in Glance under its own name and stays off the lock screen until it is switched on
there.

## On the home screen

Glance can hand the panel's lines to Home, to draw on its home screen under the apps: the
same apps, in the order and with the switches chosen here, and for each one whether it shows and
why (on, off in the app, off in Glance, not installed, needs an update, did not answer). Other
apps' notifications are never part of it. It answers only Home, checked by its package name
and the certificate its releases are signed with; any other app that asks gets nothing.

## Credit

The way the panel is drawn above the lock screen, and when it is taken down, follows
[Katapult](https://github.com/gezimos/Katapult) by gezimos, GPL 3.0. Built on
[MMD](https://github.com/mudita/MMD), Mudita's E Ink component library. Icons are
[Material Symbols](https://fonts.google.com/icons), Apache License 2.0. The picture reaches
KompaktOS's sleep screen through [SleepKit](https://github.com/gezimos/SleepKit) by gezimos, MIT License.

## License

**GNU General Public License, version 3 only.** See [LICENSE](../LICENSE).

Copyright © wander wildwood.
