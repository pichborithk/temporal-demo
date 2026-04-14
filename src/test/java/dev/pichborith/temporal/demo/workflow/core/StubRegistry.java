package dev.pichborith.temporal.demo.workflow.core;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.experimental.FieldDefaults;
import lombok.experimental.NonFinal;
import org.hamcrest.core.Is;
import org.opentest4j.AssertionFailedError;

import javax.annotation.Nullable;
import javax.annotation.ParametersAreNonnullByDefault;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedDeque;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.stream.Stream;

@ParametersAreNonnullByDefault
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class StubRegistry {

  List<HttpStubExpectation> allRegisteredStubs = new ArrayList<>();
  Queue<HttpStubExpectation> orderedStubs = new ConcurrentLinkedQueue<>();
  Map<String, List<HttpStubExpectation>> outOfOrderStubsByPath = new ConcurrentHashMap<>();
  Deque<HttpStubExpectation> processedStubs = new ConcurrentLinkedDeque<>();
  Deque<HttpStubExpectation> skippedStubs = new ConcurrentLinkedDeque<>();

  @Getter
  boolean strictOrderVerification = true;

  @NonFinal
  volatile String testClassName = "UnknownTest";
  @NonFinal
  volatile String testMethodName = "UnknownMethod";
  @NonFinal
  volatile boolean hasFailure;
  @NonFinal
  volatile String lastAssertionReason = "Test completed.";
  @NonFinal
  volatile String lastDetailedDescription;
  @NonFinal
  volatile String lastActualMethod;
  @NonFinal
  volatile String lastActualPath;
  @NonFinal
  volatile String lastActualRequestBody;
  @NonFinal
  volatile HttpStubExpectation lastExpectedStub;

  public void setTestContext(String testClassName, String testMethodName) {
    this.testClassName = testClassName;
    this.testMethodName = testMethodName;
  }

  public synchronized void registerStub(HttpStubExpectation stub) {
    allRegisteredStubs.add(stub);
    if (stub.getStubConfig().isOutOfOrder()) {
      outOfOrderStubsByPath
        .computeIfAbsent(stub.getPath(), k -> new ArrayList<>())
        .add(stub);
    } else {
      orderedStubs.add(stub);
    }
  }

  public synchronized HttpStubExpectation matchAndConsume(String method,
                                                          String path,
                                                          @Nullable
                                                          String requestBody) {
    HttpStubExpectation nextOrdered = orderedStubs.peek();
    if (nextOrdered != null
      && nextOrdered.getPath().equals(path)
      && nextOrdered.getHttpMethod().equalsIgnoreCase(method)) {
      try {
        nextOrdered.verifyRequest(requestBody);
        orderedStubs.poll();
        markMatched(nextOrdered);
        return nextOrdered;
      } catch (Throwable throwable) {
        // Fall through to out-of-order
      }
    }

    List<HttpStubExpectation> oooStubs = outOfOrderStubsByPath.getOrDefault(path, List.of());
    for (HttpStubExpectation oooStub : oooStubs) {
      if (!oooStub.isPending() && !oooStub.getStubConfig().isPersistent()) {
        continue;
      }
      if (!oooStub.getHttpMethod().equalsIgnoreCase(method)) {
        continue;
      }
      try {
        oooStub.verifyRequest(requestBody);
        if (!oooStub.getStubConfig().isPersistent()) {
          markMatched(oooStub);
        } else if (oooStub.isPending()) {
          markMatched(oooStub);
        }
        return oooStub;
      } catch (Throwable ignored) {
      }
    }

    if (nextOrdered != null && !nextOrdered.getPath().equals(path)) {
      for (HttpStubExpectation orderedStub : orderedStubs) {
        if (orderedStub.getPath().equals(path) && orderedStub.getHttpMethod().equalsIgnoreCase(method)) {
          try {
            orderedStub.verifyRequest(requestBody);
            throw new AssertionError(buildFailMessage(
              "Request arrived out of expected order.",
              nextOrdered, method, path, requestBody,
              "There is a matching stub for " + path + "but it's not the next expected stub. "
                + "Reorder your stub declarations or mark this stub as outOfOder."
            ));
          } catch (AssertionFailedError e) {
            throw e;
          } catch (Throwable ignored) { }
        }
      }
    }

    throw new AssertionFailedError(
      buildFailMessage("No matching stub found for incoming request.",
        nextOrdered, method, path, requestBody,
        "Either deploy a stub for this call (test issue) or remove this call (code issue)."
      )
    );
  }

  public Optional<AssertionFailedError> getErrorIfSomeStubsWereNotCalled() {
    if (countUnconsumedRequiredStubs() > 0) {
      return Optional.of(new AssertionFailedError(buildFailMessage(
        "Test finished but some deployed stubs were never called.",
        null, null, null, null, null)));
    }
    return Optional.empty();
  }

  // TODO: publishReport
  @SuppressWarnings("UnusedReturnValue")
  public synchronized String publishReport() {
    long pendingStubs = countPendingStubs();
    boolean failedByPendingStubs = !hasFailure && pendingStubs > 0;

    return "";
  }

  public synchronized void reset() {
    allRegisteredStubs.clear();
    orderedStubs.clear();
    outOfOrderStubsByPath.clear();
    processedStubs.clear();
    skippedStubs.clear();
    hasFailure = false;
    lastAssertionReason = "Test completed.";
    lastDetailedDescription = null;
    lastActualMethod = null;
    lastActualPath = null;
    lastActualRequestBody = null;
    lastExpectedStub = null;
  }

  private void markMatched(HttpStubExpectation stub) {
    stub.markMatched();
    processedStubs.add(stub);
  }

  private long countUnconsumedRequiredStubs() {
    long unconsumedOrdered = orderedStubs.stream()
      .filter(HttpStubExpectation::isPending)
      .count();
    long unconsumedOoo = outOfOrderStubsByPath.values().stream()
      .flatMap(List::stream)
      .filter(s -> s.isPending() && !s.getStubConfig().isPersistent())
      .count();
    return unconsumedOrdered + unconsumedOoo;
  }

  private Long countPendingStubs() {
    return allRegisteredStubs.stream().filter(HttpStubExpectation::isPending).count();
  }

  private String buildFailMessage(String assertionReason,
                                  @Nullable HttpStubExpectation currentExpectedStub,
                                  @Nullable String actualMethod,
                                  @Nullable String actualPath,
                                  @Nullable String actualRequestBody,
                                  @Nullable String detailedDescription) {
    hasFailure = true;
    lastAssertionReason = assertionReason;
    lastDetailedDescription = detailedDescription;
    lastActualMethod = actualMethod;
    lastActualMethod = actualPath;
    lastActualRequestBody = actualRequestBody;
    lastExpectedStub = currentExpectedStub;

//    new TestReportGenerator(testClassName, testMethodName)
//      .generateReport(assertionReason,
//                      allRegisteredStubs,
//                      currentExpectedStub,
//                      actualMethod,
//                      actualPath,
//                      actualRequestBody,
//                      TestReportGenerator.ReportStatus.FAILED);

    List<String> lines = new ArrayList<>();
    lines.add("");
    lines.add("======================================================================");
    lines.add("STUB FAILURE: " + assertionReason);
    lines.add("======================================================================");

    long matched = allRegisteredStubs.stream()
      .filter(s -> s.getState() == HttpStubExpectation.State.MATCHED).count();
    long pending = allRegisteredStubs.stream().filter(HttpStubExpectation::isPending).count();
    lines.add(String.format(" Stubs: %d matched, %d pending", matched, pending));

    if (currentExpectedStub != null) {
      lines.add("  Expected next: " + currentExpectedStub.getHttpMethod() + " " + currentExpectedStub.getPath());
    }
    if (actualMethod != null && actualPath != null) {
      lines.add("  Received: " + actualMethod + " " + actualPath);
    }
    lines.add("-----------------------------------------------------------------------");
    for (HttpStubExpectation stub : allRegisteredStubs) {
      if (stub.equals(currentExpectedStub)) {
        lines.add("  [FAIL]    " + stub.getHttpMethod() + " " + stub.getPath());
      } else if (stub.isPending()) {
        lines.add("  [waiting]    " + stub.getHttpMethod() + " " + stub.getPath());
      }
    }
    if (detailedDescription != null) {
      lines.add("-----------------------------------------------------------------------");
      lines.add("  Hint: " + detailedDescription);
    }
    lines.add("======================================================================");
    return String.join("\n", lines);
  }

}