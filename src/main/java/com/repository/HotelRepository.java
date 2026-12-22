package com.repository;

import com.entity.Hotel;
import com.repository.projection.AveragePrice;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface HotelRepository extends JpaRepository<Hotel, Long> {

    String WITH_AVAILABLE_ROOM = """
            where h.active and h.id in (
                select i.hotel_id from inventory i
                where lower(i.city) = lower(:city) and i.date >= :checkIn and i.date < :checkOut
                  and not i.closed and i.total_count - i.booked_count - i.reserved_count >= :roomsCount
                group by i.hotel_id, i.room_id
                having count(*) = :nights)
            """;

    List<Hotel> findByOwnerIdOrderById(Long ownerId);

    Optional<Hotel> findByIdAndActiveTrue(Long hotelId);

    @Query(nativeQuery = true, value = """
            select h.id as id, round(avg(p.price), 2) as price
            from hotels h
            join hotel_min_prices p on p.hotel_id = h.id and p.date >= :checkIn and p.date < :checkOut
            """ + WITH_AVAILABLE_ROOM + """
            group by h.id
            order by price, id""",
            countQuery = "select count(*) from hotels h " + WITH_AVAILABLE_ROOM)
    Page<AveragePrice> search(String city, LocalDate checkIn, LocalDate checkOut, long nights, int roomsCount,
                              Pageable pageable);

    @Query("select h.id from Hotel h where h.active order by h.id")
    List<Long> findActiveIds();

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select h from Hotel h where h.id = :hotelId")
    Optional<Hotel> findAndLockById(Long hotelId);

    @Modifying
    @Query("delete from Hotel h where h.id = :hotelId")
    void deleteHotel(Long hotelId);
}
