package dev.pichborith.temporal.demo.util;

import dev.pichborith.temporal.demo.model.User;

import java.util.List;

public class Constant {

  public static final String TRANSACTION_TASK_QUEUE = "transaction-task-queue";

  public static final List<User> USERS = List.of(
    User.builder().id("1").isRestricted(false).balance(10.0).build(),
    User.builder().id("2").isRestricted(false).balance(5.0).build(),
    User.builder().id("3").isRestricted(true).balance(5.0).build()
  );
}
