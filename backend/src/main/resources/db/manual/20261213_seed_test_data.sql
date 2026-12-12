BEGIN;

-- Test data for Blue Moon
-- Login:
--   manager:  manager / 123456
--   resident: resident01 / 123456 (and resident02 ... resident06)

INSERT INTO fee_types (code, name, description, active)
VALUES
    ('SERVICE_FEE', 'Phí dịch vụ', 'Phí dịch vụ chung cư', true),
    ('MANAGEMENT_FEE', 'Phí quản lý', 'Phí quản lý căn hộ', true)
ON CONFLICT (code) DO UPDATE SET
    name = EXCLUDED.name,
    description = EXCLUDED.description,
    active = EXCLUDED.active;

INSERT INTO fee_rates (fee_type_id, rate_per_m2, effective_from, effective_to)
SELECT ft.id, v.rate_per_m2, DATE '2026-01-01', NULL
FROM fee_types ft
JOIN (VALUES
    ('SERVICE_FEE', 5000.00),
    ('MANAGEMENT_FEE', 9000.00)
) AS v(code, rate_per_m2) ON v.code = ft.code
WHERE NOT EXISTS (
    SELECT 1
    FROM fee_rates fr
    WHERE fr.fee_type_id = ft.id
      AND fr.effective_from = DATE '2026-01-01'
);

INSERT INTO apartments (room_number, floor, area_m2, room_type, created_at)
VALUES
    ('A101', 1, 65.50, 'RESIDENTIAL', NOW()),
    ('A102', 1, 72.00, 'RESIDENTIAL', NOW()),
    ('A201', 2, 68.25, 'RESIDENTIAL', NOW()),
    ('A202', 2, 80.00, 'PENTHOUSE', NOW()),
    ('B101', 1, 55.00, 'RESIDENTIAL', NOW()),
    ('B102', 1, 92.50, 'PODIUM', NOW()),
    ('C301', 3, 60.00, 'RESIDENTIAL', NOW()),
    ('C302', 3, 48.75, 'KIOT', NOW())
ON CONFLICT (room_number) DO UPDATE SET
    floor = EXCLUDED.floor,
    area_m2 = EXCLUDED.area_m2,
    room_type = EXCLUDED.room_type;

INSERT INTO people (full_name, national_id, date_of_birth, phone_number, gender, created_at)
VALUES
    ('Nguyễn Văn An', '001090000001', DATE '1990-01-15', '0901000001', 'MALE', NOW()),
    ('Trần Thị Bình', '001095000002', DATE '1995-03-22', '0901000002', 'FEMALE', NOW()),
    ('Lê Minh Châu', '001088000003', DATE '1988-07-10', '0901000003', 'MALE', NOW()),
    ('Phạm Thu Dung', '001092000004', DATE '1992-11-05', '0901000004', 'FEMALE', NOW()),
    ('Hoàng Gia Huy', '001087000005', DATE '1987-05-18', '0901000005', 'MALE', NOW()),
    ('Vũ Khánh Linh', '001998000006', DATE '1998-09-30', '0901000006', 'FEMALE', NOW()),
    ('Đỗ Quốc Bảo', '001085000007', DATE '1985-12-12', '0901000007', 'MALE', NOW()),
    ('Ngô Thu Hà', '001993000008', DATE '1993-02-28', '0901000008', 'FEMALE', NOW()),
    ('Bùi Văn Nam', '001891000009', DATE '1991-06-08', '0901000009', 'MALE', NOW()),
    ('Đinh Mai Anh', '001996000010', DATE '1996-04-14', '0901000010', 'FEMALE', NOW()),
    ('Tạ Văn Khoa', '001883000011', DATE '1983-08-25', '0901000011', 'MALE', NOW()),
    ('Lý Ngọc Yến', '001999000012', DATE '1999-10-01', '0901000012', 'FEMALE', NOW())
ON CONFLICT (national_id) DO UPDATE SET
    full_name = EXCLUDED.full_name,
    date_of_birth = EXCLUDED.date_of_birth,
    phone_number = EXCLUDED.phone_number,
    gender = EXCLUDED.gender;

