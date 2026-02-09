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
public class RefundActivityImpl implements RefundActivity {

  @Override
  public void refund(TransactionRequest request) {
    log.info("Execute refund activity");
    User user = USERS.stream()
      .filter(u -> u.getId().equals(request.getFrom()))
      .findFirst()
      .orElse(null);

    if (user == null) {
      throw new TemporaryFailureException("User not found");
    }

    boolean isAllowRefund = !user.getIsRestricted();

    if (!isAllowRefund) {
      throw new FatalFailureException("Refund Failed");
    }

    log.info("Refund Success");
  }
}
