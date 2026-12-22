package com.repository;

import com.entity.Guest;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Set;

public interface GuestRepository extends JpaRepository<Guest, Long> {

    List<Guest> findByUserIdOrderById(Long userId);

    @Lock(LockModeType.PESSIMISTIC_READ)
    @Query("select g from Guest g where g.id in :guestIds order by g.id")
    List<Guest> findAndLockByIds(Set<Long> guestIds);
}
