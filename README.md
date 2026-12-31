<p align="center">
  <img src="docs/icon.svg" width="128" alt="Flux Budget app icon">
</p>

<h1 align="center">Flux Budget</h1>

<p align="center">Track your spending, plan your bills and manage your wallets on Android.</p>

<p align="center">
  <img src="https://img.shields.io/badge/Android-8.0%2B-3DDC84?style=flat-square&logo=android&logoColor=white" alt="Android 8.0 or newer">
  <img src="https://img.shields.io/badge/Version-1.2.3-0A8063?style=flat-square" alt="Version 1.2.3">
  <img src="https://img.shields.io/badge/Jetpack-Compose-4285F4?style=flat-square&logo=jetpackcompose&logoColor=white" alt="Jetpack Compose">
  <img src="https://img.shields.io/badge/Material%203-Expressive-6750A4?style=flat-square" alt="Material 3 Expressive design">
  <img src="https://img.shields.io/badge/Offline-100%25-103C35?style=flat-square" alt="Works offline">
</p>

<p align="center">
  <a href="https://github.com/jackson177/FluxBudget/releases/download/v1.2.3/FluxBudget-1.2.3.apk"><img src="https://img.shields.io/badge/Download-Flux%20Budget%201.2.3-0A8063?style=for-the-badge&logo=android&logoColor=white" alt="Download Flux Budget 1.2.3 signed APK"></a>
</p>

<p align="center">
  <a href="https://github.com/jackson177/FluxBudget/releases/tag/v1.2.3">Release notes and checksum</a> ·
  <a href="https://github.com/jackson177/FluxBudget/issues">Report an issue</a>
</p>

<p align="center">
  <a href="#screenshots">Screenshots</a> ·
  <a href="#features">Features</a> ·
  <a href="#getting-started">Getting started</a> ·
  <a href="#install-and-build">Install and build</a>
</p>

Flux Budget is an offline personal spending tracker in English and Arabic. Monthly totals are in Iraqi dinars (IQD), with support for USD and EUR entries using exchange rates you set. No sign-in, ads, bank connection or internet permission.

## Screenshots

<table>
  <tr>
    <td align="center" valign="top" width="33%">
      <a href="docs/screenshots/forecast.webp"><img src="docs/screenshots/forecast.webp" width="250" alt="Home screen with wallet balance and safe-to-spend forecast"></a><br>
      <strong>Home</strong><br>
      <sub>Budget, daily allowance, wallets and safe-to-spend forecast.</sub>
    </td>
    <td align="center" valign="top" width="33%">
      <a href="docs/screenshots/activity.webp"><img src="docs/screenshots/activity.webp" width="250" alt="Activity screen with example transactions"></a><br>
      <strong>Activity</strong><br>
      <sub>Search, filter and edit your transactions.</sub>
    </td>
    <td align="center" valign="top" width="33%">
      <a href="docs/screenshots/insights.webp"><img src="docs/screenshots/insights.webp" width="250" alt="Insights screen with spending charts"></a><br>
      <strong>Insights</strong><br>
      <sub>Monthly, daily and category spending charts.</sub>
    </td>
  </tr>
</table>

<details>
<summary><strong>See 9 more screenshots</strong></summary>
<br>

