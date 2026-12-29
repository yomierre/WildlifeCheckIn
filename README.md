# Wildlife Check-In

An Android app for recording wildlife sightings with GPS. It connects to our PHP API and MySQL database on an Ubuntu Linux server through Tailscale.

**You don't need to set up a server or database.** Connect to ours and use the app. Our server must be switched on.

## 1. Connect to our server

1. Open the invite link, sign in (or create a Tailscale account) and accept it:
   https://login.tailscale.com/admin/invite/rk68PAhVoH6XhNmbdEF321
2. Install [Tailscale](https://tailscale.com/download) on your phone or laptop, sign in with the same account and turn it on.
3. Check the connection by opening this in your browser:
   http://100.113.152.62/wildlife_api/test.php

   You should see `Wildlife API is working`.

## 2a. Use an Android phone

1. [Download the APK](https://github.com/yomierre/WildlifeCheckIn/releases/latest) (`app-debug.apk`, under **Assets**).
2. Open it and allow installation from unknown sources.
3. Turn on Location and open the app.

## 2b. Or use a laptop (Android emulator)

1. Install Android Studio.
2. Download this project (**Code > Download ZIP**), unzip it and open the folder.
3. Wait for Gradle sync, create a device in **Device Manager** and click **Run**.

The emulator uses the laptop's Tailscale connection and a simulated location.

## 3. Log in and test

1. Log in with the test account: username `aina`, password `newpass123`.
2. Allow location access.
3. Choose an observation type, enter notes and tap **Submit Check-In**.
4. The new entry appears in **Submissions Feed**, read from our database.

## System overview

| Component | Details |
|---|---|
| Mobile app | Android (Kotlin), in `app/` |
| Linux server | Ubuntu with Apache and PHP |
| Database | MySQL, `wildlife_gps_db` |
| Network | Tailscale, server address `100.113.152.62` |

| API file (in `server/`) | Purpose |
|---|---|
| `login.php` | Sign in and get a token |
| `submit_checkin.php` | Save a check-in (token required) |
| `get_checkins.php` | List check-ins |
| `get_wildlife.php` | List wildlife |
| `logout.php` | Sign out |

## Troubleshooting

| Problem | What to check |
|---|---|
| Failed to connect | Tailscale is on and the invite is accepted. Contact us to check the server |
| HTTP 401 | Log out and log in again |
| GPS unavailable | Turn on Location and tap **Refresh GPS** |

## Known limitations

- Every check-in is saved under wildlife ID 3.
- Admin edits are not saved to the server.
- The connection uses HTTP, so use it only over Tailscale.
