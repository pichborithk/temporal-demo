package dev.pichborith.temporal.demo.config;

import io.temporal.client.WorkflowClient;
import io.temporal.client.WorkflowClientOptions;
import io.temporal.serviceclient.WorkflowServiceStubs;
import io.temporal.serviceclient.WorkflowServiceStubsOptions;
import io.temporal.worker.WorkerFactory;
import io.temporal.worker.WorkerFactoryOptions;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class TemporalConfig {

  @Value("${temporal.namespace}")
  private String namespace;
  @Value("${temporal.target}")
  private String target;

  @Bean
  public WorkflowServiceStubs workflowServiceStubs() {
    WorkflowServiceStubsOptions options = WorkflowServiceStubsOptions.newBuilder()
      .setTarget(target)
      .build();

    return WorkflowServiceStubs.newServiceStubs(options);
  }

  @Bean
  public WorkflowClient workflowClient(WorkflowServiceStubs service) {
    return WorkflowClient.newInstance(service, WorkflowClientOptions.newBuilder()
      .setNamespace(namespace)
      .build());
  }

  @Bean(destroyMethod = "shutdown")
  public WorkerFactory workerFactory(WorkflowClient client) {
    WorkerFactoryOptions options = WorkerFactoryOptions.newBuilder()
      .build();
    return WorkerFactory.newInstance(client, options);
  }

//  @Bean
//  public Worker worker(WorkerFactory factory) {
//
//    Worker worker = factory.newWorker(transactionTaskQueue);
//
//    worker.registerWorkflowImplementationTypes(
//      TransferWorkflowImpl.class
//    );
//
//    worker.registerActivitiesImplementations(
//      new WithdrawActivityImpl(),
//      new DepositActivityImpl(),
//      new RefundActivityImpl()
//    );
//
//    factory.start();
//    return worker;
//  }

}
