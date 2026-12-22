package com.repository;

import com.entity.HotelMinPrice;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface HotelMinPriceRepository extends JpaRepository<HotelMinPrice, Long> {

    @Modifying
    @Query("delete from HotelMinPrice p where p.hotel.id = :hotelId")
    void deleteByHotel(Long hotelId);
}
