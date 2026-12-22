create table password_resets
(
    id         uuid primary key,
    user_id    bigint      not null references users (id) on delete cascade,
    token_hash bytea       not null unique,
    expires_at timestamptz not null,
    used_at    timestamptz,
    created_at timestamptz not null default now()
);

create index password_resets_user_id_idx on password_resets (user_id);
