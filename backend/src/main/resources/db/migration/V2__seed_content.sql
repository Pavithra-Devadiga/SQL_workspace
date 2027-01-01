-- Debrixa SQL Platform — Seed Topics (9), Datasets (2), Guides (5), Test Presets (3), and Questions Q-01..Q-40

-- 1. Topics (9)
INSERT INTO topics (name, display_order) VALUES
    ('Filtering', 1),
    ('NULLs', 2),
    ('Aggregation', 3),
    ('Joins', 4),
    ('Subqueries', 5),
    ('CTEs', 6),
    ('Window Functions', 7),
    ('Dates', 8),
    ('Debugging', 9);

-- 2. Datasets (2) — Public main SQL + Private hidden Case 2 SQL
INSERT INTO datasets (code, name, description, main_sql) VALUES
(
    'emp',
    'Employees Dataset',
    'Company employees table with departments, salaries, and manager references.',
    $sql$CREATE TABLE employees (emp_id INT, emp_name TEXT, dept TEXT, salary INT, manager_id INT);
INSERT INTO employees VALUES
  (1,'Alice','Engineering',120000,NULL),
  (2,'Bob','Engineering',95000,1),
  (3,'Cara','Engineering',65000,1),
  (4,'Dan','Sales',80000,NULL),
  (5,'Eve','Sales',70000,4),
  (6,'Fay','HR',60000,NULL);$sql$
),
(
    'orders',
    'Customers & Orders Dataset',
    'E-commerce customers and orders tables with city, amount, status, and order_date.',
    $sql$CREATE TABLE customers (customer_id INT, customer_name TEXT, city TEXT);
CREATE TABLE orders (order_id INT, customer_id INT, amount INT, status TEXT, order_date TEXT);
INSERT INTO customers VALUES (1,'Aria','Bengaluru'),(2,'Ben','Mumbai'),(3,'Chloe','Delhi'),(4,'Dev','Bengaluru');
INSERT INTO orders VALUES
  (101,1,450,'paid','2025-01-10'),
  (102,1,300,'paid','2025-02-12'),
  (103,2,800,'paid','2025-02-15'),
  (104,2,200,'cancelled','2025-03-01'),
  (105,4,150,'paid','2025-03-05');$sql$
);

INSERT INTO dataset_grading (dataset_id, hidden_sql) VALUES
(
    (SELECT id FROM datasets WHERE code = 'emp'),
    $sql$CREATE TABLE employees (emp_id INT, emp_name TEXT, dept TEXT, salary INT, manager_id INT);
INSERT INTO employees VALUES
  (10,'Gina','Engineering',130000,NULL),
  (11,'Hank','Engineering',130000,10),
  (12,'Ivy','Sales',72000,NULL),
  (13,'Jack','HR',50000,NULL);$sql$
),
(
    (SELECT id FROM datasets WHERE code = 'orders'),
    $sql$CREATE TABLE customers (customer_id INT, customer_name TEXT, city TEXT);
CREATE TABLE orders (order_id INT, customer_id INT, amount INT, status TEXT, order_date TEXT);
INSERT INTO customers VALUES (10,'Zoe','Pune'),(11,'Liam','Chennai'),(12,'Mia','Pune');
INSERT INTO orders VALUES
  (201,10,1000,'paid','2025-04-01'),
  (202,12,250,'cancelled','2025-04-02');$sql$
);

