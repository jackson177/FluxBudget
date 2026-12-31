# Flux Budget

An offline Android budget tracker for Iraqi dinars. Enter income and expenses, set a spending limit per month, search your history and compare spending by category. Tap the month name to return to today.

## Screenshots

| Home | Activity | Bills | Insights |
| --- | --- | --- | --- |
| ![Monthly budget](docs/home.png) | ![Transaction search](docs/activity.png) | ![Monthly bills](docs/bills.png) | ![Spending by category](docs/insights.png) |

[Android 15 preview build and tests](https://github.com/jackson177/FluxBudget/actions/runs/52945323612) · Screenshots use sample entries.

## Monthly bills

Choose a first due date and mark the bill paid to record one expense for the selected month. For a shorter month the due date moves to its final day. Deleting a payment reopens that month's bill. Stopping a bill removes the schedule and keeps past payments.

## Data

Whole IQD amounts only. The app stores entries in a local SQLite database. No account, network permission or bank connection. Clearing data or uninstalling removes local records.

## Development

Use JDK 17, Android SDK 35 and Gradle 8.10.2. Run `gradle testDebugUnitTest assembleDebug`. The Android 15 smoke test uses synthetic entries. The Actions APK uses a temporary debug key. Keep this preview separate from any records you need to retain.
