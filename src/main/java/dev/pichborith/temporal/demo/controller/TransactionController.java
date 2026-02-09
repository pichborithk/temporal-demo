package dev.pichborith.temporal.demo.controller;

import dev.pichborith.temporal.demo.dispatcher.TransactionDispatcher;
import dev.pichborith.temporal.demo.dto.TransactionRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/transactions")
public class TransactionController {

  private final TransactionDispatcher transactionDispatcher;

  public TransactionController(TransactionDispatcher transactionDispatcher) {
    this.transactionDispatcher = transactionDispatcher;
  }

  @PostMapping
  public ResponseEntity<String> createTransaction(@RequestBody TransactionRequest request) {
    String response = transactionDispatcher.dispatch(request);
    return ResponseEntity.ok(response);
  }
}
