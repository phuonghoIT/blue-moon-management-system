-- BlueMoon V2 demo data.
-- Run only after recreating the schema with Hibernate and applying
-- 20261214_v2_billing.sql. This script seeds reference/business data;
-- use POST /api/invoices/generate to exercise the invoice-generation service.
--
-- Demo accounts all use password: 123456
--   manager / 123456
--   resident01 ... resident09 / 123456

BEGIN;

INSERT INTO fee_types (code, name, description, active)
VALUES
    ('SERVICE_FEE', 'Phí dịch vụ', 'Phí dịch vụ chung cư', TRUE),
    ('MANAGEMENT_FEE', 'Phí quản lý', 'Phí quản lý căn hộ', TRUE)
ON CONFLICT (code) DO UPDATE SET
    name = EXCLUDED.name,
    description = EXCLUDED.description,
    active = EXCLUDED.active;

INSERT INTO fee_rates (fee_type_id, rate_per_m2, effective_from, effective_to)
SELECT ft.id, v.rate_per_m2, DATE '2026-01-01', NULL
FROM fee_types ft
JOIN (VALUES
    ('SERVICE_FEE', 5000.00::NUMERIC),
    ('MANAGEMENT_FEE', 9000.00::NUMERIC)
) AS v(code, rate_per_m2) ON v.code = ft.code
WHERE NOT EXISTS (
    SELECT 1
    FROM fee_rates fr
    WHERE fr.fee_type_id = ft.id
      AND fr.effective_from = DATE '2026-01-01'
);

INSERT INTO apartments (room_number, floor, area_m2, room_type, created_at)
VALUES
    ('V2-A101', 1, 65.50, 'RESIDENTIAL', NOW()),
    ('V2-A102', 1, 72.00, 'RESIDENTIAL', NOW()),
    ('V2-A201', 2, 68.25, 'RESIDENTIAL', NOW()),
    ('V2-A202', 2, 80.00, 'PENTHOUSE', NOW()),
    ('V2-B101', 1, 55.00, 'RESIDENTIAL', NOW()),
    ('V2-B102', 1, 92.50, 'PODIUM', NOW()),
    ('V2-C301', 3, 60.00, 'RESIDENTIAL', NOW()),
    ('V2-C302', 3, 48.75, 'KIOT', NOW()),
    ('V2-D101', 4, 70.00, 'RESIDENTIAL', NOW()),
    ('V2-E101', 4, 45.00, 'RESIDENTIAL', NOW())
ON CONFLICT (room_number) DO UPDATE SET
    floor = EXCLUDED.floor,
    area_m2 = EXCLUDED.area_m2,
    room_type = EXCLUDED.room_type;

INSERT INTO people (full_name, national_id, date_of_birth, phone_number, gender, created_at)
VALUES
    ('Nguyễn Văn An',   '099000000001', DATE '1988-01-15', '0902000001', 'MALE',   NOW()),
    ('Trần Thị Bình',   '099000000002', DATE '1990-03-22', '0902000002', 'FEMALE', NOW()),
    ('Lê Minh Châu',    '099000000003', DATE '1985-07-10', '0902000003', 'MALE',   NOW()),
    ('Phạm Thu Dung',   '099000000004', DATE '1992-11-05', '0902000004', 'FEMALE', NOW()),
    ('Hoàng Gia Huy',   '099000000005', DATE '1987-05-18', '0902000005', 'MALE',   NOW()),
    ('Vũ Khánh Linh',   '099000000006', DATE '1998-09-30', '0902000006', 'FEMALE', NOW()),
    ('Đỗ Quốc Bảo',     '099000000007', DATE '1985-12-12', '0902000007', 'MALE',   NOW()),
    ('Ngô Thu Hà',      '099000000008', DATE '1993-02-28', '0902000008', 'FEMALE', NOW()),
    ('Bùi Văn Nam',     '099000000009', DATE '1991-06-08', '0902000009', 'MALE',   NOW()),
    ('Đinh Mai Anh',    '099000000010', DATE '1986-04-14', '0902000010', 'FEMALE', NOW()),
    ('Nguyễn Ngọc Lan', '099000000011', DATE '1991-08-03', '0902000011', 'FEMALE', NOW())
ON CONFLICT (national_id) DO UPDATE SET
    full_name = EXCLUDED.full_name,
    date_of_birth = EXCLUDED.date_of_birth,
    phone_number = EXCLUDED.phone_number,
    gender = EXCLUDED.gender;

