package com.example.fraud.service;

import com.example.fraud.model.FraudAlert;
import com.example.fraud.model.Transaction;
import org.kie.api.runtime.KieContainer;
import org.kie.api.runtime.KieSession;
import org.springframework.stereotype.Service;

@Service
public class FraudDetectionService {

    private final KieContainer kieContainer;

    public FraudDetectionService(KieContainer kieContainer) {
        this.kieContainer = kieContainer;
    }

    /**
     * Evaluates a transaction against all loaded fraud rules.
     *
     * A new stateless-style KieSession is created per evaluation and disposed
     * immediately — keeping things thread-safe and leak-free. For high-volume
     * scenarios consider a session pool or stateless KieSession.
     */
    public FraudAlert evaluate(Transaction transaction) {
        FraudAlert alert = new FraudAlert(transaction.transactionId());

        KieSession session = kieContainer.newKieSession();
        try {
            session.insert(transaction);
            session.insert(alert);
            session.fireAllRules();
        } finally {
            session.dispose();
        }

        return alert;
    }
}
