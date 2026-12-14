# ResultsHub - Student Results Management System

COMP 305 (Object Oriented Programming II, Java) group assignment, Kisii University.
A Java Swing desktop app backed by a MySQL database called `University`.

## What it does
- **Students:** view results, exam timetable and seat, send a complaint
- **Staff:** view and edit results of the papers they teach, faculty timetable
- **HoD:** department timetable, room allocation, department students
- **Admin:** allocate seats, register students and course units, assign lecturers

## How it is built (three layers)
`gui` (windows) -> `service` (SQL and rules) -> MySQL. Windows never talk to the database directly.

```
src/
  entity/     data classes from the design plan
  service/    database connection, queries, rules
  gui/        Swing windows and panels
  Main.java   start the app here
database/     SQL files
docs/         team guide (PDF)
```

## Run it
1. Install MySQL 8.0.16 or newer and start the server.
2. Create/use the `University` database and make sure its schema matches the SQL used by the services. This checkout does not contain the original full schema or seed scripts, so it cannot initialize a blank database by itself.
3. Copy `db.properties.example` to `db.properties` in the project root and set your local MySQL username and password. `db.properties` is ignored by Git.
4. MySQL Connector/J is included under `lib/` and referenced by the IntelliJ project configuration.
5. Build the project and run `Main`.

`database/schema_additions.sql` contains the supplied room allocation, seat allocation, and complaint table definitions. It is an additions script, not a full schema or an automatic migration. Check its prerequisite tables and key columns against your existing database before running it; the current Java services still expect some older column names and need alignment with the confirmed schema.

## Test logins
Password = the username in lowercase. You are asked to set a new password at first login.

| Role | Username |
|---|---|
| Admin | `admin` |
| Student | `inp/0020/22` |
| Lecturer | `ann.moore` |
| HoD | `grant.mercer` |

See `docs/ResultsHub_Project_Guide.pdf` for the full explanation.
