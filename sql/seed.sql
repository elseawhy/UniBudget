-- UniBudget Sample Seed Data
-- Demo Login: username = student1, password = password123

USE unibudget_db;

-- Default categories
INSERT IGNORE INTO categories (category_name, category_type, description) VALUES
    ('Food & Dining', 'EXPENSE', 'Meals, cafe drinks, and groceries'),
    ('Transport', 'EXPENSE', 'Fuel, e-hailing, bus, and parking'),
    ('Hostel & Utilities', 'EXPENSE', 'Rent, electricity, water, and internet'),
    ('Study Materials', 'EXPENSE', 'Textbooks, printing, stationery, and lab gear'),
    ('Entertainment', 'EXPENSE', 'Movies, gaming, outings, and hobbies'),
    ('Personal Care', 'EXPENSE', 'Toiletries, laundry, and health'),
    ('Subscriptions', 'EXPENSE', 'Cloud storage, streaming, and software'),
    ('Part-Time Income', 'INCOME', 'Tutoring, freelance, or campus jobs'),
    ('Scholarship / Aid', 'INCOME', 'PTPTN, JPA, or family bonus allowance');

-- Demo student user (SHA-256 of "password123")
INSERT IGNORE INTO users (username, password_hash, full_name, student_id, monthly_allowance) VALUES
    ('student1', 'ef92b778bafe771e89245b89ecbc08a44a4e166c06659911881f383d4473e94f', 'Aiman Hakim', 'B032510194', 1200.00);

SET @demo_user_id = (SELECT user_id FROM users WHERE username = 'student1' LIMIT 1);
SET @current_month = DATE_FORMAT(CURDATE(), '%Y-%m');
SET @month_start = STR_TO_DATE(CONCAT(@current_month, '-01'), '%Y-%m-%d');

-- Sample monthly budgets for current month
INSERT IGNORE INTO budgets (user_id, category_id, month_year, monthly_limit) VALUES
    (@demo_user_id, (SELECT category_id FROM categories WHERE category_name = 'Food & Dining'), @current_month, 450.00),
    (@demo_user_id, (SELECT category_id FROM categories WHERE category_name = 'Transport'), @current_month, 150.00),
    (@demo_user_id, (SELECT category_id FROM categories WHERE category_name = 'Hostel & Utilities'), @current_month, 300.00),
    (@demo_user_id, (SELECT category_id FROM categories WHERE category_name = 'Study Materials'), @current_month, 120.00),
    (@demo_user_id, (SELECT category_id FROM categories WHERE category_name = 'Entertainment'), @current_month, 60.00),
    (@demo_user_id, (SELECT category_id FROM categories WHERE category_name = 'Subscriptions'), @current_month, 40.00);

-- Sample transactions (only insert if demo user has no transactions yet)
INSERT INTO transactions (user_id, category_id, title, amount, transaction_date, payment_method, notes, is_deleted, deleted_at)
SELECT @demo_user_id, category_id, title, amount, transaction_date, payment_method, notes, is_deleted, deleted_at
FROM (
    SELECT
        (SELECT category_id FROM categories WHERE category_name = 'Hostel & Utilities') AS category_id,
        'Monthly Wi-Fi & Electricity Share' AS title,
        55.00 AS amount,
        @month_start AS transaction_date,
        'DuitNow QR' AS payment_method,
        'Split equally with housemates' AS notes,
        0 AS is_deleted,
        NULL AS deleted_at
    UNION ALL
    SELECT
        (SELECT category_id FROM categories WHERE category_name = 'Food & Dining'),
        'Cafeteria Nasi Ayam & Teh Ais',
        12.50,
        @month_start,
        'DuitNow QR',
        'Lunch between lectures',
        0,
        NULL
    UNION ALL
    SELECT
        (SELECT category_id FROM categories WHERE category_name = 'Study Materials'),
        'BITP3113 Lab Manual Printing',
        18.00,
        LEAST(DATE_ADD(@month_start, INTERVAL 1 DAY), CURDATE()),
        'Cash',
        'Campus print shop',
        0,
        NULL
    UNION ALL
    SELECT
        (SELECT category_id FROM categories WHERE category_name = 'Food & Dining'),
        'Weekly Mini-Mart Groceries',
        34.80,
        LEAST(DATE_ADD(@month_start, INTERVAL 1 DAY), CURDATE()),
        'Debit Card',
        'Bread, eggs, milk, and instant oats',
        0,
        NULL
    UNION ALL
    SELECT
        (SELECT category_id FROM categories WHERE category_name = 'Entertainment'),
        'Cinema Ticket & Snacks',
        52.00,
        LEAST(DATE_ADD(@month_start, INTERVAL 1 DAY), CURDATE()),
        'E-Wallet',
        'Weekend movie outing with coursemates',
        0,
        NULL
    UNION ALL
    SELECT
        (SELECT category_id FROM categories WHERE category_name = 'Transport'),
        'Motorcycle Fuel Refill',
        14.00,
        CURDATE(),
        'Cash',
        'RON95 full tank',
        0,
        NULL
    UNION ALL
    SELECT
        (SELECT category_id FROM categories WHERE category_name = 'Subscriptions'),
        'Student Cloud Storage Plan',
        12.90,
        CURDATE(),
        'Debit Card',
        'Monthly backup plan',
        0,
        NULL
    UNION ALL
    SELECT
        (SELECT category_id FROM categories WHERE category_name = 'Part-Time Income'),
        'Java Lab Peer Tutoring',
        150.00,
        CURDATE(),
        'Bank Transfer',
        'Assisted junior lab session',
        0,
        NULL
    UNION ALL
    SELECT
        (SELECT category_id FROM categories WHERE category_name = 'Food & Dining'),
        'Duplicate Coffee Entry (Soft Deleted)',
        9.50,
        CURDATE(),
        'E-Wallet',
        'Accidentally entered twice',
        1,
        NOW()
) AS seed_rows
WHERE NOT EXISTS (
    SELECT 1 FROM transactions WHERE user_id = @demo_user_id
);
