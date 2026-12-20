# Task Scheduler

A Java 25 Swing weekly planner. Tasks are saved locally as JSON in `%APPDATA%\TaskScheduler\tasks.json` on Windows; MongoDB is not required. The app keeps its repository and service layers, with JSON file persistence in the repository.

Use **Export** to save a portable `.json` schedule file and **Import** on another device. Import can merge tasks into the current schedule or replace all saved tasks. Merge updates tasks with matching IDs, keeps other local tasks, and rejects a result with overlapping tasks. Replace asks for confirmation before overwriting the current schedule. Keep exported schedule files private if task titles or notes contain personal information.

Basic mode has a weekly grid with fixed columns for time and Monday through Sunday. Advanced mode has seven separate day panels with independent time rows and activity plans. Task data, including importance and activity plans, is included in schedule transfer files. Display preferences such as theme, clock format, and row settings remain local to each device.

## Reminders

New installations enable reminders, upcoming/start/end alarms, sound, desktop
notifications, the countdown, and background operation where the system tray is
available. The advance reminder defaults to five minutes. Existing saved
preferences are retained. Use Schedule Settings to change these options and
view reminder history.

The app checks for events every 15 seconds. An event up to two minutes late
can still alert. Older events from the past 24 hours are recorded silently as
missed. An upcoming reminder is also marked missed once its task starts.
Delivery records are kept on the device for 30 days to prevent repeats after
restarts. Simultaneous events are shown together and use one sound. Built-in
tones play once and differ by event. Choosing a custom WAV or MP4 overrides
the built-in tones.

The countdown works independently of alarms. It shows time remaining in the
current task or until the next task today, and hides when the day is finished.
Stop alarm dismisses the current alert and resumes the countdown if enabled.
With background operation enabled, closing the window leaves the app in the
system tray. Use the tray menu's Exit to stop reminders.

Launching Task Scheduler again restores the existing window. The running
instance continues to manage the countdown and reminders, preventing duplicate
timers. Exit older versions before launching the updated app.


Requirements: JDK 25 and Maven 3.9+.

Tasks have separate start and end dates, so a block can continue past midnight.
Tasks may touch at their endpoints. Overlapping blocks are rejected across dates.

## Run

Run the automated task service checks with `mvn test`.

## Reports and calendar export

Navigate to a week and choose **Reports → Weekly summary** for task counts, importance, status, and planned and completed time by day. A task crossing a week boundary counts once in each week it touches. Time totals include only the portion inside the displayed week.

Choose **Reports → Export week to calendar (.ics)** to save that week's tasks for a calendar app. Each event retains its full start and end times, including overnight events. Times are exported as local floating times, so the calendar interprets them in its local time zone. Skipped tasks are exported as cancelled events. Calendar exports include task notes, importance, and status where supported. Long lines are folded using UTF-8 encoding. Calendar files are for transfer and do not synchronize changes back to the planner.

## Task management

- When adding a task, select **Repeat** to create 2–52 daily or weekly occurrences. All occurrences are checked for conflicts before anything is saved. Edit each occurrence individually or right-click one to delete its entire series.
- Right-click a task to mark it pending, completed, or skipped. Completed and skipped tasks stop generating reminders and countdowns.
- **Undo delete** restores the most recent single, bulk, or series deletion in the current app session. Restoration is rejected if the schedule now conflicts.
- **Search** finds tasks across all weeks by title or notes, with status and importance filters. Open a result to navigate to its week and edit it.

Existing schedule files without status or series information open with tasks marked pending. Status and series information are included in exports.

## Alarm acknowledgment and missed tasks

The end alarm offers **Stop & complete** to mark the finished task complete. Stopping an upcoming or start alarm only dismisses it. When several end alarms are shown together, the button completes those finished tasks.

Pending tasks become skipped when their end time is more than two minutes in the past without completion acknowledgment. This is checked while the app runs and again when it starts. If the laptop is off, no alarm can run; on reopening the app, overdue tasks are marked skipped. This rule also applies when alarms are disabled. You can change a task's status manually afterward.

```powershell
mvn compile exec:java
```

## Create a Windows desktop app and shortcut

From PowerShell in this project folder, run:

```powershell
powershell -ExecutionPolicy Bypass -File .\package-desktop-app.ps1
```

The script builds a Windows app image in `dist/TaskScheduler` with a bundled Java runtime and the project logo, then creates a desktop shortcut. Maven's `clean` removes `target` and leaves the installed image intact. Close TaskScheduler before rebuilding the desktop image. JDK 25, Maven, and Windows are required.


## Download and use on Windows

For a published release, download `TaskScheduler-Windows-x64.zip` from the
repository's **Releases** page. Extract the entire archive, open the
`TaskScheduler` folder, and run `TaskScheduler.exe`. Keep the `app` and
`runtime` folders beside the executable. The bundled runtime means a separate
Java installation is unnecessary.

## Publish a GitHub release

After packaging, zip the complete `dist/TaskScheduler` folder as
`TaskScheduler-Windows-x64.zip`. Create a release in GitHub under **Releases**
and attach the ZIP as a release asset. Users can download it there. Commit the
source and packaging script to the repository. Generated files under `target`
can be recreated locally with `package-desktop-app.ps1`.

## Attribution for the icons

The icons are from [Flaticon’s Olympics sticker pack](https://www.flaticon.com/stickers-pack/olympics-15374835), created by Stickers - Flaticon.

- [Write stickers](https://www.flaticon.com/free-stickers/write) by Stickers - Flaticon
- [Physics stickers](https://www.flaticon.com/free-stickers/physics) by Stickers - Flaticon
- [Chill out stickers](https://www.flaticon.com/free-stickers/chill-out) by Stickers - Flaticon
- [Amazed stickers](https://www.flaticon.com/free-stickers/amazed) by Stickers - Flaticon
- [Break time stickers](https://www.flaticon.com/free-stickers/break-time) by Stickers - Flaticon
## Structure

- `model`: task and activity data
- `repository`: local JSON persistence and portable file import/export
- `service`: task validation and use cases
- `ui`: Swing week grid, editors, settings, and transfer controls
- `main`: startup and dependency wiring
