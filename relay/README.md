# The report desk

The "Bugs and ideas" form in the app sends to this small script. It runs on Cloudflare Workers, checks what comes in and
writes it onto this project's GitHub issue list. Only the script knows the GitHub key. Nothing in this folder ends up in the app.

## Setting it up, once, in the browser

1. **GitHub key.** On github.com: your picture > Settings > Developer settings > Personal access tokens > Fine-grained tokens >
   Generate new token. Repository access: "Only select repositories", and pick AT-Trail-Companion. Permissions > Repository
   permissions > Issues: "Read and write". Nothing else. Copy the key; GitHub shows it once.
2. **Cloudflare.** Workers & Pages > Create application > GitHub > this repository. Name `at-companion-post`, no build command,
   deploy command `npx wrangler deploy`, and under the advanced settings **root directory `relay`**.
3. **Hand it the key.** In the new worker: Settings > Variables and Secrets > Add: type Secret, name `GITHUB_KEY`, value the key
   from step 1. Never write the key into a file here.
4. **Check.** The worker's address opened in a browser answers `{"error":"only reports"}`. That address must match `REPORT_URL`
   in `app/build.gradle.kts`.

With a terminal instead of step 2 and 3: `npx wrangler login`, `npx wrangler deploy`, `npx wrangler secret put GITHUB_KEY`.

## Good to know

- The issue list needs three labels: `from the app`, `bug`, `idea`.
- The key runs out on the day chosen in step 1. Then the form says the report desk could not take it (502). Make a new key and
  repeat step 3. The app needs no update.
- To stop all reports at once, delete the worker in the Cloudflare dashboard, or the key on GitHub.
- One sender gets two reports a minute through, everybody together twenty.
- An issue holds what the hiker typed and what the form shows: app version, Android version, phone model, direction, map and
  barometer state, and the trail mile only if they switched it on. The sender's address is only used for counting.
- `tools/test/fake_server.mjs` runs this same script on a PC with a made-up GitHub, for testing.
