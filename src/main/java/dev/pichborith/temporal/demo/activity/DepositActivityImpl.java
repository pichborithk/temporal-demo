package dev.pichborith.temporal.demo.activity;

import dev.pichborith.temporal.demo.dto.TransactionRequest;
import dev.pichborith.temporal.demo.exception.FatalFailureException;
import dev.pichborith.temporal.demo.exception.TemporaryFailureException;
import dev.pichborith.temporal.demo.model.User;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import static dev.pichborith.temporal.demo.util.Constant.USERS;

@Slf4j
@Component
public class DepositActivityImpl implements DepositActivity {

  @Override
  public void deposit(TransactionRequest request) {
    log.info("Execute deposit activity");
    try {
      Thread.sleep(3_000);
    } catch (InterruptedException e) {
      log.info("Sleep interrupted");
    }
    User user = USERS.stream()
      .filter(u -> u.getId().equals(request.getTo()))
      .findFirst()
      .orElse(null);

    if (user == null) {
      throw new TemporaryFailureException("User not found");
    }

    boolean isAllowDeposit = !user.getIsRestricted();

    if (!isAllowDeposit) {
      throw new FatalFailureException("Deposite Failed");
    }

    log.info("Deposit Success");
  }
}
