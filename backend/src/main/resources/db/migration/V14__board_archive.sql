alter table board
  add column if not exists board_type varchar(20) not null default 'NORMAL';

alter table post
  add column if not exists archived_from_parent_board_id uuid,
  add column if not exists archived_from_parent_board_name varchar(100),
  add column if not exists archived_from_board_name varchar(100);

create unique index if not exists uk_board_single_archive
  on board ((true))
  where board_type = 'ARCHIVE';

insert into board (board_id, board_name, board_type, created_date, updated_date)
select '00000000-0000-0000-0000-000000000001'::uuid, '아카이브', 'ARCHIVE', current_timestamp, current_timestamp
where not exists (select 1 from board where board_type = 'ARCHIVE');
