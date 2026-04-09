package com.example.fraud;

import com.example.fraud.model.FraudAlert;
import com.example.fraud.model.Transaction;
import com.example.fraud.service.FraudDetectionService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.math.BigDecimal;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
class FraudDetectionServiceTest {

    @Autowired
    private FraudDetectionService service;

    // ---------------------------------------------------------------------------
    // Baseline — a clean domestic, card-present, known-device, low-value transaction
    // ---------------------------------------------------------------------------

    private Transaction.Builder base() {
        return Transaction.builder()
                .transactionId("txn-test")
                .accountId("acc-001")
                .merchantId("merch-001")
                .currency("USD")
                .channel("CARD_PRESENT")
                .originCountry("US")
                .accountHomeCountry("US")
                .knownDevice(true)
                .recentTransactionCount(1)
                .timestamp(Instant.now());
    }

    @Test
    void cleanTransaction_noRulesFire() {
        Transaction tx = base().amount(new BigDecimal("50.00")).build();
        FraudAlert alert = service.evaluate(tx);

        assertThat(alert.isFlagged()).isFalse();
        assertThat(alert.getRiskScore()).isEqualTo(0);
        assertThat(alert.getSeverity()).isEqualTo(FraudAlert.Severity.LOW);
    }

    // ---------------------------------------------------------------------------
    // Amount rules
    // ---------------------------------------------------------------------------

    @Test
    void largeAmount_firesLargeAmountRule() {
        Transaction tx = base().amount(new BigDecimal("6000.00")).build();
        FraudAlert alert = service.evaluate(tx);

        assertThat(alert.getTriggeredRules()).contains("LARGE_AMOUNT");
        assertThat(alert.getTriggeredRules()).doesNotContain("VERY_LARGE_AMOUNT");
        assertThat(alert.getRiskScore()).isEqualTo(20);
    }

    @Test
    void veryLargeAmount_firesBothAmountRules() {
        Transaction tx = base().amount(new BigDecimal("20000.00")).build();
        FraudAlert alert = service.evaluate(tx);

        assertThat(alert.getTriggeredRules()).contains("LARGE_AMOUNT", "VERY_LARGE_AMOUNT");
        assertThat(alert.getRiskScore()).isEqualTo(50);
        assertThat(alert.getSeverity()).isEqualTo(FraudAlert.Severity.HIGH);
    }

    // ---------------------------------------------------------------------------
    // CNP rules
    // ---------------------------------------------------------------------------

    @Test
    void cnpHighValue_firesCnpRule() {
        Transaction tx = base()
                .amount(new BigDecimal("2500.00"))
                .channel("CARD_NOT_PRESENT")
                .build();
        FraudAlert alert = service.evaluate(tx);

        assertThat(alert.getTriggeredRules()).contains("CNP_HIGH_VALUE");
    }

    @Test
    void cnpLowValue_doesNotFireCnpRule() {
        Transaction tx = base()
                .amount(new BigDecimal("500.00"))
                .channel("CARD_NOT_PRESENT")
                .build();
        FraudAlert alert = service.evaluate(tx);

        assertThat(alert.getTriggeredRules()).doesNotContain("CNP_HIGH_VALUE");
    }

    // ---------------------------------------------------------------------------
    // Geographic anomaly rules
    // ---------------------------------------------------------------------------

    @Test
    void geoAnomaly_firesGeoRule() {
        Transaction tx = base()
                .amount(new BigDecimal("200.00"))
                .originCountry("RU")
                .build();
        FraudAlert alert = service.evaluate(tx);

        assertThat(alert.getTriggeredRules()).contains("GEO_ANOMALY");
        assertThat(alert.getTriggeredRules()).doesNotContain("GEO_ANOMALY_HIGH_VALUE");
    }

    @Test
    void geoAnomalyHighValue_firesBothGeoRules() {
        Transaction tx = base()
                .amount(new BigDecimal("1500.00"))
                .originCountry("RU")
                .build();
        FraudAlert alert = service.evaluate(tx);

        assertThat(alert.getTriggeredRules()).contains("GEO_ANOMALY", "GEO_ANOMALY_HIGH_VALUE");
    }

    @Test
    void sameCountry_noGeoRule() {
        Transaction tx = base()
                .amount(new BigDecimal("5000.00"))
                .originCountry("US")
                .accountHomeCountry("US")
                .build();
        FraudAlert alert = service.evaluate(tx);

        assertThat(alert.getTriggeredRules()).doesNotContain("GEO_ANOMALY");
    }

    // ---------------------------------------------------------------------------
    // Device rules
    // ---------------------------------------------------------------------------

    @Test
    void unknownDevice_firesDeviceRule() {
        Transaction tx = base()
                .amount(new BigDecimal("100.00"))
                .knownDevice(false)
                .build();
        FraudAlert alert = service.evaluate(tx);

        assertThat(alert.getTriggeredRules()).contains("UNKNOWN_DEVICE");
        assertThat(alert.getTriggeredRules()).doesNotContain("UNKNOWN_DEVICE_CNP");
    }

    @Test
    void unknownDeviceCnp_firesBothDeviceRules() {
        Transaction tx = base()
                .amount(new BigDecimal("100.00"))
                .knownDevice(false)
                .channel("CARD_NOT_PRESENT")
                .build();
        FraudAlert alert = service.evaluate(tx);

        assertThat(alert.getTriggeredRules()).contains("UNKNOWN_DEVICE", "UNKNOWN_DEVICE_CNP");
    }

    // ---------------------------------------------------------------------------
    // Merchant category rules
    // ---------------------------------------------------------------------------

