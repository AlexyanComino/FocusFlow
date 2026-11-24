-- FocusFlow: create a profile row automatically when a user signs up.
-- The display name comes from the sign-up metadata (`display_name`) when
-- provided, otherwise from the part of the email before the "@".

create or replace function public.handle_new_user()
returns trigger
language plpgsql
security definer
set search_path = ''
as $$
begin
  insert into public.profiles (id, display_name)
  values (
    new.id,
    left(
      coalesce(
        nullif(btrim(new.raw_user_meta_data ->> 'display_name'), ''),
        split_part(coalesce(new.email, ''), '@', 1)
      ),
      100
    )
  );
  return new;
end;
$$;

-- The function is only meant to be called by the trigger.
revoke execute on function public.handle_new_user() from public, anon, authenticated;

create trigger on_auth_user_created
  after insert on auth.users
  for each row execute function public.handle_new_user();
