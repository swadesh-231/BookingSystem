package com.service;

public interface CancellationService {

    void cancel(Long userId, Long bookingId);
}
