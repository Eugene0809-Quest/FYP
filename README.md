# SmartShift

Constraint-based shift scheduling and payroll for a single-outlet SME
(BCS 3113 Final Year Project, Quest International University).
Demo company: **EugeneFood**, a fictional restaurant in Ipoh. All data in this project is invented.

SmartShift builds a weekly roster with the CP-SAT solver of Google OR-Tools,
then calculates payroll directly from that roster.

## What you need (Windows 10 or 11)

| Item | Version | Check it with |
|---|---|---|
| Java JDK | 21 or newer | `java -version` |
| Apache Maven | 3.9 or newer | `mvn -v` |
| MySQL Server and client | 8.0 | `mysql --version` |
| Internet | first run only (downloads libraries) | |

SmartShift runs on Windows only, because the OR-Tools native solver package used here is for Windows.

## Quick start

1. Install the three programs above.
2. Double-click **`setup_database.bat`** once. It builds the `smartshift` database and loads the demo company.
3. If your MySQL `root` account has a password, store it in the Windows environment variable `SMARTSHIFT_DB_PASSWORD`
   (steps in [docs/INSTALL.md](docs/INSTALL.md)). Never write the password into a file.
4. Double-click **`start.bat`**. The first run downloads libraries and can take a few minutes.
5. Log in as `admin` / `admin123`.

Windows may warn that the publisher of `start.bat` could not be verified. The file is not signed.
You can open it in Notepad first: it is plain text. Click **Run** to continue.
Keep `start.bat` inside this folder. Do not copy it elsewhere; make a shortcut instead
(right-click it, then Send to, then Desktop).

## Demo logins (change before any real use)

| User | Password | Role |
|---|---|---|
| `admin` | `admin123` | Administrator |
| `aisha`, `ben`, `chong`, `devi`, `farid`, `eugene`, `ali`, `nuraina`, `priya`, `kaixuan`, `hafiz` | `staff123` | Staff |

Suggested demo week: **Monday 21/12/2026** (Christmas Day is a stored public holiday;
Nur Aina has approved leave on Tuesday; Ben has a pending leave request for Wednesday that you can approve).

## What it does

- Login for administrators and staff; change password.
- Employee registration and editing, job positions, weekly availability, shift preferences.
- Leave requests from staff, approved, rejected or cancelled by the administrator; approved leave removes availability.
- **Automatic roster** with CP-SAT: five hard constraints (availability, role match, shift coverage, no overlapping shifts,
  weekly hour cap) plus a weekly rest day, and a weighted objective (unfilled positions, rate-weighted labour cost,
  workload balance within each role, preferences). The weights can be edited in ringgit on the Solver Weights tab.
- **Manual roster** with validation warnings.
- **Compliance check**: an independent audit of every roster against the hard rules.
- **Payroll** calculated from the roster: regular pay, overtime at 1.5x, public holidays at 2x,
  and estimated employee and employer EPF, SOCSO and EIS contributions.
- Save a roster, publish it to staff, unpublish, delete an unpublished roster; staff see only published rosters in **My Schedule**.

## Known limitations

- Payroll figures are **estimates**, not payslips: EPF, SOCSO and EIS use flat percentages, not the official wage tables;
  PCB income tax is not included; Sabah and Sarawak rules are not modelled.
- Passwords are stored as unsalted SHA-256 hashes (acceptable for a prototype, not for production).
- Single outlet, one week at a time, synthetic data only.
- Windows only.

## Run the tests

```
mvn test
```

64 unit tests (payroll, solver cost and coverage, solver weights, compliance, manual validation, evaluation harness).
The solver tests need the OR-Tools native library that Maven downloads on the first build.

## Folder contents

```
start.bat              starts the application
setup_database.bat     builds the database and loads the demo company
pom.xml                Maven build file
sql/                   database schema and demo data
src/main/java/...      application code (model, dao, solver, payroll, ui, eval)
src/test/java/...      unit tests
docs/INSTALL.md        step-by-step installation guide and troubleshooting
```

Package `eval` holds the evaluation harness used to compare the solver with rule-based baselines
(project research question 3). It is not needed to run the application.
