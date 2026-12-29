# Tether

Tether is an **unofficial fork** of the [KDE Connect Android app](https://invent.kde.org/network/kdeconnect-android). It is not made, endorsed or supported by KDE.

It connects your phone to your computer and works with the regular [KDE Connect desktop app](https://invent.kde.org/network/kdeconnect-kde).

## Installing

1. Download the APK from the [latest release](https://github.com/shyamjames/tether/releases/latest) and open it on your phone. It needs Android 6 or newer.
2. Install [KDE Connect](https://kdeconnect.kde.org/download.html) on your computer.
3. Connect both to the same network and pair them.

Android may ask you to allow installing apps from your browser, and Google Play Protect may offer to scan the app because it hasn't seen it before.

Since version 1.1.0, Tether asks GitHub once a day if there's a new version, and can install it. You can turn this off in the settings.

## What's different from KDE Connect

- **Media control works with Apple Music.** Play, pause, next and previous are sent as media keys, because Apple Music ignores the commands KDE Connect normally sends.
- **It installs next to the official app**, with its own name, icon and app ID (`io.github.shyamjames.connect`). It has to be paired separately.
- **A new design** for every page, with light and dark themes and a redesigned media player.
- **Nicknames and logos** for your devices.
- **Copies one-time codes** (OTPs) from your SMS messages to the clipboard of your computer, if you turn it on.
- **It updates itself** from the releases of this repository, if you want it to.
- **Copying from the computer says what arrived** and from which device. Single words aren't shown, since they could be passwords.

## Reporting problems

Please report problems with Tether in this repository, not to KDE. If a problem also happens in the official app, report it on [KDE's Bugzilla](https://bugs.kde.org).

## Building

You need the Android SDK and a recent JDK.

```
./gradlew assembleDebug
```

## Credits and license

**Almost all of this app is the work of the [KDE Connect](https://kdeconnect.kde.org/) developers and translators.** Tether mostly changes how it looks. The authors are listed in the About page of the app, and their copyright notices are kept in the source files. If you like it, please consider [donating to KDE](https://kde.org/community/donations/).

Tether is a modified version of KDE Connect for Android, changed by Shyam James since December 2026. The [commit history](https://github.com/shyamjames/tether/commits/tether) shows every change.

The font is [Instrument Sans](https://github.com/Instrument/instrument-sans) (SIL Open Font License 1.1). The operating system logos are from [Simple Icons](https://simpleicons.org) (CC0 1.0).

KDE is a registered trademark of KDE e.V. Other names and logos are trademarks of their respective owners, and don't imply any affiliation or endorsement.

Like KDE Connect, it is licensed under the [GNU GPL v2](https://www.gnu.org/licenses/gpl-2.0.html) and [GNU GPL v3](https://www.gnu.org/licenses/gpl-3.0.html). See the [LICENSES](LICENSES) folder.

---

The original KDE Connect README follows.

# KDE Connect - Android app

KDE Connect is a multi-platform app that allows your devices to communicate (eg: your phone and your computer).

## (Some) Features
- **Shared clipboard**: copy and paste between your phone and your computer (or any other device).
- **Notification sync**: Read and reply to your Android notifications from the desktop.
- **Share files and URLs** instantly from one device to another.
- **Multimedia remote control**: Use your phone as a remote for Linux media players.
- **Virtual touchpad**: Use your phone screen as your computer's touchpad and keyboard.

All this without wires, over the already existing Wi-Fi network, and using TLS encryption.

## About this app

This is a native Android port of the KDE Connect Qt app. You will find a more complete readme about KDE Connect [here](https://invent.kde.org/network/kdeconnect-kde/).

## How to install this app

You can install this app from the [Play Store](https://play.google.com/store/apps/details?id=org.kde.kdeconnect_tp) as well as [F-Droid](https://f-droid.org/repository/browse/?fdid=org.kde.kdeconnect_tp). Note you will also need to install the [desktop app](https://invent.kde.org/network/kdeconnect-kde) for it to work.

## Contributing

A lot of useful information, including how to get started working on KDE Connect and how to connect with the current developers, is on our [KDE Community Wiki page](https://community.kde.org/KDEConnect)

For bug reporting, please use [KDE's Bugzilla](https://bugs.kde.org). Please do not use the issue tracker in GitLab since we want to keep everything in one place.

To contribute patches, use [KDE Connect's Gitlab](https://invent.kde.org/network/kdeconnect-android/).
On Gitlab (as well as on our [old Phabricator](https://phabricator.kde.org/tag/kde_connect/)) you can find a task list with stuff to do and links to other relevant resources.
It is a good idea to also subscribe to the [KDE Connect mailing list](https://mail.kde.org/mailman/listinfo/kdeconnect).

Please know that all translations for all KDE apps are handled by the [localization team](https://l10n.kde.org/). If you would like to submit a translation, that should be done by working with the proper team for that language.

## License
[GNU GPL v2](https://www.gnu.org/licenses/gpl-2.0.html) and [GNU GPL v3](https://www.gnu.org/licenses/gpl-3.0.html)

If you are reading this from GitHub, you should know that this is just a mirror of the [KDE Project repo](https://invent.kde.org/network/kdeconnect-android/).
