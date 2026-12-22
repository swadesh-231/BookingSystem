package com.repository;

import com.entity.Room;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface RoomRepository extends JpaRepository<Room, Long> {

    @Modifying
    @Query("delete from Room r where r.hotel.id = :hotelId")
    void deleteByHotel(Long hotelId);
}
