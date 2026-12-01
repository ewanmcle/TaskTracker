-- tables for TaskTracker (SQLite)
--
-- The app makes these itself the first time it runs (CREATE TABLE IF NOT EXISTS),
-- so you never have to run this file. It's here so the table design is easy to read.
-- It matches createTable() in UserDatabaseHandler.java and TaskListHandler.java.
--
-- Column names match fromResultSet() in User.java and taskFromRow() in TaskListHandler.java.
-- The tasks columns are the task.Field names in lowercase (CREATED_BY -> created_by).

-- made by UserDatabaseHandler
CREATE TABLE IF NOT EXISTS users (
    id            INTEGER PRIMARY KEY AUTOINCREMENT,
    username      TEXT NOT NULL UNIQUE,
    email         TEXT NOT NULL UNIQUE,
    password_hash TEXT NOT NULL,              -- SHA-256 hash, never the real password
    date_created  DATE NOT NULL
);

-- made by TaskListHandler
-- created_by and assigned_to hold usernames from the users table.
-- There are no FOREIGN KEY constraints: SQLite ignores them unless they're switched on,
-- and the app only ever offers real usernames in the Assign list.
-- Dates are saved as text like 2026-11-16.
CREATE TABLE IF NOT EXISTS tasks (
    id            INTEGER PRIMARY KEY AUTOINCREMENT,
    name          TEXT NOT NULL DEFAULT '',
    description   TEXT,
    created_by    TEXT NOT NULL DEFAULT '',
    assigned_to   TEXT,                                          -- null means nobody
    date_created  TEXT NOT NULL DEFAULT (date('now', 'localtime')),
    date_finished TEXT,                                          -- null until COMPLETE
    due_date      TEXT,                                          -- null if no due date
    priority      TEXT NOT NULL DEFAULT 'LOW',                   -- LOW, MEDIUM, HIGH
    status        TEXT NOT NULL DEFAULT 'NOT_STARTED'            -- NOT_STARTED, WIP, COMPLETE
);
