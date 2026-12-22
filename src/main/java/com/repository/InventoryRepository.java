package com.repository;

import com.entity.Inventory;
import com.repository.projection.AveragePrice;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public interface InventoryRepository extends JpaRepository<Inventory, Long> {

    List<Inventory> findByRoomIdOrderByDate(Long roomId);

    @Query(nativeQuery = true, value = """
            select room_id as id, round(avg(price), 2) as price
            from inventory
            where hotel_id = :hotelId and date >= :checkIn and date < :checkOut
              and not closed and total_count - booked_count - reserved_count >= :roomsCount
            group by room_id
            having count(*) = :nights""")
    List<AveragePrice> findPricesOfAvailableRooms(Long hotelId, LocalDate checkIn, LocalDate checkOut, long nights,
                                                  int roomsCount);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            select i from Inventory i
            where i.room.id = :roomId and i.date >= :checkIn and i.date < :checkOut order by i.date""")
    List<Inventory> findAndLockNights(Long roomId, LocalDate checkIn, LocalDate checkOut);

    @Modifying(flushAutomatically = true)
    @Query(nativeQuery = true, value = """
            with locked as (
                select id from inventory
                where room_id = :roomId and date >= :checkIn and date < :checkOut order by date for update)
            update inventory i
            set reserved_count = i.reserved_count + :reservedChange,
                booked_count = i.booked_count + :bookedChange,
                updated_at = now()
            from locked where i.id = locked.id""")
    int changeCounts(Long roomId, LocalDate checkIn, LocalDate checkOut, int reservedChange, int bookedChange);

    @Query("select i from Inventory i join fetch i.room where i.hotel.id = :hotelId and i.date >= :from order by i.room.id, i.date")
    List<Inventory> findWithRoomsByHotel(Long hotelId, LocalDate from);

    @Modifying(flushAutomatically = true)
    @Query(nativeQuery = true, value = """
            insert into inventory (hotel_id, room_id, date, booked_count, reserved_count, total_count,
                                   surge_factor, price, city, closed, created_at, updated_at)
            select h.id, r.id, cast(day as date), 0, 0, r.total_count, 1, r.base_price, h.city, false, now(), now()
            from hotels h
            join rooms r on r.hotel_id = h.id
            cross join generate_series(cast(:from as timestamp), cast(:to as timestamp), interval '1 day') day
            where h.id = :hotelId
            order by r.id, day
            on conflict do nothing""")
    void addMissingDates(Long hotelId, LocalDate from, LocalDate to);

    @Modifying(flushAutomatically = true)
    @Query(nativeQuery = true, value = """
            with locked as (
                select id from inventory where hotel_id = :hotelId order by room_id, date for update)
            update inventory i set city = :city, updated_at = now() from locked where i.id = locked.id""")
    void updateCity(Long hotelId, String city);

    @Modifying(flushAutomatically = true)
    @Query(nativeQuery = true, value = """
            with locked as (
                select id from inventory where room_id = :roomId and date >= :from order by date for update)
            update inventory i set total_count = :totalCount, updated_at = now() from locked where i.id = locked.id""")
    void updateTotalCount(Long roomId, LocalDate from, int totalCount);

    @Modifying(flushAutomatically = true)
    @Query(nativeQuery = true, value = """
            with locked as (
                select id from inventory
                where room_id = :roomId and date between :startDate and :endDate order by date for update)
            update inventory i
            set surge_factor = coalesce(cast(:surgeFactor as numeric), i.surge_factor),
                closed = coalesce(cast(:closed as boolean), i.closed),
                updated_at = now()
            from locked where i.id = locked.id""")
    int updateRange(Long roomId, LocalDate startDate, LocalDate endDate, BigDecimal surgeFactor, Boolean closed);

    @Modifying(flushAutomatically = true)
    @Query(nativeQuery = true, value = """
            with locked as (
                select id from inventory where hotel_id = :hotelId order by room_id, date for update)
            delete from inventory i using locked where i.id = locked.id""")
    void deleteByHotel(Long hotelId);

    @Modifying(flushAutomatically = true)
    @Query(nativeQuery = true, value = """
            with locked as (
                select id from inventory where room_id = :roomId order by date for update)
            delete from inventory i using locked where i.id = locked.id""")
    void deleteByRoom(Long roomId);
}
