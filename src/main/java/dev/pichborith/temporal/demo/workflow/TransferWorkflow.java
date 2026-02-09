package dev.pichborith.temporal.demo.workflow;

import dev.pichborith.temporal.demo.dto.TransactionRequest;
import io.temporal.workflow.WorkflowInterface;
import io.temporal.workflow.WorkflowMethod;

@WorkflowInterface
public interface TransferWorkflow {

  @WorkflowMethod
  String start(TransactionRequest request);

}
