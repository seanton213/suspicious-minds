package com.example.fraud.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Mutable output fact inserted alongside the Transaction into the KieSession.
 * Rules call addRule() to accumulate a risk score and a named audit trail.
 *
 * Cannot be a record — Drools rules mutate it in-place via update().
 */
public class FraudAlert {

    public enum Severity { LOW, MEDIUM, HIGH, CRITICAL }

    private final String transactionId;
    private Severity severity = Severity.LOW;
    private final List<String> triggeredRules = new ArrayList<>();
    private int riskScore = 0;

    public FraudAlert(String transactionId) {
        this.transactionId = transactionId;
    }

    public void addRule(String ruleName, int score) {
        triggeredRules.add(ruleName);
        riskScore += score;
        recalculateSeverity();
    }

    public boolean isFlagged() {
        return !triggeredRules.isEmpty();
    }

    public String getTransactionId()        { return transactionId; }
    public Severity getSeverity()           { return severity; }
    public List<String> getTriggeredRules() { return Collections.unmodifiableList(triggeredRules); }
    public int getRiskScore()               { return riskScore; }

    private void recalculateSeverity() {
        if      (riskScore >= 80) severity = Severity.CRITICAL;
        else if (riskScore >= 50) severity = Severity.HIGH;
        else if (riskScore >= 25) severity = Severity.MEDIUM;
        else                      severity = Severity.LOW;
    }
}
