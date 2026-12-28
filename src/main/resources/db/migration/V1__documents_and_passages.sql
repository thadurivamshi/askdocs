create table documents (
    id          bigint generated always as identity primary key,
    name        text        not null unique,
    uploaded_at timestamptz not null default now()
);

-- A document is stored as short passages, so an answer can point at the exact place it came from.
create table passages (
    id          bigint generated always as identity primary key,
    document_id bigint not null references documents (id) on delete cascade,
    position    int    not null,
    page        int,
    heading     text,
    body        text   not null,
    words       tsvector generated always as
                    (to_tsvector('english', coalesce(heading, '') || ' ' || body)) stored
);

create index passages_words_idx on passages using gin (words);
create index passages_document_idx on passages (document_id);

-- Questions the documents could not answer. These tell the owner what to write next.
create table unanswered_questions (
    id       bigint generated always as identity primary key,
    question text        not null,
    asked_at timestamptz not null default now()
);
