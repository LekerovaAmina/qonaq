-- Qonaq: схема БД. Деньги — bigint в тиынах, время — timestamptz (UTC).

create table users (
    id            uuid primary key default gen_random_uuid(),
    email         text not null unique,
    password_hash text not null,
    role          text not null check (role in ('TOURIST', 'HOST', 'GUIDE', 'ADMIN')),
    full_name     text not null,
    language      text not null default 'en',
    phone         text,
    city          text,
    bio           text,
    avatar_url    text,
    verified      boolean not null default false,
    created_at    timestamptz not null default now()
);

-- ---------- Карта Казахстана ----------

create table cities (
    id             uuid primary key default gen_random_uuid(),
    name_ru        text not null,
    name_en        text not null,
    name_zh        text,
    description_ru text,
    description_en text,
    lat            double precision not null,
    lng            double precision not null
);

create table parks (
    id               uuid primary key default gen_random_uuid(),
    name_ru          text not null,
    name_en          text not null,
    lat              double precision not null,
    lng              double precision not null,
    comfort_capacity integer not null check (comfort_capacity > 0),
    route_origin_lat double precision not null,
    route_origin_lng double precision not null
);

create table places (
    id                    uuid primary key default gen_random_uuid(),
    type                  text not null check (type in ('NATURE', 'CITY_SIGHT', 'MONUMENT')),
    city_id               uuid references cities (id),
    region                text,
    name_ru               text not null,
    name_en               text not null,
    name_zh               text,
    description_ru        text,
    description_en        text,
    tip_ru                text,
    tip_en                text,
    distance_from_city_km integer,
    photo_url             text,
    unesco                boolean not null default false,
    lat                   double precision not null,
    lng                   double precision not null,
    park_id               uuid references parks (id)
);
create index idx_places_type on places (type);
create index idx_places_city on places (city_id);

create table travel_rules (
    id              uuid primary key default gen_random_uuid(),
    category        text not null check (category in ('LAW', 'CUSTOM', 'TABLE', 'PRACTICAL')),
    is_do           boolean not null,
    title_ru        text not null,
    title_en        text not null,
    body_ru         text not null,
    body_en         text not null,
    fine_mrp        integer,
    repeat_fine_mrp integer,
    legal_ref       text,
    source_url      text,
    sort_order      integer not null default 0
);

-- ---------- Каталог ----------

create table experiences (
    id                   uuid primary key default gen_random_uuid(),
    owner_id             uuid not null references users (id),
    type                 text not null check (type in ('HOME_DINNER', 'MASTERCLASS', 'TOUR')),
    title                text not null,
    title_en             text,
    description          text,
    description_en       text,
    city                 text not null,
    lat                  double precision not null,
    lng                  double precision not null,
    meeting_point        text,
    price_per_guest_tiyn bigint not null check (price_per_guest_tiyn > 0),
    max_guests           integer not null check (max_guests > 0),
    duration_min         integer not null,
    languages            text,
    includes             text,
    photo_url            text,
    park_id              uuid references parks (id),
    is_published         boolean not null default true,
    rating_avg           double precision,
    rating_count         integer not null default 0,
    created_at           timestamptz not null default now()
);
create index idx_experiences_search on experiences (city, type, is_published);
create index idx_experiences_park on experiences (park_id);

create table tour_stops (
    id                   uuid primary key default gen_random_uuid(),
    experience_id        uuid not null references experiences (id) on delete cascade,
    order_no             integer not null,
    title                text not null,
    title_en             text,
    lat                  double precision not null,
    lng                  double precision not null,
    place_id             uuid references places (id),
    linked_experience_id uuid references experiences (id)
);
create index idx_tour_stops_exp on tour_stops (experience_id, order_no);

create table slots (
    id            uuid primary key default gen_random_uuid(),
    experience_id uuid not null references experiences (id) on delete cascade,
    starts_at     timestamptz not null,
    seats_total   integer not null check (seats_total > 0),
    -- Главная защита на уровне БД: мест не может стать меньше нуля
    seats_left    integer not null check (seats_left >= 0 and seats_left <= seats_total)
);
create index idx_slots_exp_time on slots (experience_id, starts_at);

