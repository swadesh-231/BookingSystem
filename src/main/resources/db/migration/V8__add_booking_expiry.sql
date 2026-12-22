alter table bookings add column expires_at timestamp(6) with time zone;
update bookings set expires_at = created_at + interval '10 minutes';
alter table bookings alter column expires_at set not null;

create index bookings_user_idx on bookings (user_id);
create index bookings_hotel_created_idx on bookings (hotel_id, created_at);