-- BCrypt hash of 123456
INSERT INTO app_users (username, password_hash, person_id, role, active, created_at, updated_at)
VALUES (
    'manager',
    '$2y$10$e/g4X5id4Ps3qqKOhNR7D.zuhAcXgqaWTOdBTYBtcdR48Sh8PgoYW',
    NULL, 'MANAGER', TRUE, NOW(), NOW()
)
ON CONFLICT (username) DO UPDATE SET
    password_hash = EXCLUDED.password_hash,
    person_id = NULL,
    role = EXCLUDED.role,
    active = EXCLUDED.active;

INSERT INTO app_users (username, password_hash, person_id, role, active, created_at, updated_at)
SELECT v.username,
       '$2y$10$e/g4X5id4Ps3qqKOhNR7D.zuhAcXgqaWTOdBTYBtcdR48Sh8PgoYW',
       p.id, 'RESIDENT', TRUE, NOW(), NOW()
FROM (VALUES
    ('resident01', '099000000001'),
    ('resident02', '099000000003'),
    ('resident03', '099000000004'),
    ('resident04', '099000000005'),
    ('resident05', '099000000006'),
    ('resident06', '099000000007'),
    ('resident07', '099000000008'),
    ('resident08', '099000000009'),
    ('resident09', '099000000010')
) AS v(username, national_id)
JOIN people p ON p.national_id = v.national_id
WHERE TRUE
ON CONFLICT (username) DO UPDATE SET
    password_hash = EXCLUDED.password_hash,
    person_id = EXCLUDED.person_id,
    role = EXCLUDED.role,
    active = EXCLUDED.active;

-- Current residents. V2-D101 is intentionally empty but has an owner.
INSERT INTO residencies (
    person_id, apartment_id, relationship_with_head, is_household_head,
    residence_status, valid_from, valid_to, created_at
)
SELECT p.id, a.id, v.relationship, v.is_head, v.status, DATE '2026-01-01', NULL, NOW()
FROM (VALUES
    ('099000000001', 'V2-A101', 'Chủ hộ', TRUE,  'PERMANENT'),
    ('099000000011', 'V2-A101', 'Vợ',     FALSE, 'PERMANENT'),
    ('099000000003', 'V2-A102', 'Chủ hộ', TRUE,  'PERMANENT'),
    ('099000000004', 'V2-A201', 'Chủ hộ', TRUE,  'TEMPORARY'),
    ('099000000005', 'V2-A202', 'Chủ hộ', TRUE,  'PERMANENT'),
    ('099000000006', 'V2-B101', 'Chủ hộ', TRUE,  'PERMANENT'),
    ('099000000007', 'V2-B102', 'Chủ hộ', TRUE,  'ABSENT'),
    ('099000000008', 'V2-C301', 'Chủ hộ', TRUE,  'PERMANENT'),
    ('099000000009', 'V2-C302', 'Chủ hộ', TRUE,  'PERMANENT')
) AS v(national_id, room_number, relationship, is_head, status)
JOIN people p ON p.national_id = v.national_id
JOIN apartments a ON a.room_number = v.room_number
WHERE NOT EXISTS (
    SELECT 1 FROM residencies r
    WHERE r.person_id = p.id AND r.apartment_id = a.id AND r.valid_to IS NULL
);

-- Current owners. V2-E101 intentionally has no owner and must not receive an invoice.
INSERT INTO apartment_ownerships (person_id, apartment_id, valid_from, valid_to, created_at)
SELECT p.id, a.id, DATE '2026-01-01', NULL, NOW()
FROM (VALUES
    ('099000000001', 'V2-A101'),
    ('099000000003', 'V2-A102'),
    ('099000000004', 'V2-A201'),
    ('099000000005', 'V2-A202'),
    ('099000000006', 'V2-B101'),
    ('099000000007', 'V2-B102'),
    ('099000000008', 'V2-C301'),
    ('099000000009', 'V2-C302'),
    ('099000000010', 'V2-D101')
) AS v(national_id, room_number)
JOIN people p ON p.national_id = v.national_id
JOIN apartments a ON a.room_number = v.room_number
WHERE NOT EXISTS (
    SELECT 1 FROM apartment_ownerships o
    WHERE o.person_id = p.id AND o.apartment_id = a.id AND o.valid_to IS NULL
);

