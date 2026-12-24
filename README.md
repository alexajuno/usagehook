# usagehook

A small Android app that posts which apps you opened, and when, to an address you choose. Your phone already keeps this record for Digital Wellbeing. usagehook sends it to your own server, script or automation, so you can count your hours your own way.

- **One address, nothing else.** There is no account, no server of ours, no analytics. It talks only to the address you set.
- **Names and times only.** It never reads what is on the screen, in a notification or in a window's title.
- **Nothing gets lost while your server is down.** A send that fails is made up by the next one, for as long as Android keeps the record. Android promises a few days, and the phone it was tried on keeps ten.
- **Tiny.** Plain Java, no libraries, under 40 KB.

<img src="docs/status.png" width="260" alt="The app after a send"> <img src="docs/settings.png" width="260" alt="Its settings: address, secret, name of the phone, how often, only on Wi-Fi">

It runs on Android 10 or newer. It has been tried on one phone so far, a Samsung with Android 17.

## Install

1. Download the APK from [Releases](https://github.com/alexajuno/usagehook/releases) and open it on the phone, or run `adb install usagehook-0.1.0.apk`.
2. Open usagehook, press **Set the address**, and save.
3. Press **Allow usage access** and switch usagehook on in the list. If Android calls it a restricted setting, open the app's info page, press the three dots, then **Allow restricted settings**, and try again.
4. Press **Send now**. The first send holds everything Android still has and can be 1 to 2 MB.

Some phones put quiet apps to sleep. Set usagehook's battery use to **Unrestricted** on its app info page. On a Samsung that is enough: it then no longer shows up under **Never auto sleeping apps**, because it is exempt already.

### Or set it up with adb

```bash
app=io.github.alexajuno.usagehook
adb shell appops set $app GET_USAGE_STATS allow
adb shell dumpsys deviceidle whitelist +$app
adb shell am broadcast --include-stopped-packages -n $app/.Setup \
  --es address https://your-server.example/usage --es secret s3cret --ei minutes 60
adb shell cmd jobscheduler run -f $app 1
```

`am broadcast` prints `saved`, or what is wrong. The last line sends right away.

| Extra | What it is | At first |
|---|---|---|
| `--es address` | where to post, `https://` or `http://` | none, and nothing is sent |
| `--es secret` | sent as `Authorization: Bearer <secret>` | none |
| `--es device` | the phone's name in what it sends | its model |
| `--ei minutes` | how often to send, 15 or more | 60 |
| `--ez wifi_only` | send only on Wi-Fi, or another network that is not metered | false |

An extra you leave out stays as it was. Only adb and the system can send this broadcast, not other apps.

## What it sends

A `POST` with `Content-Type: application/json`:

```json
{
  "device": "Pixel 9",
  "sent": 1798113600000,
  "events": [
    {"time": 1798113001250, "type": "SCREEN_INTERACTIVE", "app": "android"},
    {"time": 1798113004120, "type": "ACTIVITY_RESUMED", "app": "com.android.chrome"},
    {"time": 1798113127480, "type": "ACTIVITY_PAUSED", "app": "com.android.chrome"}
  ]
}
```

Times are milliseconds since 1970. The events are in the order Android gives them, and `events` is empty when nothing happened. The types are Android's own, from [UsageEvents.Event](https://developer.android.com/reference/android/app/usage/UsageEvents.Event):

| Type | Meaning |
|---|---|
| `ACTIVITY_RESUMED`, `ACTIVITY_PAUSED` | a screen of the app came to the front, or left it |
| `USER_INTERACTION` | the user did something in the app |
| `SCREEN_INTERACTIVE`, `SCREEN_NON_INTERACTIVE` | the screen went on, or off |
| `KEYGUARD_HIDDEN`, `KEYGUARD_SHOWN` | the phone was unlocked, or locked |
| `DEVICE_STARTUP`, `DEVICE_SHUTDOWN` | the phone started, or was switched off |

## What to answer

Any `2xx` means you have the events, and the next send goes on after the last one. Anything else, a redirect included, means you do not, and they come again with the next send.

Two things to know when you write a receiver:

- **An event can come twice**, when your answer did not reach the phone. Drop a repeat by its device, time, type and app.
- **You can ask for older events.** Answer with `{"since": 1798113000000}` and the next send starts there. This helps when you count an app's time only once it closes, or when you lost your data. Answer `{"since": 0}` for everything the phone has.

## Try it

[examples/receiver.py](examples/receiver.py) keeps the events in a file, and [examples/hours.py](examples/hours.py) turns them into hours per app and day. Both need only Python 3.

```bash
SECRET=s3cret python3 examples/receiver.py 0.0.0.0 8080
python3 examples/hours.py
```

```
Pixel 9, 2026-12-24
  1h 12m  com.android.chrome
  0h 48m  com.google.android.youtube
```

With the phone on the same network, the address is `http://<your computer>:8080`. http is not encrypted, so for anything beyond a try, put it behind https. [Tailscale](https://tailscale.com) does that with no open port: `tailscale serve --bg 8080` gives an https address only your own devices can reach.

## Build

It needs a JDK, 17 or newer, `zip`, and the Android SDK's `build-tools;37.0.0` and `platforms;android-37.0`.

```bash
./build.sh
```

The APK is signed with your debug key. To sign with another, set `USAGEHOOK_KEY` to its keystore and `USAGEHOOK_KEY_PASS` to its password.

## Licence

[MIT](LICENSE)
