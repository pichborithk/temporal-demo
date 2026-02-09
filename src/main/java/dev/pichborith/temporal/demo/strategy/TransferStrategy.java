package dev.pichborith.temporal.demo.strategy;

import dev.pichborith.temporal.demo.dto.TransactionRequest;
import dev.pichborith.temporal.demo.util.Constant;
import dev.pichborith.temporal.demo.workflow.TransferWorkflow;
import io.temporal.api.common.v1.WorkflowExecution;
import io.temporal.client.WorkflowClient;
import io.temporal.client.WorkflowOptions;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
public class TransferStrategy implements TransactionStrategy {

  private final WorkflowClient workflowClient;

  public TransferStrategy(WorkflowClient workflowClient) {
    this.workflowClient = workflowClient;
  }

//  @Override
//  public WorkflowExecution startWorkflow(TransactionRequest request) {
//    WorkflowOptions options = WorkflowOptions.newBuilder()
//      .setTaskQueue(Constant.TRANSACTION_TASK_QUEUE)
//      .setWorkflowId(UUID.randomUUID().toString())
//      .build();
//
//    var workflow = workflowClient.newWorkflowStub(TransferWorkflow.class, options);
//    return WorkflowClient.start(workflow::start, request);
//  }

  @Override
  public String startWorkflow(TransactionRequest request) {
    WorkflowOptions options = WorkflowOptions.newBuilder()
      .setTaskQueue(Constant.TRANSACTION_TASK_QUEUE)
      .setWorkflowId(UUID.randomUUID().toString())
      .build();

    var workflow = workflowClient.newWorkflowStub(TransferWorkflow.class, options);
    return workflow.start(request);
  }

  @Override
  public boolean isSupported(String type) {
    return "TRANSFER".equals(type);
  }
}