-- 3. SQL Guides (5)
INSERT INTO guides (slug, title, reading_time, display_order, body_html) VALUES
(
    'exec-order',
    'SQL Logical Execution Order',
    '4 min read',
    1,
    $html$<p>SQL is written starting with <code>SELECT</code>, but the database evaluates clauses in a very different order:</p>
          <ul><li><strong>1. FROM / JOIN</strong> — Loads and combines source tables.</li><li><strong>2. WHERE</strong> — Filters individual rows before grouping.</li><li><strong>3. GROUP BY</strong> — Collapses rows into groups.</li><li><strong>4. HAVING</strong> — Filters grouped results.</li><li><strong>5. SELECT</strong> — Computes expressions and aliases.</li><li><strong>6. ORDER BY / LIMIT</strong> — Sorts and limits final rows.</li></ul>
          <pre>SELECT dept, COUNT(*) AS cnt
FROM employees
WHERE salary &gt; 50000
GROUP BY dept
HAVING COUNT(*) &gt;= 2
ORDER BY cnt DESC;</pre>
          <p><strong>Common gotcha:</strong> Because <code>SELECT</code> runs after <code>WHERE</code>, you cannot use a column alias created in <code>SELECT</code> inside your <code>WHERE</code> clause.</p>$html$
),
(
    'nulls',
    'Three-Valued Logic & NULL Traps',
    '4 min read',
    2,
    $html$<p>In SQL, <code>NULL</code> means <em>unknown</em>, not zero or empty string. Comparisons with <code>NULL</code> evaluate to <code>UNKNOWN</code>, not <code>TRUE</code> or <code>FALSE</code>.</p>
          <ul><li>Always use <code>IS NULL</code> or <code>IS NOT NULL</code> instead of <code>= NULL</code> or <code>!= NULL</code>.</li><li><code>COUNT(*)</code> counts all rows, while <code>COUNT(col)</code> skips <code>NULL</code> values.</li><li>Use <code>COALESCE(col, 0)</code> to safely replace <code>NULL</code> with a fallback value.</li></ul>
          <pre>SELECT name
FROM customers
WHERE referred_by IS NULL OR referred_by != 2;</pre>$html$
),
(
    'windows',
    'ROW_NUMBER vs RANK vs DENSE_RANK',
    '5 min read',
    3,
    $html$<p>Window functions compute rankings across partitions without collapsing rows like <code>GROUP BY</code> does:</p>
          <ul><li><code>ROW_NUMBER()</code> — Always assigns unique sequential integers (1, 2, 3, 4).</li><li><code>RANK()</code> — Ties share a rank and leave gaps (1, 2, 2, 4).</li><li><code>DENSE_RANK()</code> — Ties share a rank with no gaps (1, 2, 2, 3).</li></ul>
          <pre>SELECT emp_name, dept, salary,
  DENSE_RANK() OVER (PARTITION BY dept ORDER BY salary DESC) AS rnk
FROM employees;</pre>$html$
),
(
    'joins',
    'Joins & Anti-Join Patterns',
    '4 min read',
    4,
    $html$<p>An <strong>INNER JOIN</strong> keeps only matching rows. A <strong>LEFT JOIN</strong> keeps every row from the left table and fills unmatched right columns with <code>NULL</code>.</p>
          <p>To find rows that exist in table A but <em>not</em> in table B (an <strong>anti-join</strong>), use:</p>
          <pre>SELECT c.customer_name
FROM customers c
LEFT JOIN orders o ON c.customer_id = o.customer_id
WHERE o.order_id IS NULL;</pre>$html$
),
(
    'where-having',
    'WHERE vs HAVING Explained',
    '3 min read',
    5,
    $html$<p>Use <code>WHERE</code> to filter raw rows <em>before</em> aggregation. Use <code>HAVING</code> to filter groups <em>after</em> <code>GROUP BY</code>.</p>
          <pre>SELECT customer_id, SUM(amount) AS total_spent
FROM orders
WHERE status = 'paid'
GROUP BY customer_id
HAVING SUM(amount) &gt;= 500;</pre>$html$
);

-- 4. Test Presets (3)
INSERT INTO test_presets (code, title, difficulty, question_count, duration_minutes, description, display_order) VALUES
    ('beg', 'Beginner SQL Test', 'Easy', 10, 15, 'Filtering, sorting, NULL checks, and basic joins.', 1),
    ('int', 'Intermediate SQL Test', 'Medium', 10, 25, 'Aggregations, HAVING, subqueries, and CTEs.', 2),
    ('adv', 'Advanced SQL Test', 'Hard', 8, 30, 'Window functions, rankings, and complex analytics.', 3);

