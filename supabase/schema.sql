-- TruckTrack schema for Supabase. Paste into the SQL editor and run once.
-- Safe to re-run: every statement uses "if not exists" or drops its policy first.
--
-- IDs are text because the app creates its own IDs. truck_id is plain text with
-- no foreign key to trucks yet, because the development truck "truck-1" has no row.

-- ---------------------------------------------------------------------------
-- In use now: menu management and the sales summary
-- ---------------------------------------------------------------------------

create table if not exists menu_items (
    id                text primary key,
    truck_id          text        not null,
    name              text        not null,
    description       text        not null default '',
    price_cents       bigint      not null check (price_cents > 0),
    image_reference   text        not null default '',
    available         boolean     not null default true,
    archived          boolean     not null default false,
    category          text        not null default 'Other',
    prep_time_minutes integer     not null default 0 check (prep_time_minutes >= 0),
    created_at        timestamptz not null default now()
);
create index if not exists menu_items_truck_id_idx on menu_items (truck_id);

create table if not exists completed_sales (
    id           text primary key,
    truck_id     text        not null,
    completed_at timestamptz not null
);
create index if not exists completed_sales_truck_id_idx on completed_sales (truck_id);

create table if not exists sale_lines (
    sale_id          text    not null references completed_sales (id) on delete cascade,
    line_no          integer not null,
    item_id          text    not null,
    name_at_purchase text    not null,
    unit_price_cents bigint  not null check (unit_price_cents >= 0),
    quantity         integer not null check (quantity > 0),
    primary key (sale_id, line_no)
);

-- ---------------------------------------------------------------------------
-- Suggestions only: each area's owner can change or replace these.
-- ---------------------------------------------------------------------------

-- Accounts (Talha). owners.username is stored lower case.
create table if not exists trucks (
    id       text primary key,
    owner_id text not null,
    name     text not null,
    cuisine  text not null default ''
);

create table if not exists owners (
    id            text primary key,
    username      text not null unique,
    password_hash text not null,
    display_name  text not null default '',
    email         text not null default '',
    truck_id      text not null
);

-- Ordering (Sophie)
create table if not exists orders (
    id           text primary key,
    truck_id     text        not null,
    number       integer     not null,
    status       text        not null,
    notes        text        not null default '',
    placed_at    timestamptz not null default now(),
    ready_at     timestamptz,
    completed_at timestamptz,
    updated_at   timestamptz not null default now()
);
create index if not exists orders_truck_id_idx on orders (truck_id);
-- Projects created from an older copy of this file: add the newer columns.
alter table orders add column if not exists ready_at timestamptz;
alter table orders add column if not exists completed_at timestamptz;

create table if not exists order_items (
    order_id         text    not null references orders (id) on delete cascade,
    line_no          integer not null,
    item_id          text    not null,
    name_at_order    text    not null,
    unit_price_cents bigint  not null,
    quantity         integer not null check (quantity > 0),
    note             text    not null default '',
    primary key (order_id, line_no)
);
alter table order_items add column if not exists note text not null default '';

-- ---------------------------------------------------------------------------
-- Row Level Security
-- !!! DEVELOPMENT ONLY: these policies let anyone with the anon key read and
-- !!! write every row. Tighten them (e.g. by truck_id = the logged-in truck)
-- !!! once login exists. Note that owners.password_hash is readable too.
-- ---------------------------------------------------------------------------

do $$
declare
    t text;
begin
    foreach t in array array['menu_items', 'completed_sales', 'sale_lines',
                             'trucks', 'owners', 'orders', 'order_items'] loop
        execute format('alter table %I enable row level security', t);
        execute format('drop policy if exists dev_anon_all on %I', t);
        execute format('create policy dev_anon_all on %I for all to anon using (true) with check (true)', t);
    end loop;
end
$$;
