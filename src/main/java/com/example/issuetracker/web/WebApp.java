package com.example.issuetracker.web;

import com.example.issuetracker.dao.impl.SqliteCommentDao;
import com.example.issuetracker.dao.impl.SqliteIssueDao;
import com.example.issuetracker.db.Database;
import com.example.issuetracker.exception.EntityNotFoundException;
import com.example.issuetracker.model.Comment;
import com.example.issuetracker.model.Issue;
import com.example.issuetracker.model.IssuePriority;
import com.example.issuetracker.model.IssueStatus;
import com.example.issuetracker.service.IssueService;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Browser front-end for the tracker: a searchable issue list, contextual status-change
 * actions, and comments. Built on the JDK's built-in {@link HttpServer} (no framework
 * dependency) - every form POSTs and redirects back to {@code /}, so the page always reflects
 * live DB state. The search box is the one place this app uses client-side JavaScript: a plain
 * {@code input} listener that shows/hides issue cards by substring match, no page reload.
 */
public final class WebApp {

    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("MMM d, HH:mm");

    private final IssueService issueService;

    private WebApp(Database database) {
        this.issueService = new IssueService(new SqliteIssueDao(database), new SqliteCommentDao(database));
    }

    public static void main(String[] args) throws IOException {
        int port = args.length > 0 ? Integer.parseInt(args[0]) : 8080;

        Database database = new Database("issue-tracker-webapp.db");
        database.initializeSchema();

        WebApp app = new WebApp(database);
        HttpServer server = HttpServer.create(new InetSocketAddress(port), 0);
        server.createContext("/", app::handleIndex);
        server.createContext("/issues", app::handleCreateIssue);
        server.createContext("/issues/assign", app::handleAssign);
        server.createContext("/issues/start", app::handleStartProgress);
        server.createContext("/issues/resolve", app::handleResolve);
        server.createContext("/issues/close", app::handleClose);
        server.createContext("/issues/reopen", app::handleReopen);
        server.createContext("/issues/comment", app::handleAddComment);
        server.start();

        System.out.println("Issue Tracker UI running at http://localhost:" + port + "/");
    }

    // ------------------------------------------------------------------
    // Route handlers
    // ------------------------------------------------------------------

    private void handleIndex(HttpExchange exchange) throws IOException {
        if (!"GET".equals(exchange.getRequestMethod())) {
            respond(exchange, 405, "text/plain", "Method not allowed");
            return;
        }
        Map<String, String> query = parseQuery(exchange.getRequestURI().getRawQuery());
        respond(exchange, 200, "text/html; charset=utf-8", renderPage(query.get("error"), query.get("notice")));
    }

    private void handleCreateIssue(HttpExchange exchange) throws IOException {
        if (!"/issues".equals(exchange.getRequestURI().getPath()) || !"POST".equals(exchange.getRequestMethod())) {
            respond(exchange, 404, "text/plain", "Not found");
            return;
        }
        Map<String, String> form = parseForm(exchange);
        try {
            issueService.createIssue(
                    form.get("title"), form.getOrDefault("description", ""),
                    IssuePriority.valueOf(form.get("priority")), form.get("reportedBy"));
            redirect(exchange, "/?notice=" + encode("Issue reported."));
        } catch (RuntimeException e) {
            redirect(exchange, "/?error=" + encode(friendlyMessage(e)));
        }
    }

    private void handleAssign(HttpExchange exchange) throws IOException {
        withIssueAction(exchange, form -> issueService.assignIssue(
                Long.parseLong(form.get("issueId")), form.get("assignee")), "Issue assigned.");
    }

    private void handleStartProgress(HttpExchange exchange) throws IOException {
        withIssueAction(exchange, form -> issueService.startProgress(
                Long.parseLong(form.get("issueId"))), "Moved to in progress.");
    }

    private void handleResolve(HttpExchange exchange) throws IOException {
        withIssueAction(exchange, form -> issueService.resolveIssue(
                Long.parseLong(form.get("issueId"))), "Issue resolved.");
    }

