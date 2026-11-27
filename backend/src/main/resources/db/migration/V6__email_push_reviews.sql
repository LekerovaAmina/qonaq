-- Подтверждение почты, сброс пароля, пуш-токены, скрытие отзывов
alter table users add column email_verified boolean not null default false;
update users set email_verified = true;               -- демо-аккаунты уже подтверждены
alter table users add column push_token text;

create table email_codes (
    id uuid primary key default gen_random_uuid(),
    user_id uuid not null references users(id),
    purpose varchar(20) not null,                     -- VERIFY | RESET
    code_hash text not null,                          -- храним только хэш кода
    expires_at timestamptz not null,
    attempts int not null default 0,
    used boolean not null default false,
    created_at timestamptz not null default now()
);
create index idx_email_codes_user on email_codes(user_id, purpose);

alter table reviews add column hidden boolean not null default false;
alter table reviews add column hidden_reason text;