    @Test
    void highRiskMerchant_firesRule() {
        Transaction tx = base()
                .amount(new BigDecimal("100.00"))
                .merchantCategory("GAMBLING")
                .build();
        FraudAlert alert = service.evaluate(tx);

        assertThat(alert.getTriggeredRules()).contains("HIGH_RISK_MCC");
        assertThat(alert.getTriggeredRules()).doesNotContain("HIGH_RISK_MCC_UNKNOWN_DEVICE");
    }

    @Test
    void highRiskMerchantUnknownDevice_firesBothMccRules() {
        Transaction tx = base()
                .amount(new BigDecimal("100.00"))
                .merchantCategory("CRYPTOCURRENCY")
                .knownDevice(false)
                .build();
        FraudAlert alert = service.evaluate(tx);

        assertThat(alert.getTriggeredRules()).contains("HIGH_RISK_MCC", "HIGH_RISK_MCC_UNKNOWN_DEVICE");
    }

    @Test
    void allHighRiskCategories_eachFireMccRule() {
        for (String mcc : new String[]{"GAMBLING", "CRYPTOCURRENCY", "WIRE_TRANSFER", "MONEY_ORDER"}) {
            Transaction tx = base().amount(new BigDecimal("50.00")).merchantCategory(mcc).build();
            FraudAlert alert = service.evaluate(tx);
            assertThat(alert.getTriggeredRules())
                    .as("Expected HIGH_RISK_MCC to fire for MCC: " + mcc)
                    .contains("HIGH_RISK_MCC");
        }
    }

    @Test
    void lowRiskMerchant_doesNotFireMccRule() {
        Transaction tx = base()
                .amount(new BigDecimal("50.00"))
                .merchantCategory("GROCERY")
                .build();
        FraudAlert alert = service.evaluate(tx);

        assertThat(alert.getTriggeredRules()).doesNotContain("HIGH_RISK_MCC");
    }

    // ---------------------------------------------------------------------------
    // Velocity rules
    // ---------------------------------------------------------------------------

    @Test
    void moderateVelocity_firesModerateRule() {
        Transaction tx = base()
                .amount(new BigDecimal("10.00"))
                .recentTransactionCount(5)
                .build();
        FraudAlert alert = service.evaluate(tx);

        assertThat(alert.getTriggeredRules()).contains("VELOCITY_MODERATE");
        assertThat(alert.getTriggeredRules()).doesNotContain("VELOCITY_HIGH");
    }

    @Test
    void highVelocity_firesBothVelocityRules() {
        Transaction tx = base()
                .amount(new BigDecimal("10.00"))
                .recentTransactionCount(11)
                .build();
        FraudAlert alert = service.evaluate(tx);

        assertThat(alert.getTriggeredRules()).contains("VELOCITY_MODERATE", "VELOCITY_HIGH");
    }

    @Test
    void velocityCnp_firesVelocityCnpRule() {
        Transaction tx = base()
                .amount(new BigDecimal("10.00"))
                .channel("CARD_NOT_PRESENT")
                .recentTransactionCount(6)
                .build();
        FraudAlert alert = service.evaluate(tx);

        assertThat(alert.getTriggeredRules()).contains("VELOCITY_CNP");
    }

    @Test
    void velocityGeoAnomaly_firesVelocityGeoRule() {
        Transaction tx = base()
                .amount(new BigDecimal("10.00"))
                .originCountry("BR")
                .recentTransactionCount(6)
                .build();
        FraudAlert alert = service.evaluate(tx);

        assertThat(alert.getTriggeredRules()).contains("VELOCITY_GEO_ANOMALY");
    }

    // ---------------------------------------------------------------------------
    // Severity boundary tests
    // ---------------------------------------------------------------------------

    @Test
    void riskScore25_mediumSeverity() {
        // UNKNOWN_DEVICE (15) + VELOCITY_MODERATE (5 tx, 20) = 35 — but let's use
        // a combination that reliably lands in the MEDIUM band (25-49)
        Transaction tx = base()
                .amount(new BigDecimal("100.00"))
                .knownDevice(false)  // UNKNOWN_DEVICE = 15
                .merchantCategory("GAMBLING") // HIGH_RISK_MCC = 20
                .build();
        FraudAlert alert = service.evaluate(tx);

        assertThat(alert.getRiskScore()).isGreaterThanOrEqualTo(25);
        assertThat(alert.getSeverity()).isEqualTo(FraudAlert.Severity.MEDIUM);
    }

    // ---------------------------------------------------------------------------
    // Combined scenario — carding attack
    // ---------------------------------------------------------------------------

    @Test
    void cardingAttack_criticalScore() {
        Transaction tx = base()
                .amount(new BigDecimal("1500.00"))
                .channel("CARD_NOT_PRESENT")
                .originCountry("NG")
                .knownDevice(false)
                .recentTransactionCount(12)
                .build();

        FraudAlert alert = service.evaluate(tx);

        assertThat(alert.isFlagged()).isTrue();
        assertThat(alert.getSeverity()).isEqualTo(FraudAlert.Severity.CRITICAL);
        assertThat(alert.getTriggeredRules()).contains(
                "CNP_HIGH_VALUE",
                "GEO_ANOMALY", "GEO_ANOMALY_HIGH_VALUE",
                "UNKNOWN_DEVICE", "UNKNOWN_DEVICE_CNP",
                "VELOCITY_MODERATE", "VELOCITY_HIGH", "VELOCITY_CNP", "VELOCITY_GEO_ANOMALY"
        );
    }
}
