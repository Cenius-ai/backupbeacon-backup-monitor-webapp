# Using Backupbeacon

A walkthrough of the flows that ship in this build, signed in as the demo operator
(`cenius@cenius.ai` / `cenius`).

## 1. Read the dashboard

`/` is the health view. Everything on it is derived from stored runs — no scheduler, no polling.

- **Needs attention (anchor cell)** lists every job that is stale or failing, with how long ago its
  last success was, and links straight to the job.
- **Jobs / Healthy / Stale / Failing** are counts over the jobs below. "Stale" means the newest
  *successful* run is older than that job's stale-after window. "Failing" means the newest run failed.
  A job can be both, in which case it is counted in both columns and never in Healthy.
- **Latest snapshot size** totals the newest run's size per job; **snapshots** totals the reported
  snapshot counts.
- **Job health** is the dense list: a freshness meter fills toward the stale threshold, so a job at
  80% of its window looks nearly empty of margin before it turns amber.
- **Recent activity** is the newest ten runs across every job, with duration, size and message.

## 2. Manage jobs

`/jobs` lists every monitored repository with its stale window, snapshot count and last status.

- **New job** (`/jobs/new`) — name (unique, case-insensitive), repository, optional notes, stale-after
  hours and the four retention counts. Validation is server-side: a blank name, a duplicate name or a
  stale window outside 1–8760 hours re-renders the form with the message at the field and every value
  you typed still in place.
- **Save** lands on the job's detail page and shows its **API token exactly once**. Copy it then; the
  database only keeps a SHA-256 digest.
- **Edit** (`/jobs/{id}/edit`) is the same form, pre-filled. Changing the name also regenerates the
  slug and therefore the ingest URL.
- **Delete** asks for confirmation (or simply posts, if JavaScript is off) and removes the job plus
  every recorded run.

## 3. Record a run

On a job page, the **Record a run** form takes a status, a start time (UTC), a duration in seconds, a
size in MB and an optional message.

- Blank duration/size are treated as `0`.
- A negative size or duration is rejected with an inline message, nothing is stored, and your other
  values stay in the form.
- The run appears at the top of the history immediately, formatted as `6m 52s` and `700 MB`.
- A job with no runs shows guidance plus the ready-made `curl` snippet instead of an empty table.

History is append-only: there is no edit or delete for a run. A later run with a fresh success clears
the stale flag on the next page load.

## 4. Push runs from your backup script

Each job owns one token and one ingest URL (`POST /api/ingest/{slug}`). The job page shows the exact
`curl` call, including the token when it was just created or rotated.

```bash
curl -X POST http://localhost:8080/api/ingest/nightly-photos \
  -H 'Content-Type: application/json' \
  -H 'X-Api-Token: bb_…' \
  -d '{"status":"SUCCESS","startedAt":"2026-05-14T03:12:00Z","durationSeconds":412,
       "sizeBytes":734003200,"snapshotCount":7,"message":"snapshot a1b2c3d4 saved"}'
```

- `201` returns the created run and makes it the newest history entry (source "Ingest API").
- `snapshotCount` is written back to the job, so the retention block stays current without a second
  call.
- `401` for a wrong or stale token, `404` for an unknown slug, `400` for malformed JSON or an
  out-of-range field (with a `fields` map naming what to fix).
- **Rotate token** invalidates the previous token immediately and shows the new one once.

## 5. Read a job's retention block

The detail page lists keep-last / keep-daily / keep-weekly / keep-monthly next to the reported
snapshot count. When the count exceeds `keep-last`, an amber hint explains that a prune is due (or
that the policy needs raising).

## 6. Sign out

**Sign out** in the top bar posts to `/logout`, invalidates the session server-side and returns you to
the sign-in card. Revisiting any page afterwards redirects back to `/login` and remembers where you
were heading.
