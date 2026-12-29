// 켤 때마다 돌려도 되는 만들기 문장. 새 열은 맨 아래에 alter ... if not exists로 더한다
export const SCHEMA = `
create schema if not exists ssam;
create sequence if not exists ssam.rev_seq;
create table if not exists ssam.accounts(id uuid primary key default gen_random_uuid(), login text not null unique, pass text not null, name text not null default '', status text not null default 'active', memo text not null default '', school text not null default '', grade text not null default '', ai_limit int, created_at timestamptz not null default now(), last_at timestamptz);
create table if not exists ssam.devices(id text primary key, account_id uuid references ssam.accounts on delete set null, model text not null default '', android text not null default '', app_code int not null default 0, app_name text not null default '', first_at timestamptz not null default now(), last_at timestamptz not null default now());
create table if not exists ssam.login_sessions(hash text primary key, account_id uuid not null references ssam.accounts on delete cascade, device_id text not null, created_at timestamptz not null default now(), last_at timestamptz not null default now(), expires_at timestamptz not null);
create index if not exists login_sessions_account on ssam.login_sessions(account_id);
create table if not exists ssam.sync_items(account_id uuid not null references ssam.accounts on delete cascade, kind text not null, id text not null, data jsonb, deleted boolean not null default false, rev bigint not null, updated_at timestamptz not null default now(), primary key(account_id,kind,id));
create index if not exists sync_items_rev on ssam.sync_items(account_id,rev);
create table if not exists ssam.settings(key text primary key, value jsonb not null);
create table if not exists ssam.ai_default_keys(provider text primary key, sealed text not null, hint text not null, updated_at timestamptz not null default now());
create table if not exists ssam.ai_usage(account_id uuid not null references ssam.accounts on delete cascade, day date not null, provider text not null, calls int not null default 0, failed int not null default 0, primary key(account_id,day,provider));
create table if not exists ssam.app_versions(code int primary key, name text not null, url text not null default '', note text not null default '', required boolean not null default false, visible boolean not null default true, created_at timestamptz not null default now());
create table if not exists ssam.notices(id serial primary key, title text not null, body text not null default '', visible boolean not null default true, created_at timestamptz not null default now());
create table if not exists ssam.tickets(id serial primary key, account_id uuid not null references ssam.accounts on delete cascade, body text not null, reply text not null default '', status text not null default 'open', app_name text not null default '', created_at timestamptz not null default now(), replied_at timestamptz);
create table if not exists ssam.error_logs(id bigserial primary key, device_id text not null default '', account_id uuid references ssam.accounts on delete set null, app_name text not null default '', phone text not null default '', message text not null, stack text not null default '', created_at timestamptz not null default now());
create table if not exists ssam.admins(id serial primary key, login text not null unique, pass text not null, role text not null default 'viewer', created_at timestamptz not null default now(), last_at timestamptz);
create table if not exists ssam.admin_sessions(hash text primary key, admin_id int not null references ssam.admins on delete cascade, expires_at timestamptz not null);
create table if not exists ssam.audit_logs(id bigserial primary key, admin text not null, action text not null, target text not null default '', detail jsonb not null default '{}', at timestamptz not null default now());

create table if not exists ssam.texts(key text primary key, value text not null);
create table if not exists ssam.levels(code text primary key, name text not null, sort int not null);
create table if not exists ssam.subjects(code text primary key, name text not null, nick text not null, line text not null default '', color text not null, art text not null default '', sort int not null);
create table if not exists ssam.courses(code text primary key, level text not null references ssam.levels, short text not null, name text not null, nick text not null, line text not null default '', color text not null, sort int not null);
create table if not exists ssam.moods(code text primary key, name text not null, nick text not null, line text not null default '', color text not null, sort int not null);
create table if not exists ssam.sections(id serial primary key, kind text not null, title text not null default '', note text not null default '', opts jsonb not null default '{}', level text not null default '', sort int not null, visible boolean not null default true);
create table if not exists ssam.books(id serial primary key, title text not null, series text not null default '', subject text not null references ssam.subjects, course text not null references ssam.courses, mood text not null references ssam.moods, edition text not null default '', detail text not null default '', line text not null default '', buy_url text not null default '', visible boolean not null default true);
create table if not exists ssam.items(document_id text primary key, book_id int not null references ssam.books on delete cascade, title text not null, part text not null, source_no int not null);
create index if not exists items_book on ssam.items(book_id);
create index if not exists books_place on ssam.books(course,subject,mood);
create table if not exists ssam.label_requests(id serial primary key, account_id uuid references ssam.accounts on delete set null, document_id text not null, title text not null, subject text not null, course text not null, status text not null default 'open', at timestamptz not null default now());
`;

