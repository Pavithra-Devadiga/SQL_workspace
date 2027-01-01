package com.debrixa.service;

import com.debrixa.config.AppProperties;
import com.debrixa.dto.ContentDtos;
import com.debrixa.dto.GradingDtos;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class InMemorySqliteGradingServiceTest {

    private static final String EMP_MAIN = """
            CREATE TABLE employees (emp_id INT, emp_name TEXT, dept TEXT, salary INT, manager_id INT);
            INSERT INTO employees VALUES
              (1,'Alice','Engineering',120000,NULL),
              (2,'Bob','Engineering',95000,1),
              (3,'Cara','Engineering',65000,1);
            """;

    private static final String EMP_HIDDEN = """
            CREATE TABLE employees (emp_id INT, emp_name TEXT, dept TEXT, salary INT, manager_id INT);
            INSERT INTO employees VALUES
              (10,'Gina','Engineering',130000,NULL),
              (11,'Hank','Engineering',130000,10);
            """;

    private final InMemorySqliteGradingService service = new InMemorySqliteGradingService(new AppProperties());

    @Test
    void passesWhenMainAndHiddenMatch() {
        GradingDtos.EvaluateResponse res = service.evaluate(
                EMP_MAIN,
                EMP_HIDDEN,
                "SELECT emp_name FROM employees WHERE salary > 100000;",
                "SELECT emp_name FROM employees WHERE salary > 100000",
                false, false, 0
        );
        assertTrue(res.ok());
        assertEquals("CORRECT", res.code());
        assertNull(res.caseFailed());
    }

    @Test
    void detectsHiddenCaseFailureWithoutLeakingHiddenRows() {
        GradingDtos.EvaluateResponse res = service.evaluate(
                EMP_MAIN,
                EMP_HIDDEN,
                "SELECT emp_name FROM employees WHERE salary >= 120000;",
                "SELECT emp_name FROM employees WHERE emp_name = 'Alice';",
                false, false, 0
        );
        assertFalse(res.ok());
        assertEquals("CASE_FAILED", res.code());
        assertEquals("Case 2", res.caseFailed());
        assertFalse(res.reason().contains("Gina"));
        assertFalse(res.reason().contains("Hank"));
    }

    @Test
    void detectsOrderMismatchWhenOrderMatters() {
        GradingDtos.EvaluateResponse res = service.evaluate(
                EMP_MAIN,
                null,
                "SELECT emp_name FROM employees ORDER BY salary DESC;",
                "SELECT emp_name FROM employees ORDER BY salary ASC;",
                true, false, 0
        );
        assertFalse(res.ok());
        assertEquals("ORDER_MISMATCH", res.code());
    }

    @Test
    void detectsDuplicateMismatch() {
        ContentDtos.QueryResultDto actual = new ContentDtos.QueryResultDto(
                List.of("dept"), List.of(List.of("A"), List.of("A"), List.of("B"))
        );
        ContentDtos.QueryResultDto expected = new ContentDtos.QueryResultDto(
                List.of("dept"), List.of(List.of("A"), List.of("B"), List.of("B"))
        );
        GradingDtos.EvaluateResponse res = service.compareResults(actual, expected, false, false, 0);
        assertFalse(res.ok());
        assertEquals("DUPLICATE_MISMATCH", res.code());
    }

    @Test
    void rejectsForbiddenWriteStatements() {
        GradingDtos.EvaluateResponse res = service.evaluate(
                EMP_MAIN, null, "SELECT emp_name FROM employees;",
                "DROP TABLE employees;", false, false, 0
        );
        assertFalse(res.ok());
        assertEquals("SQL_FORBIDDEN", res.code());
    }

    @Test
    void rejectsMultipleStatements() {
        GradingDtos.EvaluateResponse res = service.evaluate(
                EMP_MAIN, null, "SELECT emp_name FROM employees;",
                "SELECT 1; SELECT 2;", false, false, 0
        );
        assertFalse(res.ok());
        assertEquals("SQL_FORBIDDEN", res.code());
    }
}
