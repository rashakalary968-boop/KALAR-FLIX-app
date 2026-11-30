-- =============================================================================
-- KALAR FLIX — Supabase PostgreSQL Schema, Auth Triggers & Strict RLS Policies
-- Target Project: https://ynygmmewrvfhnrzhiihn.supabase.co
-- Admin Website:  https://kalar-flix-admin.netlify.app
-- =============================================================================

create extension if not exists pgcrypto;

-- -----------------------------------------------------------------------------
-- 1. PROFILES (Managed by Admin Website; no public self-signup in Android app)
-- -----------------------------------------------------------------------------
create table if not exists public.profiles (
    id uuid primary key references auth.users(id) on delete cascade,
    username text unique not null,
    email text not null,
    display_name text,
    avatar_url text,
    status text not null default 'active' check (status in ('active', 'blocked', 'expired', 'inactive')),
    is_active boolean not null default true,
    expires_at timestamptz,
    role text not null default 'member' check (role in ('member', 'admin')),
    created_at timestamptz not null default now(),
    updated_at timestamptz not null default now()
);

create index if not exists idx_profiles_username_lower on public.profiles (lower(username));

-- Helper evaluated inside RLS policies so expired or inactive users are blocked server-side.
create or replace function public.is_account_active(uid uuid)
returns boolean
language sql
stable
security definer
set search_path = public
as $$
    select exists (
        select 1
        from public.profiles p
        where p.id = uid
          and coalesce(p.is_active, true) = true
          and lower(coalesce(p.status, 'active')) = 'active'
          and (p.expires_at is null or p.expires_at > now())
    );
$$;

-- Safe username -> email lookup for Username + Password login via Supabase Auth
-- without exposing the full profiles table to anonymous callers.
create or replace function public.resolve_login_email(p_username text)
returns text
language sql
stable
security definer
set search_path = public
as $$
    select p.email
    from public.profiles p
    where lower(p.username) = lower(trim(p_username))
    limit 1;
$$;

revoke all on function public.resolve_login_email(text) from public;
grant execute on function public.resolve_login_email(text) to anon, authenticated;

alter table public.profiles enable row level security;

drop policy if exists "Users can read own profile" on public.profiles;
create policy "Users can read own profile"
on public.profiles
for select
to authenticated
using (auth.uid() = id);

drop policy if exists "Admins manage all profiles" on public.profiles;
create policy "Admins manage all profiles"
on public.profiles
for all
to authenticated
using (
    exists (
        select 1 from public.profiles admin_p
        where admin_p.id = auth.uid() and admin_p.role = 'admin'
    )
)
with check (
    exists (
        select 1 from public.profiles admin_p
        where admin_p.id = auth.uid() and admin_p.role = 'admin'
    )
);

-- -----------------------------------------------------------------------------
-- 2. MOVIES & SERIES CATALOG
-- -----------------------------------------------------------------------------
create table if not exists public.movies (
    id uuid primary key default gen_random_uuid(),
    title text not null,
    subtitle text,
    description text not null default '',
    category text not null default 'movie', -- 'movie', 'series', 'anime', 'documentary'
    genre text default '',
    genres text[] default '{}',
    release_year integer,
    rating numeric(3, 1),
    quality text default 'FHD',
    poster_url text,
    backdrop_url text,
    video_url text,
    subtitle_url text,
    views_count bigint not null default 0,
    is_featured boolean not null default false,
    is_recommended boolean not null default false,
    is_published boolean not null default true,
    created_at timestamptz not null default now(),
    updated_at timestamptz not null default now()
);

create index if not exists idx_movies_created_at on public.movies (created_at desc);
create index if not exists idx_movies_views_count on public.movies (views_count desc);
create index if not exists idx_movies_category on public.movies (lower(category));

alter table public.movies enable row level security;

drop policy if exists "Active members can read published movies" on public.movies;
create policy "Active members can read published movies"
on public.movies
for select
to authenticated
using (
    coalesce(is_published, true) = true
    and public.is_account_active(auth.uid())
);

