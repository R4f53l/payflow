package com.project.payflow.events;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import io.awspring.cloud.sns.core.SnsTemplate;

@Component
public class PaymentApprovedEventListener {
    private final SnsTemplate snsTemplate;        
    private final String topicArn; 
    
    public PaymentApprovedEventListener(SnsTemplate snsTemplate, @Value("${payflow.aws.sns.payment-events-topic}") String topicArn){
        this.snsTemplate = snsTemplate; 
        this.topicArn = topicArn; 
    }

    private final static Logger log = LoggerFactory.getLogger(PaymentApprovedEventListener.class);

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onPaymentApproved(PaymentApprovedEvent event){
        try{
            snsTemplate.convertAndSend(topicArn, event);
            log.info("Evento PaymentApproved publicado no SNS para o pedido {}", event.orderId());
        }catch(Exception e){
            log.error("Falha ao publicar PaymentApprovedEvent no SNS para o pedido {}", event.orderId(), e);
        }
    }
}