-- Manager account
INSERT INTO app_users (username, password_hash, person_id, role, active, created_at, updated_at)
SELECT 'manager', '$2y$10$e/g4X5id4Ps3qqKOhNR7D.zuhAcXgqaWTOdBTYBtcdR48Sh8PgoYW', NULL, 'MANAGER', true, NOW(), NOW()
WHERE NOT EXISTS (SELECT 1 FROM app_users WHERE username = 'manager');

-- Resident accounts, linked to People records
INSERT INTO app_users (username, password_hash, person_id, role, active, created_at, updated_at)
SELECT v.username,
       '$2y$10$e/g4X5id4Ps3qqKOhNR7D.zuhAcXgqaWTOdBTYBtcdR48Sh8PgoYW',
       p.id,
       'RESIDENT',
       true,
       NOW(),
       NOW()
FROM (VALUES
    ('resident01', '001090000001'),
    ('resident02', '001095000002'),
    ('resident03', '001088000003'),
    ('resident04', '001092000004'),
    ('resident05', '001087000005'),
    ('resident06', '001998000006')
) AS v(username, national_id)
JOIN people p ON p.national_id = v.national_id
WHERE NOT EXISTS (SELECT 1 FROM app_users u WHERE u.username = v.username);

-- Current residencies
INSERT INTO residencies (person_id, apartment_id, relationship_with_head, is_household_head, residence_status, valid_from, valid_to, created_at)
SELECT p.id, a.id, v.relationship, v.is_head, v.status::text, DATE '2026-01-01', NULL, NOW()
FROM (VALUES
    ('001090000001', 'A101', 'Chủ hộ', true, 'PERMANENT'),
    ('001095000002', 'A101', 'Vợ', false, 'PERMANENT'),
    ('001088000003', 'A102', 'Chủ hộ', true, 'PERMANENT'),
    ('001092000004', 'A102', 'Con', false, 'TEMPORARY'),
    ('001087000005', 'A201', 'Chủ hộ', true, 'PERMANENT'),
    ('001998000006', 'A202', 'Chủ hộ', true, 'PERMANENT'),
    ('001085000007', 'B101', 'Chủ hộ', true, 'PERMANENT'),
    ('001993000008', 'B101', 'Con', false, 'ABSENT'),
    ('001891000009', 'B102', 'Chủ hộ', true, 'PERMANENT'),
    ('001996000010', 'C301', 'Chủ hộ', true, 'PERMANENT'),
    ('001883000011', 'C302', 'Chủ hộ', true, 'PERMANENT'),
    ('001999000012', 'C302', 'Con', false, 'PERMANENT')
) AS v(national_id, room_number, relationship, is_head, status)
JOIN people p ON p.national_id = v.national_id
JOIN apartments a ON a.room_number = v.room_number
WHERE NOT EXISTS (
    SELECT 1
    FROM residencies r
    WHERE r.person_id = p.id
      AND r.apartment_id = a.id
      AND r.valid_to IS NULL
);

-- One current owner for each populated apartment
INSERT INTO apartment_ownerships (person_id, apartment_id, valid_from, valid_to, created_at)
SELECT p.id, a.id, DATE '2026-01-01', NULL, NOW()
FROM (VALUES
    ('001090000001', 'A101'),
    ('001088000003', 'A102'),
    ('001087000005', 'A201'),
    ('001998000006', 'A202'),
    ('001085000007', 'B101'),
    ('001891000009', 'B102'),
    ('001996000010', 'C301'),
    ('001883000011', 'C302')
) AS v(national_id, room_number)
JOIN people p ON p.national_id = v.national_id
JOIN apartments a ON a.room_number = v.room_number
WHERE NOT EXISTS (
    SELECT 1
    FROM apartment_ownerships o
    WHERE o.person_id = p.id
      AND o.apartment_id = a.id
      AND o.valid_to IS NULL
);

-- Open and closed campaigns
INSERT INTO campaigns (name, description, start_date, end_date, suggested_amount, status)
SELECT v.name, v.description, v.start_date, v.end_date, v.suggested_amount, v.status
FROM (VALUES
    ('Quỹ sửa chữa thang máy', 'Hỗ trợ sửa chữa và bảo trì hệ thống thang máy.', DATE '2026-12-01', DATE '2026-12-31', 300000.00, 'OPEN'),
    ('Mùa xuân xanh', 'Quỹ trồng cây và chăm sóc cảnh quan khu chung cư.', DATE '2026-10-01', DATE '2026-10-31', 200000.00, 'CLOSED')
) AS v(name, description, start_date, end_date, suggested_amount, status)
WHERE NOT EXISTS (SELECT 1 FROM campaigns c WHERE c.name = v.name);