    private void handleClose(HttpExchange exchange) throws IOException {
        withIssueAction(exchange, form -> issueService.closeIssue(
                Long.parseLong(form.get("issueId"))), "Issue closed.");
    }

    private void handleReopen(HttpExchange exchange) throws IOException {
        withIssueAction(exchange, form -> issueService.reopenIssue(
                Long.parseLong(form.get("issueId"))), "Issue reopened.");
    }

    private void handleAddComment(HttpExchange exchange) throws IOException {
        if (!"POST".equals(exchange.getRequestMethod())) {
            respond(exchange, 405, "text/plain", "Method not allowed");
            return;
        }
        Map<String, String> form = parseForm(exchange);
        try {
            issueService.addComment(Long.parseLong(form.get("issueId")), form.get("author"), form.get("body"));
            redirect(exchange, "/?notice=" + encode("Comment added."));
        } catch (RuntimeException | EntityNotFoundException e) {
            redirect(exchange, "/?error=" + encode(friendlyMessage(e)));
        }
    }

    @FunctionalInterface
    private interface IssueAction {
        Issue apply(Map<String, String> form) throws EntityNotFoundException;
    }

    private void withIssueAction(HttpExchange exchange, IssueAction action, String successMessage) throws IOException {
        if (!"POST".equals(exchange.getRequestMethod())) {
            respond(exchange, 405, "text/plain", "Method not allowed");
            return;
        }
        Map<String, String> form = parseForm(exchange);
        try {
            action.apply(form);
            redirect(exchange, "/?notice=" + encode(successMessage));
        } catch (RuntimeException | EntityNotFoundException e) {
            redirect(exchange, "/?error=" + encode(friendlyMessage(e)));
        }
    }

    private static String friendlyMessage(Exception e) {
        return e.getMessage() != null ? e.getMessage() : e.getClass().getSimpleName();
    }

    // ------------------------------------------------------------------
    // Rendering
    // ------------------------------------------------------------------

    private String renderPage(String error, String notice) {
        List<Issue> issues = issueService.getAllIssues();

        StringBuilder html = new StringBuilder();
        html.append("<!doctype html><html><head><meta charset=\"utf-8\">");
        html.append("<title>Issue Tracker</title>");
        html.append("<style>").append(CSS).append("</style></head><body>");
        html.append("<h1>Issue Tracker</h1>");

        if (notice != null) {
            html.append("<div class=\"banner notice\">").append(escape(notice)).append("</div>");
        }
        if (error != null) {
            html.append("<div class=\"banner error\">").append(escape(error)).append("</div>");
        }

        html.append("<input type=\"text\" id=\"issueSearch\" placeholder=\"Filter by title...\" "
                + "class=\"search-box\">");

        html.append("<div id=\"issueList\">");
        for (Issue issue : issues) {
            html.append(renderIssueCard(issue));
        }
        html.append("</div>");

        html.append("<section><h2>Report an issue</h2>")
                .append("<form method=\"post\" action=\"/issues\" class=\"inline-form\">")
                .append(textInput("title", "Title", true))
                .append(textInput("description", "Description", false))
                .append(enumSelect("priority", IssuePriority.values()))
                .append(textInput("reportedBy", "Reported by", true))
                .append("<button type=\"submit\">Report</button></form></section>");

        html.append("<script>").append(SEARCH_SCRIPT).append("</script>");
        html.append("</body></html>");
        return html.toString();
    }

