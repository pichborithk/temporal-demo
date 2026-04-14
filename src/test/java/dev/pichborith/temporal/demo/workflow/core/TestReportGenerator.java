package dev.pichborith.temporal.demo.workflow.core;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.AccessLevel;
import lombok.experimental.FieldDefaults;

import javax.annotation.Nullable;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;

@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class TestReportGenerator {

  public enum ReportStatus {
    PASSED, FAILED
  }

  static final ObjectMapper MAPPER = new ObjectMapper();
  static final Path ROOT = Paths.get("build", "reports", "stubs-report");
  static final AtomicBoolean INITIALIZED = new AtomicBoolean(false);
  static final Map<String, MethodReportEntry> METHOD_REPORTS = new ConcurrentHashMap<>();
  String testClassName;
  String testMethodName;

  public TestReportGenerator(String testClassName, String testMethodName) {
    this.testClassName = testClassName;
    this.testMethodName = testMethodName;
  }

  public synchronized String generateReport(
    String assertionReason,
    List<HttpStubExpectation> allStubs,
    @Nullable HttpStubExpectation failedStub,
    @Nullable String actualMethod,
    @Nullable String actualPath,
    @Nullable String actualRequestBody,
    ReportStatus status) {
    initRunIfNeeded();
    String packageName = packageNameOf(testClassName);
    String classSimpleName = classSimpleNameOf(testClassName);
    String packagePath = packageName.replace('.', '/');
    Path methodFile = ROOT.resolve("methods")
      .resolve(packagePath)
      .resolve(classSimpleName)
      .resolve(safeFileName(testMethodName) + ".html");
//    try {
//      Files.createDirectories(methodFile.getParent());
//      Files.writestring(methodFile, buildMethodhtmu( assertionReason, allStubs,
//        failedstub, actualMethod, actualPath, actualRequestBody, status, packageName, cLassSimpLeName, methodFile
//      )) ;
//    } catch (I0Exception e) {
//      return "<could not write reports";
//      MethodReportEntry entry = new MethodReportEntry
//      packageName, testClassName, cLassSimpLeName, testMethodName, status, assertionReason,
//        relativizeFromRoot(methodFile)
//) ;
//      METHOD_REPORTS.put(testCLassName + "#"+ testMethodName, entry);
    return "";
  }

  private void initRunIfNeeded() {
    if (INITIALIZED.compareAndSet(false, true)) {
      try {
        deleteRecursively(ROOT);
        Files.createDirectories(ROOT);
      } catch (IOException ignored) { }
    }
    METHOD_REPORTS.clear();
  }

  private void deleteRecursively(Path root) throws IOException {
    if (!Files.exists(root)) {
      return;
    }
    List<Path> paths = Files.walk(root)
      .sorted(Comparator.reverseOrder())
      .toList();
    for (Path path : paths) {
      Files.deleteIfExists(path);
    }
  }

  private String packageNameOf(String fqcn) {
    int idx = fqcn.lastIndexOf('.');
    return idx < 0 ? "default" : fqcn.substring(0, idx);
  }

  private String classSimpleNameOf(String fqcn) {
    int idx = fqcn.lastIndexOf('.');
    return idx < 0 ? fqcn : fqcn.substring(idx + 1);
  }

  private String safeFileName(String value) {
    return value.replaceAll("[^a-zA-Z0-9._-]", "_");
  }

  private String buildMethodHtml(
    String assertionReason,
    List<HttpStubExpectation> allStubs,
    @Nullable HttpStubExpectation failedStub,
    @Nullable String actualMethod,
    @Nullable String actualPath,
    @Nullable String actualRequestBody,
    ReportStatus status,
    String packageName,
    String classSimpleName,
    Path methodFile
  ) {
    long matched = allStubs.stream().filter(s -> s.getState() == HttpStubExpectation.State.MATCHED).count();
    long pendingRaw = allStubs.stream().filter(HttpStubExpectation::isPending).count();
    long failed = (failedStub != null || status == ReportStatus.FAILED) ? 1 : 0;
    long pending = Math.max(0, pendingRaw - ((failedStub != null && failedStub.isPending()) ? 1 : 0));

    StringBuilder stubs = new StringBuilder();
//    for (HttpStubExpectation stub: allStubs) {
//      renderStub(stubs, stub, stub.equals(failedStub), actualMethod, actualPath, actualRequ
//      if (failedStub = null && actuallath!= null då status = ReportStatus.FAILED) {
//        renderUnexpectedCall(stubs, actualMethod, actualPath, actualRequestBody);
//      }
//      String reLIndex = relativize(methodFile, ROOT.resolve("index.html"));
//      String rePackage = relativize(methodFile, ROOT. resolve(packagePageFile(packageName))) ;
//      String rellass = relativize(methodFile, ROOT.resolve(classPageFile(testCLassName)));
    return "";
  }

  private void renderStub(
    StringBuilder sb,
    HttpStubExpectation stub,
    boolean isFailed,
    @Nullable String actualMethod,
    @Nullable String actualPath,
    @Nullable String actualRequestBody
  ) {
    HttpStubExpectation.State state = stub.getState();
    boolean isMatched = state == HttpStubExpectation.State.MATCHED;
    boolean isPending = state == HttpStubExpectation.State.PENDING;

    String cssClass = isFailed ? "stub fail" : isMatched ? "stub ok" : "stub waiting";
    String stateText = isFailed ? "FAILED" : isMatched ? "MATCHED" : "PENDING";
    String outOfOrderTag = stub.getStubConfig().isOutOfOrder()
      ? "<span class=\"stub-tag ooo\">outOfOrder</span>" : "";
    String persistentTag = stub.getStubConfig().isPersistent()
      ? "<span class=\"stub-tag persistent\">persistent</span>" : "";

    sb.append("<div class=\"").append(cssClass).append("\">")
      .append("<div class=\"stub-header\">")
      .append("<span class=\"state\">[").append(stateText).append("]</span>")
      .append("<code>").append(esc(stub.getHttpMethod())).append(" ")
      .append(esc(stub.getPath())).append("</code>")
      .append(outOfOrderTag)
      .append(persistentTag)
      .append("</div>");

    if (isPending && !isFailed) {
      sb.append("<div class=\"pending-detail\">")
        .append("<div class=\"hint\">This stub is still pending and was not consumed.</div>");
      sb.append("</div>");
    }

    if (isFailed) {
      String expectedJson = stub.getExpectedRequest() != null ? stub.getExpectedRequest().getContent() : null;
      // TODO
    }

  }

  private String esc(@Nullable String value) {
    if (value == null) {
      return "";
    }
    return value.replace("&", "&amp;")
      .replace("<", "&lt;")
      .replace(">", "&gt;")
      .replace("\"", "&quot;");
  }

  private record MethodReportEntry(
    String packageName,
    String className,
    String classSimpleName,
    String methodName,
    ReportStatus status,
    String methodPath
  ) { }
}
