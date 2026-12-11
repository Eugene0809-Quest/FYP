# SmartShift installation guide (Windows)

Follow the steps in order. Each step says how to check that it worked.

## 1. Install the prerequisites

| Program | Where to get it | Check (open a new Command Prompt) |
|---|---|---|
| JDK 21 or newer | any OpenJDK 21+ build, for example Eclipse Temurin | `java -version` shows 21 or higher |
| Apache Maven 3.9+ | maven.apache.org (unzip it and add its `bin` folder to PATH) | `mvn -v` prints a version |
| MySQL Server 8.0 | dev.mysql.com (install the server and the command-line client) | `mysql --version` prints 8.0.x |

After changing PATH, open a **new** window before checking. Make sure the MySQL service is running.

## 2. Unzip SmartShift

Unzip the `SmartShift` folder anywhere, for example on the Desktop. Keep its contents together:
`start.bat`, `setup_database.bat`, `pom.xml`, `src` and `sql` must stay in the same folder.

## 3. Tell SmartShift the MySQL password (only if root has one)

SmartShift connects as the MySQL user `root` and reads the password from the environment variable
`SMARTSHIFT_DB_PASSWORD`. If your root password is blank, skip this step.

1. Open the Start menu and search for **Edit environment variables for your account**.
2. Under *User variables* click **New**.
3. Variable name: **`SMARTSHIFT_DB_PASSWORD`**. Variable value: your own MySQL root password.
4. Click OK on every window, then close all open Command Prompt windows.

Do not write the password into any file.

## 4. Build the database (once)

Double-click **`setup_database.bat`**, enter the MySQL root password when asked (Enter if blank).
It creates the `smartshift` database and loads the demo company.
It never deletes anything: if the database already exists it stops with an error and keeps your data.

Check: the window ends with "Done. The smartshift database is ready."

## 5. Start SmartShift

Double-click **`start.bat`**. The first start builds the program once and downloads libraries from the internet, which can take a few minutes. Every later start skips that step and opens much faster.
The launcher window prints which database it uses (`smartshift` by default). Keep it open while you use the program.
The login screen appears. Sign in as `admin` with password `admin123`.

For a desktop icon: right-click `start.bat`, choose **Send to**, then **Desktop (create shortcut)**.
Do not copy the file itself.

## 6. Try the demo

1. **Leave Requests**: approve Ben's pending request (23/12/2026).
2. **Roster & Payroll**: set **Week starting** to 21/12/2026, keep *Automatic*, click **Generate Roster & Payroll**.
   The summary should show 0 unfilled slots, 0 hard-rule violations, 1 holiday this week and the approved leave respected.
3. Click **Save to Database**, then open **Saved Schedules**, select the roster and click **Approve & Publish to Staff**.
4. Log out and sign in as `ben` / `staff123`: **My Schedule** shows the published roster.

## Troubleshooting

| Message or symptom | Cause and fix |
|---|---|
| "pom.xml not found" | `start.bat` was copied away from its folder. Run it from inside the SmartShift folder, or use a shortcut. |
| "Java was not found" / "Maven was not found" | Install it and open a **new** window so PATH is reloaded. |
| Windows says the publisher could not be verified | The launcher is not digitally signed. It is plain text, so you can read it in Notepad, then click **Run**. |
| Login screen appears but sign-in says it cannot connect | MySQL is not running, or the database was not built (step 4), or `SMARTSHIFT_DB_PASSWORD` is missing or wrong (step 3). |
| `setup_database.bat` says a table already exists | The database was already built. Nothing was deleted. |
| `setup_database.bat` cannot find `mysql` | Add the MySQL `bin` folder to PATH (for example `C:\Program Files\MySQL\MySQL Server 8.0\bin`) and open a new window. |
| First start is slow | Maven is building the program and downloading libraries. Wait; later starts are quick. If the build was interrupted, delete the `target` folder inside SmartShift and start again. |
| Does not start on Mac or Linux | Not supported: the OR-Tools native package used here is for Windows. |
