import { loadConfig } from "./config.js";
import { initDatabase } from "./db.js";
import { createKalarFlixServer } from "./server.js";

const config = loadConfig();
const db = initDatabase(config.databasePath);
const { server, isHttps } = createKalarFlixServer({ db, config });

server.listen(config.port, config.host, () => {
  const proto = isHttps ? "https" : "http";
  console.log(`KALAR FLIX Backend listening on ${proto}://${config.host}:${config.port}`);
});

for (const sig of ["SIGINT", "SIGTERM"]) {
  process.on(sig, () => {
    server.close(() => {
      db.close();
      process.exit(0);
    });
  });
}
