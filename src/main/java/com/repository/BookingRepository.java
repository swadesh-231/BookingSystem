package com.repository;

import com.entity.Booking;
import com.entity.enums.BookingStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;

public interface BookingRepository extends JpaRepository<Booking, Long> {

    @EntityGraph(attributePaths = "guests")
    List<Booking> findByUserIdOrderByIdDesc(Long userId);

    @Query("select b.id from Booking b where b.bookingStatus in :statuses and b.expiresAt <= :now order by b.expiresAt")
    List<Long> findIdsToExpire(Set<BookingStatus> statuses, Instant now);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select b from Booking b where b.id = :bookingId")
    Optional<Booking> findAndLockById(Long bookingId);
}
