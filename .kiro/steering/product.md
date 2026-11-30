# Product

Personal Accountant is a local-first, single-user web app for tracking one person's monthly money: income, spending by type, budgets,
savings and recurring payments. It runs on the owner's machine against a local H2 file database; there are no other users and no remote access.

## Core concepts

- **Month (monthly expense):** a date range (usually ~27th to ~26th of the next calendar month, configurable) identified by its `YearMonth`.
  Month date ranges must never overlap.
- **Payment types:** `FIXED` (rent, utilities), `LEISURE` (wants), `SAVING` (money put aside) and `DAILY` (day-to-day spending).
- **Budgets:** each month has a Fixed, Leisure and Saving budget. Daily spending has no budget; it has a per-day allocation instead (10 on weekdays,
  100 on Saturdays).
- **Day done:** a day marked done counts its actual daily spend instead of its allocation in the projection.
- **Projected cash left:** income minus, for each budget, the larger of planned and spent, minus the daily allocation adjusted by done days.
  It converges to the actual cash left as the month fills in.
- **Spending split:** Living (Fixed + Daily), Leisure and Saving (Saving + cash left) as percentages of income.
- **Savings allocation:** named shares (percentages) of cash left; the rest is "Unallocated". Shares never exceed 100%.
- **Recurring templates:** Fixed, Saving or Leisure payments that are pulled into a month as pending payments and raise that type's budget.
  Daily templates cannot be created; existing ones are kept but cannot be pulled.
- **Pending payment:** a pulled template waiting to be paid (becomes a payment with the actual amount) or skipped (lowers the budget).
- **Closed month:** a month marked done is read-only until reopened; every mutation is rejected with `MonthClosedException`.
- **Categories:** free-text, stored in a lookup table and offered as suggestions.

## Product rules

- Correctness of money and dates comes before features: invalid input is rejected with a clear message, never a 500 or silent corruption.
- The owner's real data is precious. The production DB lives in `/Users/sovarszkir/dev/personal/pac/data`; nothing may touch it without
  explicit permission.
- The app is local-only until the Security section of `.kiro/steering/backlog.md` is done. That work blocks distributing it to others,
  a remote DB, a PWA for others and an iOS companion.