    private String renderIssueCard(Issue issue) {
        List<Comment> comments = issueService.getComments(issue.getId());

        StringBuilder html = new StringBuilder();
        html.append("<div class=\"issue-card\" data-title=\"")
                .append(escape(issue.getTitle().toLowerCase())).append("\">");
        html.append("<div class=\"issue-header\">");
        html.append("<span class=\"issue-title\">#").append(issue.getId()).append(" ")
                .append(escape(issue.getTitle())).append("</span>");
        html.append("<span class=\"badge status-").append(issue.getStatus().name().toLowerCase()).append("\">")
                .append(issue.getStatus()).append("</span>");
        html.append("<span class=\"badge priority-").append(issue.getPriority().name().toLowerCase()).append("\">")
                .append(issue.getPriority()).append("</span>");
        html.append("</div>");

        html.append("<div class=\"issue-meta\">Reported by ").append(escape(issue.getReportedBy()))
                .append(" &middot; Assigned to ")
                .append(issue.getAssignedTo() == null ? "<em>unassigned</em>" : escape(issue.getAssignedTo()))
                .append(" &middot; Updated ").append(issue.getUpdatedAt().format(TIME_FORMAT))
                .append("</div>");

        html.append("<details><summary>Actions &amp; comments (").append(comments.size()).append(")</summary>");
        html.append("<div class=\"issue-actions\">").append(renderActions(issue)).append("</div>");

        html.append("<div class=\"comments\">");
        for (Comment comment : comments) {
            html.append("<div class=\"comment\"><strong>").append(escape(comment.getAuthor())).append("</strong> ")
                    .append(comment.getCreatedAt().format(TIME_FORMAT)).append("<br>")
                    .append(escape(comment.getBody())).append("</div>");
        }
        html.append("<form method=\"post\" action=\"/issues/comment\" class=\"inline-form comment-form\">")
                .append(hiddenIssueId(issue))
                .append(textInput("author", "Your name", true))
                .append(textInput("body", "Comment", true))
                .append("<button type=\"submit\">Add comment</button></form>");
        html.append("</div>"); // comments

        html.append("</details></div>"); // issue-card
        return html.toString();
    }

    private String renderActions(Issue issue) {
        StringBuilder html = new StringBuilder();
        switch (issue.getStatus()) {
            case OPEN:
                if (issue.getAssignedTo() == null || issue.getAssignedTo().isBlank()) {
                    html.append("<form method=\"post\" action=\"/issues/assign\" class=\"inline-form\">")
                            .append(hiddenIssueId(issue))
                            .append(textInput("assignee", "Assign to", true))
                            .append("<button type=\"submit\">Assign</button></form>");
                } else {
                    html.append(actionButton("/issues/start", issue, "Start progress"));
                }
                break;
            case IN_PROGRESS:
                html.append(actionButton("/issues/resolve", issue, "Resolve"));
                break;
            case RESOLVED:
                html.append(actionButton("/issues/close", issue, "Close"));
                html.append(actionButton("/issues/reopen", issue, "Reopen"));
                break;
            case CLOSED:
                html.append(actionButton("/issues/reopen", issue, "Reopen"));
                break;
            default:
                break;
        }
        return html.toString();
    }

    private static String actionButton(String action, Issue issue, String label) {
        return "<form method=\"post\" action=\"" + action + "\">" + hiddenIssueId(issue)
                + "<button type=\"submit\">" + escape(label) + "</button></form>";
    }

    private static String hiddenIssueId(Issue issue) {
        return "<input type=\"hidden\" name=\"issueId\" value=\"" + issue.getId() + "\">";
    }

    private static String textInput(String name, String label, boolean required) {
        return "<label>" + escape(label) + " <input type=\"text\" name=\"" + name + "\""
                + (required ? " required" : "") + "></label>";
    }

    private static <E extends Enum<E>> String enumSelect(String name, E[] values) {
        StringBuilder sb = new StringBuilder("<label>").append("<select name=\"").append(name).append("\">");
        for (E value : values) {
            sb.append("<option value=\"").append(value.name()).append("\">")
                    .append(value.name()).append("</option>");
        }
        sb.append("</select></label>");
        return sb.toString();
    }

    // ------------------------------------------------------------------
    // HTTP plumbing
    // ------------------------------------------------------------------

    private static void respond(HttpExchange exchange, int status, String contentType, String body) throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", contentType);
        exchange.sendResponseHeaders(status, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }

    private static void redirect(HttpExchange exchange, String location) throws IOException {
        exchange.getResponseHeaders().set("Location", location);
        exchange.sendResponseHeaders(303, -1);
        exchange.close();
    }

    private static Map<String, String> parseForm(HttpExchange exchange) throws IOException {
        String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
        return parseQuery(body);
    }

