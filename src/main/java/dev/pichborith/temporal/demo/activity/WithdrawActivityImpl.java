package dev.pichborith.temporal.demo.activity;

import dev.pichborith.temporal.demo.dto.TransactionRequest;
//import dev.pichborith.temporal.demo.exception.FatalFailureException;
import dev.pichborith.temporal.demo.exception.TemporaryFailureException;
import dev.pichborith.temporal.demo.model.User;
import io.temporal.failure.ApplicationFailure;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import static dev.pichborith.temporal.demo.util.Constant.USERS;

@Slf4j
@Component
public class WithdrawActivityImpl implements WithdrawActivity {

  @Override
  public Double withdraw(TransactionRequest request) {
    log.info("Execute withdraw activity");
    try {
      Thread.sleep(3_000);
    } catch (InterruptedException e) {
      log.info("Sleep interrupted");
    }
    User user = USERS.stream()
      .filter(u -> u.getId().equals(request.getFrom()))
      .findFirst()
      .orElse(null);

    if (user == null) {
      throw new TemporaryFailureException("User not found");
    }

    boolean isAllowWithdraw = user.getBalance() >= request.getAmount()
      && !user.getIsRestricted();

    if (!isAllowWithdraw) {
//      throw new FatalFailureException("Withdraw Failed");
      throw ApplicationFailure.newFailure("Invalid User", "ERROR");
    }

    log.info("Withdraw Success");
    return user.getBalance() - request.getAmount();
  }
}
