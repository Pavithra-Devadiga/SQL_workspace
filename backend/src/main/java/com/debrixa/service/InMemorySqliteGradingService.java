package com.debrixa.service;

import com.debrixa.config.AppProperties;
import com.debrixa.dto.ContentDtos;
import com.debrixa.dto.GradingDtos;
import org.springframework.stereotype.Service;

import java.sql.*;
import java.util.*;
import java.util.regex.Pattern;

/**
 * Isolated in-memory SQLite grading service matching sql.js dialect and Debrixa's exact comparison rules.
 * User queries are restricted to a single read-only SELECT or WITH statement with timeout and row caps.
 */
@Service
public class InMemorySqliteGradingService implements SqlGradingService {

    private static final Pattern FORBIDDEN_TOKENS = Pattern.compile(
            "\\b(INSERT|UPDATE|DELETE|DROP|ALTER|CREATE|REPLACE|ATTACH|DETACH|PRAGMA|VACUUM|REINDEX|ANALYZE|LOAD_EXTENSION|BEGIN|COMMIT|ROLLBACK|SAVEPOINT)\\b",
            Pattern.CASE_INSENSITIVE
    );

    private final int queryTimeoutSeconds;
    private final int maxRows;

    public InMemorySqliteGradingService(AppProperties props) {
        this.queryTimeoutSeconds = Math.max(1, props.getGrading().getQueryTimeoutSeconds());
        this.maxRows = Math.max(10, props.getGrading().getMaxRows());
    }

    @Override
    public ContentDtos.QueryResultDto executeReferenceQuery(String setupSql, String solutionSql) {
        return runInMemory(setupSql, solutionSql, false);
    }

    @Override
    public GradingDtos.EvaluateResponse evaluate(
            String mainSetupSql,
            String hiddenSetupSql,
            String solutionSql,
            String userSql,
            boolean orderMatters,
            boolean checkColumnNames,
            double numericTolerance
    ) {
        if (userSql == null || userSql.trim().isEmpty()) {
            return new GradingDtos.EvaluateResponse(
                    false, "EMPTY_QUERY", "No query submitted. Write a SELECT query first.",
                    null, null, null, null, null, null
            );
        }

        try {
            validateUserReadOnlyQuery(userSql);
        } catch (IllegalArgumentException ex) {
            return new GradingDtos.EvaluateResponse(
                    false, "SQL_FORBIDDEN", ex.getMessage(),
                    null, null, null, null, null, null
            );
        }

        try {
            ContentDtos.QueryResultDto expected = runInMemory(mainSetupSql, solutionSql, false);
            ContentDtos.QueryResultDto actual = runInMemory(mainSetupSql, userSql, true);
            GradingDtos.EvaluateResponse c1 = compareResults(actual, expected, orderMatters, checkColumnNames, numericTolerance);
            if (!c1.ok()) {
                return new GradingDtos.EvaluateResponse(
                        false, c1.code(), c1.reason(), "Case 1",
                        c1.diagnostics(), actual, expected, null, null
                );
            }

            if (hiddenSetupSql != null && !hiddenSetupSql.isBlank()) {
                ContentDtos.QueryResultDto hiddenExpected = runInMemory(hiddenSetupSql, solutionSql, false);
                ContentDtos.QueryResultDto hiddenActual = runInMemory(hiddenSetupSql, userSql, true);
                GradingDtos.EvaluateResponse c2 = compareResults(hiddenActual, hiddenExpected, orderMatters, checkColumnNames, numericTolerance);
                if (!c2.ok()) {
                    // Never return hidden Case 2 dataset rows or expected hidden output to the client
                    return new GradingDtos.EvaluateResponse(
                            false, "CASE_FAILED",
                            "Passed Case 1, but failed Case 2 (edge case): " + c2.reason(),
                            "Case 2", c2.diagnostics(), actual, expected, null, null
                    );
                }
            }

            return new GradingDtos.EvaluateResponse(
                    true, c1.code(), c1.reason(), null,
                    c1.diagnostics(), actual, expected, null, null
            );
        } catch (IllegalArgumentException ex) {
            return new GradingDtos.EvaluateResponse(
                    false, "SQL_ERROR", ex.getMessage(),
                    null, null, null, null, null, null
            );
        }
    }

