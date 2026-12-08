-- TruckTrack schema for Supabase. Paste the whole file into the SQL editor and run it.
-- Safe to re-run, and it upgrades a project made from an older copy of this file.
--
-- Before running it the first time, in the dashboard:
--   Authentication > Sign In / Providers > Email: turn OFF "Confirm email".
--   The app signs owners up with stand-in emails (username@trucktrack.app), so no
--   confirmation email could ever arrive.
--
-- How access works:
--   * Passwords live only in Supabase Auth. No table stores a password or a hash.
--   * Every owner row is tied to its Auth user (owners.auth_user_id).
--   * Row-level security lets a logged-in owner see and change only their own
--     owner row, their truck, and that truck's menu, orders and sales.
--   * The anon key (which ships inside the app) can't read any table. It can only
--     ask whether a username is taken, through username_taken().
--
-- IDs are text because the app makes its own IDs (UUIDs).

-- ===========================================================================
-- Tables
-- ===========================================================================

create table if not exists owners (
    id           text primary key,
    auth_user_id uuid unique default auth.uid() references auth.users (id) on delete cascade,
    username     text not null unique,
    display_name text not null default '',
    email        text not null default '',
    truck_id     text not null,
    created_at   timestamptz not null default now()
);

create table if not exists trucks (
    id         text primary key,
    owner_id   text not null,
    name       text not null,
    cuisine    text not null default '',
    created_at timestamptz not null default now()
);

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

create table if not exists orders (
    id           text primary key,
    truck_id     text        not null,
    number       integer     not null check (number > 0),
    status       text        not null,
    placed_at    timestamptz not null default now(),
    ready_at     timestamptz,
    completed_at timestamptz,
    updated_at   timestamptz not null default now()
);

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

-- One row per handed-over order. The sale keeps its own copy of the lines and
-- prices, so later menu changes never rewrite past sales.
create table if not exists completed_sales (
    id           text primary key,
    truck_id     text        not null,
    order_id     text,
    completed_at timestamptz not null
);

create table if not exists sale_lines (
    sale_id          text    not null references completed_sales (id) on delete cascade,
    line_no          integer not null,
    item_id          text    not null,
    name_at_purchase text    not null,
    unit_price_cents bigint  not null check (unit_price_cents >= 0),
    quantity         integer not null check (quantity > 0),
    primary key (sale_id, line_no)
);

-- ===========================================================================
-- Upgrades for projects made from an older copy of this file
-- ===========================================================================

-- Accounts move to Supabase Auth: no more password hashes in our tables.
alter table owners drop column if exists password_hash;
alter table owners add column if not exists auth_user_id uuid unique default auth.uid()
    references auth.users (id) on delete cascade;
alter table owners add column if not exists created_at timestamptz not null default now();
alter table trucks add column if not exists created_at timestamptz not null default now();

-- Orders need the times the app tracks, and each line's note.
alter table orders add column if not exists ready_at timestamptz;
alter table orders add column if not exists completed_at timestamptz;
alter table orders drop column if exists notes;
alter table order_items add column if not exists note text not null default '';

-- A sale now says which order it came from.
alter table completed_sales add column if not exists order_id text;

-- Remove rows nobody can own. Owners from before Supabase Auth can't log in any
-- more, and rows for trucks that aren't in this database (e.g. trucks that only
-- existed in someone's local accounts.json) can never be shown to anyone.
delete from owners where auth_user_id is null;
delete from trucks where owner_id not in (select id from owners);
delete from menu_items where truck_id not in (select id from trucks);
delete from orders where truck_id not in (select id from trucks);
delete from completed_sales where truck_id not in (select id from trucks);
update completed_sales set order_id = id
    where order_id is null and id in (select id from orders);

alter table owners alter column auth_user_id set not null;

-- ===========================================================================
-- Links between tables
-- ===========================================================================
-- trucks -> owners is enforced. owners.truck_id isn't, because sign up saves the
-- owner and the truck in two separate requests, so one of them always comes first.

do $$
begin
    if not exists (select 1 from pg_constraint where conname = 'trucks_owner_fk') then
        alter table trucks add constraint trucks_owner_fk
            foreign key (owner_id) references owners (id) on delete cascade;
    end if;
    if not exists (select 1 from pg_constraint where conname = 'menu_items_truck_fk') then
        alter table menu_items add constraint menu_items_truck_fk
            foreign key (truck_id) references trucks (id) on delete cascade;
    end if;
    if not exists (select 1 from pg_constraint where conname = 'orders_truck_fk') then
        alter table orders add constraint orders_truck_fk
            foreign key (truck_id) references trucks (id) on delete cascade;
    end if;
    if not exists (select 1 from pg_constraint where conname = 'orders_status_check') then
        alter table orders add constraint orders_status_check
            check (status in ('PLACED', 'IN_PROGRESS', 'READY', 'COMPLETED', 'CANCELLED'));
    end if;
    if not exists (select 1 from pg_constraint where conname = 'completed_sales_truck_fk') then
        alter table completed_sales add constraint completed_sales_truck_fk
            foreign key (truck_id) references trucks (id) on delete cascade;
    end if;
    if not exists (select 1 from pg_constraint where conname = 'completed_sales_order_fk') then
        alter table completed_sales add constraint completed_sales_order_fk
            foreign key (order_id) references orders (id) on delete set null;
    end if;
