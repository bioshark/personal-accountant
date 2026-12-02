# Workflow Rules

## Priority

Bugs → data integrity → tech debt → operational → features. No new features while `backlog.md` has open items. Problems to fix live in
`.kiro/steering/backlog.md`; feature ideas live in `.kiro/steering/roadmap.md`.

## Collaboration

- The owner implements much of the work himself. When he asks for a review, check the change, run the tests, and point out problems
  without rewriting his code unless asked. When he asks to describe a problem, describe where and what, not the fix.
- The owner commits, pushes and releases. Do not commit or push. Before he commits, flag partially staged files.
- When a backlog item is verified done, delete it from `backlog.md`.

## Data safety

- Never touch the dev DB (`./data/`) or the prod DB (`/Users/sovarszkir/dev/personal/pac/data`) without explicit permission.
- To try a change against real data, copy the DB to `/tmp/<dir>/`, run the jar with
  `--server.port=81xx --spring.datasource.url=jdbc:h2:file:/tmp/<dir>/personal-accountant --spring.flyway.baseline-on-migrate=true --spring.flyway.baseline-version=1`,
  then kill the process and delete the copy. Check for stale processes on reused ports.

## Migrations

- Never edit an applied migration; add a new `V<n>__*.sql`. An IDE reformat of an applied migration changes its checksum and breaks boot.
- New migrations must run cleanly on both the dev and the prod DB (prod is at V3 until the next release applies V4 and V5).
- Before adding `CHECK` constraints, query DB copies for rows that would violate them.

## Verification

Run the test command from `tech.md` after every change and report the pass count. For UI changes, also boot on a DB copy and request the page.
