package dev.pichborith.temporal.demo.strategy;

import dev.pichborith.temporal.demo.dto.TransactionRequest;
import io.temporal.api.common.v1.WorkflowExecution;

public interface TransactionStrategy {

  String startWorkflow(TransactionRequest transactionRequest);
//  WorkflowExecution startWorkflow(TransactionRequest transactionRequest);

  boolean isSupported(String type);

}
