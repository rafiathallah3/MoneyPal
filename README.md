# MoneyPal (Native Android)

Fast, lightweight, 100% native Android personal finance & expense tracker built with **Kotlin, Jetpack Compose, Material 3, Room (SQLite), DataStore, and OkHttp**.

## Features

- **4 Core Tabs + Navigation Drawer**: Records (Day/Month/Year), Analysis (Donut Chart, Trend Chart, Balance Calendar), Monthly Budgets (per-month + default limits), and Categories (built-in + custom emoji/color).
- **Built-in 4-Operation Calculator**: Fast 10-digit calculator keypad for transaction entry and budget editing.
- **Recurring Transactions**: Automatic daily, weekly, monthly, and yearly transaction generation.
- **Receipt Photo Attachments**: Attach and view receipt photos stored privately on-device.
- **8-Language Instant Localization**: English, Indonesian, Japanese, Chinese, Tagalog, Burmese, Javanese, and Sundanese.
- **100% Legacy JSON Backup Compatibility + Google Drive Sync**: Import/export MoneyPal v1 JSON backups locally or sync to Google Drive `appDataFolder`.
- **CSV Export**: Date-range CSV export with summary footer.
- **3x1 Home Screen Widget & Daily Reminders**: At-a-glance daily summary widget and customizable daily reminder notifications.

## Build & Development

Requires JDK 21 (`$HOME/Android/jdk-21`) and Android SDK 35 (`$HOME/Android/Sdk`).

```bash
./dev.sh build    # Build debug APK
./dev.sh test     # Run JVM unit tests
./dev.sh run      # Install debug APK and launch on connected ADB device
./dev.sh release  # Build minified release APK
```
