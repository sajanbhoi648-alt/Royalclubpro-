// Passenger start file. If the API cannot load, report the error over HTTP.
const port = Number(process.env.PORT || 4000);

async function main() {
  try {
    await import("./src/server.js");
  } catch (error) {
    console.error("STARTUP ERROR:", error);
    const text = "STARTUP ERROR\n" + (error && (error.stack || error.message || String(error)));
    const http = await import("node:http");
    http
      .createServer((_req, res) => {
        res.writeHead(500, { "content-type": "text/plain; charset=utf-8" });
        res.end(text);
      })
      .listen(port, "0.0.0.0");
  }
}

main();
