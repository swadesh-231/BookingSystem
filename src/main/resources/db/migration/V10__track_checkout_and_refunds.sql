alter table payments alter column checkout_url type text;
alter table payments add constraint payments_provider_order_key unique (provider, provider_order_id);
alter table payments drop constraint payments_status_check;
alter table payments add constraint payments_status_check
    check (status in ('PENDING', 'CONFIRMED', 'CANCELLED', 'REFUND_PENDING', 'REFUNDED'));
create index payments_booking_idx on payments (booking_id);

alter table bookings drop column payment_session_id;
