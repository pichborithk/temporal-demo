package dev.pichborith.temporal.demo.workflow.core;

import lombok.Builder;
import lombok.Getter;
import lombok.ToString;

import javax.annotation.Nullable;

@Builder
@Getter
@ToString(exclude = {"stackTrace"})
public class HttpStubExpectation {

  String httpMethod;
  String path;

  @Nullable
  ExpectedRequest expectedRequest;

  String responseBody;

  @Builder.Default
  int responseStatus = 200;
  @Builder.Default
  StubConfig stubConfig = StubConfig.config();

  StackTraceElement[] stackTrace;

  @Builder.Default
  private State state = State.PENDING;

  public boolean isPending() {
    return state == State.PENDING;
  }

  public boolean markMatched() {
    return state == State.MATCHED;
  }

  public boolean markSkipped() {
    return state == State.SKIPPED;
  }

  public void verifyRequest(String actualRequest) {
    if (expectedRequest == null || expectedRequest.isSkipVerification()) {
      return;
    }
    expectedRequest.assertThatMatches(actualRequest);
  }

  public String toDisplayLabel() {
    String reqLabel = expectedRequest != null ? expectedRequest.toString() : "(no request body)";
    return httpMethod + " " + path + "\n" + reqLabel;
  }

  public enum State {
    PENDING,
    MATCHED,
    SKIPPED
  }
}