<table>
  <tr>
    <td align="center" valign="top" width="33%">
      <a href="docs/screenshots/transfer.webp"><img src="docs/screenshots/transfer.webp" width="250" alt="Wallet transfer editor"></a><br>
      <strong>Wallet transfers</strong><br>
      <sub>Move funds between wallets in one entry.</sub>
    </td>
    <td align="center" valign="top" width="33%">
      <a href="docs/screenshots/savings.webp"><img src="docs/screenshots/savings.webp" width="250" alt="Savings goal progress"></a><br>
      <strong>Savings goals</strong><br>
      <sub>Track contributions and withdrawals.</sub>
    </td>
    <td align="center" valign="top" width="33%">
      <a href="docs/screenshots/bills.webp"><img src="docs/screenshots/bills.webp" width="250" alt="Bill management screen"></a><br>
      <strong>Bills</strong><br>
      <sub>Plan monthly obligations and mark them paid.</sub>
    </td>
  </tr>
  <tr>
    <td align="center" valign="top" width="33%">
      <a href="docs/screenshots/menu.webp"><img src="docs/screenshots/menu.webp" width="250" alt="Selected Menu tab and available settings"></a><br>
      <strong>Menu</strong><br>
      <sub>Manage accounts, plans and preferences.</sub>
    </td>
    <td align="center" valign="top" width="33%">
      <a href="docs/screenshots/home.webp"><img src="docs/screenshots/home.webp" width="250" alt="Home screen with sample budget"></a><br>
      <strong>Monthly budget</strong><br>
      <sub>See planned versus recorded spending.</sub>
    </td>
    <td align="center" valign="top" width="33%">
      <a href="docs/screenshots/arabic.webp"><img src="docs/screenshots/arabic.webp" width="250" alt="Arabic right-to-left layout"></a><br>
      <strong>العربية</strong><br>
      <sub>Arabic right-to-left interface.</sub>
    </td>
  </tr>
  <tr>
    <td align="center" valign="top" width="33%">
      <a href="docs/screenshots/dynamic-light.webp"><img src="docs/screenshots/dynamic-light.webp" width="250" alt="Dynamic wallpaper colors in light mode"></a><br>
      <strong>Dynamic light</strong><br>
      <sub>Softly tinted surfaces from your wallpaper.</sub>
    </td>
    <td align="center" valign="top" width="33%">
      <a href="docs/screenshots/dynamic-oled.webp"><img src="docs/screenshots/dynamic-oled.webp" width="250" alt="Dynamic OLED mode"></a><br>
      <strong>OLED</strong><br>
      <sub>True-black background with distinct cards.</sub>
    </td>
    <td align="center" valign="top" width="33%">
      <a href="docs/screenshots/brand-dark.webp"><img src="docs/screenshots/brand-dark.webp" width="250" alt="Static Flux Budget brand colors"></a><br>
      <strong>Brand dark</strong><br>
      <sub>Mint accent with lighter neutral surfaces.</sub>
    </td>
  </tr>
</table>

</details>