    @Override
    public GradingDtos.EvaluateResponse compareResults(
            ContentDtos.QueryResultDto actual,
            ContentDtos.QueryResultDto expected,
            boolean orderMatters,
            boolean checkColumnNames,
            double numericTolerance
    ) {
        List<String> aCols = actual.columns() != null ? actual.columns() : List.of();
        List<String> eCols = expected.columns() != null ? expected.columns() : List.of();
        List<List<Object>> aVals = actual.values() != null ? actual.values() : List.of();
        List<List<Object>> eVals = expected.values() != null ? expected.values() : List.of();

        if (aCols.isEmpty() && !eCols.isEmpty() && aVals.isEmpty()) {
            return fail("EMPTY_OUTPUT", "Your query executed but returned no output.",
                    new GradingDtos.DiagnosticsDto(false, null, false, null, null));
        }
        if (aCols.size() != eCols.size()) {
            return fail("COLUMN_COUNT_MISMATCH",
                    "Expected " + eCols.size() + " column(s), but your query returned " + aCols.size() + ".",
                    new GradingDtos.DiagnosticsDto(false, null, null, null, null));
        }

        boolean columnNamesMatched = true;
        if (checkColumnNames) {
            for (int i = 0; i < eCols.size(); i++) {
                if (!eCols.get(i).equalsIgnoreCase(aCols.get(i))) {
                    return fail("COLUMN_NAME_MISMATCH",
                            "Expected column \"" + eCols.get(i) + "\" at position " + (i + 1) + ", but received \"" + aCols.get(i) + "\".",
                            new GradingDtos.DiagnosticsDto(true, false, null, null, null));
                }
            }
        }

        if (aVals.size() < eVals.size()) {
            return fail("MISSING_ROWS",
                    "Your output is missing " + (eVals.size() - aVals.size()) + " expected row(s) (expected " + eVals.size() + ", got " + aVals.size() + ").",
                    new GradingDtos.DiagnosticsDto(true, columnNamesMatched, false, false, null));
        }
        if (aVals.size() > eVals.size()) {
            return fail("EXTRA_ROWS",
                    "Your output contains " + (aVals.size() - eVals.size()) + " unexpected row(s) (expected " + eVals.size() + ", got " + aVals.size() + ").",
                    new GradingDtos.DiagnosticsDto(true, columnNamesMatched, false, false, null));
        }

        boolean[] matchedExp = new boolean[eVals.size()];
        boolean allValuesMatchUnordered = true;
        for (List<Object> aRow : aVals) {
            boolean found = false;
            for (int j = 0; j < eVals.size(); j++) {
                if (!matchedExp[j] && rowsEqual(aRow, eVals.get(j), numericTolerance)) {
                    matchedExp[j] = true;
                    found = true;
                    break;
                }
            }
            if (!found) {
                allValuesMatchUnordered = false;
                break;
            }
        }

        if (!allValuesMatchUnordered) {
            Set<String> aUnique = uniqueSignatures(aVals);
            Set<String> eUnique = uniqueSignatures(eVals);
            if (aUnique.equals(eUnique)) {
                return fail("DUPLICATE_MISMATCH",
                        "Your output contains the correct row values, but with incorrect duplicate row counts.",
                        new GradingDtos.DiagnosticsDto(true, columnNamesMatched, true, false, null));
            }
            return fail("VALUE_MISMATCH",
                    "One or more output values differ from the expected result.",
                    new GradingDtos.DiagnosticsDto(true, columnNamesMatched, true, false, null));
        }

        if (orderMatters) {
            for (int i = 0; i < aVals.size(); i++) {
                if (!rowsEqual(aVals.get(i), eVals.get(i), numericTolerance)) {
                    return fail("ORDER_MISMATCH",
                            "All expected rows are present, but their final order is incorrect. Check your ORDER BY clause.",
                            new GradingDtos.DiagnosticsDto(true, columnNamesMatched, true, true, false));
                }
            }
        }

        return new GradingDtos.EvaluateResponse(
                true, "CORRECT", "Correct! Your query passed all required test cases.", null,
                new GradingDtos.DiagnosticsDto(true, columnNamesMatched, true, true, orderMatters ? true : null),
                actual, expected, null, null
        );
    }

