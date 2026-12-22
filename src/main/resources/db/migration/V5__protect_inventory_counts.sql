alter table inventory
    add constraint inventory_counts_not_negative check (booked_count >= 0 and reserved_count >= 0),
    add constraint inventory_counts_within_total check (booked_count + reserved_count <= total_count);

create index inventory_room_date_idx on inventory (room_id, date);
