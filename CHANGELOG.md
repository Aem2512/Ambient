# Changelog

## 1.3.3
- Samsung (One UI): Ambient stayed hidden over Always On Display and never left. Phones that don't let it wake the screen now get the Classic Mode window automatically.
- Ambient no longer waits for the screen to come back before leaving.

## 1.3.2
- Nearby Devices is optional: the Setup card on the main page only shows when a permission Ambient needs (Notification Access, Accessibility, Battery) is off.

## 1.3.1
- Rows that only show something (Installed, Latest...) or can't be used right now no longer have an arrow.
- Icons on the Advanced and Updates pages.

## 1.3.0
- Tap the app icon (or photo) to open: it unlocks with your usual method (face, fingerprint or PIN) and opens that notification, the chat, the video and so on. Tapping anywhere else still just dismisses. Advanced > Tap Icon to Open.
- Battery saver: when it is on, Ambient automatically uses a plain black background (no blur, no vignette).
- Fine Tuning has a live preview at the top that follows every slider.
- Settings rows have ColorOS-style coloured icons; the logo card breathes very gently.
- Sliders tick lightly on each step (Advanced > Slider Haptics).

## 1.2.0
- A wide Ambient logo card at the top of Settings, glowing in your accent colour. Pull down and it stretches with a springy ColorOS-style tension while the logo grows. It also moves the settings lower on the screen, easier to reach with one hand.

## 1.1.3
- The red count badge sits on the icon's top-right corner instead of over the icon (on the edge of a round contact photo).

## 1.1.2
- Update notifications: when an automatic check finds a new version you get one notification; tapping it opens the Updates page.
- Automatic Check: every day, 2 days (new default), 5 days or a week, or off.

## 1.1.1
- The icon (or photo) now sits at one fixed spot in every state, so stacked notifications line up exactly; the text hangs below it.
- Messages are at most 2 lines and end with "…" (titles too).

## 1.1.0
- In-app updates: Settings > Updates checks GitHub for a new version, shows what's new, and downloads and installs it inside Ambient (Android asks you to confirm). An update is only installed if it is signed with Ambient's own key.
- Automatic Check: Off, Daily or Weekly. It checks quietly and only shows the result on the Updates page; no notifications.
- Privacy: Ambient now has internet access, used only by the updater to reach GitHub. Notification content still never leaves your phone.

## 1.0.1
- Stacking works with real apps: notifications that arrive while Ambient is showing now stack (before, they were ignored because the screen was on), and every new one from the same app adds to the count (WhatsApp updates one notification per chat).
- New stack animation on the icon already showing: it dips and springs back, the badge pops with the new number, and the photo and text crossfade. Nothing is rebuilt, so no older icons show underneath.
- Stacked messages keep the sender's photo with the app badge, the sender's name and the latest message.
- Unlocking with your fingerprint (or a touch) while Ambient fades to black no longer locks the phone again.

## 1.0.0
First full release: ShortLook-style ambient notifications for Android.
- A layer over the lock screen that wakes the screen for new notifications: app icon or contact photo, title, message and app name, with smooth focus-in blur animations; same-app notifications stack with a red badge.
- Black or Blurred Background (the real lock screen blurred, with an edge vignette); works with Noctis, including its notification wave.
- Face and fingerprint unlock keep working while it shows; tap, raise or unlock to dismiss; returns to sleep after the timeout.
- Follows Android's lock-screen privacy, plus per-app Show Content; no internet access, no notification history.
- Settings in ColorOS 17 style with your system accent colour: icon shape and pack, sizes, Fine Tuning, five test notifications, setup guide, backup and import.

## 0.9.10
- Settings use your phone's accent colour (the system theme colour) for switches, sliders and other coloured parts, and follow it when you change it.

## 0.9.9
- New 100% for Icon Size and Text Size: the icon is 30% bigger and the text 20% bigger than before. Saved sizes are converted, so an icon at 130% / text at 120% now reads 100% / 100%.

