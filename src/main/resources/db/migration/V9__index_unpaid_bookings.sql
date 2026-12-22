create index bookings_unpaid_expiry_idx on bookings (expires_at)
    where booking_status in ('RESERVED', 'GUESTS_ADDED', 'PAYMENTS_PENDING');
