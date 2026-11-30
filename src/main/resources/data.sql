-- Sample data for the in-memory H2 database only (never loaded for PostgreSQL).
-- Dates are relative to today: most rows fall in the current month (never in the future),
-- and two fall in the previous month so the month filter has something to switch to.
INSERT INTO transactions (title, amount, type, txn_date, category, note, created_at, updated_at) VALUES
  ('Monthly salary',      30000.00, 'INCOME',  DATE_TRUNC('MONTH', CURRENT_DATE),                                    'Salary',    'Credited to savings account', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
  ('Room rent',            9000.00, 'EXPENSE', LEAST(DATEADD('DAY', 1, DATE_TRUNC('MONTH', CURRENT_DATE)), CURRENT_DATE), 'Rent',      NULL,                          CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
  ('Groceries',            2350.50, 'EXPENSE', LEAST(DATEADD('DAY', 3, DATE_TRUNC('MONTH', CURRENT_DATE)), CURRENT_DATE), 'Food',      'Weekly shopping',             CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
  ('Metro card recharge',   500.00, 'EXPENSE', LEAST(DATEADD('DAY', 4, DATE_TRUNC('MONTH', CURRENT_DATE)), CURRENT_DATE), 'Transport', NULL,                          CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
  ('Freelance website',    6500.00, 'INCOME',  LEAST(DATEADD('DAY', 6, DATE_TRUNC('MONTH', CURRENT_DATE)), CURRENT_DATE), 'Freelance', 'Landing page for a local cafe', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
  ('Electricity bill',     1240.00, 'EXPENSE', LEAST(DATEADD('DAY', 8, DATE_TRUNC('MONTH', CURRENT_DATE)), CURRENT_DATE), 'Bills',     NULL,                          CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
  ('Dinner with friends',   860.00, 'EXPENSE', LEAST(DATEADD('DAY', 10, DATE_TRUNC('MONTH', CURRENT_DATE)), CURRENT_DATE), 'Food',     NULL,                          CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
  ('Online course',        1499.00, 'EXPENSE', LEAST(DATEADD('DAY', 12, DATE_TRUNC('MONTH', CURRENT_DATE)), CURRENT_DATE), 'Education', 'Spring Boot course',         CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
  ('Monthly salary',      30000.00, 'INCOME',  DATEADD('MONTH', -1, DATE_TRUNC('MONTH', CURRENT_DATE)),               'Salary',    NULL,                          CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
  ('Room rent',            9000.00, 'EXPENSE', DATEADD('DAY', 1, DATEADD('MONTH', -1, DATE_TRUNC('MONTH', CURRENT_DATE))), 'Rent',  NULL,                          CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);