drop policy if exists "Admins manage movies" on public.movies;
create policy "Admins manage movies"
on public.movies
for all
to authenticated
using (
    exists (
        select 1 from public.profiles admin_p
        where admin_p.id = auth.uid() and admin_p.role = 'admin'
    )
)
with check (
    exists (
        select 1 from public.profiles admin_p
        where admin_p.id = auth.uid() and admin_p.role = 'admin'
    )
);

-- RPC to safely increment views_count when an active user watches a movie
create or replace function public.increment_movie_views(p_movie_id uuid)
returns void
language plpgsql
security definer
set search_path = public
as $$
begin
    if auth.uid() is null or not public.is_account_active(auth.uid()) then
        return;
    end if;

    update public.movies
    set views_count = coalesce(views_count, 0) + 1
    where id = p_movie_id;
end;
$$;

revoke all on function public.increment_movie_views(uuid) from public;
grant execute on function public.increment_movie_views(uuid) to authenticated;

-- -----------------------------------------------------------------------------
-- 3. EPISODES (For Series / Anime)
-- -----------------------------------------------------------------------------
create table if not exists public.episodes (
    id uuid primary key default gen_random_uuid(),
    movie_id uuid not null references public.movies(id) on delete cascade,
    season integer not null default 1,
    episode_number integer not null,
    title text not null,
    duration_minutes integer,
    video_url text,
    subtitle_url text,
    created_at timestamptz not null default now()
);

create index if not exists idx_episodes_movie_id on public.episodes (movie_id, season, episode_number);

alter table public.episodes enable row level security;

drop policy if exists "Active members can read episodes" on public.episodes;
create policy "Active members can read episodes"
on public.episodes
for select
to authenticated
using (public.is_account_active(auth.uid()));

drop policy if exists "Admins manage episodes" on public.episodes;
create policy "Admins manage episodes"
on public.episodes
for all
to authenticated
using (
    exists (
        select 1 from public.profiles admin_p
        where admin_p.id = auth.uid() and admin_p.role = 'admin'
    )
)
with check (
    exists (
        select 1 from public.profiles admin_p
        where admin_p.id = auth.uid() and admin_p.role = 'admin'
    )
);

-- -----------------------------------------------------------------------------
-- 4. FAVORITES (Per authenticated active user)
-- -----------------------------------------------------------------------------
create table if not exists public.favorites (
    id uuid primary key default gen_random_uuid(),
    user_id uuid not null references auth.users(id) on delete cascade,
    movie_id uuid not null references public.movies(id) on delete cascade,
    created_at timestamptz not null default now(),
    unique (user_id, movie_id)
);

create index if not exists idx_favorites_user_id on public.favorites (user_id, created_at desc);

alter table public.favorites enable row level security;

drop policy if exists "Active users manage own favorites" on public.favorites;
create policy "Active users manage own favorites"
on public.favorites
for all
to authenticated
using (
    auth.uid() = user_id
    and public.is_account_active(auth.uid())
)
with check (
    auth.uid() = user_id
    and public.is_account_active(auth.uid())
);

-- -----------------------------------------------------------------------------
-- 5. WATCH HISTORY / CONTINUE WATCHING (Per authenticated active user)
-- -----------------------------------------------------------------------------
create table if not exists public.watch_history (
    id uuid primary key default gen_random_uuid(),
    user_id uuid not null references auth.users(id) on delete cascade,
    movie_id uuid not null references public.movies(id) on delete cascade,
    episode_id uuid references public.episodes(id) on delete set null,
    position_ms bigint not null default 0,
    duration_ms bigint not null default 0,
    progress real not null default 0,
    updated_at timestamptz not null default now(),
    unique (user_id, movie_id)
);

create index if not exists idx_watch_history_user_id on public.watch_history (user_id, updated_at desc);

alter table public.watch_history enable row level security;

drop policy if exists "Active users manage own watch history" on public.watch_history;
create policy "Active users manage own watch history"
on public.watch_history
for all
to authenticated
using (
    auth.uid() = user_id
    and public.is_account_active(auth.uid())
)
with check (
    auth.uid() = user_id
    and public.is_account_active(auth.uid())
);
