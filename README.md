# أذكار السامي (Azkari)

An Arabic Android app for daily dhikr: prayer times, a pinned prayer countdown,
a tasbih counter, morning and evening adhkar, the Hisn al-Muslim chapters, and
a 604-page mushaf.

> **Data files are not in this repository.** The app ships with its own `assets/` data
> (Quran text, the Hisn al-Muslim library, the Amiri typeface). They are left out here for
> licensing reasons; see [Bundled data](#bundled-data) below for sources and what each file is.

Package `com.moaz.azkar`. minSdk 24, targetSdk 33. Plain Java against the
Android framework, no Gradle, no third-party libraries.

## Features

- Prayer times for the selected city, with a pinned notification counting down
  to the next prayer, showing the Hijri date and the time.
- Dhikr and salawat reminders every 30 minutes by default, adjustable, with a
  counter for each item.
- Tasbih counter that keeps its count.
- Adhkar: morning and evening sets, then the full Hisn al-Muslim chapters, with
  search over the whole library.
- Quran: mushaf pages, swipe between pages, jump to a surah.
- Dark mode.

## Build

Needs JDK 11+ and an Android SDK with build-tools 33.0.2 and platform android-33.

```
export ANDROID_SDK_ROOT=$HOME/android/sdk
bash build.sh
```

The APK lands at `out/azkari.apk`.

The release keystore is not in this repository. To sign your own build, create a
key and export it before running the script:

```
keytool -genkeypair -keystore my.keystore -alias azkar -keyalg RSA -keysize 2048 -validity 10000
export KEYSTORE=$PWD/my.keystore KEY_ALIAS=azkar KS_PASS=your-store-password
bash build.sh
```

Without those variables the script stops after producing an unsigned APK.

## Source layout

```
AndroidManifest.xml
src/com/moaz/azkar/
  MainActivity.java   UI, adhkar library, mushaf pages, tasbih
  Data.java           adhkar data holders and the city list
  Prayer.java         prayer time calculation
  Notifier.java       notifications, including the pinned countdown
  PinService.java     foreground service that keeps the countdown live
  AlarmReceiver.java  periodic dhikr reminder alarms
  BootReceiver.java   re-arms alarms after a reboot
res/                  layouts, styles, notification icon, launcher icons
assets/               app data files, see assets/README.txt
```

## Bundled data

The app reads four files from `assets/`. They are not part of this repository:

| File | What it is | Source |
| --- | --- | --- |
| `quran.txt` | Quran text, Uthmani script | Tanzil Quran Text via api.alquran.cloud (`quran-uthmani`) |
| `pages.txt` | The same text arranged in 604 mushaf pages | derived from the above |
| `hisn.json` | Hisn al-Muslim chapters and repetitions | github.com/rn0x/Adhkar-json |
| `Amiri.ttf` | Arabic typeface | Amiri by Khaled Hosny, SIL Open Font License 1.1 |

Licensing of that data is not settled, which is why it stays out of the
repository. In particular:

- Tanzil Quran text is licensed Creative Commons Attribution 3.0 and may be
  copied and distributed verbatim, without changes, provided the source is
  credited and a link to tanzil.net is included. See
  https://tanzil.net/docs/text_license
- `github.com/rn0x/Adhkar-json` publishes no licence, and the underlying book
  (Hisn al-Muslim by Sa'id ibn Ali ibn Wahf al-Qahtani) is a copyrighted work.
- The Amiri font is redistributable under the SIL Open Font License 1.1 as long
  as its licence text travels with it.

## Notes

- On Xiaomi/MIUI phones the reminder alarms need Autostart enabled and the
  battery saver set to unrestricted, or the system will kill them.
- No licence file is included here. Add one if you want others to reuse the code.
