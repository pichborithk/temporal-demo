package dev.pichborith.temporal.demo.workflow;

import dev.pichborith.temporal.demo.activity.DepositActivity;
import dev.pichborith.temporal.demo.activity.RefundActivity;
import dev.pichborith.temporal.demo.activity.WithdrawActivity;
import dev.pichborith.temporal.demo.dto.TransactionRequest;
import dev.pichborith.temporal.demo.exception.FatalFailureException;
import dev.pichborith.temporal.demo.exception.TemporaryFailureException;
import io.temporal.activity.ActivityOptions;
import io.temporal.activity.LocalActivityOptions;
import io.temporal.common.RetryOptions;
import io.temporal.workflow.Async;
import io.temporal.workflow.Promise;
import io.temporal.workflow.Workflow;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.Duration;

@Slf4j
@Component
public class TransferWorkflowImpl implements TransferWorkflow {

  public TransferWorkflowImpl() {
  }

  @Override
  public String start(TransactionRequest request) {
    ActivityOptions options = ActivityOptions.newBuilder()
      .setStartToCloseTimeout(Duration.ofSeconds(10))
      .setRetryOptions(RetryOptions.newBuilder()
                         .setMaximumAttempts(3)
//                         .setDoNotRetry(FatalFailureException.class.getName())
                         .setDoNotRetry("ERROR")
                         .setInitialInterval(Duration.ofSeconds(5))
                         .build())
      .build();
    WithdrawActivity withdrawActivity = Workflow.newActivityStub(WithdrawActivity.class, options);
    DepositActivity depositActivity = Workflow.newActivityStub(DepositActivity.class, options);
    RefundActivity refundActivity = Workflow.newActivityStub(RefundActivity.class, options);

    Double remainBalance = withdrawActivity.withdraw(request);
    try {
      depositActivity.deposit(request);
      log.info("Transfer completed successfully");
      return "Transaction Completed, Total balance remain is: " + remainBalance;
    } catch (Exception e) {
      refundActivity.refund(request);
      log.info("Transfer failed");
      return "Transaction Failed, Total balance remain is: " + (request.getAmount() + remainBalance);
    }

//    Promise<Double> withdrawPromise = Async.function(() -> withdrawActivity.withdraw(request));
//    Promise<Void> depositPromise = Async.procedure(depositActivity::deposit, request);
//
//    Double remainBalance = withdrawPromise.get();
//    try {
//      depositPromise.get();
//      log.info("Transfer completed successfully");
//      return "Transaction Completed, Total balance remain is: " + remainBalance;
//    } catch (Exception e) {
//      refundActivity.refund(request);
//      log.info("Transfer failed");
//      return "Transaction Failed, Total balance remain is: " + (request.getAmount() + remainBalance);
//    }
  }
}
