# Korean Lock-Screen Words — Android project (v1.5 daily vocabulary status upgrade)

This Android Studio project packages the supplied Korean vocabulary app in an offline WebView and adds native Android features.

## Open and build
1. Install Android Studio and the Android SDK Platform 35.
2. Extract this folder.
3. In Android Studio choose **Open** and select the `KoreanWordsAndroid` folder.
4. Allow Gradle sync to finish. The app uses AndroidX Core (`androidx.core:core-ktx:1.15.0`).
5. Choose **Build → Build Bundle(s) / APK(s) → Build APK(s)**.
6. Android Studio will show the APK location (normally `app/build/outputs/apk/debug/app-debug.apk`). Transfer it to your phone and install it. Android may ask you to allow installation from that source.

## New Android features

### Live lock-screen vocabulary wallpaper (v1.2)
- Open **Settings → Android features → Lock-screen word overlay**.
- Choose **Use current** to capture the wallpaper currently set on the phone, or **Choose photo** to select a different background.
- Tap **Preview & apply**. Android opens its live-wallpaper preview; select **Lock screen** if your phone offers that destination.
- The service draws the Korean word, approximate romanization and English meaning over the selected background. It deliberately leaves the date and clock to Android, avoiding a duplicate clock.
- A new word is selected when the screen wakes from sleep. The home-screen widget remains separate and can be placed on the home screen as before.
- If you want to change the background later, repeat the current-wallpaper or choose-photo step and apply again.

**Device compatibility:** Android and phone manufacturers control whether a live wallpaper can be assigned to the lock screen. Some phones offer Home screen and Lock screen choices; others may offer Home screen only or may restrict live wallpapers on the lock screen. If the Lock screen destination is not offered, the app cannot force it. The app does not replace Android's secure lock screen or bypass its PIN/biometric protection.

### Home-screen vocabulary widget
- Long-press an empty area of the Android home screen.
- Open **Widgets**, find **Korean Word of the Moment**, then drag it onto the home screen.
- It displays a Korean word, English meaning, day and category.
- Android refreshes it approximately every 30 minutes; tap the refresh symbol OR the Korean word itself to change it immediately. Tap the rest of the widget to open the app.

### Daily word notification
- Open the app and go to **Settings → Android features → Set time**.
- Choose the time and allow notifications when Android asks.
- One daily vocabulary notification is scheduled at that time. Android may deliver an inexact alarm a little later to preserve battery.
- Use **Turn off** to cancel the reminder. The schedule is restored after a device restart.

## Included
- Original HTML, CSS, JavaScript and Korean vocabulary content (2,662 entries), bundled locally for offline use.
- Persistent browser storage for saved words and progress.
- Native daily screen history: each distinct word displayed by the widget or lock-screen wallpaper is saved by date (up to 90 days). Open **Progress → Daily vocabulary calendar** to browse dates, move between months, and revisit the exact words shown on a selected date. Repeated appearances of the same word on one date count once.
- Image picker support for custom wallpaper.
- Full-screen in-app vocabulary/clock screen.
- Native Android home-screen widget and daily notification.

## Important limitation
The live wallpaper is a supported visual background, not a replacement for Android's secure lock screen. Lock-screen live wallpaper support depends on the phone manufacturer and Android version. The separate vocabulary widget is a home-screen widget.

## v1.5 additions
- In the daily vocabulary calendar, each displayed word can be marked **Learned**, **Difficult**, or **Forgot**.
- Statuses are saved locally by vocabulary entry and remain available when revisiting dates.
- The selected date shows counts for each status; a status can be changed or cleared at any time.
- These screen-exposure statuses are separate from the spaced-repetition review ratings.

## v1.4 additions
- Added a monthly calendar in Progress with previous/next month navigation.
- Days with recorded screen words are highlighted and show their unique-word count.
- Selecting a date displays the Korean words and English meanings shown that day.
- Calendar browsing is limited to the native 90-day on-device history window.

## v1.3 additions
- Tap the Hangul word on the home-screen widget to advance to another word; the refresh icon remains available.
- The app records unique words displayed on the home-screen widget and lock-screen wallpaper, grouped by local date.
- The Progress tab includes a date-selectable calendar. The native history retains up to 90 date buckets on-device.
- The display log records words shown; it does not automatically mark them as mastered. Existing study/review ratings remain separate.

## Package details
- Application ID: `com.abhinav.koreanwords`
- Minimum Android version: Android 6.0 (API 23)
- Target SDK: 35
- Version: 1.5 (source project; not yet compiled into an APK)
