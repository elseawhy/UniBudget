-- UniBudget Sample Seed Data
-- Demo Login: username = student1, password = password123

USE unibudget_db;

-- Default categories
INSERT IGNORE INTO `CATEGORY` (CategoryName, CategoryType, Description) VALUES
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
INSERT IGNORE INTO `USER` (Username, PasswordHash, FullName, StudentID, MonthlyAllowance) VALUES
    ('student1', 'ef92b778bafe771e89245b89ecbc08a44a4e166c06659911881f383d4473e94f', 'Aiman Hakim', 'B032510194', 1200.00);

SET @DemoUserID = (SELECT UserID FROM `USER` WHERE Username = 'student1' LIMIT 1);
SET @CurrentMonth = DATE_FORMAT(CURDATE(), '%Y-%m');
SET @MonthStart = STR_TO_DATE(CONCAT(@CurrentMonth, '-01'), '%Y-%m-%d');

-- Sample monthly budgets for current month
INSERT IGNORE INTO `BUDGET` (UserID, CategoryID, MonthYear, MonthlyLimit) VALUES
    (@DemoUserID, (SELECT CategoryID FROM `CATEGORY` WHERE CategoryName = 'Food & Dining'), @CurrentMonth, 450.00),
    (@DemoUserID, (SELECT CategoryID FROM `CATEGORY` WHERE CategoryName = 'Transport'), @CurrentMonth, 150.00),
    (@DemoUserID, (SELECT CategoryID FROM `CATEGORY` WHERE CategoryName = 'Hostel & Utilities'), @CurrentMonth, 300.00),
    (@DemoUserID, (SELECT CategoryID FROM `CATEGORY` WHERE CategoryName = 'Study Materials'), @CurrentMonth, 120.00),
    (@DemoUserID, (SELECT CategoryID FROM `CATEGORY` WHERE CategoryName = 'Entertainment'), @CurrentMonth, 60.00),
    (@DemoUserID, (SELECT CategoryID FROM `CATEGORY` WHERE CategoryName = 'Subscriptions'), @CurrentMonth, 40.00);

-- Sample transactions (only insert if demo user has no transactions yet)
INSERT INTO `TRANSACTION` (UserID, CategoryID, Title, Amount, TransactionDate, PaymentMethod, Notes, DeletionTime)
SELECT @DemoUserID, CategoryID, Title, Amount, TransactionDate, PaymentMethod, Notes, DeletionTime
FROM (
    SELECT
        (SELECT CategoryID FROM `CATEGORY` WHERE CategoryName = 'Hostel & Utilities') AS CategoryID,
        'Monthly Wi-Fi & Electricity Share' AS Title,
        55.00 AS Amount,
        @MonthStart AS TransactionDate,
        'DuitNow QR' AS PaymentMethod,
        'Split equally with housemates' AS Notes,
        NULL AS DeletionTime
    UNION ALL
    SELECT
        (SELECT CategoryID FROM `CATEGORY` WHERE CategoryName = 'Food & Dining'),
        'Cafeteria Nasi Ayam & Teh Ais',
        12.50,
        @MonthStart,
        'DuitNow QR',
        'Lunch between lectures',
        NULL
    UNION ALL
    SELECT
        (SELECT CategoryID FROM `CATEGORY` WHERE CategoryName = 'Study Materials'),
        'BITP3113 Lab Manual Printing',
        18.00,
        LEAST(DATE_ADD(@MonthStart, INTERVAL 1 DAY), CURDATE()),
        'Cash',
        'Campus print shop',
        NULL
    UNION ALL
    SELECT
        (SELECT CategoryID FROM `CATEGORY` WHERE CategoryName = 'Food & Dining'),
        'Weekly Mini-Mart Groceries',
        34.80,
        LEAST(DATE_ADD(@MonthStart, INTERVAL 1 DAY), CURDATE()),
        'Debit Card',
        'Bread, eggs, milk, and instant oats',
        NULL
    UNION ALL
    SELECT
        (SELECT CategoryID FROM `CATEGORY` WHERE CategoryName = 'Entertainment'),
        'Cinema Ticket & Snacks',
        52.00,
        LEAST(DATE_ADD(@MonthStart, INTERVAL 1 DAY), CURDATE()),
        'E-Wallet',
        'Weekend movie outing with coursemates',
        NULL
    UNION ALL
    SELECT
        (SELECT CategoryID FROM `CATEGORY` WHERE CategoryName = 'Transport'),
        'Motorcycle Fuel Refill',
        14.00,
        CURDATE(),
        'Cash',
        'RON95 full tank',
        NULL
    UNION ALL
    SELECT
        (SELECT CategoryID FROM `CATEGORY` WHERE CategoryName = 'Subscriptions'),
        'Student Cloud Storage Plan',
        12.90,
        CURDATE(),
        'Debit Card',
        'Monthly backup plan',
        NULL
    UNION ALL
    SELECT
        (SELECT CategoryID FROM `CATEGORY` WHERE CategoryName = 'Part-Time Income'),
        'Java Lab Peer Tutoring',
        150.00,
        CURDATE(),
        'Bank Transfer',
        'Assisted junior lab session',
        NULL
    UNION ALL
    SELECT
        (SELECT CategoryID FROM `CATEGORY` WHERE CategoryName = 'Food & Dining'),
        'Duplicate Coffee Entry (Soft Deleted)',
        9.50,
        CURDATE(),
        'E-Wallet',
        'Accidentally entered twice',
        NOW()
) AS SeedRows
WHERE NOT EXISTS (
    SELECT 1 FROM `TRANSACTION` WHERE UserID = @DemoUserID
);
