// Entry file for hosts that expect app.cjs (Hostinger Node.js apps).
// The real server code starts from src/server.js.
import("./src/server.js").catch((error) => {
  console.error(error);
  process.exit(1);
});
