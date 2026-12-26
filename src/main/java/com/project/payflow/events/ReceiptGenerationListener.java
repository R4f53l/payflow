package com.project.payflow.events;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import com.project.payflow.service.ReceiptService;

import io.awspring.cloud.sqs.annotation.SqsListener;

@Component
public class ReceiptGenerationListener {
    private final ReceiptService receiptService; 

    public ReceiptGenerationListener(ReceiptService receiptService){
        this.receiptService = receiptService; 
    }

    private final Logger log = LoggerFactory.getLogger(ReceiptGenerationListener.class);

    @SqsListener("${payflow.aws.sqs.receipt-queue}")
    public void onPaymentApproved (PaymentApprovedEvent event){
        log.info("Mensagem recebida do SQS para gerar comprovante do pedido {}", event.orderId()); 
        receiptService.generateReceipt(event);
    }


}