-- 5. Questions Q-01 .. Q-40
WITH seed(code, title, topic_name, difficulty, ds_code, statement, understand, solution_sql, hints_json, explanation, order_matters) AS (
VALUES
('Q-01','High Salary Employees','Filtering','Easy','emp','Return emp_id, emp_name, and salary for all employees earning strictly more than 70000. Row order does not matter.','Filter the employees table using WHERE salary > 70000 so employees earning 70000 or less are excluded.',$q$SELECT emp_id, emp_name, salary FROM employees WHERE salary > 70000;$q$,$j$["Use a WHERE clause on the salary column.","Use > instead of >= for strictly greater than."]$j$::jsonb,'WHERE salary > 70000 keeps only rows strictly above 70000.',false),
('Q-02','Engineering Team Names','Filtering','Easy','emp','List emp_name for all employees in the Engineering department. Row order does not matter.','Select only the emp_name column where dept equals Engineering.',$q$SELECT emp_name FROM employees WHERE dept = 'Engineering';$q$,$j$["Filter on the dept column.","String literals use single quotes in SQLite."]$j$::jsonb,'Filters rows where dept matches Engineering.',false),
('Q-03','Top-Level Managers','NULLs','Easy','emp','Find emp_id and emp_name of employees who have no manager (manager_id is NULL). Row order does not matter.','In SQL, NULL cannot be compared with =. Use IS NULL to identify missing manager_id values.',$q$SELECT emp_id, emp_name FROM employees WHERE manager_id IS NULL;$q$,$j$["Do not use manager_id = NULL.","Use the IS NULL operator."]$j$::jsonb,'IS NULL correctly checks for missing values in SQL.',false),
('Q-04','Distinct Departments','Filtering','Easy','emp','Return a unique list of all dept names. Row order does not matter.','Use DISTINCT on the dept column so each department appears once.',$q$SELECT DISTINCT dept FROM employees;$q$,$j$["Use the DISTINCT keyword after SELECT."]$j$::jsonb,'DISTINCT removes duplicate department values.',false),
('Q-05','Paid Orders Only','Filtering','Easy','orders','Return order_id, customer_id, and amount for all orders with status = paid. Row order does not matter.','Filter the orders table where status equals paid.',$q$SELECT order_id, customer_id, amount FROM orders WHERE status = 'paid';$q$,$j$["Check the status column in orders."]$j$::jsonb,'Filters only completed paid orders.',false),
('Q-06','Customers in Bengaluru','Filtering','Easy','orders','Return customer_id and customer_name for customers located in Bengaluru. Row order does not matter.','Filter the customers table by city = Bengaluru.',$q$SELECT customer_id, customer_name FROM customers WHERE city = 'Bengaluru';$q$,$j$["Query the customers table with WHERE city = ..."]$j$::jsonb,'Simple equality filter on the city column.',false),
('Q-07','Employees With a Manager','NULLs','Easy','emp','Return emp_name and manager_id for employees who report to a manager. Row order does not matter.','Exclude rows where manager_id is NULL using IS NOT NULL.',$q$SELECT emp_name, manager_id FROM employees WHERE manager_id IS NOT NULL;$q$,$j$["Use IS NOT NULL on manager_id."]$j$::jsonb,'IS NOT NULL returns only rows with a non-null manager.',false),
('Q-08','Total Employees Count','Aggregation','Easy','emp','Return a single column emp_count containing the total number of employees.','Use COUNT(*) with the alias emp_count.',$q$SELECT COUNT(*) AS emp_count FROM employees;$q$,$j$["Use COUNT(*) to count all rows.","Alias the result as emp_count."]$j$::jsonb,'COUNT(*) counts every row in the table.',false),
('Q-09','Orders Sorted by Amount','Filtering','Easy','orders','Return order_id and amount for all orders sorted from highest amount to lowest.','Sort using ORDER BY amount DESC so the largest orders appear first.',$q$SELECT order_id, amount FROM orders ORDER BY amount DESC;$q$,$j$["Use ORDER BY with DESC."]$j$::jsonb,'ORDER BY amount DESC sorts in descending order.',true),
('Q-10','Total Paid Revenue','Aggregation','Easy','orders','Return total_revenue as the sum of amount across all paid orders.','Filter to paid orders first with WHERE, then aggregate with SUM(amount).',$q$SELECT SUM(amount) AS total_revenue FROM orders WHERE status = 'paid';$q$,$j$["Filter status = paid in WHERE.","Use SUM(amount) AS total_revenue."]$j$::jsonb,'Aggregates amount only for paid orders.',false),
('Q-11','Employees per Department','Aggregation','Easy','emp','Return dept and emp_count showing how many employees belong to each department. Row order does not matter.','Group rows by dept and count rows in each group.',$q$SELECT dept, COUNT(*) AS emp_count FROM employees GROUP BY dept;$q$,$j$["Use GROUP BY dept."]$j$::jsonb,'GROUP BY aggregates employee counts per department.',false),
('Q-12','Customer Names and Order IDs','Joins','Easy','orders','Return customer_name and order_id for every order placed. Row order does not matter.','INNER JOIN customers and orders on customer_id.',$q$SELECT c.customer_name, o.order_id FROM customers c INNER JOIN orders o ON c.customer_id = o.customer_id;$q$,$j$["Join customers and orders on customer_id."]$j$::jsonb,'INNER JOIN matches each order to its customer.',false),
('Q-13','Large Orders Above 400','Filtering','Easy','orders','Return order_id and amount for orders with amount >= 400. Row order does not matter.','Use WHERE amount >= 400 to include 400 and above.',$q$SELECT order_id, amount FROM orders WHERE amount >= 400;$q$,$j$["Use >= for at least 400."]$j$::jsonb,'Inclusive threshold filter.',false),
('Q-14','Average Salary Overall','Aggregation','Easy','emp','Return avg_salary rounded to 2 decimal places across all employees.','Wrap AVG(salary) in ROUND(..., 2).',$q$SELECT ROUND(AVG(salary), 2) AS avg_salary FROM employees;$q$,$j$["Use ROUND(AVG(salary), 2)."]$j$::jsonb,'Computes mean salary rounded to 2 decimals.',false),
('Q-15','Customers Without Orders','Joins','Medium','orders','Return customer_id and customer_name for customers who have never placed an order. Row order does not matter.','Use a LEFT JOIN from customers to orders and filter where o.order_id IS NULL.',$q$SELECT c.customer_id, c.customer_name FROM customers c LEFT JOIN orders o ON c.customer_id = o.customer_id WHERE o.order_id IS NULL;$q$,$j$["Start with customers LEFT JOIN orders.","Keep rows where o.order_id IS NULL."]$j$::jsonb,'Classic anti-join pattern using LEFT JOIN + IS NULL.',false),
('Q-16','Departments With 2+ Employees','Aggregation','Medium','emp','Return dept and emp_count for departments having at least 2 employees. Row order does not matter.','Group by dept and filter groups using HAVING COUNT(*) >= 2.',$q$SELECT dept, COUNT(*) AS emp_count FROM employees GROUP BY dept HAVING COUNT(*) >= 2;$q$,$j$["Use HAVING, not WHERE, for group counts."]$j$::jsonb,'HAVING filters grouped results after aggregation.',false),
('Q-17','Above Average Earners','Subqueries','Medium','emp','Return emp_name and salary for employees earning strictly more than the company average salary. Row order does not matter.','Compare each row salary against a scalar subquery returning AVG(salary).',$q$SELECT emp_name, salary FROM employees WHERE salary > (SELECT AVG(salary) FROM employees);$q$,$j$["Put SELECT AVG(salary) FROM employees in a subquery."]$j$::jsonb,'Scalar subquery calculates the overall average for comparison.',false),
('Q-18','Paid Spend per Customer','Joins','Medium','orders','Return customer_name and total_spent for every customer (show 0 if no paid orders). Row order does not matter.','LEFT JOIN customers to orders with status filter in the ON clause, then wrap SUM in COALESCE.',$q$SELECT c.customer_name, COALESCE(SUM(o.amount), 0) AS total_spent FROM customers c LEFT JOIN orders o ON c.customer_id = o.customer_id AND o.status = 'paid' GROUP BY c.customer_id, c.customer_name;$q$,$j$["Put status = paid inside the JOIN ON condition.","Use COALESCE(SUM(...), 0)."]$j$::jsonb,'Filtering in ON preserves customers with zero paid orders.',false),
('Q-19','Highest Paid per Department','Window Functions','Medium','emp','Return dept, emp_name, and salary for the highest earner(s) in each department. Include ties. Row order does not matter.','Rank salaries inside each department with DENSE_RANK() and filter rnk = 1.',$q$WITH ranked AS (SELECT dept, emp_name, salary, DENSE_RANK() OVER (PARTITION BY dept ORDER BY salary DESC) AS rnk FROM employees) SELECT dept, emp_name, salary FROM ranked WHERE rnk = 1;$q$,$j$["Use DENSE_RANK() OVER (PARTITION BY dept ORDER BY salary DESC)."]$j$::jsonb,'DENSE_RANK keeps ties at rank 1 for every department.',false),
('Q-20','Department Salary Share','CTEs','Medium','emp','Return dept and total_salary sorted from highest total_salary to lowest.','Aggregate SUM(salary) per department and sort descending.',$q$SELECT dept, SUM(salary) AS total_salary FROM employees GROUP BY dept ORDER BY total_salary DESC;$q$,$j$["GROUP BY dept and ORDER BY total_salary DESC."]$j$::jsonb,'Sums salaries per department in descending order.',true),
('Q-21','Employees Earning More Than Average in Their Dept','CTEs','Hard','emp','Return emp_name, dept, and salary for employees earning strictly more than their own department average. Row order does not matter.','Compute department averages in a CTE or window function, then join/filter where salary > dept_avg.',$q$WITH d AS (SELECT dept, AVG(salary) AS avg_sal FROM employees GROUP BY dept) SELECT e.emp_name, e.dept, e.salary FROM employees e JOIN d ON e.dept = d.dept WHERE e.salary > d.avg_sal;$q$,$j$["Create a CTE with dept and AVG(salary).","Join employees to the CTE on dept."]$j$::jsonb,'Compares each employee against their own department mean.',false),
('Q-22','Running Salary Total by Department','Window Functions','Hard','emp','Return emp_id, dept, salary, and running_total ordered by dept ASC, emp_id ASC.','Use SUM(salary) OVER (PARTITION BY dept ORDER BY emp_id) for cumulative totals.',$q$SELECT emp_id, dept, salary, SUM(salary) OVER (PARTITION BY dept ORDER BY emp_id) AS running_total FROM employees ORDER BY dept ASC, emp_id ASC;$q$,$j$["Use a window SUM with PARTITION BY dept ORDER BY emp_id."]$j$::jsonb,'Windowed SUM produces a running total without collapsing rows.',true),
('Q-23','Second Highest Salary Overall','Window Functions','Hard','emp','Return the second highest distinct salary as second_salary.','Use DENSE_RANK() ordered by salary DESC and pick rnk = 2 (DISTINCT avoids duplicates on ties).',$q$SELECT DISTINCT salary AS second_salary FROM (SELECT salary, DENSE_RANK() OVER (ORDER BY salary DESC) AS rnk FROM employees) WHERE rnk = 2;$q$,$j$["Use DENSE_RANK() OVER (ORDER BY salary DESC).","Filter WHERE rnk = 2."]$j$::jsonb,'DENSE_RANK handles tied top salaries properly.',false),
('Q-24','Managers With Direct Reports','Joins','Hard','emp','Return manager_name and report_count for every manager who has at least 1 direct report. Row order does not matter.','Self-join employees e (report) to employees m (manager) on e.manager_id = m.emp_id.',$q$SELECT m.emp_name AS manager_name, COUNT(e.emp_id) AS report_count FROM employees e JOIN employees m ON e.manager_id = m.emp_id GROUP BY m.emp_id, m.emp_name;$q$,$j$["Self-join employees to itself.","Group by manager id and name."]$j$::jsonb,'Self-join maps employees back to their manager row.',false),
('Q-25','Lowest Salary in Each Department','Aggregation','Easy','emp','Return dept and min_salary for every department. Row order does not matter.','Group rows by dept and apply MIN(salary).',$q$SELECT dept, MIN(salary) AS min_salary FROM employees GROUP BY dept;$q$,$j$["Use MIN(salary) with GROUP BY dept."]$j$::jsonb,'MIN returns the smallest salary inside each group.',false),
('Q-26','Highest Paid Employee Overall','Filtering','Easy','emp','Return emp_name and salary for the highest paid employee(s). Include ties. Row order does not matter.','Compare salary against a subquery returning MAX(salary).',$q$SELECT emp_name, salary FROM employees WHERE salary = (SELECT MAX(salary) FROM employees);$q$,$j$["Use WHERE salary = (SELECT MAX(salary) FROM employees)."]$j$::jsonb,'Handles ties cleanly unlike LIMIT 1.',false),
('Q-27','Cancelled Orders Count','Filtering','Easy','orders','Return cancelled_count as the number of orders with status = cancelled.','Filter where status equals cancelled and count rows.',$q$SELECT COUNT(*) AS cancelled_count FROM orders WHERE status = 'cancelled';$q$,$j$["Filter status = cancelled in WHERE."]$j$::jsonb,'Counts only cancelled orders.',false),
('Q-28','Average Paid Order Amount','Aggregation','Easy','orders','Return avg_amount rounded to 2 decimals for paid orders.','Filter status = paid then apply ROUND(AVG(amount), 2).',$q$SELECT ROUND(AVG(amount), 2) AS avg_amount FROM orders WHERE status = 'paid';$q$,$j$["Use ROUND(AVG(amount), 2)."]$j$::jsonb,'Mean value of paid orders rounded to 2 decimal places.',false),
('Q-29','Orders Placed in February 2025','Dates','Easy','orders','Return order_id and order_date for orders placed in February 2025. Row order does not matter.','Use LIKE 2025-02-% or strftime to match year and month.',$q$SELECT order_id, order_date FROM orders WHERE order_date LIKE '2025-02-%';$q$,$j$["Match the YYYY-MM prefix with LIKE."]$j$::jsonb,'SQLite stores ISO dates as text, so LIKE matches month prefixes reliably.',false),
('Q-30','Latest Order Date','Dates','Easy','orders','Return latest_date as the most recent order_date.','Apply MAX(order_date) across the orders table.',$q$SELECT MAX(order_date) AS latest_date FROM orders;$q$,$j$["ISO date strings sort chronologically with MAX()."]$j$::jsonb,'MAX returns the latest YYYY-MM-DD value.',false),
('Q-31','Cities With Multiple Customers','Aggregation','Medium','orders','Return city and customer_count for cities with more than 1 customer. Row order does not matter.','Group customers by city and filter with HAVING COUNT(*) > 1.',$q$SELECT city, COUNT(*) AS customer_count FROM customers GROUP BY city HAVING COUNT(*) > 1;$q$,$j$["Use GROUP BY city and HAVING COUNT(*) > 1."]$j$::jsonb,'Filters out single-customer cities.',false),
('Q-32','Customer Order Frequency','Joins','Medium','orders','Return customer_name and order_count for every customer including those with 0 orders. Row order does not matter.','LEFT JOIN customers to orders and COUNT(o.order_id) so unmatched rows return 0.',$q$SELECT c.customer_name, COUNT(o.order_id) AS order_count FROM customers c LEFT JOIN orders o ON c.customer_id = o.customer_id GROUP BY c.customer_id, c.customer_name;$q$,$j$["Use COUNT(o.order_id), not COUNT(*)."]$j$::jsonb,'COUNT(col) skips NULLs produced by LEFT JOIN.',false),
('Q-33','Rank Employees by Salary','Window Functions','Medium','emp','Return emp_name, salary, and salary_rank using RANK() ordered by salary DESC. Return final results ordered by salary_rank ASC, emp_name ASC.','Apply RANK() OVER (ORDER BY salary DESC).',$q$SELECT emp_name, salary, RANK() OVER (ORDER BY salary DESC) AS salary_rank FROM employees ORDER BY salary_rank ASC, emp_name ASC;$q$,$j$["Use RANK() OVER (ORDER BY salary DESC)."]$j$::jsonb,'RANK leaves gaps on ties.',true),
('Q-34','Salary Difference From Department Max','Window Functions','Medium','emp','Return emp_name, dept, salary, and diff_from_max (max salary in dept minus employee salary). Row order does not matter.','Subtract salary from MAX(salary) OVER (PARTITION BY dept).',$q$SELECT emp_name, dept, salary, MAX(salary) OVER (PARTITION BY dept) - salary AS diff_from_max FROM employees;$q$,$j$["Use a window MAX partitioned by dept."]$j$::jsonb,'Computes gap to top earner in each department.',false),
('Q-35','Monthly Paid Revenue','Dates','Medium','orders','Return month (YYYY-MM) and revenue for paid orders grouped by month, ordered by month ASC.','Extract substr(order_date, 1, 7) and sum amount.',$q$SELECT substr(order_date, 1, 7) AS month, SUM(amount) AS revenue FROM orders WHERE status = 'paid' GROUP BY month ORDER BY month ASC;$q$,$j$["Use substr(order_date, 1, 7) for YYYY-MM."]$j$::jsonb,'Aggregates revenue per calendar month.',true),
('Q-36','Top Customer by Paid Spend','CTEs','Medium','orders','Return customer_name and total_spent for the customer(s) with the highest paid spend. Include ties. Row order does not matter.','Aggregate paid spend per customer in a CTE and filter where total_spent equals MAX.',$q$WITH s AS (SELECT c.customer_name, SUM(o.amount) AS total_spent FROM customers c JOIN orders o ON c.customer_id = o.customer_id WHERE o.status = 'paid' GROUP BY c.customer_id, c.customer_name) SELECT customer_name, total_spent FROM s WHERE total_spent = (SELECT MAX(total_spent) FROM s);$q$,$j$["Compute total_spent in a CTE first."]$j$::jsonb,'Safely returns all tied top spenders.',false),
('Q-37','Employees Earning Above Their Manager','Joins','Hard','emp','Return emp_name and salary for employees who earn strictly more than their manager. Row order does not matter.','Self-join employees e to employees m on e.manager_id = m.emp_id and compare salaries.',$q$SELECT e.emp_name, e.salary FROM employees e JOIN employees m ON e.manager_id = m.emp_id WHERE e.salary > m.salary;$q$,$j$["Self-join employees as e and m."]$j$::jsonb,'Compares employee salary directly to manager salary.',false),
('Q-38','Average Salary Gap Between Highest and Lowest','Subqueries','Hard','emp','Return salary_spread as MAX(salary) minus MIN(salary) across the company.','Compute MAX(salary) - MIN(salary) in a single SELECT.',$q$SELECT MAX(salary) - MIN(salary) AS salary_spread FROM employees;$q$,$j$["Subtract MIN(salary) from MAX(salary)."]$j$::jsonb,'Single-pass calculation of total salary range.',false),
('Q-39','Debug: Count Non-NULL Managers Correctly','Debugging','Medium','emp','Return managed_count as the number of employees who have a non-NULL manager_id.','COUNT(manager_id) automatically ignores NULL values unlike COUNT(*).',$q$SELECT COUNT(manager_id) AS managed_count FROM employees;$q$,$j$["Pass manager_id directly into COUNT()."]$j$::jsonb,'COUNT(col) skips NULL rows.',false),
('Q-40','Debug: Filter Paid Orders Without Dropping Customers','Debugging','Hard','orders','Return customer_name and paid_count for every customer (0 if they have no paid orders). Row order does not matter.','Move the status = paid filter from WHERE into the LEFT JOIN ON clause.',$q$SELECT c.customer_name, COUNT(o.order_id) AS paid_count FROM customers c LEFT JOIN orders o ON c.customer_id = o.customer_id AND o.status = 'paid' GROUP BY c.customer_id, c.customer_name;$q$,$j$["Put status = paid inside ON, not WHERE."]$j$::jsonb,'Filtering in WHERE turns a LEFT JOIN into an INNER JOIN.',false)
),
ins_q AS (
    INSERT INTO questions (code, title, topic_id, difficulty, dataset_id, statement, understand, order_matters)
    SELECT s.code, s.title, t.id, s.difficulty, d.id, s.statement, s.understand, s.order_matters
    FROM seed s
    JOIN topics t ON t.name = s.topic_name
    JOIN datasets d ON d.code = s.ds_code
    RETURNING id, code
)
INSERT INTO question_grading (question_id, solution_sql, hints_json, explanation)
SELECT iq.id, s.solution_sql, s.hints_json, s.explanation
FROM ins_q iq
JOIN seed s ON s.code = iq.code;
