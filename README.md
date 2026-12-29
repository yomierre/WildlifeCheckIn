# Wildlife Check-In

An Android app for recording wildlife sightings with GPS. It connects to a PHP and MySQL API on an Ubuntu server.

## Project contents

| Folder or file | Contents |
|---|---|
| `app/` | Android app (Kotlin) |
| `server/*.php` | API files |
| `server/wildlife_db.sql` | Database structure and wildlife list |

## 1. Set up the server (Ubuntu)

Install the software:

```bash
sudo apt update
sudo apt install apache2 mysql-server php libapache2-mod-php php-mysql
```

Choose a database password, then create the database. Replace `CHANGE_ME` in both places below.

```bash
sudo mysql -e "CREATE DATABASE wildlife_gps_db;
CREATE USER 'wildlife_app'@'localhost' IDENTIFIED BY 'CHANGE_ME';
GRANT SELECT, INSERT, UPDATE ON wildlife_gps_db.* TO 'wildlife_app'@'localhost';"
```

From the project folder, import the tables and copy the API:

```bash
sudo mysql wildlife_gps_db < server/wildlife_db.sql

sudo mkdir -p /var/www/html/wildlife_api /etc/wildlife_api
sudo cp server/*.php /var/www/html/wildlife_api/

echo 'CHANGE_ME' | sudo tee /etc/wildlife_api/db_password > /dev/null
sudo chown root:www-data /etc/wildlife_api/db_password
sudo chmod 640 /etc/wildlife_api/db_password
sudo systemctl restart apache2
```

### Create a test account

Make a password hash (replace `test1234`):

```bash
php -r 'echo password_hash("test1234", PASSWORD_DEFAULT), PHP_EOL;'
```

Run `sudo mysql wildlife_gps_db`, then paste the hash into:

```sql
INSERT INTO users (name, password_hash, role)
VALUES ('tester', 'PASTE_HASH_HERE', 'RESEARCHER');
```

## 2. Set the server address

Find the server's IP with `tailscale ip -4` (or `hostname -I` on a local network).

Replace `100.113.152.62` with that IP in:

- `MainActivity.kt`
- `LoginActivity.kt`
- `res/xml/network_security_config.xml`, if the project has this file

## 3. Run on a laptop (Android emulator)

1. Install **Tailscale** on the laptop from [tailscale.com/download](https://tailscale.com/download) and sign in.
2. Open the Tailscale invite link, sign in with the same account and accept it:
   (https://login.tailscale.com/admin/invite/rk68PAhVoH6XhNmbdEF321)
3. Make sure Tailscale is connected.
4. Install Android Studio, then open the project folder and wait for Gradle sync to finish.
5. Create a device in **Device Manager** and click **Run**.
6. Log in with the test account provided, then allow location access.

The emulator uses the laptop's connection, so Tailscale is not needed inside it. It uses a simulated location, which you can change under **Extended controls > Location**.

## 4. Run on an Android phone

1. If you haven't accepted the Tailscale invite, open the link below, sign in and accept it:
   (https://login.tailscale.com/admin/invite/rk68PAhVoH6XhNmbdEF321)
2. Install **Tailscale** from the Play Store, sign in with the same account and turn it on.
3. [Download the APK](https://github.com/yomierre/WildlifeCheckIn/releases/latest) (`app-debug.apk`, under **Assets**).
4. Open the file and allow installation from unknown sources.
5. Turn on Location, open the app and log in with the test account provided.

The server must be switched on for the app to work.

## Troubleshooting

| Problem | What to check |
|---|---|
| Failed to connect | Server is on, Apache is running, Tailscale is connected |
| HTTP 401 | Log out and log in again |
| HTTP 500 | `sudo tail -n 20 /var/log/apache2/error.log` |
| GPS unavailable | Turn on Location and tap **Refresh GPS** |

## Known limitations

- Every check-in is saved under wildlife ID 3.
- Admin edits are not saved to the server.
- The connection uses HTTP. Use it only over Tailscale or a trusted network.
