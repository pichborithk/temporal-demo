package dev.pichborith.temporal.demo.exception;

public class TemporaryFailureException extends RuntimeException {
  public TemporaryFailureException(String message) { super(message); }
}
