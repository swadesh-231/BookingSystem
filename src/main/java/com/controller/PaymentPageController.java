package com.controller;

import com.service.PaymentService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;

import java.util.UUID;

@Controller
@RequestMapping("/payments")
@RequiredArgsConstructor
public class PaymentPageController {

    private final PaymentService paymentService;

    @GetMapping("/{reference}/status")
    public String showStatus(@PathVariable UUID reference, Model model) {
        model.addAttribute("payment", paymentService.getPaymentPage(reference));
        return "payment-status";
    }
}