    private GradingDtos.EvaluateResponse fail(String code, String reason, GradingDtos.DiagnosticsDto d) {
        return new GradingDtos.EvaluateResponse(false, code, reason, null, d, null, null, null, null);
    }

    private ContentDtos.QueryResultDto runInMemory(String setupSql, String querySql, boolean enforceUserGuard) {
        try {
            return executeJdbc(setupSql, querySql, enforceUserGuard);
        } catch (SQLException ex) {
            throw new IllegalArgumentException(cleanSqliteError(ex.getMessage()), ex);
        }
    }

    private ContentDtos.QueryResultDto executeJdbc(String setupSql, String querySql, boolean enforceUserGuard) throws SQLException {
        if (enforceUserGuard) {
            validateUserReadOnlyQuery(querySql);
        }
        String url = "jdbc:sqlite::memory:";
        try (Connection conn = DriverManager.getConnection(url)) {
            conn.setAutoCommit(true);
            try (Statement setupStmt = conn.createStatement()) {
                setupStmt.setQueryTimeout(queryTimeoutSeconds);
                if (setupSql != null && !setupSql.isBlank()) {
                    for (String part : splitSqlStatements(setupSql)) {
                        setupStmt.execute(part);
                    }
                }
            }

            try (Statement qStmt = conn.createStatement()) {
                qStmt.setQueryTimeout(queryTimeoutSeconds);
                qStmt.setMaxRows(maxRows);
                String trimmed = stripTrailingSemicolon(querySql);
                boolean hasResultSet = qStmt.execute(trimmed);
                if (!hasResultSet) {
                    return new ContentDtos.QueryResultDto(List.of(), List.of());
                }
                try (ResultSet rs = qStmt.getResultSet()) {
                    ResultSetMetaData meta = rs.getMetaData();
                    int colCount = meta.getColumnCount();
                    List<String> columns = new ArrayList<>(colCount);
                    for (int i = 1; i <= colCount; i++) {
                        columns.add(meta.getColumnLabel(i));
                    }
                    List<List<Object>> rows = new ArrayList<>();
                    while (rs.next()) {
                        List<Object> row = new ArrayList<>(colCount);
                        for (int i = 1; i <= colCount; i++) {
                            Object val = rs.getObject(i);
                            if (val instanceof byte[] bytes) {
                                List<Integer> arr = new ArrayList<>(bytes.length);
                                for (byte b : bytes) arr.add(b & 0xFF);
                                row.add(arr);
                            } else {
                                row.add(val);
                            }
                        }
                        rows.add(row);
                    }
                    return new ContentDtos.QueryResultDto(columns, rows);
                }
            }
        }
    }

    private void validateUserReadOnlyQuery(String sql) {
        String stripped = stripCommentsAndStrings(sql).trim();
        String withoutTrailing = stripTrailingSemicolon(stripped).trim();
        if (withoutTrailing.isEmpty()) {
            throw new IllegalArgumentException("No query submitted. Write a SELECT query first.");
        }
        if (withoutTrailing.contains(";")) {
            throw new IllegalArgumentException("Only a single SQL SELECT query is allowed.");
        }
        String upper = withoutTrailing.toUpperCase(Locale.ROOT);
        if (!(upper.startsWith("SELECT") || upper.startsWith("WITH"))) {
            throw new IllegalArgumentException("Only read-only SELECT or WITH queries are permitted.");
        }
        if (FORBIDDEN_TOKENS.matcher(withoutTrailing).find()) {
            throw new IllegalArgumentException("Query contains a disallowed SQL keyword.");
        }
    }

