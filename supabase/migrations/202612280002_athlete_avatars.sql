-- Replace the original color-named avatars with LiftLog's athlete avatars.
-- Upload the matching SVGs from tools/import_exercises/avatar-presets with
-- the catalog importer after applying this migration.
insert into public.avatar_presets (id, name, image_path, sort_order)
values
    ('avatar-01', 'Atlas', 'avatar-01.svg', 0),
    ('avatar-02', 'Blaze', 'avatar-02.svg', 1),
    ('avatar-03', 'Bear', 'avatar-03.svg', 2),
    ('avatar-04', 'Flash', 'avatar-04.svg', 3),
    ('avatar-05', 'Nova', 'avatar-05.svg', 4),
    ('avatar-06', 'Rex', 'avatar-06.svg', 5),
    ('avatar-07', 'Zen', 'avatar-07.svg', 6),
    ('avatar-08', 'Bolt', 'avatar-08.svg', 7)
on conflict (id) do update set
    name = excluded.name,
    image_path = excluded.image_path,
    sort_order = excluded.sort_order;
