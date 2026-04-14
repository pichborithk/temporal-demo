package dev.pichborith.temporal.demo.workflow.core;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.AccessLevel;
import lombok.experimental.FieldDefaults;

import javax.annotation.Nullable;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.stream.Collectors;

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

  public synchronized String generateReport(String assertionReason,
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
    try {
      Files.createDirectories(methodFile.getParent());
      Files.writeString(
        methodFile,
        buildMethodHtml(
          assertionReason,
          allStubs,
          failedStub,
          actualMethod,
          actualPath,
          actualRequestBody,
          status,
          packageName,
          classSimpleName,
          methodFile
        )
      );
    } catch (IOException e) {
      return "<could not write report>";
    }
    MethodReportEntry entry = new MethodReportEntry(
      packageName,
      testClassName,
      classSimpleName,
      testMethodName,
      status,
      assertionReason,
      relativizeFromRoot(methodFile)
    );

    METHOD_REPORTS.put(testClassName + "#" + testMethodName, entry);

    regenerateNavigationPages();

    return methodFile.toString();
  }

  private void initRunIfNeeded() {
    if (INITIALIZED.compareAndSet(false, true)) {
      try {
        deleteRecursively(ROOT);
        Files.createDirectories(ROOT);
      } catch (IOException ignored) { }
      METHOD_REPORTS.clear();
    }
  }

  private void regenerateNavigationPages() {
    try {
      Files.createDirectories(ROOT.resolve("packages"));
      Files.createDirectories(ROOT.resolve("classes"));

      Map<String, List<MethodReportEntry>> byPackage =
        METHOD_REPORTS.values().stream()
          .sorted(Comparator
            .comparing(MethodReportEntry::className)
            .thenComparing(MethodReportEntry::methodName))
          .collect(Collectors.groupingBy(MethodReportEntry::packageName));

      for (Map.Entry<String, List<MethodReportEntry>> pkgEntry : byPackage.entrySet()) {
        String pkg = pkgEntry.getKey();

        Files.writeString(
          ROOT.resolve(packagePageFile(pkg)),
          buildPackageHtml(pkg, pkgEntry.getValue())
        );

        Map<String, List<MethodReportEntry>> byClass =
          pkgEntry.getValue().stream()
            .collect(Collectors.groupingBy(MethodReportEntry::className));

        for (Map.Entry<String, List<MethodReportEntry>> classEntry : byClass.entrySet()) {
          Files.writeString(
            ROOT.resolve(classPageFile(classEntry.getKey())),
            buildClassHtml(pkg, classEntry.getKey(), classEntry.getValue())
          );
        }
      }

      Files.writeString(
        ROOT.resolve("index.html"),
        buildIndexHtml(byPackage)
      );

    } catch (IOException ignored) {
    }
  }

  private String buildIndexHtml(Map<String, List<MethodReportEntry>> byPackage) {
    long tests = METHOD_REPORTS.size();
    long failures = METHOD_REPORTS.values().stream()
      .filter(e -> e.status == ReportStatus.FAILED)
      .count();
    long successes = tests - failures;

    StringBuilder rows = new StringBuilder();

    for (String pkg : byPackage.keySet().stream().sorted().toList()) {
      List<MethodReportEntry> methods = byPackage.get(pkg);

      long pkgFailures = methods.stream()
        .filter(e -> e.status() == ReportStatus.FAILED)
        .count();

      rows.append("<tr>")
        .append("<td>").append(link(packagePageFile(pkg), esc(pkg))).append("</td>")
        .append("<td>").append(methods.size()).append("</td>")
        .append("<td>").append(pkgFailures).append("</td>")
        .append("<td class=\"")
        .append(pkgFailures == 0 ? "ok" : "fail")
        .append("\">")
        .append(rate(methods.size(), pkgFailures))
        .append("</td>")
        .append("</tr>");
    }

    return page(
      "Test Summary",
      "<h1>Test Summary</h1>"
        + summaryBoxes(tests, failures, successes)
        + "<h2>Packages</h2>"
        + "<table><thead><tr>"
        + "<th>Package</th><th>Tests</th><th>Failures</th><th>Success</th>"
        + "</tr></thead><tbody>"
        + rows
        + "</tbody></table>"
    );
  }

  private String buildPackageHtml(String packageName, List<MethodReportEntry> entries) {
    Map<String, List<MethodReportEntry>> byClass = entries.stream()
      .collect(Collectors.groupingBy(MethodReportEntry::className));

    StringBuilder rows = new StringBuilder();

    for (String className : byClass.keySet().stream().sorted().toList()) {
      List<MethodReportEntry> methods = byClass.get(className);

      long failures = methods.stream()
        .filter(e -> e.status() == ReportStatus.FAILED)
        .count();

      rows.append("<tr>")
        .append("<td>")
        .append(link("../" + classPageFile(className), esc(className)))
        .append("</td>")
        .append("<td>")
        .append(methods.size())
        .append("</td>")
        .append("<td>")
        .append(failures)
        .append("</td>")
        .append("<td class=\"")
        .append(failures == 0 ? "ok" : "fail")
        .append("\">")
        .append(rate(methods.size(), failures))
        .append("</td>")
        .append("</tr>");
    }

    return page(
      "Package " + packageName,
      breadcrumb(link("/index.html", "all") + " &gt; " + esc(packageName))
        + "<h1>Package " + esc(packageName) + "</h1>"
        + "<table>"
        + "<thead><tr><th>Class</th><th>Tests</th><th>Failures</th><th>Success</th></tr></thead>"
        + "<tbody>"
        + rows
        + "</tbody></table>"
    );
  }

  private String buildClassHtml(String packageName, String className, List<MethodReportEntry> entries) {

    StringBuilder rows = new StringBuilder();

    entries.stream()
      .sorted(Comparator.comparing(MethodReportEntry::methodName))
      .forEach(entry -> rows.append("<tr>")
        .append("<td>")
        .append(link("../" + entry.methodPath(), esc(entry.methodName())))
        .append("</td>")
        .append("<td class=\"")
        .append(entry.status() == ReportStatus.FAILED ? "fail" : "ok")
        .append("\">")
        .append(entry.status())
        .append("</td>")
        .append("<td>")
        .append(esc(entry.reason()))
        .append("</td>")
        .append("</tr>")
      );

    return page(
      "Class " + className,
      breadcrumb(
        link("/index.html", "all") + " &gt; "
          + link("../" + packagePageFile(packageName), esc(packageName))
          + " &gt; " + esc(className)
      )
        + "<h1>Class " + esc(className) + "</h1>"
        + "<table>"
        + "<thead><tr><th>Method</th><th>Status</th><th>Reason</th></tr></thead>"
        + "<tbody>"
        + rows
        + "</tbody></table>"
    );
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

    long matched = allStubs.stream()
      .filter(s -> s.getState() == HttpStubExpectation.State.MATCHED)
      .count();

    long pendingRaw = allStubs.stream()
      .filter(HttpStubExpectation::isPending)
      .count();

    long failed = (failedStub != null || status == ReportStatus.FAILED) ? 1 : 0;

    long pending = Math.max(
      0,
      pendingRaw - ((failedStub != null && failedStub.isPending()) ? 1 : 0)
    );

    StringBuilder stubs = new StringBuilder();

    for (HttpStubExpectation stub : allStubs) {
      renderStub(
        stubs,
        stub,
        stub.equals(failedStub),
        actualMethod,
        actualPath,
        actualRequestBody
      );
    }

    if (failedStub == null && actualPath != null && status == ReportStatus.FAILED) {
      renderUnexpectedCall(
        stubs,
        actualMethod,
        actualPath,
        actualRequestBody
      );
    }

    String relIndex = relativize(methodFile, ROOT.resolve("index.html"));
    String relPackage = relativize(methodFile, ROOT.resolve(packagePageFile(packageName)));
    String relClass = relativize(methodFile, ROOT.resolve(classPageFile(classSimpleName)));

    return page(
      "Method " + testMethodName,
      breadcrumb(
        link(relIndex, "all") + " &gt; "
          + link(relPackage, esc(packageName)) + " &gt; "
          + link(relClass, esc(classSimpleName)) + " &gt; "
          + esc(testMethodName)
      )
        + "<h1>" + esc(testMethodName) + "</h1>"
        + "<div class=\"status " + (status == ReportStatus.FAILED ? "fail" : "ok") + "\">"
        + status
        + "</div>"
        + "<div class=\"reason\">"
        + esc(assertionReason)
        + "</div>"
        + methodSummaryBoxes(matched, failed, pending)
        + "<h2>Stub Calls</h2>"
        + stubs
    );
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
      ? "<span class=\"stub-tag ooo\">outOfOrder</span>"
      : "";

    String persistentTag = stub.getStubConfig().isPersistent()
      ? "<span class=\"stub-tag persistent\">persistent</span>"
      : "";

    sb.append("<div class=\"").append(cssClass).append("\">")
      .append("<div class=\"stub-header\">")
      .append("<span class=\"state\">[").append(stateText).append("]</span>")
      .append("<code>")
      .append(esc(stub.getHttpMethod())).append(" ")
      .append(esc(stub.getPath()))
      .append("</code>")
      .append(outOfOrderTag)
      .append(persistentTag)
      .append("</div>");

    if (isPending && isFailed) {
      sb.append("<div class=\"pending-detail\">")
        .append("<div class=\"hint\">This stub is still pending and was not consumed.</div>")
        .append("</div>");
    }

    if (isFailed) {
      String expectedJson = stub.getExpectedRequest() != null
        ? stub.getExpectedRequest().getContent()
        : null;

      renderDiffSection(sb, expectedJson, actualRequestBody);

      if (actualMethod != null || actualPath != null) {
        sb.append("<div class=\"actual-call\">Actual call: <code>")
          .append(esc(actualMethod)).append(" ")
          .append(esc(actualPath))
          .append("</code></div>");
      }
    }

    sb.append("</div>");
  }

  private void renderUnexpectedCall(
    StringBuilder sb,
    @Nullable String method,
    @Nullable String path,
    @Nullable String body
  ) {
    sb.append("<div class=\"stub fail\">")
      .append("<div class=\"stub-header\">")
      .append("<span class=\"state\">[FAILED]</span>")
      .append("<code>no more calls expected</code>")
      .append("</div>");

    renderDiffSection(sb, null, body);

    sb.append("<div class=\"actual-call\">Actual call: <code>")
      .append(esc(method)).append(" ")
      .append(esc(path))
      .append("</code></div>")
      .append("</div>");
  }

  private void renderDiffSection(
    StringBuilder sb,
    @Nullable String expectedJson,
    @Nullable String actualJson
  ) {

    List<DiffEntry> diffs = diffJson(expectedJson, actualJson);

    sb.append("<details class=\"compare-details\" open>")
      .append("<summary>Compare expected vs actual</summary>")
      .append("<div class=\"diff-section\">")
      .append("<div class=\"diff-pane\">")
      .append("<div class=\"diff-title\">Expected</div>")
      .append("<pre class=\"json-block\">")
      .append(lineDiffHtml(expectedJson, actualJson, true))
      .append("</pre></div>")
      .append("<div class=\"diff-pane\">")
      .append("<div class=\"diff-title\">Actual</div>")
      .append("<pre class=\"json-block\">")
      .append(lineDiffHtml(actualJson, expectedJson, false))
      .append("</pre></div>")
      .append("</div>")
      .append("</details>");

    sb.append("<details class=\"path-diff-details\">")
      .append("<summary>Path differences (")
      .append(diffs.size())
      .append(")</summary>")
      .append("<div class=\"diff-list\">");

    if (diffs.isEmpty()) {
      sb.append("<div class=\"ok\">No structural differences found.</div>");
    } else {
      sb.append(
        "<div class=\"diff-table-wrap\">"
          + "<table class=\"diff-table\">"
          + "<colgroup>"
          + "<col class=\"diff-col-type\">"
          + "<col class=\"diff-col-path\">"
          + "<col class=\"diff-col-expected\">"
          + "<col class=\"diff-col-actual\">"
          + "</colgroup>"
          + "<thead>"
          + "<tr>"
          + "<th>Type</th>"
          + "<th>Path</th>"
          + "<th>Expected</th>"
          + "<th>Actual</th>"
          + "</tr>"
          + "</thead>"
          + "<tbody>"
      );

      for (DiffEntry diff : diffs) {
        sb.append("<tr>")
          .append("<td class=\"type-cell\">").append(esc(diff.type())).append("</td>")
          .append("<td class=\"path-cell\"><code>").append(esc(diff.path())).append("</code></td>")
          .append("<td class=\"value-cell\"><code>").append(esc(diff.expectedValue())).append("</code></td>")
          .append("<td class=\"value-cell\"><code>").append(esc(diff.actualValue())).append("</code></td>")
          .append("</tr>");
      }

      sb.append("</tbody></table></div>");
    }

    sb.append("</div></details>");
  }

  private String lineDiffHtml(
    @Nullable String primaryJson,
    @Nullable String otherJson,
    boolean isExpectedPane
  ) {

    if (primaryJson == null) {
      return isExpectedPane
        ? "<span class=\"diff-missing\">(no expected body)</span>"
        : "<span class=\"diff-extra\">(no actual body)</span>";
    }

    String pretty = prettyPrint(primaryJson);
    String prettyOther = otherJson != null ? prettyPrint(otherJson) : "";

    Set<String> otherLines = new LinkedHashSet<>(List.of(prettyOther.split("\n")));

    StringBuilder out = new StringBuilder();

    for (String line : pretty.split("\n")) {

      String trimmed = line.stripTrailing();
      String escaped = esc(trimmed);

      if (!otherLines.contains(trimmed)) {
        out.append("<span class=\"")
          .append(isExpectedPane ? "diff-missing" : "diff-extra")
          .append("\">")
          .append(escaped)
          .append("</span>\n");
      } else {
        out.append(escaped).append("\n");
      }
    }

    return out.toString();
  }

  private List<DiffEntry> diffJson(@Nullable String expectedJson, @Nullable String actualJson) {
    List<DiffEntry> diffs = new ArrayList<>();
    JsonNode expectedNode = parseJson(expectedJson);
    JsonNode actualNode = parseJson(actualJson);
    compareNodes("*", expectedNode, actualNode, diffs);
    return diffs;
  }

  private void compareNodes(
    String path,
    @Nullable JsonNode expected,
    @Nullable JsonNode actual,
    List<DiffEntry> diffs
  ) {

    if (expected == actual) {
      return;
    }

    if (expected == null) {
      diffs.add(new DiffEntry(
        "EXTRA_FIELD",
        path,
        "<missing>",
        nodeValue(actual)
      ));
      return;
    }

    if (actual == null) {
      diffs.add(new DiffEntry(
        "MISSING_FIELD",
        path,
        nodeValue(expected),
        "<missing>"
      ));
      return;
    }

    if (isJsonUnitPlaceholder(expected)) {
      if (!matchesJsonUnitPlaceholder(expected, actual)) {
        diffs.add(new DiffEntry(
          "VALUE_MISMATCH",
          path,
          nodeValue(expected),
          nodeValue(actual)
        ));
      }
      return;
    }

    if (!expected.getNodeType().equals(actual.getNodeType())) {
      diffs.add(new DiffEntry(
        "TYPE_MISMATCH",
        path,
        nodeValue(expected),
        nodeValue(actual)
      ));
      return;
    }

    if (expected.isObject()) {
      Set<String> keys = new LinkedHashSet<>();

      expected.fieldNames().forEachRemaining(keys::add);
      actual.fieldNames().forEachRemaining(keys::add);

      for (String key : keys) {
        compareNodes(
          path + "." + key,
          expected.get(key),
          actual.get(key),
          diffs
        );
      }
      return;
    }

    if (expected.isArray()) {
      int max = Math.max(expected.size(), actual.size());

      for (int i = 0; i < max; i++) {
        compareNodes(
          path + "[" + i + "]",
          i < expected.size() ? expected.get(i) : null,
          i < actual.size() ? actual.get(i) : null,
          diffs
        );
      }
      return;
    }

    if (!expected.equals(actual)) {
      diffs.add(new DiffEntry("VALUE_MISMATCH", path, nodeValue(expected), nodeValue(actual)));
    }
  }

  private boolean isJsonUnitPlaceholder(@Nullable JsonNode node) {
    if (node == null || !node.isTextual()) {
      return false;
    }
    String value = node.asText();
    return value.startsWith("$(json-unit.") && value.endsWith("]");
  }

  private boolean matchesJsonUnitPlaceholder(JsonNode expectedPlaceholder, JsonNode actual) {
    String placeholder = expectedPlaceholder.asText();
    return switch (placeholder) {
      case "$(json-unit.ignore)", "$(json-unit.ignore-element)" -> true;
      case "$(json-unit.any-string)" -> actual.isTextual();
      case "$(json-unit.any-number)" -> actual.isNumber();
      case "$(json-unit.any-boolean)" -> actual.isBoolean();
      case "$(json-unit.any-array)" -> actual.isArray();
      case "$(json-unit.any-object)" -> actual.isObject();
      case "$(json-unit.any-null)" -> actual.isNull();
      default -> false;
    };
  }

  @Nullable
  private JsonNode parseJson(@Nullable String json) {
    if (json == null) {
      return null;
    }
    try {
      return MAPPER.readTree(json);
    } catch (Exception e) {
      return null;
    }
  }

  private String nodeValue(@Nullable JsonNode node) {
    if (node == null) {
      return "<missing>";
    }
    if (node.isObject()) {
      return node.size() == 0 ? "{}" : "{...}";
    }
    if (node.isArray()) {
      return node.size() == 0 ? "[]" : "[...]";
    }
    if (node.isNull()) {
      return "null";
    }
    return node.asText();
  }

  private String prettyPrint(@Nullable String json) {
    if (json == null) {
      return "null";
    }
    try {
      JsonNode node = MAPPER.readTree(json);
      return MAPPER.writerWithDefaultPrettyPrinter()
        .writeValueAsString(node);
    } catch (Exception e) {
      return json;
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

  private String packagePageFile(String packageName) {
    return "packages/" + safeFileName(packageName) + ".html";
  }

  private String classPageFile(String className) {
    return "classes/" + safeFileName(className) + ".html";
  }

  private String safeFileName(String value) {
    return value.replaceAll("[^a-zA-Z0-9._-]", "_");
  }

  private String relativizeFromRoot(Path path) {
    return ROOT.relativize(path)
      .toString()
      .replace('\\', '/');
  }

  private String relativize(Path from, Path to) {
    return from.getParent()
      .relativize(to)
      .toString()
      .replace('\\', '/');
  }

  private String page(String title, String body) {
    return "<!DOCTYPE html>"
      + "<html>"
      + "<head>"
      + "<meta charset=\"UTF-8\">"
      + "<title>" + esc(title) + "</title>"
      + "<style>" + CSS + "</style>"
      + "</head>"
      + "<body>"
      + "<div class=\"header\">"
      + "<div class=\"header-inner\">"
      + "<h1>Stubs Report</h1>"
      + "<div class=\"header-sub\">" + esc(title) + "</div>"
      + "</div>"
      + "</div>"
      + "<div class=\"content\">" + body + "</div>"
      + "</body>"
      + "</html>";
  }

  private String breadcrumb(String content) {
    return "<div class=\"breadcrumbs\">" + content + "</div>";
  }

  private String summaryBoxes(long tests, long failures, long successes) {
    return "<div class=\"summary\">"
      + box("tests", tests, "")
      + box("failures", failures, failures == 0 ? "ok" : "fail")
      + box("successes", successes, successes == tests ? "ok" : "")
      + "</div>";
  }

  private String methodSummaryBoxes(long matches, long failed, long pending) {
    return "<div class=\"summary\">"
      + box("matches", matches, "ok")
      + box("failed", failed, "fail")
      + box("pending", pending, "warn")
      + "</div>";
  }

  private String box(String label, long value, String css) {
    return "<div class=\"box " + css + "\">"
      + "<div class=\"counter\">" + value + "</div>"
      + "<div class=\"label\">" + esc(label) + "</div>"
      + "</div>";
  }

  private String rate(long tests, long failures) {
    if (tests == 0) {
      return "N/A";
    }
    long success = tests - failures;
    return (success * 100 / tests) + "%";
  }

  private String link(String href, String label) {
    return "<a href=\"" + esc(href) + "\">" + esc(label) + "</a>";
  }

  private static String esc(@Nullable String value) {
    if (value == null) {
      return "";
    }
    return value
      .replace("&", "&amp;")
      .replace("<", "&lt;")
      .replace(">", "&gt;")
      .replace("\"", "&quot;");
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

  private record MethodReportEntry(
    String packageName,
    String className,
    String classSimpleName,
    String methodName,
    ReportStatus status,
    String reason,
    String methodPath
  ) { }

  private record DiffEntry(
    String type,
    String path,
    String expectedValue,
    String actualValue
  ) { }

  private static final String CSS = """
    body {
        font-family: "Segoe UI", Arial, sans-serif;
        margin: 0;
        background: #f5f7fa;
        color: #222;
    }
    
    header {
        background: linear-gradient(120deg, #162b50, #273075);
        color: #fff;
        padding: 16px 0;
    }
    
    .header-inner {
        max-width: 1200px;
        margin: 0 auto;
        padding: 0 20px;
    }
    
    .header h1 {
        margin: 0;
        font-size: 22px;
    }
    
    .header-sub {
        margin-top: 4px;
        color: #d6e0ff;
        font-size: 13px;
    }
    
    .content {
        max-width: 1200px;
        margin: 0 auto;
        padding: 20px;
    }
    
    .breadcrumbs {
        margin-bottom: 12px;
        color: #666;
        font-size: 13px;
    }
    
    .summary {
        display: flex;
        gap: 10px;
        margin: 16px 0;
    }
    
    .box {
        background: #fff;
        border: 1px solid #d9dee7;
        border-radius: 6px;
        padding: 10px 14px;
        min-width: 120px;
    }
    
    .box.ok {
        background: #e8f5e9;
        border-color: #a5d6a7;
    }
    
    .box.fail {
        background: #ffebee;
        border-color: #ffcdd2;
    }
    
    .box.warn {
        background: #fff8e1;
        border-color: #ffe082;
    }
    
    .counter {
        font-size: 20px;
        font-weight: 700;
    }
    
    table {
        width: 100%;
        border-collapse: collapse;
        background: #fff;
        border: 1px solid #d9dee7;
    }
    
    th, td {
        padding: 10px;
        border-bottom: 1px solid #e8ecf2;
        text-align: left;
        vertical-align: top;
    }
    
    th {
        background: #f0f3f8;
    }
    
    .ok {
        color: #1b5e20;
    }
    
    .fail {
        color: #b71c1c;
    }
    
    .pending-state {
        color: #8a6b00;
        font-weight: 700;
    }
    
    .status {
        margin: 8px 0 12px;
        font-weight: 700;
    }
    
    .reason {
        margin-bottom: 12px;
    }
    
    .stub {
        border: 1px solid #e0e0e0;
        border-radius: 6px;
        background: #fff;
        margin: 10px 0;
    }
    
    .stub-header {
        padding: 10px 12px;
        border-bottom: 1px solid #eef2f7;
    }
    
    .stub.ok .stub-header {
        border-left: 4px solid #2e7d32;
    }
    
    .stub.fail .stub-header {
        border-left: 4px solid #c62828;
    }
    
    .stub.waiting .stub-header {
        border-left: 4px solid #f9a825;
    }
    
    .state {
        font-weight: 700;
        margin-right: 8px;
    }
    
    .stub-tag {
        margin-left: 8px;
        padding: 2px 8px;
        border-radius: 10px;
        font-size: 11px;
        font-weight: 600;
    }
    
    .stub-tag.ooo {
        background: #e8f0fe;
        color: #1a73e8;
    }
    
    .stub-tag.persistent {
        background: #f3e5f5;
        color: #6a1b9a;
    }
    
    .pending-detail {
        padding: 10px 12px;
        background: #fffdf4;
    }
    
    .hint {
        color: #8a6b00;
        font-size: 12px;
        margin-top: 6px;
    }
    
    .compare-details {
        margin: 10px 12px;
        border: 1px solid #e3e8f0;
        border-radius: 6px;
        background: #fafcff;
    }
    
    .compare-details > summary {
        cursor: pointer;
        padding: 8px 10px;
        font-weight: 600;
    }
    
    .diff-section {
        display: grid;
        grid-template-columns: 1fr 1fr;
        gap: 8px;
        padding: 10px 12px;
    }
    
    .diff-pane {
        border: 1px solid #e3e8f0;
        border-radius: 4px;
        overflow: hidden;
    }
    
    .diff-title {
        background: #f2f5f9;
        padding: 6px 8px;
        font-weight: 700;
        font-size: 12px;
    }
    
    .json-block {
        margin: 0;
        padding: 10px;
        background: #fff;
        white-space: pre-wrap;
        font-family: Menlo, monospace;
        font-size: 12px;
    }
    
    .path-diff-details {
        margin: 10px 12px 12px;
        border: 1px solid #e3e8f0;
        border-radius: 6px;
        background: #fff;
    }
    
    .path-diff-details > summary {
        cursor: pointer;
        padding: 8px 10px;
        font-weight: 600;
    }
    
    .diff-list {
        padding: 0 12px 12px;
    }
    
    .diff-table-wrap {
        overflow-x: auto;
        border: 1px solid #e3e8f0;
        border-radius: 4px;
    }
    
    .diff-table {
        width: 100%;
        min-width: 900px;
        table-layout: auto;
        border: none;
    }
    
    .diff-col-type {
        width: 1%;
    }
    
    .diff-col-path {
        width: 45%;
    }
    
    .diff-col-expected,
    .diff-col-actual {
        width: 27%;
    }
    
    .diff-table th,
    .diff-table td {
        border-bottom: 1px solid #e8ecf2;
        vertical-align: top;
        font-size: 12px;
    }
    
    .type-cell {
        white-space: nowrap;
    }
    
    .path-cell code {
        white-space: pre-wrap;
        word-break: break-all;
        font-size: 12px;
    }
    
    .value-cell code {
        white-space: pre-wrap;
        word-break: break-word;
        font-size: 12px;
    }
    
    .diff-missing {
        background: #ffd7d7;
        display: block;
    }
    
    .diff-extra {
        background: #d7ffd7;
        display: block;
    }
    
    .actual-call {
        padding: 0 12px 12px;
        color: #7a1e1e;
    }
    
    code {
        font-family: Menlo, monospace;
    }
    
    a {
        color: #0b57d0;
        text-decoration: none;
    }
    
    a:hover {
        text-decoration: underline;
    }
    """;
}
