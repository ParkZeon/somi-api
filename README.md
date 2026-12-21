# somi-api

[![CI](https://github.com/ParkZeon/somi-api/actions/workflows/ci.yml/badge.svg)](https://github.com/ParkZeon/somi-api/actions/workflows/ci.yml)

SOMI MCP server: a Spring Boot + Spring AI service that exposes the boss's SOMI-OS data to Claude as MCP tools.

## Tools

| Tool | What it does |
|---|---|
| `get_daily_note(date?)` | Reads `knowledge/admin/daily-notes/YYYY/MM-Month/YYYY-MM-DD.md` (defaults to today) |
| `budget_month_summary(month?)` | Month totals from the budget dashboard: income, expenses, paid fixed costs, debt, net, spend by wallet, daily-cap check, 5 largest expenses |
| `list_wishlist(status?)` | Wishlist items by priority, with budget, reasons, concerns and a 30-day review flag (`active` by default) |
| `dev_skills_status()` | Current roadmap chapter, overdue and next milestones, days to deadline, target-job readiness and gaps |
| `job_applications(status?)` | This year's job applications, newest first, with commute details and a count per status |

All tools are read-only. Each reads a dashboard JSON from SOMI-OS and checks its `app` id first, so a wrong or missing file gives a clear error instead of wrong numbers.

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

## Roadmap

See `knowledge/dev-skills/somi-api-practice-plan.md` in SOMI-OS.