    private String stripTrailingSemicolon(String sql) {
        String s = sql.trim();
        while (s.endsWith(";")) {
            s = s.substring(0, s.length() - 1).trim();
        }
        return s;
    }

    private String stripCommentsAndStrings(String sql) {
        StringBuilder out = new StringBuilder(sql.length());
        int n = sql.length();
        int i = 0;
        while (i < n) {
            char c = sql.charAt(i);
            if (c == '-' && i + 1 < n && sql.charAt(i + 1) == '-') {
                while (i < n && sql.charAt(i) != '\n') i++;
                out.append(' ');
            } else if (c == '/' && i + 1 < n && sql.charAt(i + 1) == '*') {
                i += 2;
                while (i + 1 < n && !(sql.charAt(i) == '*' && sql.charAt(i + 1) == '/')) i++;
                i += 2;
                out.append(' ');
            } else if (c == '\'') {
                i++;
                while (i < n) {
                    if (sql.charAt(i) == '\'' && i + 1 < n && sql.charAt(i + 1) == '\'') {
                        i += 2;
                    } else if (sql.charAt(i) == '\'') {
                        i++;
                        break;
                    } else {
                        i++;
                    }
                }
                out.append(" '' ");
            } else {
                out.append(c);
                i++;
            }
        }
        return out.toString();
    }

    private List<String> splitSqlStatements(String sql) {
        List<String> statements = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean inSingle = false;
        for (int i = 0; i < sql.length(); i++) {
            char c = sql.charAt(i);
            if (c == '\'') {
                current.append(c);
                if (inSingle && i + 1 < sql.length() && sql.charAt(i + 1) == '\'') {
                    current.append(sql.charAt(++i));
                } else {
                    inSingle = !inSingle;
                }
            } else if (c == ';' && !inSingle) {
                String part = current.toString().trim();
                if (!part.isEmpty()) statements.add(part);
                current.setLength(0);
            } else {
                current.append(c);
            }
        }
        String last = current.toString().trim();
        if (!last.isEmpty()) statements.add(last);
        return statements;
    }

    private boolean rowsEqual(List<Object> r1, List<Object> r2, double tolerance) {
        if (r1.size() != r2.size()) return false;
        for (int i = 0; i < r1.size(); i++) {
            if (!cellsEqual(r1.get(i), r2.get(i), tolerance)) return false;
        }
        return true;
    }

    private boolean cellsEqual(Object a, Object b, double tolerance) {
        if (a == null) return b == null;
        if (b == null) return false;
        if (a instanceof Number na && b instanceof Number nb) {
            double da = na.doubleValue();
            double db = nb.doubleValue();
            if (tolerance > 0) return Math.abs(da - db) <= tolerance;
            return Double.compare(da, db) == 0 || (da == 0.0 && db == 0.0);
        }
        if (a instanceof String sa && b instanceof String sb) {
            return sa.equals(sb);
        }
        return a.equals(b);
    }

    private Set<String> uniqueSignatures(List<List<Object>> rows) {
        Set<String> set = new HashSet<>();
        for (List<Object> r : rows) {
            StringBuilder sb = new StringBuilder();
            for (Object v : r) {
                if (v == null) sb.append("N|");
                else if (v instanceof Number n) sb.append("D:").append(n.doubleValue() == 0.0 ? 0.0 : n.doubleValue()).append('|');
                else sb.append("S:").append(v).append('|');
            }
            set.add(sb.toString());
        }
        return set;
    }

    private String cleanSqliteError(String message) {
        if (message == null) return "SQL execution failed.";
        return message.replace("[SQLITE_ERROR]", "").trim();
    }
}
