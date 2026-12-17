---
inclusion: manual
---

# Roadmap (feature ideas)

Not started. Start one only once `backlog.md` is cleared (see `workflow.md`).

## Site functionality

- Toggling a day done should not jump the page back to the top (annoying near the end of the month).
- Format all sums according to system locale settings (thousands separators).
- when deleting (income, savings, etc...) there is a web pop-up with localhost displayed there. we need a proper yes/no form for deletions.
- Add payments form should have a new Category selector: the existing categories should be displayed in a row as badgeds. at the end an empty edit
  field should still be visible in case the user wants to add a new one. more badges should be displayed on multi-row.

## Search

- Find a specific payment across all months; filter by description, category, amount range, date range.
- Implement with jOOQ: type-safe dynamic queries for the optional filters, and a deliberate learning goal.
  Flyway and the jOOQ dependency are in place; remaining is jOOQ codegen off the migrations, then the search query.
  `CategoryService` is a working example of manual `DSLContext` usage to build on.

## Export to Excel / PDF

- Export individual months to Excel / PDF.
- Export the entire DB to an Excel report with one sheet per month.

## DB management (UI)

- Load/switch database files from the main page.
- Backup/restore.
- Export full data as JSON.

## Tags & notes

- Flexible labels beyond categories.
- Free-text notes on payments.

## Multi-month views & charts

- Spending trends over time by category, income growth, month-over-month comparison.

## Bank import

- CSV/OFX import with column mapping.

## Reports

- PDF/CSV export for tax or personal review; monthly/yearly summaries.

## Installable app (PWA)

Make the Thymeleaf UI installable so it opens as a standalone window with a dock icon, without a second UI.

- `manifest.webmanifest` (name, icons, `"display": "standalone"`, theme colors, start URL), linked from `<head>`; icons 192px, 512px, maskable.
- A service worker for installability (later: offline shell, static asset caching).
- Chosen over a native JavaFX app (branch `exploration/javafx-desktop-ui`): single codebase, like Actual Budget.

## iOS companion

- A simple iOS app to record payments against a remote DB. Requires a remote DB option and the Security section of `backlog.md` first.
