-- Database backstop for the service-level validation: money is never negative, saving shares stay within 0-100%.
-- Constraint names match the @CheckConstraint annotations on the entities. Existing dev and prod data was checked for violations before adding.

alter table income_entity
    alter column income_value set not null;
alter table income_entity
    add constraint chk_income_value_non_negative check (income_value >= 0);

alter table payment_entity
    alter column amount set not null;
alter table payment_entity
    add constraint chk_payment_amount_non_negative check (amount >= 0);

alter table pending_payment_entity
    add constraint chk_pending_amount_non_negative check (amount >= 0);

alter table recurring_payment_template
    add constraint chk_template_default_amount_non_negative check (default_amount >= 0);

alter table saving_entity
    add constraint chk_saving_percentage_range check (percentage >= 0 and percentage <= 100);

alter table monthly_expense_entity
    add constraint chk_fixed_budget_non_negative check (fixed_budget >= 0);
alter table monthly_expense_entity
    add constraint chk_leisure_budget_non_negative check (leisure_budget >= 0);
alter table monthly_expense_entity
    add constraint chk_saving_budget_non_negative check (saving_budget >= 0);
