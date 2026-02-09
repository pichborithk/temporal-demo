package dev.pichborith.temporal.demo.dispatcher;

import dev.pichborith.temporal.demo.dto.TransactionRequest;
import dev.pichborith.temporal.demo.strategy.TransactionStrategy;
import io.temporal.api.common.v1.WorkflowExecution;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class TransactionDispatcher {

  private final List<TransactionStrategy> strategies;

  public TransactionDispatcher(List<TransactionStrategy> strategies) {
    this.strategies = strategies;
  }

  public String dispatch(TransactionRequest request) {
//    WorkflowExecution execution = strategies.stream()
//      .filter(s -> s.isSupported(request.getType()))
//      .findFirst()
//      .orElseThrow(() -> new IllegalArgumentException("No transaction strategy found for type " + request.getType()))
//      .startWorkflow(request);
//    return execution.getWorkflowId();
    return strategies.stream()
      .filter(s -> s.isSupported(request.getType()))
      .findFirst()
      .orElseThrow(() -> new IllegalArgumentException("No transaction strategy found for type " + request.getType()))
      .startWorkflow(request);

  }
}
