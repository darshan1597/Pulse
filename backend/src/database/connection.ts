import fs from "node:fs";
import path from "node:path";
import Database from "better-sqlite3";
import { schema } from "./schema.js";

export type PulseDatabase = Database.Database;

const ensureParentDirectory = (databasePath: string) => {
  if (databasePath === ":memory:") {
    return;
  }

  fs.mkdirSync(path.dirname(path.resolve(databasePath)), { recursive: true });
};

export const openDatabase = (databasePath: string): PulseDatabase => {
  ensureParentDirectory(databasePath);

  const database = new Database(databasePath);
  database.pragma("foreign_keys = ON");
  database.pragma("busy_timeout = 5000");

  if (databasePath !== ":memory:") {
    database.pragma("journal_mode = WAL");
  }

  database.exec(schema);
  return database;
};

