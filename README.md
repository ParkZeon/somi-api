# somi-mcp

[![CI](https://github.com/ParkZeon/somi-mcp/actions/workflows/ci.yml/badge.svg)](https://github.com/ParkZeon/somi-mcp/actions/workflows/ci.yml)

A read-only [MCP](https://modelcontextprotocol.io) server that lets Claude query my personal data (budget, wishlist, notes, job applications) through tested Java code instead of reading the raw files. Built with Spring Boot and Spring AI.

## Why

My data lives in SOMI-OS, a private repo of JSON and Markdown files behind a few hand-built dashboards. Without this server, asking "how is my budget this month?" means the model reads the whole finance file and does the arithmetic itself. That costs tokens, and it can add wrong, read the wrong file, or apply a rule differently each time.

So the server is a contract for how the AI gets data:

| Decision | Reason |
|---|---|
| **Code does the maths** | Totals and rules (for example, transit fares are exempt from the daily spending cap) are Java with unit tests, so the same data always gives the same answer. |
| **Read-only** | No tool can change a file. |
| **Fail loudly** | Each data file carries an `app` id that is checked before reading. A wrong or missing file is an error, because a wrong number is worse than no number. |
| **Say how old the data is** | Correct maths on week-old data still misleads. The budget tool reports the date of the newest expense, and when that is more than 3 days old it returns today's spend as unknown rather than 0. |
| **Localhost only** | The server is not reachable from other machines. |

Measured on 2026-12-21: the finance file was 95.7 KB (8 months, 201 expense rows); the answer for one month was 886 bytes, about 100 times smaller.

## Sample output

`budget_month_summary` on made-up data, called on 2026-12-21 with nothing logged since 12-10 (shortened):

```json
{
  "month": "2026-12",
  "expensesThb": 770,
  "totalOutThb": 1969,
  "netThb": 28031,
  "today": "2026-12-21",
  "todaySpent": null,
  "daysOverCap": ["2026-12-10"],
  "transitThb": 200,
  "freshness": {
    "asOf": "2026-12-10",
    "ageDays": 11,
    "stale": true,
    "warning": "The newest entry is dated 2026-12-10 (11 days ago). Report these numbers as of 2026-12-10, not as today's."
  }
}
```

## Tools

| Tool | What it does |
|---|---|
| `get_daily_note(date?)` | Reads `knowledge/admin/daily-notes/YYYY/MM-Month/YYYY-MM-DD.md` (defaults to today) |
| `budget_month_summary(month?)` | Month totals from the budget dashboard: income, expenses, paid fixed costs, debt, net, spend by wallet, daily-cap check, 5 largest expenses |
| `list_wishlist(status?)` | Wishlist items by priority, with budget, reasons, concerns and a 30-day review flag (`active` by default) |
| `dev_skills_status()` | Current roadmap chapter, overdue and next milestones, days to deadline, target-job readiness and gaps |
| `job_applications(status?)` | This year's job applications, newest first, with commute details and a count per status |

## Run

Needs Java 21. On macOS: `brew install --cask temurin@21`.

```bash
./run.sh                      # http://127.0.0.1:8080/mcp (localhost only)
SOMI_ROOT=/path/to/SOMI-OS ./run.sh
```

Connect Claude Code (once, from the SOMI-OS folder):

```bash
claude mcp add --transport http somi http://127.0.0.1:8080/mcp
```

## Stack

Java 21, Spring Boot 4.1, Spring AI 2.0 MCP server (Streamable HTTP), JUnit 5, GitHub Actions CI (`./mvnw verify` on every PR and push to main).

## Limits

- Only the budget tool reports freshness so far.
- The budget rules exist twice, in the dashboard's JavaScript and in this server, and are kept in step by hand.
- Claude Code running inside SOMI-OS can still open the files directly; the read-only limit only binds clients that reach the data through this server.
- No remote access and no authentication.

## Next

- Freshness on the other tools.
- Remote access, which needs HTTPS, OAuth, and the data moved off local files.
- Write tools, only after the above.
