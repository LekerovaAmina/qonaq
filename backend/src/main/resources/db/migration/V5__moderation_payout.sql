-- Модерация: блокировка хозяев/гидов и жалобы на них; реквизиты для выплат
alter table users add column blocked boolean not null default false;
alter table users add column blocked_reason text;
alter table users add column payout_details text;

create table host_reports (
    id uuid primary key default gen_random_uuid(),
    host_id uuid not null references users(id),
    reporter_id uuid not null references users(id),
    experience_id uuid references experiences(id),
    reason varchar(40) not null,          -- RUDE | NOT_AS_DESCRIBED | NO_SHOW | UNSAFE | OTHER
    comment text,
    created_at timestamptz not null default now(),
    unique (reporter_id, host_id, experience_id)
);
create index idx_host_reports_host on host_reports(host_id);
