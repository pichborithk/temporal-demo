package dev.pichborith.temporal.demo.workflow.core;

import lombok.Getter;
import lombok.Setter;
import org.mockserver.client.MockServerClient;
import org.mockserver.mock.action.ExpectationResponseCallback;
import org.mockserver.model.HttpRequest;
import org.mockserver.model.HttpResponse;
import org.mockserver.model.MediaType;

import javax.annotation.ParametersAreNonnullByDefault;

import java.util.function.Function;

import static org.mockserver.model.HttpRequest.request;
import static org.mockserver.model.HttpResponse.response;

@ParametersAreNonnullByDefault
public class MockServerTester {

  @Getter
  private final StubRegistry stubRegistry = new StubRegistry();

  private final MockServerClient mockServerClient;

  @Setter
  private StubConfig stubConfig = StubConfig.config().strictFieldMatching();

  @Getter
  @Setter
  private Fixture fixture;

  public MockServerTester(int mockServerPort) {
    this.mockServerClient = new MockServerClient("localhost", mockServerPort);
    mockServerClient.reset();
    mockServerClient.when(request()).respond(new StubRegistryCallBack());
  }

  // Stub Registration (fluent, all return this)

  public MockServerTester givenStubFor(String url, ExpectedRequest request, String response) {
    stubRegistry.registerStub(HttpStubExpectation.builder()
      .httpMethod("POST")
      .path("/" + url)
      .expectedRequest(request)
      .responseBody(response)
      .stackTrace(Thread.currentThread().getStackTrace())
      .build());
    return this;
  }

  public MockServerTester givenStubFor(String url, ExpectedRequest request, String response, StubConfig config) {
    return givenStubFor(url, applyConfig(request, config), response);
  }

  public MockServerTester givenStubFor(String url, String request, String response, StubConfig config) {
    return givenStubFor(url, applyConfig(ExpectedRequest.of(request), config), response);
  }

  public MockServerTester givenStubFor(String url, String request, String response) {
    return givenStubFor(url, ExpectedRequest.of(request), response, stubConfig);
  }

  public MockServerTester givenStubFor(String url, String request, String response, int statusCode) {
    stubRegistry.registerStub(HttpStubExpectation.builder()
      .httpMethod("POST")
      .path("/" + url)
      .expectedRequest(ExpectedRequest.of(request))
      .responseBody(response)
      .responseStatus(statusCode)
      .stackTrace(Thread.currentThread().getStackTrace())
      .build());
    return this;
  }

  // Test Context

  public MockServerTester setTestContext(String className, String methodName) {
    stubRegistry.setTestContext(className, methodName);
    return this;
  }

  // Internal Helpers

  private ExpectedRequest applyConfig(ExpectedRequest request, StubConfig config) {
    if (!config.getIgnoringPaths().isEmpty()) {
      request = request.ignoringPaths(config.getIgnoringPaths().toArray(new String[0]));
    }
    if (config.isStrictFieldMatching()) {
      request = request.strictFieldMatching();
    }
    return request;
  }

  // Common Helpers

  public MockServerTester withAppToken() {
    stubRegistry.registerStub(HttpStubExpectation.builder()
      .httpMethod("POST")
      .path("/security/token")
      .responseBody(Fixture.AUTHORIZATION.loadFixture("token-success.json"))
      .stubConfig(StubConfig.config().outOfOrder().persistent())
      .stackTrace(Thread.currentThread().getStackTrace())
      .build());
    return this;
  }

  public MockServerTester withPredefinedStub(Function<MockServerTester, MockServerTester> predefinedStub) {
    return predefinedStub.apply(this);
  }

  public MockServerTester withIsolatedFixture(String specificScenarioPath) {
    if (fixture != null) {
      fixture.addSubpath(specificScenarioPath);
    }
    return this;
  }

  public MockServerTester withStrictFieldMatching() {
    stubConfig = stubConfig.strictFieldMatching();
    return this;
  }

  public MockServerTester withIgnoringPaths(String... paths) {
    stubConfig = stubConfig.ignoringPaths(paths);
    return this;
  }

  // Verification

  public MockServerTester verifyAllStubsConsumed() {
    stubRegistry.getErrorIfSomeStubsWereNotCalled()
      .ifPresent(error -> {
        throw error;
      });
    return this;
  }

  // Lifecycle

  public void reset() {
    stubRegistry.reset();
    mockServerClient.reset();
    mockServerClient.when(request()).respond(new StubRegistryCallBack());
  }

  public void close() {
    stubRegistry.publishReport();
    stubRegistry.reset();
    mockServerClient.reset();
  }

  // MockServer <-> StubRegistry Bridge
  private class StubRegistryCallBack implements ExpectationResponseCallback {

    @Override
    public HttpResponse handle(HttpRequest httpRequest) throws Exception {
      String method = httpRequest.getMethod().getValue();
      String path = httpRequest.getPath().getValue();
      String body = httpRequest.getBodyAsString();

      HttpStubExpectation matched = stubRegistry.matchAndConsume(method, path, body);

      return response()
        .withStatusCode(matched.getResponseStatus())
        .withContentType(MediaType.APPLICATION_JSON)
        .withHeader("Connection", "close")
        .withBody(matched.getResponseBody());
    }
  }
}