-- Active vehicles on 2027-01-01:
-- A101: 2 motorcycles + 1 car; A102: 1 motorcycle; D101 (empty, owned): 1 car.
-- B101's motorcycle registration ends before January and should not be charged.
INSERT INTO registered_vehicles (
    apartment_id, vehicle_type, plate_number, valid_from, valid_to, created_at
)
SELECT a.id, v.vehicle_type, v.plate_number, v.valid_from, v.valid_to, NOW()
FROM (VALUES
    ('V2-A101', 'MOTORCYCLE', '29A-11111', DATE '2026-06-01', NULL::DATE),
    ('V2-A101', 'MOTORCYCLE', '29A-11112', DATE '2026-08-01', NULL::DATE),
    ('V2-A101', 'CAR',        '30A-22222', DATE '2026-07-01', NULL::DATE),
    ('V2-A102', 'MOTORCYCLE', '29B-33333', DATE '2026-09-01', NULL::DATE),
    ('V2-D101', 'CAR',        '30C-44444', DATE '2026-10-01', NULL::DATE),
    ('V2-B101', 'MOTORCYCLE', '29D-55555', DATE '2026-01-01', DATE '2026-12-31')
) AS v(room_number, vehicle_type, plate_number, valid_from, valid_to)
JOIN apartments a ON a.room_number = v.room_number
WHERE NOT EXISTS (
    SELECT 1 FROM registered_vehicles rv
    WHERE UPPER(rv.plate_number) = UPPER(v.plate_number) AND rv.valid_to IS NULL
);

-- Utility charges are per apartment and billing period.
-- Apartments without a row (for example V2-A201) get zero utility lines on the invoice.
INSERT INTO utility_charges (
    apartment_id, billing_year, billing_month,
    electricity_amount, water_amount, internet_amount,
    provider_reference, recorded_by_user_id, updated_at
)
SELECT a.id, 2027, 1, v.electricity, v.water, v.internet, v.reference, u.id, NOW()
FROM (VALUES
    ('V2-A101', 860000.00::NUMERIC, 240000.00::NUMERIC, 250000.00::NUMERIC, 'BILL-2027-01-A101'),
    ('V2-A102', 775000.00::NUMERIC, 180000.00::NUMERIC, 250000.00::NUMERIC, 'BILL-2027-01-A102'),
    ('V2-A202', 910000.00::NUMERIC, 210000.00::NUMERIC, 250000.00::NUMERIC, 'BILL-2027-01-A202'),
    ('V2-B101', 640000.00::NUMERIC, 160000.00::NUMERIC, 250000.00::NUMERIC, 'BILL-2027-01-B101'),
    ('V2-D101', 0.00::NUMERIC,      0.00::NUMERIC,      0.00::NUMERIC,      'NO-USE-2027-01')
) AS v(room_number, electricity, water, internet, reference)
JOIN apartments a ON a.room_number = v.room_number
CROSS JOIN (SELECT id FROM app_users WHERE username = 'manager') u
WHERE TRUE
ON CONFLICT (apartment_id, billing_year, billing_month) DO UPDATE SET
    electricity_amount = EXCLUDED.electricity_amount,
    water_amount = EXCLUDED.water_amount,
    internet_amount = EXCLUDED.internet_amount,
    provider_reference = EXCLUDED.provider_reference,
    recorded_by_user_id = EXCLUDED.recorded_by_user_id,
    updated_at = EXCLUDED.updated_at;

INSERT INTO campaigns (name, description, start_date, end_date, suggested_amount, status)
SELECT
    'Quỹ sửa chữa thang máy V2',
    'Đợt đóng góp tự nguyện mẫu cho cư dân.',
    DATE '2026-12-01',
    DATE '2027-01-31',
    300000.00,
    'OPEN'
WHERE NOT EXISTS (
    SELECT 1 FROM campaigns WHERE name = 'Quỹ sửa chữa thang máy V2'
);

INSERT INTO contributions (campaign_id, apartment_id, amount, status, created_at)
SELECT c.id, a.id, 300000.00, 'PENDING', NOW()
FROM campaigns c
JOIN apartments a ON a.room_number = 'V2-A101'
WHERE c.name = 'Quỹ sửa chữa thang máy V2'
  AND NOT EXISTS (
      SELECT 1 FROM contributions x
      WHERE x.campaign_id = c.id AND x.apartment_id = a.id
  );

INSERT INTO expenses (category, description, amount, expense_date, recorded_by_user_id, created_at)
SELECT 'Bảo trì thang máy', 'Dữ liệu chi mẫu cho tháng 01/2027',
       1250000.00, DATE '2027-01-05', u.id, NOW()
FROM app_users u
WHERE u.username = 'manager'
  AND NOT EXISTS (
      SELECT 1 FROM expenses e
      WHERE e.category = 'Bảo trì thang máy'
        AND e.description = 'Dữ liệu chi mẫu cho tháng 01/2027'
        AND e.expense_date = DATE '2027-01-05'
  );

COMMIT;

-- After this script, log in as manager / 123456 and POST:
--   /api/invoices/generate
--   {"billingYear": 2027, "billingMonth": 1}
-- Expected: 9 invoices (all owned apartments, including empty V2-D101; excluding ownerless V2-E101).
