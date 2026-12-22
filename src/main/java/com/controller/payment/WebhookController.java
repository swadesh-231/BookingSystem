package com.controller.payment;

import com.service.PaymentService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;

@RestController
@RequestMapping("/webhook")
@RequiredArgsConstructor
public class WebhookController {

    private final PaymentService paymentService;

    @PostMapping("/payment")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void handlePaymentEvent(@RequestBody byte[] payload,
                                   @RequestHeader(name = "Stripe-Signature", required = false) String signature) {
        paymentService.handleWebhook(new String(payload, StandardCharsets.UTF_8), signature);
    }
}
