-- KALAR FLIX Android/Admin compatibility migration
-- Run once in Supabase SQL Editor for project ynygmmewrvfhnrzhiihn.
-- Does not create demo users or alter the Admin website's table columns.

create or replace function public.is_kalar_account_active()
returns boolean
language sql
stable
security definer
set search_path = public
as $$
  select exists (
    select 1
    from public.profiles p
    where p.id = auth.uid()
      and p.is_active = true
      and (p.expires_at is null or p.expires_at > now())
  );
$$;

revoke all on function public.is_kalar_account_active() from public;
grant execute on function public.is_kalar_account_active() to authenticated;

-- Keep Admin's existing is_kalar_admin() and write policies intact.
-- Members can read only active movie rows while their own account is valid.
drop policy if exists "movie_read_policy" on public.movies;
create policy "movie_read_policy"
on public.movies for select to authenticated
using (is_active = true and public.is_kalar_account_active());

-- Ensure authenticated users can read the catalog; RLS still applies.
grant select on public.movies to authenticated;
