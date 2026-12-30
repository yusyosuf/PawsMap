<p align="center">
  <img src="backend/public/images/pawsmap_logo.png" width="86" alt="PawsMap paw-shaped map pin">
</p>

# PawsMap

**Every Paw Matters**

PawsMap helps people in Shah Alam share sightings of stray animals. A reporter can describe an animal and share its location using GPS or a pin selected on the map. Other users can find the report on a map, and volunteers can review the same record on the web Community Board.

[Screenshots](#screenshots) · [Local setup](#local-setup) · [Android setup](#android-setup) · [API](#api) · [Testing](#testing) · [Debug APK](#debug-apk) · [Troubleshooting](#troubleshooting) · [Team](#development-team)

## How PawsMap works

| Category | What to report | Marker |
| --- | --- | --- |
| Needs Help | An injured, sick, trapped or very young animal that needs assistance | Red cross |
| Feeding Spot | A location where volunteers regularly feed stray animals | Amber utensils |
| Up for Adoption | An animal looking for a home, with a way to contact the person responsible | Purple heart |

The Android app gets the user's location with permission and shows nearby reports in order of distance. Selecting a category filters both the map and the list. When several reports share the same coordinates, tapping the marker opens a list of reports at that location. If any of them needs urgent help, the red marker takes priority.

The Community Board shows totals for each category. Search by reporter, location or description, then narrow the results by category or date. **View Details** shows the full report, coordinates and device information. **View on Google Maps** opens the reported coordinates. Report times are displayed in Malaysia Time (MYT, UTC+8).

### Report an animal

1. Tap **Report an Animal**, enter a name, choose a category and describe what you saw. For adoption reports, include a contact person who has agreed to be listed.
2. Use **Current Location** if you are still with the animal. If you have moved away, tap **Choose on Map**, tap the sighting location or drag the pin, then select **Confirm Location**.
3. Check the address and coordinates before tapping **Submit Report**. If the address lookup fails, the coordinates identify the selected point. The app supplies device information automatically.
4. Open **Nearby Reports** to check the report. If a category filter hides it, select **All categories**.

## Screenshots

### Android

| Map and nearby reports | Report details | Category filter |
| --- | --- | --- |
| ![Map with nearby animal reports](documentation/screenshots/android/home-map.png) | ![Details of a selected report](documentation/screenshots/android/report-details.png) | ![Report categories and counts](documentation/screenshots/android/filter-reports.png) |

### Community Board

![Desktop dashboard with category totals, search filters and report cards](documentation/screenshots/web/dashboard.png)

<details>
<summary>View the mobile dashboard</summary>

<img src="documentation/screenshots/web/mobile-view.png" alt="Community Board on a narrow screen" width="340">

</details>

## Architecture

```mermaid
flowchart LR
    A[Android app] <-->|JSON over HTTP| B[Laravel REST API]
    A --> C[Google Maps SDK]
    B <--> D[(MySQL or MariaDB)]
    D --> E[Laravel dashboard controller]
    E --> F[Blade Community Board]
```

Both interfaces use the same reports table. The dashboard reads records through Laravel's Report model. The Android app uses Retrofit to access the JSON API.

| Directory | Contents |
| --- | --- |
| [android-app/](android-app/) | Java, XML layouts, Google Maps, fused location, Retrofit and Gson |
| [backend/](backend/) | Laravel 12, Blade, CSS, JavaScript and PHPUnit |
| [backend/database/migrations/](backend/database/migrations/) | Database schema, including the reports table |
| [backend/tests/Feature/](backend/tests/Feature/) | API and dashboard tests |

## Local setup

These instructions use Windows PowerShell. Start MySQL in XAMPP or use a local MySQL or MariaDB server. The Laravel development server runs independently of Apache.

Requirements include Git, Composer, PHP 8.2 or a compatible newer PHP 8.x release, and the PHP extensions required by Composer. Enable PDO MySQL for the application and PDO SQLite for tests. The dashboard serves its CSS and JavaScript from `backend/public`. Internet access supplies the web font, icons and map tiles.

### 1. Get the code

For a fresh installation, run these commands from the parent directory where you want the repository. The current development version is on `develop`.

```powershell
git clone --branch develop https://github.com/yusyosuf/PawsMap.git
Set-Location PawsMap
Set-Location backend
composer install
if (-not (Test-Path .env)) { Copy-Item .env.example .env }
```

### 2. Configure the database

Run this SQL once in phpMyAdmin or a MySQL client.

```sql
CREATE DATABASE IF NOT EXISTS pawsmap_db
    CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
```

Edit the corresponding entries in `backend/.env`. Replace the database account placeholders with your own local credentials. Uncomment the database settings if needed.

```dotenv
APP_NAME=PawsMap
APP_ENV=local
APP_URL=http://127.0.0.1:8000
DB_CONNECTION=mysql
DB_HOST=127.0.0.1
DB_PORT=3306
DB_DATABASE=pawsmap_db
DB_USERNAME=your_local_user
DB_PASSWORD=your_local_password
```

For a fresh installation with an empty `APP_KEY`, run `php artisan key:generate` once. Keep the existing application key when updating an installation.

### 3. Start Laravel

From `backend`, run the following and leave the terminal open.

```powershell
php artisan config:clear
php artisan migrate
php artisan serve --host=127.0.0.1 --port=8000
```

Open the [Community Board](http://127.0.0.1:8000/) and [reports API](http://127.0.0.1:8000/api/reports). An empty list is expected on a new database. The migrations create the schema. Each installation starts with its own report data.

## Android setup

1. Open `android-app` in Android Studio. Install Android SDK Platform 37 and Platform Tools. Use the included Gradle wrapper and Android Studio's Gradle JDK. The minimum Android API level is 24.
2. Start an emulator with Google Play services. The development setup uses a Google Play API 37 image.
3. In a second PowerShell terminal, start from the repository root and obtain the signing certificate fingerprint.

```powershell
Set-Location android-app
.\gradlew.bat signingReport
```

4. In the team's Google Cloud project, enable Maps SDK for Android. Configure an Android-restricted key for package `com.ict602.pawsmap` and the SHA-1 shown under **Variant: debug**. Restrict the key to **Maps SDK for Android**. A different signing certificate requires its own authorised fingerprint.
5. Add the following line to `android-app/local.properties`. Preserve the existing `sdk.dir` line and replace the placeholder locally.

```properties
MAPS_API_KEY=YOUR_RESTRICTED_MAPS_KEY
```

6. Sync Gradle. Connect the emulator to the Laravel server with ADB. Adjust the SDK path if Android Studio uses a different location.

```powershell
$adb = "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe"
& $adb devices
& $adb reverse tcp:8000 tcp:8000
& $adb reverse --list
```

7. Run the **app** configuration in Android Studio. Allow location access while using the app. To simulate a campus visit, set the emulator location to latitude `3.0699` and longitude `101.5037`.

The [Retrofit client](android-app/app/src/main/java/com/ict602/pawsmap/api/ApiClient.java) uses `http://127.0.0.1:8000/api/`. ADB reverse forwards port 8000 on the connected device to port 8000 on the development computer. Repeat the command after reconnecting or restarting the emulator.

## API

| Method | Endpoint | Result |
| --- | --- | --- |
| GET | `/api/reports` | 200 with a total and a list of reports |
| GET | `/api/reports/{id}` | 200 with one report, or 404 if the ID does not exist |
| POST | `/api/reports` | 201 for a saved report, or 422 for invalid JSON field values |

Send `Accept: application/json` and `Content-Type: application/json` for submissions. All seven fields below are required. The following example is fictional and will create a record if submitted.

```json
{
  "username": "Demo Volunteer",
  "category": "Needs Help",
  "description": "A kitten is limping near the campus entrance.",
  "location": "UiTM Shah Alam, Selangor",
  "latitude": 3.0699,
  "longitude": 101.5037,
  "device_info": "Android emulator - demo"
}
```

Use one of the three category names exactly as shown above. The API accepts up to 100 characters for the username, 5 to 2,000 for the description, 255 for the location and 500 for device information. Latitude must be between -90 and 90, and longitude between -180 and 180.

The API stores `device_info` but omits it from report JSON responses. The web detail view displays it. Keep the demo local and use fictional reports. Before making the dashboard publicly reachable, restrict access to personal details, device information and precise locations.

## Testing

Run the following from `backend`. Confirm that PHP lists `pdo_sqlite` and that `phpunit.xml` sets the test connection to `sqlite` and the database to `:memory:`.

```powershell
php -m | Select-String "pdo_sqlite"
php artisan config:clear
php artisan test
```

The last recorded Laravel run passed **19 tests with 92 assertions**, including the default unit test. Android behaviour is checked separately in the demo below. Feature tests cover API retrieval, valid submissions, field validation, missing records, device information in API responses, and populated and empty dashboards. Dashboard filter tests additionally cover username search, location search, category filtering, Malaysia Time (MYT) date boundaries, and unknown search terms. The dashboard filter suite checks for an in-memory SQLite test connection before refreshing the database.

### End-to-end demo

1. Open the Community Board and note the report count.
2. On Android, open **Report an Animal**. Try submitting an empty form to check validation. Fill in a fictional report. Confirm the GPS position, select a different pin with **Choose on Map** and verify that **Current Location** restores the GPS position. Select the other pin again, confirm it and submit once.
3. Select **All categories**. Find the new report in Nearby Reports and tap its marker. Where reports overlap, select the matching entry.
4. Refresh the Community Board. Confirm the total increases by one. Compare the reporter, category, description and MYT timestamp. Check that the coordinates match the selected pin even though the device stayed at its original position. Check the device information and open the map link.
5. Search by reporter and test the category and date filters. Reset the filters and check the report details on a narrow screen.
6. Stop Laravel and tap refresh on Android. Confirm that the app reports the failure and keeps the previously loaded reports. Restart Laravel and refresh again to check recovery.

## Debug APK

From `android-app`, after configuring the Maps key, run the following.

```powershell
.\gradlew.bat :app:assembleDebug
Get-ChildItem .\app\build\outputs\apk\debug\*.apk
```

The expected output is `android-app/app/build/outputs/apk/debug/app-debug.apk`. Submit the APK separately through the course platform. The APK still needs access to the Laravel server. For a demonstration on a different computer, run the backend there and configure ADB reverse for the connected device. For a standalone deployment, configure a reachable HTTPS API endpoint and rebuild the app.

## Troubleshooting

| Symptom | What to check |
| --- | --- |
| SQLSTATE 2002 or connection refused | Start MySQL, check port 3306 and verify the local database settings. Run `php artisan config:clear` after edits. |
| Browser works but Android cannot load reports | Check `adb devices`, repeat the port reversal and confirm Laravel is listening on port 8000. |
| Blank map | Check internet access, Google Play services, the Maps key, package name and signing SHA-1. Sync and rebuild after changing the key. |
| Location shows another country | Set a simulated location in the emulator's location controls and allow location access. |
| No reports visible | Clear category, date and search filters. Confirm the API returns records from the expected database. |

Keep `backend/.env`, `android-app/local.properties`, signing keys and passwords out of Git. Remove personal identifiers and secrets from screenshots before sharing them.

## Development team

**Universiti Teknologi MARA (UiTM)** · ICT602 Mobile Technology · CDCS240 · Group CDCS240 5B

| Member | Contributions |
| --- | --- |
| Ahmad Zarul Syafiq bin Mohamad Zaki | Responsive dashboard controls and web screenshots |
| Muhammad Arif Rusyaidi bin Roslan | Dashboard search, category and MYT date boundary tests, test documentation |
| Muhammad Syakirin bin Ambran | Android refresh messages in string resources and Android screenshots |
| Muhammad Yus Hafizi bin Yosuf | Android map and reporting flow, Laravel API, database, dashboard and integration testing |

Copyright © 2026 PawsMap Team.
