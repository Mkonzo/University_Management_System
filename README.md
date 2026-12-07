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
1. Install MySQL 8.0.16 or newer and start it.
2. Run the SQL files in `database/` in this order:
   `schema.sql`, `seed.sql`, `add_tables.sql`, `add_tables_v2.sql`, `add_tables_v3.sql`
3. Copy `db.properties.example` to `db.properties` (beside `src`) and enter your MySQL password.
4. Add the MySQL driver (`mysql-connector-j` jar) to the project: File > Project Structure > Libraries.
5. Build the project and run `Main`.

## Test logins
Password = the username in lowercase. You are asked to set a new password at first login.

| Role | Username |
|---|---|
| Admin | `admin` |
| Student | `INP15/0020/22` |
| Lecturer | `ann.moore` |
| HoD | `grant.mercer` |

See `docs/ResultsHub_Project_Guide.pdf` for the full explanation.
