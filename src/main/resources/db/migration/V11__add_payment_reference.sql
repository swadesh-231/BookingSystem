alter table payments add column reference uuid;
update payments set reference = gen_random_uuid();
alter table payments alter column reference set not null;
alter table payments add constraint payments_reference_key unique (reference);
