package com.repository;

import com.entity.Payment;
import com.entity.enums.PaymentProvider;
import com.entity.enums.PaymentStatus;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PaymentRepository extends JpaRepository<Payment, Long> {

    Optional<Payment> findFirstByBookingIdAndStatusOrderByIdDesc(Long bookingId, PaymentStatus status);

    @EntityGraph(attributePaths = {"booking", "booking.hotel"})
    Optional<Payment> findByReference(UUID reference);

    @Query("select p.booking.id from Payment p where p.id = :paymentId")
    Optional<Long> findBookingId(Long paymentId);

    @Query("select p.id from Payment p where p.provider = :provider and p.providerOrderId = :sessionId")
    Optional<Long> findIdBySession(PaymentProvider provider, String sessionId);

    @Query("select p.id from Payment p where p.provider = :provider and p.providerPaymentId = :providerPaymentId")
    Optional<Long> findIdByProviderPayment(PaymentProvider provider, String providerPaymentId);

    @Query("select p.id from Payment p where p.reference = :reference")
    Optional<Long> findIdByReference(UUID reference);

    @Query("select p.id from Payment p where p.status = :status order by p.id")
    List<Long> findIdsByStatus(PaymentStatus status);
}