-- Sample voluntary contributions
INSERT INTO contributions (campaign_id, apartment_id, amount, status, created_at)
SELECT c.id, a.id, v.amount, v.status, NOW()
FROM (VALUES
    ('Quỹ sửa chữa thang máy', 'A101', 300000.00, 'PENDING'),
    ('Quỹ sửa chữa thang máy', 'A102', 500000.00, 'PARTIAL'),
    ('Quỹ sửa chữa thang máy', 'A201', 300000.00, 'PAID'),
    ('Mùa xuân xanh', 'A101', 200000.00, 'PAID'),
    ('Mùa xuân xanh', 'B101', 150000.00, 'PENDING')
) AS v(campaign_name, room_number, amount, status)
JOIN campaigns c ON c.name = v.campaign_name
JOIN apartments a ON a.room_number = v.room_number
WHERE NOT EXISTS (
    SELECT 1
    FROM contributions x
    WHERE x.campaign_id = c.id
      AND x.apartment_id = a.id
);

-- Generate 2026-10, 2026-11 and 2026-12 invoices for every apartment
INSERT INTO invoices (id, apartment_id, billing_year, billing_month, created_at)
SELECT nextval('invoices_seq'), a.id, v.year, v.month, NOW()
FROM apartments a
CROSS JOIN (VALUES
    (2026, 10),
    (2026, 11),
    (2026, 12)
) AS v(year, month)
WHERE NOT EXISTS (
    SELECT 1
    FROM invoices i
    WHERE i.apartment_id = a.id
      AND i.billing_year = v.year
      AND i.billing_month = v.month
);

-- Snapshot each invoice with service and management fee lines
INSERT INTO invoice_lines (id, invoice_id, fee_type_id, fee_rate_id, area_snapshot, unit_price_snapshot, amount)
SELECT nextval('invoice_lines_seq'),
       i.id,
       ft.id,
       fr.id,
       a.area_m2,
       fr.rate_per_m2,
       (a.area_m2 * fr.rate_per_m2)
FROM invoices i
JOIN apartments a ON a.id = i.apartment_id
JOIN fee_types ft ON ft.code IN ('SERVICE_FEE', 'MANAGEMENT_FEE')
JOIN fee_rates fr ON fr.fee_type_id = ft.id
WHERE fr.effective_from <= make_date(i.billing_year, i.billing_month, 1)
  AND (fr.effective_to IS NULL OR fr.effective_to >= make_date(i.billing_year, i.billing_month, 1))
  AND NOT EXISTS (
      SELECT 1
      FROM invoice_lines il
      WHERE il.invoice_id = i.id
        AND il.fee_type_id = ft.id
  );

-- Sample payments
INSERT INTO payments (
    receipt_number, apartment_id, payment_method, total_amount, paid_at,
    received_by_user_id, payer_name, note, status
)
SELECT v.receipt_number,
       a.id,
       v.payment_method,
       v.total_amount,
       v.paid_at,
       u.id,
       v.payer_name,
       v.note,
       v.status
FROM (VALUES
    ('BM-202612-0001', 'A101', 'CASH', 500000.00, TIMESTAMPTZ '2026-12-02 09:30:00+07', 'Nguyễn Văn An', 'Thu phí tháng 10', 'CONFIRMED'),
    ('BM-202612-0002', 'A102', 'BANK_TRANSFER', 700000.00, TIMESTAMPTZ '2026-12-05 14:10:00+07', 'Lê Minh Châu', 'Chuyển khoản ngân hàng', 'CONFIRMED'),
    ('BM-202611-0003', 'A201', 'CASH', 955100.00, TIMESTAMPTZ '2026-11-20 10:15:00+07', 'Hoàng Gia Huy', 'Thu phí tháng 10', 'CONFIRMED')
) AS v(receipt_number, room_number, payment_method, total_amount, paid_at, payer_name, note, status)
JOIN apartments a ON a.room_number = v.room_number
JOIN app_users u ON u.username = 'manager'
WHERE NOT EXISTS (SELECT 1 FROM payments p WHERE p.receipt_number = v.receipt_number);