-- ---------- Бронирование и оплата ----------

create table bookings (
    id          uuid primary key default gen_random_uuid(),
    slot_id     uuid not null references slots (id),
    tourist_id  uuid not null references users (id),
    guests      integer not null check (guests > 0),
    amount_tiyn bigint not null check (amount_tiyn > 0),
    status      text not null check (status in ('PENDING', 'CONFIRMED', 'COMPLETED', 'CANCELLED')),
    expires_at  timestamptz not null,
    created_at  timestamptz not null default now(),
    updated_at  timestamptz not null default now()
);
create index idx_bookings_tourist on bookings (tourist_id);
create index idx_bookings_pending on bookings (status, expires_at);

create table payments (
    id                  uuid primary key default gen_random_uuid(),
    booking_id          uuid not null unique references bookings (id),
    method              text check (method in ('CARD', 'ALIPAY', 'WECHAT')),
    amount_tiyn         bigint not null check (amount_tiyn > 0),
    refund_amount_tiyn  bigint,
    status              text not null check (status in ('PENDING', 'HELD', 'RELEASED', 'PAID_OUT', 'REFUNDED', 'FAILED', 'EXPIRED')),
    idempotency_key     text unique,
    provider_payment_id text unique,
    created_at          timestamptz not null default now(),
    updated_at          timestamptz not null default now()
);

create table payment_events (
    id          uuid primary key default gen_random_uuid(),
    payment_id  uuid not null references payments (id),
    from_status text,
    to_status   text not null,
    note        text,
    created_at  timestamptz not null default now()
);
create index idx_payment_events_payment on payment_events (payment_id, created_at);

create table payouts (
    id               uuid primary key default gen_random_uuid(),
    booking_id       uuid not null unique references bookings (id),
    host_id          uuid not null references users (id),
    host_amount_tiyn bigint not null,
    commission_tiyn  bigint not null,
    status           text not null check (status in ('PENDING', 'PAID')),
    created_at       timestamptz not null default now(),
    paid_at          timestamptz
);
create index idx_payouts_host on payouts (host_id);

-- ---------- Общение ----------

create table messages (
    id              uuid primary key default gen_random_uuid(),
    booking_id      uuid not null references bookings (id),
    sender_id       uuid not null references users (id),
    text_original   text not null,
    lang_original   text not null,
    text_translated text,
    lang_translated text,
    created_at      timestamptz not null default now()
);
create index idx_messages_booking on messages (booking_id, created_at);

create table reviews (
    id             uuid primary key default gen_random_uuid(),
    booking_id     uuid not null references bookings (id),
    experience_id  uuid not null references experiences (id),
    author_id      uuid not null references users (id),
    target_user_id uuid not null references users (id),
    rating         integer not null check (rating between 1 and 5),
    text           text,
    created_at     timestamptz not null default now(),
    unique (booking_id, author_id)
);
create index idx_reviews_experience on reviews (experience_id);

-- ---------- Нацпарки ----------

create table park_checkins (
    id            uuid primary key default gen_random_uuid(),
    park_id       uuid not null references parks (id),
    user_id       uuid not null references users (id),
    client_uuid   uuid not null unique,
    checked_in_at timestamptz not null
);
create index idx_checkins_park_time on park_checkins (park_id, checked_in_at);

create table park_issues (
    id          uuid primary key default gen_random_uuid(),
    park_id     uuid not null references parks (id),
    user_id     uuid not null references users (id),
    type        text not null check (type in ('TRASH', 'TOILET', 'OTHER')),
    comment     text,
    photo_url   text,
    lat         double precision,
    lng         double precision,
    status      text not null check (status in ('NEW', 'IN_PROGRESS', 'RESOLVED')),
    client_uuid uuid not null unique,
    created_at  timestamptz not null
);

create table park_load_snapshots (
    id             uuid primary key default gen_random_uuid(),
    park_id        uuid not null references parks (id),
    load_index     integer not null check (load_index between 0 and 100),
    traffic_factor double precision,
    bookings_count bigint not null,
    checkins_count bigint not null,
    calculated_at  timestamptz not null
);
create index idx_load_park_time on park_load_snapshots (park_id, calculated_at desc);