## 0.9.8
- New Fine Tuning defaults: blur 25 dp, darkness 60%, vignette edge 70%, width 30%, falloff 1.5, icon to text 20 dp, dismiss on timeout 360 ms, dismiss on touch 240 ms (slider ranges unchanged).
- Advanced: Back Up Settings and Import Backup (a JSON file you choose). Resets now ask for confirmation.
- Three more tests: Stacked Notifications, Stacked Messages, and From Two Apps.
- Fingerprint area: a narrow vertical strip down the middle of the lower screen (when the phone does not publish the sensor position).

## 0.9.7
- Tap, raise, fingerprint and face unlock now dismiss quickly (230 ms by default, Fine Tuning > Dismiss on Touch). The timeout keeps its own duration (Dismiss on Timeout).
- When Ambient goes away into the lock screen, the whole layer fades as one, blur and darkening included, in sync with the chosen duration.

## 0.9.6
- Going back to sleep no longer flashes the lock screen: Ambient's layer stays solid black until the screen is really off (ColorOS animates the screen off), then goes away, so it fades straight into AOD again.

## 0.9.5
- Touching the fingerprint area no longer starts the face scan: the finger scan goes through. (Ambient uses the system's sensor position when it publishes one, otherwise the usual lower-middle spot.)
- New Unlock choice (setup guide and Advanced): Face and Fingerprint, or Fingerprint Only. Defaults to Fingerprint Only when a fingerprint is enrolled, since ColorOS face unlock is not visible to apps.
- Debug log notes where a tap landed, to fine-tune the fingerprint area.

## 0.9.4
- Fine Tuning shows which blur sliders are in use: with Noctis as the wallpaper the Behind Noctis ones apply, not Blurred Background.
- Debug log: the "shown" line now records the blur and darkness actually used.

## 0.9.3
- Smoother Blurred Background: the blur is set once instead of being changed every few frames (each change re-laid-out the whole layer). A black cover fades in its place, and on the way out the system fades the whole layer into the lock screen.
- Face unlock: tapping Ambient or raising the phone now asks ColorOS to unlock, which starts the face scan (the PIN pad appears if your face is not recognised). Advanced > Face Unlock on Tap or Raise turns this off.

## 0.9.2
- A red warning at the top of Settings when something Ambient needs is off (Notification Access, Accessibility, Battery), e.g. after Phone Manager switches Accessibility off. Tap it to open the setup guide; the × hides it until a different permission goes missing.
- Send Test Notification is back to how it was (locks the phone, then shows the test).

## 0.9.1
- New setup guide on first launch: every permission with what it is for, plus how to keep ColorOS (Phone Manager, battery, auto launch) from blocking Ambient.
- Advanced: Show Setup Guide and Reset App Settings (tap twice).
- Send Test Notification locks the phone first and shows the test once the screen is off, like a real notification. If the phone refuses to lock itself, the row says "Press the power button".

## 0.9.0
- The ambient screen is now a layer over the lock screen instead of a window that hides it, like ShortLook on iOS. Face and fingerprint unlock keep running underneath: when they recognise you, Ambient fades away and you are unlocked.
- Blurred Background now blurs the real lock screen behind it (clock, wallpaper, Noctis).
- Power button while it shows: it closes at once.
- Advanced > Classic Mode switches back to the old full-screen window if your phone has trouble with the layer.
- The Noctis wave also works with the layer (needs Noctis 1.2.9).

## 0.8.0
- New Advanced > Fine Tuning page: sliders for blur strength and darkness, vignette edge darkness, width and falloff, the blur and dim behind Noctis, icon-to-text spacing, and appear / dismiss durations. Includes test buttons and Reset to Defaults.
- Vignette starts darker at the screen edge (60% instead of 48%).

## 0.7.4
- Blurred Background with Noctis as the live wallpaper: only a light blur and a light dim, so the Noctis dots and its notification wave stay visible behind the icon (the full blur wiped the fine dots out to black). Other wallpapers keep the ShortLook-matched blur.

## 0.7.3
- Blurred Background: lighter blur (30 dp instead of 48) and slightly less darkening (82% instead of 88%), closer to ShortLook on the phone. Vignette unchanged.

## 0.7.2
- Icon Shape: icons no longer get a white background. Ambient now reads each app's real layered icon (the system's copy can come pre-cut to its own shape with transparent corners). Icons that are already shaped are enlarged to fill the chosen shape; only loose logos without any tile get a white plate.