Captured on an Android 15 emulator using synthetic records in the [1.2.3 build and tests](https://github.com/jackson177/FluxBudget/actions/runs/53019929864).

## What's new in 1.2.3

- **Fixed 74 dp navigation bar:** Matches Flux Phone and Calendar, excluding the Android system navigation inset. The 64 × 32 dp sliding pill, 24 dp icons, 4 dp icon-to-label gap and 12 sp labels remain unchanged. The height and pill geometry are verified in both English and Arabic.

## Introduced in 1.2.2

- **Flux navigation:** Added Flux Weather's sliding selection indicator, stretching animation and filled icons that follow the selection.

## Introduced in 1.2.1

- **Matching Flux dynamic colors:** Uses the same wallpaper color palette as Flux Weather and Flux Calendar, with lighter dark surfaces and separately tinted navigation and sheets.
- **Light and OLED modes:** Softly tinted light surfaces and a distinct true-black OLED option. Wallpaper colors are enabled by default on Android 12+ when no preference is saved; existing choices and custom wallet colors stay intact.

## Introduced in 1.2.0

- **Wallet transfers** move money between your wallets without counting as ordinary income or spending.
- **Safe to spend** estimates your available daily spending until the next scheduled payday, after accounting for upcoming bills and limits.
- **Connected savings and debts** update wallet balances and plan progress together when you record a contribution, withdrawal, repayment or repayment received.
- The **Menu** tab uses matching filled and unfilled Flux icons.

## Features

<table>
  <tr>
    <td width="50%" valign="top"><strong>💰 Budgeting</strong><br>Monthly budgets, daily allowance, personalized category limits and spending insights.</td>
    <td width="50%" valign="top"><strong>👛 Wallets</strong><br>Track multiple wallets, make transfers and record IQD, USD or EUR entries with your own exchange rates.</td>
  </tr>
  <tr>
    <td width="50%" valign="top"><strong>📅 Recurring plans</strong><br>Bills, subscriptions, installments, recurring income and optional payment reminders.</td>
    <td width="50%" valign="top"><strong>🎯 Goals and debts</strong><br>Track savings and repayment progress with linked wallet movements.</td>
  </tr>
  <tr>
    <td width="50%" valign="top"><strong>📊 Activity and insights</strong><br>Search entries and visualize spending over time or by category.</td>
    <td width="50%" valign="top"><strong>🔒 Privacy</strong><br>Offline records, optional device lock, hidden balances and JSON/CSV exports.</td>
  </tr>
  <tr>
    <td width="50%" valign="top"><strong>🎨 Appearance</strong><br>Material 3 Expressive interface, light and dark appearance, wallpaper colors and Arabic localization.</td>
    <td width="50%" valign="top"><strong>⚡ Quick entry</strong><br>Built-in calculator and an Android home-screen widget shortcut.</td>
  </tr>
</table>

## Getting started

1. On **Home**, tap **Set monthly budget**. The limit applies only to the selected month. Tap the month title to return to today.
2. In **Menu → Wallets**, set the Cash opening balance or add another wallet. Opening balances are in IQD. Set the number of IQD per USD or EUR for foreign wallets.
3. Tap **Add entry**, choose the wallet and record an expense or income. The calculator accepts two amounts. Tap the result to use it.
4. **Activity** lets you search by title, category or wallet and edit entries. **Insights** compares monthly totals and shows spending by day and category.

<details>
<summary><strong>How the numbers work</strong></summary>

- The daily allowance divides the remaining monthly limit by the number of days left, including today. It rounds down to whole IQD. Unpaid bills are shown separately.
- Wallet balances include opening balances and posted entries through today. Each foreign entry stores its original amount and rate. The card translates its IQD total at the current wallet rate. This is an estimate, not a bank feed.
- **Bills**, **subscriptions** and **installments** use a first due date and repeat monthly. Short months use their final day. Marking an item paid creates one expense per month. Delete the payment to reopen it. Editing a schedule leaves past payments intact.
- **Recurring income** records each due payday once, including missed months when you reopen the app. Select the first date carefully to avoid duplicating salary entries already entered manually.
- **Wallet transfers** move the same IQD ledger amount between two wallets in one reversible entry. Transfers do not inflate income or spending. Foreign-wallet amounts use the entered rate; destination amounts are estimates based on its rate. Record actual fees separately.
- **Safe to spend** estimates an amount per day until the next scheduled payday (or the end of this month if no payday is scheduled in the current or next month). It uses current wallet balances, subtracts unpaid obligations due through that date and future recorded expenses, and respects any monthly limits. It excludes expected income until posted. It is a planning estimate, not a guarantee or a bank feed.
- **Savings goals** and **debts** preserve any existing manual opening progress. Record a contribution, withdrawal, repayment, or repayment received from the plan to change its progress and a selected wallet together. These allocations are not ordinary income or expense; they remain visible and editable in Activity. Delete linked movements before removing a plan.
- Category limits apply to a selected month. Tap any listed category under **Categories** to personalize its icon and color.

</details>

## Privacy and recovery

The app stores a private ledger on your device. The optional biometric or device credential prompt gates the UI when returning to the app. It does not encrypt exports. Hide balances or turn on app lock to conceal amounts on the home-screen widget. Add the widget from the Android launcher for a quick expense shortcut.

In **Menu → Backup and export**, save a JSON backup before changing devices or removing the app. Restoring a backup replaces financial records after confirmation. Preferences and device authentication settings stay on the device. CSV exports activity, including transfers and linked plan movements; only JSON restores relationships and limits. Version 1.2 accepts existing format-2 JSON backups and migrates to format 3 with the same wallet and item IDs and starting progress. Both formats are plain text. Store them privately.

Payment notifications are opt-in. Android schedules periodic checks for unpaid items due today or tomorrow and can delay background work. The app never initiates payments.

## Install and build

Android 8.0 or newer · `com.flux.budget` · version code 4

Download the signed APK from [Releases](https://github.com/jackson177/FluxBudget/releases/tag/v1.2.3). The release includes **SHA256SUMS** for download verification.

**Updating from signed 1.2.2** — Install the APK over the existing app. Export a JSON backup first if desired.

**1.1 preview** — Save a JSON backup in **Menu → Backup and export**. Install the signed app alongside the preview, restore the backup in the signed app and check your balances before removing the preview.

**1.0 debug** — This build shares the release package name but uses a different key. Android blocks a direct update. Keep the old app installed until you have safely copied any records you need.

The app is built with Kotlin and Jetpack Compose. Build with JDK 17, Android SDK 35 and Gradle 8.10.2:

```sh
gradle testDebugUnitTest assembleDebug
```

Debug builds use the package `com.flux.budget.preview` and a temporary key; they can coexist with the signed app and the first 1.0 preview. Android isolates installation data. The legacy SQLite importer runs only when the database is in the same app sandbox. Use sample data for testing and keep a JSON backup before replacing a debug build.

The [build workflow](.github/workflows/build.yml) runs unit tests, builds and signs the APK and exercises the app on Android 15 with synthetic records. The [signed upgrade and release test](https://github.com/jackson177/FluxBudget/actions/runs/52991623347) verified retention of existing records and the published APK checksum. Keep signing credentials out of source control.

## Credits

Flux Budget uses Kotlin, Jetpack Compose and Material 3 components. The [app icon](docs/icon.svg) mirrors the wallet artwork in the Android app resources.
