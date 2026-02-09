package dev.pichborith.temporal.demo.config.worker;

import dev.pichborith.temporal.demo.activity.DepositActivityImpl;
import dev.pichborith.temporal.demo.activity.RefundActivityImpl;
import dev.pichborith.temporal.demo.activity.WithdrawActivityImpl;
import dev.pichborith.temporal.demo.workflow.TransferWorkflowImpl;
import io.temporal.worker.Worker;
import io.temporal.worker.WorkerFactory;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class TransactionWorker {

  @Value("${temporal.transaction-task-queue}")
  private String transactionTaskQueue;

  private final WorkerFactory factory;

  public TransactionWorker(WorkerFactory factory) {
    this.factory = factory;
  }

  @PostConstruct
  public void start() {

    Worker worker = factory.newWorker(transactionTaskQueue);

    worker.registerWorkflowImplementationTypes(
      TransferWorkflowImpl.class
    );

    worker.registerActivitiesImplementations(
      new WithdrawActivityImpl(),
      new DepositActivityImpl(),
      new RefundActivityImpl()
    );

    factory.start();
  }

}