## 0.7.1
- Blurred Background now matches ShortLook, measured from a ShortLook screenshot over a pure white wallpaper: the blur is darkened by 88% (white shows as grey 31/255), and the edge vignette halves the brightness at the edges, easing back over 12.5% of the screen width, with darker corners where the edges meet.

## 0.7.0
- Follows Android's lock-screen privacy: when the system would hide a notification's content on the lock screen (hide sensitive content, notifications off on the lock screen, or an app's own lock-screen setting), Ambient shows only the app icon, its name and "Notification". No sender, photo or text.
- Show Content: apps whose content Android hides are marked "Hidden by Android" and can't be switched on in Ambient.
- Icon Shape page: a small outline of each shape next to its name (dashed for Original, which varies by app).
- Debug log: no sender names or device names any more, only app names and events. Kept small and erased as soon as Debug Logging is turned off. Ambient keeps no notification history.

## 0.6.1
- Blurred Background: when the screen goes back to sleep, the blurred wallpaper now dims smoothly to black together with the icon and text before the screen turns off (no more sudden cut).

## 0.6.0
- New Icon Shape setting: Squircle (default), Circle, Rounded Square or Original. Every icon gets the same shape; icons without a full-square design (older apps, some icon packs) sit on a white plate in that shape, so all icons look consistent.

## 0.5.2
- Blurred Background: a short, soft black vignette at the screen edges, following the display's rounded corners, so the blurred wallpaper melts into the phone's black bezel.

## 0.5.1
- Timeout now moves in half-second steps (2, 2.5, 3 ... 10 s).
- Smaller gap between the icon and the text under it.

## 0.5.0
- Works with Noctis: with Blurred Background on and Noctis as your live wallpaper, the moment a notification wakes the screen one slow, bright ring spreads out from the app icon. Needs Noctis 1.2.8. Other wallpapers simply ignore it.

## 0.4.0
- Blurred Background fixed: the wallpaper is now drawn behind the ambient screen and blurred by the system. If the system's blur is off (battery saver, reduced effects), a soft glow in your wallpaper's own colours is used instead.
- Size is now two sliders: Icon Size and Text Size. The icon and contact photo are bigger by default, the title a bit smaller.
- New Send Test Message: a message from a contact with a photo and the chat app's icon as a badge.

## 0.3.0
- Settings rebuilt with ColorOS 17 components (COUI17 community library): large collapsing title with frosted glass, group cards, ColorOS switches and sliders, page slide transitions, light and dark mode following the system.
- Uses ColorOS's own native bar materials on ColorOS devices.

## 0.2.0
- Show Content now has its own page: a master switch, an All Apps switch, and (with All Apps off) a searchable list to pick which apps show their message text. Every app starts on.
- New Size slider (70 to 140%) that scales the icon, photo, badge and text on the ambient screen.

## 0.1.0
- First build: wakes the screen for new notifications with a pure black (or blurred) ambient screen.
- App icon or contact photo, title, message and app name; same-app notifications stack with a red count badge.
- Focus-in blur animation; tap, raise or timeout to dismiss; optional return to sleep.
- All settings: Enabled, Contact Photos, Blurred Background, Show Content, Timeout, Dismiss on Raise, Return to Sleep, Show with Smartwatch Connected, Icon Pack, Send Test Notification; Advanced: Hide Icon and Profile Picture, Debug Logging.
