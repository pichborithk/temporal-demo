package dev.pichborith.temporal.demo.strategy;

import dev.pichborith.temporal.demo.dto.TransactionRequest;
import io.temporal.api.common.v1.WorkflowExecution;
import org.springframework.stereotype.Component;

@Component
public class PaymentStrategy implements TransactionStrategy{

//  @Override
//  public WorkflowExecution startWorkflow(TransactionRequest transactionRequest) {
//    return null;
//  }

  @Override
  public String startWorkflow(TransactionRequest transactionRequest) {
    return null;
  }

  @Override
  public boolean isSupported(String type) {
    return "PAYMENT".equals(type);
  }
}
