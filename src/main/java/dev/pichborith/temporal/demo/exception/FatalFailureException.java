package dev.pichborith.temporal.demo.exception;

public class FatalFailureException extends RuntimeException {
  public FatalFailureException(String message) { super(message); }
}