end
$$;

create index if not exists trucks_owner_id_idx on trucks (owner_id);
create index if not exists menu_items_truck_id_idx on menu_items (truck_id);
create index if not exists orders_truck_id_idx on orders (truck_id);
create index if not exists orders_truck_day_idx on orders (truck_id, placed_at);
create index if not exists completed_sales_truck_id_idx on completed_sales (truck_id);
create index if not exists completed_sales_order_id_idx on completed_sales (order_id);

-- ===========================================================================
-- Functions
-- ===========================================================================

-- The trucks the logged-in owner may use. Security definer, so policies can call
-- it without each table's policy recursing into the others.
create or replace function my_truck_ids()
returns setof text
language sql stable security definer set search_path = public
as $$
    select t.id from trucks t join owners o on o.id = t.owner_id where o.auth_user_id = auth.uid()
$$;
revoke all on function my_truck_ids() from public, anon;
grant execute on function my_truck_ids() to authenticated;

-- Sign up asks this before creating a login. It only answers yes or no.
create or replace function username_taken(p_username text)
returns boolean
language sql stable security definer set search_path = public
as $$
    select exists (select 1 from owners where username = lower(trim(p_username)))
$$;
revoke all on function username_taken(text) from public;
grant execute on function username_taken(text) to anon, authenticated;

-- ===========================================================================
-- Row-level security
-- ===========================================================================

do $$
declare
    t text;
begin
    foreach t in array array['owners', 'trucks', 'menu_items', 'orders', 'order_items',
                             'completed_sales', 'sale_lines'] loop
        execute format('alter table %I enable row level security', t);
        -- The old development policy let the anon key read and write everything.
        execute format('drop policy if exists dev_anon_all on %I', t);
        execute format('drop policy if exists own_rows on %I', t);
        execute format('revoke all on %I from anon', t);
    end loop;
end
$$;

create policy own_rows on owners for all to authenticated
    using (auth_user_id = auth.uid())
    with check (auth_user_id = auth.uid());

create policy own_rows on trucks for all to authenticated
    using (owner_id in (select id from owners where auth_user_id = auth.uid()))
    with check (owner_id in (select id from owners where auth_user_id = auth.uid()));

create policy own_rows on menu_items for all to authenticated
    using (truck_id in (select my_truck_ids()))
    with check (truck_id in (select my_truck_ids()));

create policy own_rows on orders for all to authenticated
    using (truck_id in (select my_truck_ids()))
    with check (truck_id in (select my_truck_ids()));

create policy own_rows on order_items for all to authenticated
    using (order_id in (select id from orders where truck_id in (select my_truck_ids())))
    with check (order_id in (select id from orders where truck_id in (select my_truck_ids())));

create policy own_rows on completed_sales for all to authenticated
    using (truck_id in (select my_truck_ids()))
    with check (truck_id in (select my_truck_ids()));

create policy own_rows on sale_lines for all to authenticated
    using (sale_id in (select id from completed_sales where truck_id in (select my_truck_ids())))
    with check (sale_id in (select id from completed_sales where truck_id in (select my_truck_ids())));

-- ===========================================================================
-- Readable views, for browsing in the dashboard
-- ===========================================================================
-- security_invoker: a view runs with the caller's rights, so it never shows a
-- logged-in owner more than the policies above allow. The dashboard sees everything.

create or replace view order_overview with (security_invoker = true) as
select o.id,
       t.name                                          as truck,
       ow.username                                     as owner,
       o.number                                        as order_number,
       o.status,
       o.placed_at,
       o.ready_at,
       o.completed_at,
       coalesce(sum(i.unit_price_cents * i.quantity), 0) as total_cents,
       coalesce(sum(i.quantity), 0)                    as items
from orders o
join trucks t on t.id = o.truck_id
join owners ow on ow.id = t.owner_id
left join order_items i on i.order_id = o.id
group by o.id, t.name, ow.username;

create or replace view sales_overview with (security_invoker = true) as
select s.id,
       t.name                                          as truck,
       ow.username                                     as owner,
       o.number                                        as order_number,
       s.completed_at,
       coalesce(sum(l.unit_price_cents * l.quantity), 0) as total_cents,
       coalesce(sum(l.quantity), 0)                    as items
from completed_sales s
join trucks t on t.id = s.truck_id
join owners ow on ow.id = t.owner_id
left join orders o on o.id = s.order_id
left join sale_lines l on l.sale_id = s.id
group by s.id, t.name, ow.username, o.number;

revoke all on order_overview, sales_overview from anon;
grant select on order_overview, sales_overview to authenticated;
