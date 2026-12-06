import { createApp } from "./app.js";
import { env } from "./config/env.js";
import { openDatabase, seedDatabase } from "./database/index.js";

const database = openDatabase(env.DATABASE_PATH);
seedDatabase(database);
const app = createApp({ database });

const server = app.listen(env.PORT, () => {
  console.log(`Pulse API listening on http://localhost:${env.PORT}`);
});

const shutdown = () => {
  server.close(() => {
    database.close();
    process.exit(0);
  });
};

process.on("SIGINT", shutdown);
process.on("SIGTERM", shutdown);


