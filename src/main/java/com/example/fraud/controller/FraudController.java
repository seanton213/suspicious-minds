package com.example.fraud.controller;

import com.example.fraud.model.FraudAlert;
import com.example.fraud.model.Transaction;
import com.example.fraud.service.FraudDetectionService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/fraud")
public class FraudController {

    private final FraudDetectionService fraudDetectionService;

    public FraudController(FraudDetectionService fraudDetectionService) {
        this.fraudDetectionService = fraudDetectionService;
    }

    /**
     * POST /api/fraud/evaluate
     *
     * Accepts a Transaction payload and returns a FraudAlert describing
     * which rules fired and the resulting risk score.
     */
    @PostMapping("/evaluate")
    public ResponseEntity<FraudAlert> evaluate(@RequestBody Transaction transaction) {
        FraudAlert alert = fraudDetectionService.evaluate(transaction);
        return ResponseEntity.ok(alert);
    }
}
