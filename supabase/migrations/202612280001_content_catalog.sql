create table if not exists public.exercises (
    slug text primary key,
    name text not null,
    primary_muscles text[] not null default '{}',
    secondary_muscles text[] not null default '{}',
    equipment text not null,
    category text,
    instructions text[] not null default '{}',
    frame_paths text[] not null default '{}',
    updated_at timestamptz not null default now()
);

create table if not exists public.avatar_presets (
    id text primary key,
    name text not null,
    image_path text not null,
    sort_order integer not null
);

create table if not exists public.rank_tiers (
    id text primary key,
    name text not null,
    min_points integer not null check (min_points >= 0),
    color_hex text not null,
    icon_path text,
    sort_order integer not null
);

alter table public.exercises enable row level security;
alter table public.avatar_presets enable row level security;
alter table public.rank_tiers enable row level security;

drop policy if exists "Public read exercises" on public.exercises;
create policy "Public read exercises" on public.exercises
    for select to anon using (true);

drop policy if exists "Public read avatar presets" on public.avatar_presets;
create policy "Public read avatar presets" on public.avatar_presets
    for select to anon using (true);

drop policy if exists "Public read rank tiers" on public.rank_tiers;
create policy "Public read rank tiers" on public.rank_tiers
    for select to anon using (true);

grant select on public.exercises, public.avatar_presets, public.rank_tiers to anon;
revoke insert, update, delete, truncate, references, trigger
    on public.exercises, public.avatar_presets, public.rank_tiers from anon, authenticated;

insert into storage.buckets (id, name, public)
values ('exercise-media', 'exercise-media', true),
       ('avatars', 'avatars', true)
on conflict (id) do update set public = excluded.public;

drop policy if exists "Public read exercise media" on storage.objects;
create policy "Public read exercise media" on storage.objects
    for select to anon using (bucket_id = 'exercise-media');

drop policy if exists "Public read avatars" on storage.objects;
create policy "Public read avatars" on storage.objects
    for select to anon using (bucket_id = 'avatars');

insert into public.rank_tiers (id, name, min_points, color_hex, icon_path, sort_order)
values
    ('rookie', 'Rookie', 0, '#78909C', null, 0),
    ('iron', 'Iron', 500, '#757575', null, 1),
    ('bronze', 'Bronze', 1500, '#A97142', null, 2),
    ('silver', 'Silver', 3500, '#9E9E9E', null, 3),
    ('gold', 'Gold', 7000, '#F9A825', null, 4),
    ('platinum', 'Platinum', 12000, '#26A69A', null, 5),
    ('diamond', 'Diamond', 20000, '#42A5F5', null, 6),
    ('titan', 'Titan', 32000, '#AB47BC', null, 7)
on conflict (id) do update set
    name = excluded.name,
    min_points = excluded.min_points,
    color_hex = excluded.color_hex,
    sort_order = excluded.sort_order;

insert into public.avatar_presets (id, name, image_path, sort_order)
values
    ('avatar-01', 'Cobalt', 'avatar-01.svg', 0),
    ('avatar-02', 'Coral', 'avatar-02.svg', 1),
    ('avatar-03', 'Mint', 'avatar-03.svg', 2),
    ('avatar-04', 'Amber', 'avatar-04.svg', 3),
    ('avatar-05', 'Lavender', 'avatar-05.svg', 4),
    ('avatar-06', 'Rose', 'avatar-06.svg', 5)
on conflict (id) do update set
    name = excluded.name,
    image_path = excluded.image_path,
    sort_order = excluded.sort_order;
