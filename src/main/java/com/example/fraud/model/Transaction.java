package com.example.fraud.model;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * Immutable record representing a single payment transaction.
 * Inserted into the KieSession as a fact for rule evaluation.
 */
public record Transaction(
        String transactionId,
        String accountId,
        String merchantId,
        BigDecimal amount,
        String currency,
        /** ISO 3166-1 alpha-2 country where the transaction originated */
        String originCountry,
        /** Country on file for this account */
        String accountHomeCountry,
        /** e.g. "CARD_PRESENT", "CARD_NOT_PRESENT", "ACH", "WIRE" */
        String channel,
        /** MCC description, e.g. "GAMBLING", "ELECTRONICS" */
        String merchantCategory,
        Instant timestamp,
        /** Number of transactions this account made in the last 10 minutes */
        int recentTransactionCount,
        /** Whether this device / IP fingerprint has been seen before for this account */
        boolean knownDevice
) {
    public static Builder builder() {
        return new Builder();
    }

    public static final class Builder {
        private String transactionId;
        private String accountId;
        private String merchantId;
        private BigDecimal amount;
        private String currency;
        private String originCountry;
        private String accountHomeCountry;
        private String channel;
        private String merchantCategory;
        private Instant timestamp;
        private int recentTransactionCount;
        private boolean knownDevice;

        public Builder transactionId(String v)           { transactionId = v;           return this; }
        public Builder accountId(String v)               { accountId = v;               return this; }
        public Builder merchantId(String v)              { merchantId = v;              return this; }
        public Builder amount(BigDecimal v)              { amount = v;                  return this; }
        public Builder currency(String v)                { currency = v;                return this; }
        public Builder originCountry(String v)           { originCountry = v;           return this; }
        public Builder accountHomeCountry(String v)      { accountHomeCountry = v;      return this; }
        public Builder channel(String v)                 { channel = v;                 return this; }
        public Builder merchantCategory(String v)        { merchantCategory = v;        return this; }
        public Builder timestamp(Instant v)              { timestamp = v;               return this; }
        public Builder recentTransactionCount(int v)     { recentTransactionCount = v;  return this; }
        public Builder knownDevice(boolean v)            { knownDevice = v;             return this; }

        public Transaction build() {
            return new Transaction(
                    transactionId, accountId, merchantId, amount, currency,
                    originCountry, accountHomeCountry, channel, merchantCategory,
                    timestamp, recentTransactionCount, knownDevice
            );
        }
    }
}
