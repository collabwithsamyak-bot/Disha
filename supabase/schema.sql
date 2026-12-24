-- Disha Supabase PostgreSQL Schema & Row-Level Security (RLS)
-- Run in Supabase SQL Editor to enable zero-cost cloud sync alongside Cloudflare R2 content packs.

create table if not exists public.profiles (
    user_id uuid primary key references auth.users(id) on delete cascade,
    display_name text not null default 'Aspirant',
    email text,
    selected_exam_id text not null default 'rpsc-ras',
    language text not null default 'BILINGUAL',
    theme_mode text not null default 'LIGHT',
    daily_question_target int not null default 20,
    daily_flashcard_target int not null default 10,
    current_streak_days int not null default 0,
    last_active_date_iso text not null default '',
    updated_at timestamptz not null default now()
);

create table if not exists public.test_attempts (
    attempt_id text primary key,
    user_id uuid not null references auth.users(id) on delete cascade,
    test_id text not null,
    test_title text not null,
    exam_id text not null,
    completed_at_millis bigint not null,
    total_questions int not null,
    attempted int not null,
    correct int not null,
    incorrect int not null,
    unanswered int not null,
    score double precision not null,
    max_score double precision not null,
    accuracy_percent double precision not null,
    time_spent_seconds int not null,
    auto_submitted boolean not null default false,
    updated_at timestamptz not null default now()
);

create table if not exists public.user_bookmarks (
    user_id uuid not null references auth.users(id) on delete cascade,
    item_type text not null check (item_type in ('QUESTION', 'NOTE')),
    item_id text not null,
    created_at timestamptz not null default now(),
    primary key (user_id, item_type, item_id)
);

create table if not exists public.flashcard_states (
    user_id uuid not null references auth.users(id) on delete cascade,
    flashcard_id text not null,
    ease_factor double precision not null default 2.5,
    interval_days int not null default 0,
    repetitions int not null default 0,
    next_review_at_millis bigint not null default 0,
    last_rating int not null default 0,
    updated_at timestamptz not null default now(),
    primary key (user_id, flashcard_id)
);

create table if not exists public.content_pack_manifests (
    pack_id text primary key,
    exam_id text not null,
    title text not null,
    description text not null,
    version int not null default 1,
    question_count int not null default 0,
    note_count int not null default 0,
    compressed_size_kb int not null default 0,
    sha256_checksum text not null,
    download_url text not null,
    approved boolean not null default false,
    updated_at timestamptz not null default now()
);

-- Enable Row-Level Security
alter table public.profiles enable row level security;
alter table public.test_attempts enable row level security;
alter table public.user_bookmarks enable row level security;
alter table public.flashcard_states enable row level security;
alter table public.content_pack_manifests enable row level security;

-- Strict per-user RLS policies
create policy "Users manage own profile" on public.profiles
    for all using (auth.uid() = user_id) with check (auth.uid() = user_id);

create policy "Users manage own test attempts" on public.test_attempts
    for all using (auth.uid() = user_id) with check (auth.uid() = user_id);

create policy "Users manage own bookmarks" on public.user_bookmarks
    for all using (auth.uid() = user_id) with check (auth.uid() = user_id);

create policy "Users manage own flashcard SM-2 states" on public.flashcard_states
    for all using (auth.uid() = user_id) with check (auth.uid() = user_id);

-- Public read access ONLY for admin-approved content pack manifests
create policy "Anyone can read approved R2 pack manifests" on public.content_pack_manifests
    for select using (approved = true);
