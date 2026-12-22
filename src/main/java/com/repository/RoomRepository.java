package com.repository;

import com.entity.Room;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface RoomRepository extends JpaRepository<Room, Long> {

    List<Room> findByHotelIdOrderById(Long hotelId);

    Optional<Room> findByIdAndHotelId(Long roomId, Long hotelId);

    Optional<Room> findByIdAndHotelIdAndHotelActiveTrue(Long roomId, Long hotelId);

    @Query("select r.hotel.id from Room r where r.id = :roomId")
    Optional<Long> findHotelId(Long roomId);

    @Modifying
    @Query("delete from Room r where r.hotel.id = :hotelId")
    void deleteByHotel(Long hotelId);

    @Modifying
    @Query("delete from Room r where r.id = :roomId")
    void deleteRoom(Long roomId);
}
