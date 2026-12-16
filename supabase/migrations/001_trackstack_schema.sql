-- TrackStack Smart Student Expense Tracker
-- Complete Supabase PostgreSQL Schema, Indexes, Triggers, RLS Policies, Realtime, and Private Storage Bucket

create extension if not exists "pgcrypto";

-- Helper trigger for automatic updated_at timestamps
create or replace function public.set_updated_at()
returns trigger
language plpgsql
as $$
begin
  new.updated_at = now();
  return new;
end;
$$;

-- 1. profiles
create table if not exists public.profiles (
  id uuid primary key references auth.users(id) on delete cascade,
  full_name text not null default 'Student',
  email text not null default '',
  university text not null default '',
  course text not null default '',
  currency_symbol text not null default '₹',
  monthly_pocket_money numeric(12,2) not null default 0 check (monthly_pocket_money >= 0),
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

-- 2. receipts (declared before transactions FK or linked cleanly)
create table if not exists public.receipts (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references auth.users(id) on delete cascade,
  storage_path text not null,
  merchant text,
  extracted_amount numeric(12,2) check (extracted_amount is null or extracted_amount >= 0),
  extracted_date date,
  raw_ocr_text text,
  transaction_id uuid,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

-- 3. transactions
create table if not exists public.transactions (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references auth.users(id) on delete cascade,
  amount numeric(12,2) not null check (amount > 0),
  category text not null check (category in ('Food','Travel','Education','Shopping','Entertainment','Bills','Health','Other')),
  description text not null default '',
  merchant text not null default '',
  payment_method text not null default 'UPI',
  transaction_date date not null default current_date,
  source text not null default 'manual' check (source in ('manual','voice','receipt')),
  receipt_id uuid references public.receipts(id) on delete set null,
  is_essential boolean not null default false,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

alter table public.receipts
  drop constraint if exists receipts_transaction_id_fkey;
alter table public.receipts
  add constraint receipts_transaction_id_fkey
  foreign key (transaction_id) references public.transactions(id) on delete set null;

-- 4. budgets
create table if not exists public.budgets (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references auth.users(id) on delete cascade,
  period text not null check (period ~ '^\d{4}-\d{2}$'),
  monthly_pocket_money numeric(12,2) not null default 0 check (monthly_pocket_money >= 0),
  total_budget numeric(12,2) not null default 0 check (total_budget >= 0),
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now(),
  unique (user_id, period)
);

-- 5. category_budgets
create table if not exists public.category_budgets (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references auth.users(id) on delete cascade,
  budget_id uuid references public.budgets(id) on delete cascade,
  period text not null check (period ~ '^\d{4}-\d{2}$'),
  category text not null check (category in ('Food','Travel','Education','Shopping','Entertainment','Bills','Health','Other')),
  limit_amount numeric(12,2) not null default 0 check (limit_amount >= 0),
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now(),
  unique (user_id, period, category)
);

-- 6. savings_goals
create table if not exists public.savings_goals (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references auth.users(id) on delete cascade,
  title text not null,
  target_amount numeric(12,2) not null check (target_amount > 0),
  saved_amount numeric(12,2) not null default 0 check (saved_amount >= 0),
  target_date date,
  badge_name text not null default 'Goal Starter',
  is_completed boolean not null default false,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

-- 7. savings_contributions
create table if not exists public.savings_contributions (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references auth.users(id) on delete cascade,
  goal_id uuid not null references public.savings_goals(id) on delete cascade,
  amount numeric(12,2) not null check (amount > 0),
  note text not null default '',
  contributed_at timestamptz not null default now(),
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

-- 8. spending_alerts (with unique constraint preventing duplicate threshold alerts per budget period)
create table if not exists public.spending_alerts (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references auth.users(id) on delete cascade,
  budget_period text not null check (budget_period ~ '^\d{4}-\d{2}$'),
  threshold_percentage int not null check (threshold_percentage in (50, 75, 90, 100)),
  category text not null default 'overall',
  spent_amount numeric(12,2) not null default 0,
  budget_amount numeric(12,2) not null default 0,
  title text not null,
  message text not null,
  is_read boolean not null default false,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now(),
  unique (user_id, budget_period, threshold_percentage, category)
);

-- 9. money_scores
create table if not exists public.money_scores (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references auth.users(id) on delete cascade,
  period text not null check (period ~ '^\d{4}-\d{2}$'),
  score int not null check (score between 0 and 100),
  category_label text not null,
  budget_score int not null default 0 check (budget_score between 0 and 30),
  consistency_score int not null default 0 check (consistency_score between 0 and 20),
  savings_score int not null default 0 check (savings_score between 0 and 20),
  tracking_score int not null default 0 check (tracking_score between 0 and 15),
  no_spend_score int not null default 0 check (no_spend_score between 0 and 15),
  suggestions jsonb not null default '[]'::jsonb,
  calculated_at timestamptz not null default now(),
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now(),
  unique (user_id, period)
);

-- 10. no_spend_days
create table if not exists public.no_spend_days (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references auth.users(id) on delete cascade,
  challenge_date date not null,
  status text not null default 'success' check (status in ('success','failed')),
  note text not null default '',
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now(),
  unique (user_id, challenge_date)
);

-- 11. assistant_conversations
create table if not exists public.assistant_conversations (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references auth.users(id) on delete cascade,
  title text not null default 'Budget Assistant',
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

-- 12. assistant_messages
create table if not exists public.assistant_messages (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references auth.users(id) on delete cascade,
  conversation_id uuid not null references public.assistant_conversations(id) on delete cascade,
  role text not null check (role in ('user','assistant')),
  content text not null,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

-- 13. user_settings
create table if not exists public.user_settings (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null unique references auth.users(id) on delete cascade,
  dark_mode boolean not null default true,
  allow_essential_no_spend boolean not null default true,
  alerts_enabled boolean not null default true,
  weekly_digest_enabled boolean not null default true,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

-- Indexes for fast queries
create index if not exists idx_transactions_user_date on public.transactions(user_id, transaction_date desc);
create index if not exists idx_transactions_user_category on public.transactions(user_id, category);
create index if not exists idx_budgets_user_period on public.budgets(user_id, period);
create index if not exists idx_category_budgets_user_period on public.category_budgets(user_id, period);
create index if not exists idx_savings_goals_user on public.savings_goals(user_id, created_at desc);
create index if not exists idx_savings_contributions_goal on public.savings_contributions(goal_id, contributed_at desc);
create index if not exists idx_spending_alerts_user_period on public.spending_alerts(user_id, budget_period, is_read);
create index if not exists idx_money_scores_user_period on public.money_scores(user_id, period desc);
create index if not exists idx_no_spend_days_user_date on public.no_spend_days(user_id, challenge_date desc);
create index if not exists idx_receipts_user on public.receipts(user_id, created_at desc);
create index if not exists idx_assistant_messages_conv on public.assistant_messages(conversation_id, created_at asc);

-- Updated_at triggers
do $$
declare
  tbl text;
begin
  foreach tbl in array array[
    'profiles','transactions','budgets','category_budgets','savings_goals',
    'savings_contributions','spending_alerts','money_scores','no_spend_days',
    'receipts','assistant_conversations','assistant_messages','user_settings'
  ]
  loop
    execute format('drop trigger if exists trg_%I_updated_at on public.%I', tbl, tbl);
    execute format('create trigger trg_%I_updated_at before update on public.%I for each row execute function public.set_updated_at()', tbl, tbl);
  end loop;
end;
$$;

-- Auto-create profile & user_settings when a new user signs up
create or replace function public.handle_new_user()
returns trigger
language plpgsql
security definer set search_path = public
as $$
begin
  insert into public.profiles (id, email, full_name)
  values (
    new.id,
    coalesce(new.email, ''),
    coalesce(new.raw_user_meta_data ->> 'full_name', split_part(coalesce(new.email, 'Student'), '@', 1))
  )
  on conflict (id) do nothing;

  insert into public.user_settings (user_id)
  values (new.id)
  on conflict (user_id) do nothing;

  return new;
end;
$$;

drop trigger if exists on_auth_user_created on auth.users;
create trigger on_auth_user_created
  after insert on auth.users
  for each row execute function public.handle_new_user();

-- Enable Row Level Security on every table
alter table public.profiles enable row level security;
alter table public.transactions enable row level security;
alter table public.budgets enable row level security;
alter table public.category_budgets enable row level security;
alter table public.savings_goals enable row level security;
alter table public.savings_contributions enable row level security;
alter table public.spending_alerts enable row level security;
alter table public.money_scores enable row level security;
alter table public.no_spend_days enable row level security;
alter table public.receipts enable row level security;
alter table public.assistant_conversations enable row level security;
alter table public.assistant_messages enable row level security;
alter table public.user_settings enable row level security;

-- Owner-only RLS policies
create policy "profiles_owner_select" on public.profiles for select using (auth.uid() = id);
create policy "profiles_owner_insert" on public.profiles for insert with check (auth.uid() = id);
create policy "profiles_owner_update" on public.profiles for update using (auth.uid() = id) with check (auth.uid() = id);

do $$
declare
  tbl text;
begin
  foreach tbl in array array[
    'transactions','budgets','category_budgets','savings_goals',
    'savings_contributions','spending_alerts','money_scores','no_spend_days',
    'receipts','assistant_conversations','assistant_messages','user_settings'
  ]
  loop
    execute format('drop policy if exists "%I_owner_all" on public.%I', tbl, tbl);
    execute format('create policy "%I_owner_all" on public.%I for all using (auth.uid() = user_id) with check (auth.uid() = user_id)', tbl, tbl);
  end loop;
end;
$$;

-- Private storage bucket for receipts
insert into storage.buckets (id, name, public, file_size_limit, allowed_mime_types)
values ('receipts', 'receipts', false, 10485760, array['image/jpeg','image/png','image/webp'])
on conflict (id) do nothing;

-- Storage RLS policies (folder name must match authenticated user's UUID)
drop policy if exists "receipts_owner_select" on storage.objects;
create policy "receipts_owner_select" on storage.objects
  for select using (
    bucket_id = 'receipts'
    and auth.uid()::text = (storage.foldername(name))[1]
  );

drop policy if exists "receipts_owner_insert" on storage.objects;
create policy "receipts_owner_insert" on storage.objects
  for insert with check (
    bucket_id = 'receipts'
    and auth.uid()::text = (storage.foldername(name))[1]
  );

drop policy if exists "receipts_owner_delete" on storage.objects;
create policy "receipts_owner_delete" on storage.objects
  for delete using (
    bucket_id = 'receipts'
    and auth.uid()::text = (storage.foldername(name))[1]
  );

-- Enable Realtime synchronization
alter publication supabase_realtime add table
  public.transactions,
  public.budgets,
  public.category_budgets,
  public.savings_goals,
  public.spending_alerts,
  public.money_scores,
  public.no_spend_days;
