package com.exception;

public class PaymentRefusedException extends PaymentGatewayException {

    public PaymentRefusedException(String message, Throwable cause) {
        super(message, cause);
    }
}
