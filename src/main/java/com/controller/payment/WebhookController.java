package com.controller.payment;

import com.service.PaymentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;

@RestController
@RequestMapping("/webhook")
@RequiredArgsConstructor
public class WebhookController {

    private final PaymentService paymentService;

    @PostMapping("/payment")
    @Operation(summary = "Receive a payment event from Stripe", tags = "Webhook")
    @ApiResponse(responseCode = "204")
    public ResponseEntity<Void> handlePaymentEvent(@RequestBody byte[] payload,
                                                   @RequestHeader(name = "Stripe-Signature",
                                                   required = false) String signature) {
        paymentService.handleWebhook(new String(payload, StandardCharsets.UTF_8), signature);
        return ResponseEntity.noContent().build();
    }
}
