// The report desk of AT Companion: takes a report from the app and writes it onto the project's issue list on GitHub.
// Runs as a Cloudflare Worker. The GitHub key is the secret setting GITHUB_KEY and appears in no file. See README.md.

const BODY_LIMIT = 8192
const MIN_LETTERS = 10
const MAX_LETTERS = 1000
const KINDS = { bug: "Bug", idea: "Idea" }
const FACTS = ["version", "android", "phone", "direction", "map", "barometer", "mile"]

export default {
  async fetch(request, env) {
    if (request.method !== "POST") return reply(405, { error: "only reports" })
    if (!env.GITHUB_KEY || !env.REPO || !env.EACH || !env.ALL) return reply(500, { error: "not set up" })

    // The sender's address is used only to count reports. It is not stored and not passed on.
    const sender = request.headers.get("CF-Connecting-IP") || "unknown"
    const one = await env.EACH.limit({ key: sender })
    const everyone = await env.ALL.limit({ key: "all" })
    if (!one.success || !everyone.success) return reply(429, { error: "too many" })

    const raw = await bodyText(request)
    if (raw === null) return reply(413, { error: "too large" })
    let report
    try { report = JSON.parse(raw) } catch { return reply(400, { error: "not a report" }) }
    const valid = report !== null && typeof report === "object" && typeof report.text === "string" &&
      typeof report.kind === "string" && Object.hasOwn(KINDS, report.kind)
    if (!valid) return reply(400, { error: "not a report" })
    if ([...report.text].length > MAX_LETTERS) return reply(413, { error: "too long" })
    const words = defuse(report.text)
    if (words.length < MIN_LETTERS) return reply(400, { error: "too short" })

    const about = report.about !== null && typeof report.about === "object" ? report.about : {}
    const facts = FACTS.map(name => `${(name + ":").padEnd(11)}${singleLine(about[name], 80, true) || "not said"}`)

    const github = await fetch(`https://api.github.com/repos/${env.REPO}/issues`, {
      method: "POST",
      headers: {
        "Authorization": `Bearer ${env.GITHUB_KEY}`,
        "Accept": "application/vnd.github+json",
        "Content-Type": "application/json",
        "User-Agent": "at-companion-relay",
      },
      body: JSON.stringify({
        title: `${KINDS[report.kind]}: ${singleLine(report.text, 70)}`,
        body: "Sent with the form in the app.\n\n" + fenced(words) + "\n\n" + fenced(facts.join("\n")),
        labels: ["from the app", report.kind],
      }),
    })
    if (github.status !== 201) {
      console.log("GitHub answered", github.status)
      return reply(502, { error: "not written down" })
    }
    return reply(201, { number: (await github.json()).number })
  },
}

function reply(status, body) {
  return new Response(JSON.stringify(body), { status, headers: { "Content-Type": "application/json" } })
}

// Reads the body, giving up the moment it passes the limit, whatever its header claims.
async function bodyText(request) {
  if (!request.body) return ""
  const chunks = []
  let total = 0
  for await (const chunk of request.body) {
    total += chunk.length
    if (total > BODY_LIMIT) return null
    chunks.push(chunk)
  }
  const joined = new Uint8Array(total)
  let offset = 0
  for (const chunk of chunks) { joined.set(chunk, offset); offset += chunk.length }
  return new TextDecoder().decode(joined)
}

// Text from strangers goes onto a public page: no mentions, no clickable links, no formatting, no invisible characters.
function defuse(text) {
  return text.normalize("NFC")
    .replace(/\r\n?/g, "\n")
    .replace(/[^\P{C}\n]/gu, "")
    .replace(/@/g, "(at)")
    .replace(/:\/\//g, ": //")
    .replace(/www\./gi, "www .")
    .replace(/`/g, "'")
    .replace(/\n{3,}/g, "\n\n")
    .trim()
}

// For a title, formatting characters are dropped. Inside a code block (plain) they are harmless and stay.
function singleLine(text, limit, plain = false) {
  if (typeof text !== "string") return ""
  const flat = defuse(text).replace(/\s+/g, " ")
  const letters = [...(plain ? flat : flat.replace(/[<>[\]*_#|\\]/g, ""))]
  return letters.length > limit ? letters.slice(0, limit - 3).join("") + "..." : letters.join("")
}

// Shown exactly as typed, in a code block, where GitHub formats nothing. Long lines are wrapped so they can be read.
function fenced(text) {
  const lines = text.split("\n").flatMap(line => line.match(/.{1,96}(?:\s|$)|.{1,96}/gu) || [""])
  return "```text\n" + lines.map(line => line.trimEnd()).join("\n") + "\n```"
}
