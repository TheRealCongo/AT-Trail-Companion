// Test stand-in for the two things the app talks to besides weather: the map download and the report desk.
// Usage: node tools/test/fake_server.mjs <path to at.pmtiles> [port] [cutfirst]
// GET /at.pmtiles      the map, with resume (Range) support. With "cutfirst" as third argument the first download is
//                      dropped after 40 MB, to test continuing
// POST /report         runs relay/worker.js itself, with a made-up GitHub that numbers issues from 101
import http from "node:http"
import fs from "node:fs"
import worker from "../../relay/worker.js"

const [mapPath, port = "8765", mode = ""] = process.argv.slice(2)
let cutNext = mode === "cutfirst"
const size = fs.statSync(mapPath).size
let issue = 100
const realFetch = globalThis.fetch
globalThis.fetch = async (url, init) => {
  if (!String(url).startsWith("https://api.github.com/")) return realFetch(url, init)
  console.log("ISSUE", init.body)
  return new Response(JSON.stringify({ number: ++issue }), { status: 201 })
}
const env = { GITHUB_KEY: "made-up", REPO: "test/test", EACH: { limit: async () => ({ success: true }) }, ALL: { limit: async () => ({ success: true }) } }

http.createServer(async (req, res) => {
  console.log(req.method, req.url, req.headers.range || "")
  if (req.method === "GET" && req.url.endsWith("/at.pmtiles")) {
    const m = /bytes=(\d+)-/.exec(req.headers.range || "")
    const start = m ? Number(m[1]) : 0
    res.writeHead(m ? 206 : 200, { "Content-Length": size - start, "Content-Type": "application/octet-stream", ...(m && { "Content-Range": `bytes ${start}-${size - 1}/${size}` }) })
    const cut = cutNext ? start + 40_000_000 : Infinity
    cutNext = false
    const stream = fs.createReadStream(mapPath, { start, end: Math.min(size, cut) - 1 })
    stream.on("end", () => { if (cut < size) res.destroy(); else res.end() })
    stream.pipe(res, { end: false })
    return
  }
  if (req.url === "/report") {
    const chunks = []
    for await (const c of req) chunks.push(c)
    const answer = await worker.fetch(new Request("http://relay/", { method: req.method, body: req.method === "POST" ? Buffer.concat(chunks) : undefined, headers: { "CF-Connecting-IP": "test" } }), env)
    res.writeHead(answer.status, { "Content-Type": "application/json" }); res.end(await answer.text())
    return
  }
  res.writeHead(404); res.end()
}).listen(Number(port), "127.0.0.1", () => console.log("listening", port))
