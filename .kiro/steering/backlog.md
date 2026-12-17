---
inclusion: manual
---

# Backlog (problems to fix before new features)

Work top to bottom, one item at a time. Each item says where the problem is and what it causes; the fix is up to the owner.
Delete an item once it is done and tested. Feature ideas live in `roadmap.md`.

## 3. Persistence & architecture

- [ ] **The month page loads the same month seven times.**
    - Where: `ExpenseWebController.detail` calls `getExpense`, `getPendingPayments`, `getTotalPendingPayments`, the three budget getters and
      `getProjectedSpending`; each runs its own transaction and re-reads the month and its lazy collections.
    - Effect: 19 queries per month page (14 with the old EAGER mapping); constant per month, does not grow with history.
- [ ] **`EndDateBackfillRunner` does a migration's job at startup.**
    - Effect: a one-off data fix runs on every boot and isn't recorded in the Flyway history.
- [ ] **`detail.html` is large and repetitive.**
    - Effect: repeated cards/modals and inline CSS/JS make every UI change harder.

## 4. Operational

- [ ] **README is only a title.**
    - Missing: setup, running, DB backup/recovery, migrations, release, local-only security note.
- [ ] **IDE reformat can change applied migrations.**
    - Where: reformat-on-commit includes `src/main/resources/db/migration`.
    - Effect: a changed checksum breaks boot (happened with V4).

## 5. Security (before any use beyond this machine)

- [ ] **Server isn't bound to localhost.** No `server.address`, so it listens on all interfaces.
- [ ] **H2 console is always on.** `spring.h2.console.enabled=true` in the default profile.
- [ ] **DB uses `sa` with an empty password.**
- [ ] **No authentication and no CSRF protection** on pages and mutation endpoints.
- Blocks: distributing the app to others, a remote DB, a PWA for others, the iOS companion.
