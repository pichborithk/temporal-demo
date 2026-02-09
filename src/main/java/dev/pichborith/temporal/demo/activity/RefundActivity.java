package dev.pichborith.temporal.demo.activity;

import dev.pichborith.temporal.demo.dto.TransactionRequest;
import io.temporal.activity.ActivityInterface;

@ActivityInterface
public interface RefundActivity {

  void refund(TransactionRequest request);

}
