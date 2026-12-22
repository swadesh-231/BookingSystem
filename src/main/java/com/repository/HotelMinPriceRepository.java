package com.repository;

import com.entity.HotelMinPrice;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDate;

public interface HotelMinPriceRepository extends JpaRepository<HotelMinPrice, Long> {

    @Modifying
    @Query("delete from HotelMinPrice p where p.hotel.id = :hotelId")
    void deleteByHotel(Long hotelId);

    @Modifying(flushAutomatically = true)
    @Query(nativeQuery = true, value = """
            delete from hotel_min_prices p
            where p.hotel_id = :hotelId
              and (p.date < :today or not exists (
                  select 1 from inventory i where i.hotel_id = p.hotel_id and i.date = p.date and not i.closed))""")
    void deleteOutdated(Long hotelId, LocalDate today);

    @Modifying(flushAutomatically = true)
    @Query(nativeQuery = true, value = """
            insert into hotel_min_prices (hotel_id, date, price, created_at, updated_at)
            select hotel_id, date, min(price), now(), now()
            from inventory
            where hotel_id = :hotelId and date >= :today and not closed
            group by hotel_id, date
            on conflict (hotel_id, date) do update
            set price = excluded.price, updated_at = excluded.updated_at
            where hotel_min_prices.price <> excluded.price""")
    void refresh(Long hotelId, LocalDate today);
}
