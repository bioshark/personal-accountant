-- Months stored without an end date get the default from PaymentsGenerator.resolveEndDate: three days before the last day of the next month,
-- moved back to Friday when that is a weekend. Replaces the EndDateBackfillRunner startup fix; dev and prod had no such rows when this was added.
update monthly_expense_entity
set end_date = case extract(iso_day_of_week from last_day(dateadd(month, 1, start_date)) - 3)
                   when 6 then last_day(dateadd(month, 1, start_date)) - 4
                   when 7 then last_day(dateadd(month, 1, start_date)) - 5
                   else last_day(dateadd(month, 1, start_date)) - 3
    end
where end_date is null
  and start_date is not null;