    private static Map<String, String> parseQuery(String raw) {
        Map<String, String> result = new HashMap<>();
        if (raw == null || raw.isBlank()) {
            return result;
        }
        for (String pair : raw.split("&")) {
            int eq = pair.indexOf('=');
            if (eq < 0) {
                continue;
            }
            String key = URLDecoder.decode(pair.substring(0, eq), StandardCharsets.UTF_8);
            String value = URLDecoder.decode(pair.substring(eq + 1), StandardCharsets.UTF_8);
            result.put(key, value);
        }
        return result;
    }

    private static String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }

    private static String escape(String value) {
        if (value == null) {
            return "";
        }
        return value.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
                .replace("\"", "&quot;");
    }

    /**
     * The one bit of client-side JavaScript in this app: filters issue cards by title as you
     * type, entirely in the browser (no request to the server). Plain DOM APIs, no framework.
     */
    private static final String SEARCH_SCRIPT =
            "document.getElementById('issueSearch').addEventListener('input', function () {\n"
            + "  var query = this.value.trim().toLowerCase();\n"
            + "  document.querySelectorAll('#issueList .issue-card').forEach(function (card) {\n"
            + "    var title = card.getAttribute('data-title');\n"
            + "    card.style.display = title.indexOf(query) !== -1 ? '' : 'none';\n"
            + "  });\n"
            + "});";

    private static final String CSS = ":root{color-scheme:light}"
            + "body{font-family:system-ui,sans-serif;max-width:800px;margin:2rem auto;"
            + "padding:0 1rem;color:#1a1a1a;background:#fff}"
            + "h1{margin-bottom:1rem}"
            + "h2{font-size:1.1rem}"
            + ".search-box{width:100%;padding:.6rem .8rem;font-size:.95rem;margin-bottom:1rem;"
            + "border:1px solid #ccc;border-radius:6px}"
            + ".issue-card{border:1px solid #e2e2e2;border-radius:8px;padding:.9rem 1rem;margin-bottom:.7rem}"
            + ".issue-header{display:flex;align-items:center;gap:.5rem;flex-wrap:wrap}"
            + ".issue-title{font-weight:600}"
            + ".issue-meta{color:#666;font-size:.82rem;margin:.35rem 0 0}"
            + ".badge{font-size:.72rem;padding:.15rem .5rem;border-radius:999px;font-weight:600}"
            + ".status-open{background:#e4ebf1;color:#2b4c6f}"
            + ".status-in_progress{background:#f5ebdb;color:#9a6414}"
            + ".status-resolved{background:#e4f0e9;color:#3f7d58}"
            + ".status-closed{background:#eee;color:#666}"
            + ".priority-low{background:#eee;color:#555}"
            + ".priority-medium{background:#f5ebdb;color:#9a6414}"
            + ".priority-high{background:#fbe4de;color:#a23e2d}"
            + ".priority-critical{background:#fbdada;color:#c62828}"
            + "details{margin-top:.6rem}"
            + "summary{cursor:pointer;font-size:.85rem;color:#2b4c6f}"
            + ".issue-actions{display:flex;gap:.5rem;margin:.6rem 0;flex-wrap:wrap}"
            + ".comments{margin-top:.6rem;border-top:1px solid #eee;padding-top:.6rem}"
            + ".comment{font-size:.85rem;margin-bottom:.5rem;padding-bottom:.5rem;border-bottom:1px dashed #eee}"
            + ".inline-form{display:flex;flex-wrap:wrap;gap:.6rem;align-items:end}"
            + ".comment-form{margin-top:.5rem}"
            + "label{display:flex;flex-direction:column;font-size:.78rem;color:#444;gap:.15rem}"
            + "input,select{padding:.3rem;font-size:.85rem}"
            + "button{padding:.35rem .7rem;cursor:pointer;font-size:.85rem}"
            + "section{margin-top:2rem;padding-top:1rem;border-top:1px solid #ddd}"
            + ".banner{padding:.6rem 1rem;border-radius:6px;margin-bottom:1rem;font-size:.9rem}"
            + ".banner.notice{background:#e6f4ea;color:#1e7e34}"
            + ".banner.error{background:#fdecea;color:#c62828}";
}
