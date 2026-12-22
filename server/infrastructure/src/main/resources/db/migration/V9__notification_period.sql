alter table notifications
    add column period_year integer check (period_year > 1900),
    add column period_term integer check (period_term > 0),
    add constraint notifications_period_whole check ((period_year is null) = (period_term is null));
