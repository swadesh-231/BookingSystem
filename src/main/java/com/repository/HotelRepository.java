package com.repository;

import com.entity.Hotel;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface HotelRepository extends JpaRepository<Hotel, Long> {

    List<Hotel> findByOwnerIdOrderById(Long ownerId);

    @Query("select h.id from Hotel h where h.active order by h.id")
    List<Long> findActiveIds();

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select h from Hotel h where h.id = :hotelId")
    Optional<Hotel> findAndLockById(Long hotelId);

    @Modifying
    @Query("delete from Hotel h where h.id = :hotelId")
    void deleteHotel(Long hotelId);
}
