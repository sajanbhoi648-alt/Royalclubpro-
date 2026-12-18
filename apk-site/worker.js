export default {
  async fetch(request, env) {
    const url = new URL(request.url);
    const isApk = url.pathname.endsWith(".apk");

    if (isApk) {
      const range = request.headers.get("Range");
      if (range) {
        const asset = await env.ASSETS.fetch(new Request(url.origin + url.pathname));
        if (!asset.ok) return asset;
        const buffer = await asset.arrayBuffer();
        const size = buffer.byteLength;
        const match = /^bytes=(\d*)-(\d*)$/.exec(range.trim());
        if (!match) {
          return new Response(buffer, {
            status: 200,
            headers: {
              "Content-Type": "application/vnd.android.package-archive",
              "Content-Length": String(size),
              "Accept-Ranges": "bytes",
              "Content-Disposition": 'attachment; filename="royalclub-3.62.apk"',
            },
          });
        }
        let start = match[1] === "" ? size - Number(match[2]) : Number(match[1]);
        let end = match[1] === "" || match[2] === "" ? size - 1 : Number(match[2]);
        start = Math.max(0, start);
        end = Math.min(size - 1, end);
        if (start > end || start >= size) {
          return new Response(null, {
            status: 416,
            headers: { "Content-Range": `bytes */${size}` },
          });
        }
        const chunk = buffer.slice(start, end + 1);
        return new Response(chunk, {
          status: 206,
          headers: {
            "Content-Type": "application/vnd.android.package-archive",
            "Content-Length": String(chunk.byteLength),
            "Content-Range": `bytes ${start}-${end}/${size}`,
            "Accept-Ranges": "bytes",
            "Content-Disposition": 'attachment; filename="royalclub-3.62.apk"',
            "Cache-Control": "public, max-age=3600",
          },
        });
      }
    }

    const response = await env.ASSETS.fetch(request);
    if (isApk) {
      const headers = new Headers(response.headers);
      headers.set("Accept-Ranges", "bytes");
      headers.set("Content-Disposition", 'attachment; filename="royalclub-3.62.apk"');
      return new Response(response.body, { status: response.status, headers });
    }
    return response;
  },
};
