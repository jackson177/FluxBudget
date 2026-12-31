# Flux Budget

[Download Flux Budget 1.1.0 for Android 8+](https://github.com/jackson177/FluxBudget/releases/download/v1.1.0/FluxBudget-1.1.0.apk) · [Release notes and checksum](https://github.com/jackson177/FluxBudget/releases/tag/v1.1.0)

Flux Budget is an offline Android spending tracker in English and Arabic. It keeps monthly totals in Iraqi dinars and supports USD and EUR entries with exchange rates you set. No sign-in, ads, bank connection or internet permission.

## Screenshots

| Home | Activity | Insights |
| :---: | :---: | :---: |
| ![Budget and wallet](docs/home.png) | ![Activity](docs/activity.png) | ![Insights](docs/insights.png) |
| **Menu** | **Bills** | **العربية** |
| ![Menu](docs/menu.png) | ![Bills](docs/bills.png) | ![Arabic layout](docs/arabic.png) |

[1.1.0 preview build and Android 15 tests](https://github.com/jackson177/FluxBudget/actions/runs/52949492637) · Screenshots use synthetic records.

## Start here

1. On **Home**, tap **Set monthly budget**. This limit applies only to the selected month. Tap the month title to return to today.
2. In **Menu → Wallets**, set the Cash opening balance or add another wallet. Opening balances are in IQD. Set the number of IQD per USD or EUR for foreign wallets.
3. Tap **Add entry**, choose the wallet and record an expense or income. The calculator accepts two amounts. Tap the result to use it.
4. **Activity** lets you search by title, category or wallet and edit entries. **Insights** compares monthly totals and shows spending by day and category.

## How the numbers work

- The daily allowance divides the remaining monthly limit by the number of days left, including today. It rounds down to whole IQD. Unpaid bills are shown separately.
- Wallet balances include opening balances and posted entries through today. Each foreign entry stores its original amount and rate. The card translates its IQD total at the current wallet rate. This is an estimate, not a bank feed.
- **Bills**, **subscriptions** and **installments** use a first due date and repeat monthly. Short months use their final day. Marking an item paid creates one expense per month. Delete the payment to reopen it. Editing a schedule leaves past payments intact.
- **Recurring income** records each due payday once, including missed months when you reopen the app. Select the first date carefully to avoid duplicating salary entries already entered manually.
- **Savings goals** and **debts** track progress manually. Update the saved or repaid amount in the plan. Record any cash movements separately.
- Category limits apply to a selected month. Tap any listed category under **Categories** to personalize its icon and color.

## Privacy and recovery

The app stores a private ledger on your device. The optional biometric or device credential prompt gates the UI when returning to the app. It does not encrypt exports. Hide balances or turn on app lock to conceal amounts on the home screen widget. Add the widget from the Android launcher for a quick expense shortcut.

In **Menu → Backup and export**, save a JSON backup before changing devices or removing the app. Restoring a backup replaces financial records after confirmation. Preferences and device authentication settings stay on the device. CSV exports transactions only. Both formats are plain text. Store them privately.

Payment notifications are opt-in. Android schedules periodic checks for unpaid items due today or tomorrow and can delay background work. The app never initiates payments.

## Moving to the signed release

**1.1 preview** — Save a JSON backup in **Menu → Backup and export**. Install the signed app alongside the preview, restore the backup in the signed app and check your balances before removing the preview.

**1.0 debug** — This build shares the release package name but uses a different key. Android blocks a direct update. Keep the old app installed until you have safely copied any records you need.

## Preview build

Android 8 or newer. Debug builds use the package `com.flux.budget.preview` and a temporary key. They can coexist with the first 1.0 preview. Android isolates the data of those two installations. The legacy SQLite importer runs only when the database is in the same app sandbox. Use sample data for testing and keep a JSON backup before replacing a debug build.

Build with JDK 17, SDK 35 and Gradle 8.10.2 using `gradle testDebugUnitTest assembleDebug`. The Android 15 smoke test creates a synthetic 1.0 database in a clean emulator.
