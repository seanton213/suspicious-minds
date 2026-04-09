# suspicious-minds

A Drools 8 + Spring Boot 3 fraud detection engine. Rules fire against an incoming `Transaction` payload and produce a `FraudAlert` with a cumulative risk score and named audit trail of every rule that matched.

## Prerequisites

- Java 21+
- Maven 3.8+

## Run

```bash
mvn spring-boot:run
```

## Test

```bash
mvn test
```

Tests cover every rule in isolation (verifying it fires and that adjacent rules don't), boundary conditions for severity thresholds, and a combined carding-attack scenario that validates the full rule interaction.

## Try it

```bash
curl -s -X POST http://localhost:8080/api/fraud/evaluate \
  -H "Content-Type: application/json" \
  -d '{
    "transactionId": "txn-001",
    "accountId": "acc-42",
    "merchantId": "merch-99",
    "amount": 18000,
    "currency": "USD",
    "originCountry": "NG",
    "accountHomeCountry": "US",
    "channel": "CARD_NOT_PRESENT",
    "merchantCategory": "CRYPTOCURRENCY",
    "knownDevice": false,
    "recentTransactionCount": 11,
    "timestamp": "2024-01-15T03:22:00Z"
  }' | jq
```

Example response:

```json
{
  "transactionId": "txn-001",
  "severity": "CRITICAL",
  "triggeredRules": [
    "LARGE_AMOUNT",
    "VERY_LARGE_AMOUNT",
    "CNP_HIGH_VALUE",
    "GEO_ANOMALY",
    "GEO_ANOMALY_HIGH_VALUE",
    "UNKNOWN_DEVICE",
    "UNKNOWN_DEVICE_CNP",
    "HIGH_RISK_MCC",
    "HIGH_RISK_MCC_UNKNOWN_DEVICE",
    "VELOCITY_MODERATE",
    "VELOCITY_HIGH",
    "VELOCITY_CNP",
    "VELOCITY_GEO_ANOMALY"
  ],
  "riskScore": 235,
  "flagged": true
}
```

## Project layout

```
src/main/resources/rules/
  fraud-detection.drl   # Single-transaction rules: amount, geo anomaly, device, MCC
  velocity-rules.drl    # Velocity / frequency rules

src/main/java/com/example/fraud/
  model/
    Transaction.java    # Immutable record — input fact inserted into the KieSession
    FraudAlert.java     # Mutable class — output fact that rules write scores into
  config/
    DroolsConfig.java   # Compiles .drl files at startup, exposes KieContainer bean
  service/
    FraudDetectionService.java  # Opens a fresh KieSession per evaluation, then disposes it
  controller/
    FraudController.java        # POST /api/fraud/evaluate
```

## How the rules engine works

Each call to `FraudDetectionService.evaluate()`:
1. Creates a fresh `KieSession`
2. Inserts the `Transaction` and an empty `FraudAlert` as facts
3. Calls `fireAllRules()` — every rule whose `when` clause matches both facts fires
4. Disposes the session

Rules are cumulative and independent. A single transaction can match many rules; scores add up. The `update($alert)` call after each `then` block tells Drools the fact changed so downstream rules can react.

## Adding a rule

**1.** Add a `rule` block to any `.drl` file in `src/main/resources/rules/`:

```drools
rule "Suspicious Night-Time Wire"
    when
        $tx : Transaction(
            channel == "WIRE",
            amount > 10000
        )
        $alert : FraudAlert(transactionId == $tx.transactionId)
    then
        $alert.addRule("NIGHT_WIRE", 30);
        update($alert);
end
```

**2.** If you created a new `.drl` file (rather than adding to an existing one), register it in `DroolsConfig.java`:

```java
kfs.write(ResourceFactory.newClassPathResource("rules/your-new-rules.drl"));
```
