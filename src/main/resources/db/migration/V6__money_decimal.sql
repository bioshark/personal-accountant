-- Store monetary values exactly to two decimal places instead of binary floating point.
update income_entity
set income_value = round(income_value, 2);
update monthly_expense_entity
set fixed_budget   = round(fixed_budget, 2),
    leisure_budget = round(leisure_budget, 2),
    saving_budget  = round(saving_budget, 2);
update payment_entity
set amount = round(amount, 2);
update pending_payment_entity
set amount = round(amount, 2);
update recurring_payment_template
set default_amount = round(default_amount, 2);

alter table income_entity
    alter column income_value set data type decimal(19, 2);

alter table monthly_expense_entity
    alter column fixed_budget set data type decimal(19, 2);
alter table monthly_expense_entity
    alter column leisure_budget set data type decimal(19, 2);
alter table monthly_expense_entity
    alter column saving_budget set data type decimal(19, 2);

alter table payment_entity
    alter column amount set data type decimal(19, 2);

alter table pending_payment_entity
    alter column amount set data type decimal(19, 2);

alter table recurring_payment_template
    alter column default_amount set data type decimal(19, 2);
