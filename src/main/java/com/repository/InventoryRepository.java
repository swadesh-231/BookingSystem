package com.repository;

import com.entity.Inventory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface InventoryRepository extends JpaRepository<Inventory, Long> {

    @Modifying
    @Query("update Inventory i set i.city = :city, i.updatedAt = instant where i.hotel.id = :hotelId")
    void updateCity(Long hotelId, String city);

    @Modifying
    @Query("delete from Inventory i where i.hotel.id = :hotelId")
    void deleteByHotel(Long hotelId);

    @Modifying
    @Query("delete from Inventory i where i.room.id = :roomId")
    void deleteByRoom(Long roomId);
}