// 책 파일: 버킷에 있는 파일을 문서와 잇는다. 확인을 기다리는 파일은 uploads에만 있고 앱에 보이지 않는다
export const FILES = `
alter table ssam.items add column if not exists file_key text;
alter table ssam.items add column if not exists file_name text not null default '';
alter table ssam.items add column if not exists file_size bigint;
alter table ssam.items add column if not exists file_tag text not null default '';
alter table ssam.items add column if not exists file_at timestamptz;
create sequence if not exists ssam.doc_seq;
create table if not exists ssam.uploads(id bigserial primary key, name text not null, size bigint not null, doc text not null, known boolean not null default false, file_key text not null default '', tag text not null default '', status text not null default 'sending', note text not null default '', guess jsonb, tried int not null default 0, source text not null default 'web', by_admin text not null default '', created_at timestamptz not null default now(), sent_at timestamptz);
create index if not exists uploads_status on ssam.uploads(status,id);
create index if not exists uploads_same on ssam.uploads(name,size);
-- 앱에서 파일을 받아도 되는 책. 처음부터 열려 있고, 관리자가 책마다 끈다
alter table ssam.books add column if not exists share boolean not null default false;
-- 기본이 꺼짐이던 때의 책을 한 번만 모두 연다. 기본값이 켜짐으로 바뀐 뒤에는 돌지 않으므로 관리자가 끈 책은 그대로 꺼져 있다
do $$ begin
  if (select column_default from information_schema.columns where table_schema='ssam' and table_name='books' and column_name='share')='false' then
    update ssam.books set share=true where not share;
    alter table ssam.books alter column share set default true;
  end if;
end $$;
create table if not exists ssam.covers(doc text primary key, book_id int not null, rank int not null, key text not null, status text not null default 'sending', note text not null default '', tried int not null default 0, at timestamptz not null default now());
create index if not exists covers_book on ssam.covers(book_id,status);
create sequence if not exists ssam.exam_seq;
-- 학교 족보. status: sending 올리는 중, wait 분류 확인 전, done 목록에 있음. 파일은 버킷의 zocbo/<no>.pdf
create table if not exists ssam.exams(no text primary key, title text not null default '', school text not null default '', region text not null default '', level text not null default '', grade text not null default '', term text not null default '', kind text not null default '', subject text not null default '', year int, questions int,
  file_name text not null default '', file_size bigint not null default 0, file_tag text not null default '', cover text not null default '', status text not null default 'sending', visible boolean not null default true, source text not null default '', at timestamptz not null default now());
create index if not exists exams_school on ssam.exams(school,region,level) where status='done';
create index if not exists exams_status on ssam.exams(status,at);
create index if not exists exams_file on ssam.exams(file_name,file_size);
-- 로그인하지 않은 폰의 쌤 대화 횟수
create table if not exists ssam.ai_guests(device_id text not null, day date not null, calls int not null default 0, failed int not null default 0, primary key(device_id,day));
create table if not exists ssam.upload_tokens(hash text primary key, admin text not null, expires_at timestamptz not null);
`;