-- Allocate the first payment to A101's October invoice
INSERT INTO payment_allocations (payment_id, invoice_id, contribution_id, amount)
SELECT p.id, i.id, NULL, 500000.00
FROM payments p
JOIN apartments a ON a.id = p.apartment_id
JOIN invoices i ON i.apartment_id = a.id AND i.billing_year = 2026 AND i.billing_month = 10
WHERE p.receipt_number = 'BM-202612-0001'
  AND NOT EXISTS (
      SELECT 1 FROM payment_allocations pa
      WHERE pa.payment_id = p.id AND pa.invoice_id = i.id
  );

-- Allocate the second payment to A102's October invoice
INSERT INTO payment_allocations (payment_id, invoice_id, contribution_id, amount)
SELECT p.id, i.id, NULL, 700000.00
FROM payments p
JOIN apartments a ON a.id = p.apartment_id
JOIN invoices i ON i.apartment_id = a.id AND i.billing_year = 2026 AND i.billing_month = 10
WHERE p.receipt_number = 'BM-202612-0002'
  AND NOT EXISTS (
      SELECT 1 FROM payment_allocations pa
      WHERE pa.payment_id = p.id AND pa.invoice_id = i.id
  );

-- Allocate a contribution payment for A201
INSERT INTO payment_allocations (payment_id, invoice_id, contribution_id, amount)
SELECT p.id, NULL, c.id, 300000.00
FROM payments p
JOIN apartments a ON a.id = p.apartment_id
JOIN campaigns camp ON camp.name = 'Quỹ sửa chữa thang máy'
JOIN contributions c ON c.apartment_id = a.id AND c.campaign_id = camp.id
WHERE p.receipt_number = 'BM-202611-0003'
  AND NOT EXISTS (
      SELECT 1 FROM payment_allocations pa
      WHERE pa.payment_id = p.id AND pa.contribution_id = c.id
  );

-- The remaining 655100 of BM-202611-0003 goes to A201's October invoice
INSERT INTO payment_allocations (payment_id, invoice_id, contribution_id, amount)
SELECT p.id, i.id, NULL, 655100.00
FROM payments p
JOIN apartments a ON a.id = p.apartment_id
JOIN invoices i ON i.apartment_id = a.id AND i.billing_year = 2026 AND i.billing_month = 10
WHERE p.receipt_number = 'BM-202611-0003'
  AND NOT EXISTS (
      SELECT 1 FROM payment_allocations pa
      WHERE pa.payment_id = p.id AND pa.invoice_id = i.id
  );

-- Sample contributions status after allocations
UPDATE contributions x
SET status = CASE
    WHEN pa.paid >= x.amount THEN 'PAID'::text
    WHEN pa.paid > 0 THEN 'PARTIAL'::text
    ELSE x.status
END
FROM (
    SELECT c.id, COALESCE(SUM(pa.amount), 0) AS paid
    FROM contributions c
    LEFT JOIN payment_allocations pa ON pa.contribution_id = c.id
    GROUP BY c.id
) pa
WHERE x.id = pa.id
  AND pa.paid > 0;

-- Sample expenses
INSERT INTO expenses (category, description, amount, expense_date, recorded_by_user_id, created_at)
SELECT v.category, v.description, v.amount, v.expense_date, u.id, NOW()
FROM (VALUES
    ('Bảo trì thang máy', 'Bảo dưỡng định kỳ tháng 12', 2800000.00, DATE '2026-12-03'),
    ('Vệ sinh', 'Thuê dịch vụ vệ sinh khu vực sảnh', 1600000.00, DATE '2026-12-06'),
    ('Điện hành lang', 'Thanh toán tiền điện hành lang', 950000.00, DATE '2026-12-08')
) AS v(category, description, amount, expense_date)
JOIN app_users u ON u.username = 'manager'
WHERE NOT EXISTS (
    SELECT 1
    FROM expenses e
    WHERE e.category = v.category
      AND e.description = v.description
      AND e.expense_date = v.expense_date
);

COMMIT;
