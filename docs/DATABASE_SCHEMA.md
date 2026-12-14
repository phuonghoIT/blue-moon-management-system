# BlueMoon Database Schema v2

## 1. Muc tieu va quy uoc

Tai lieu nay mo ta schema hien tai cho cac nghiep vu BlueMoon v1 va phan mo rong v2 (gui xe, dien, nuoc, internet).

Quy uoc:

- PostgreSQL; khoa chinh `BIGINT` identity, thoi diem `TIMESTAMPTZ`, ngay nghiep vu `DATE`, tien va don gia `NUMERIC(14,2)`.
- Dung `DECIMAL/NUMERIC`, khong dung floating point cho tien, dien tich va don gia.
- Danh tinh con nguoi, noi cu tru va quyen so huu la ba quan he khac nhau.
- Du lieu hoa don va giao dich da ghi nhan khong bi sua lai khi thong tin hoac bieu phi thay doi.

## 2. Cac quyet dinh nghiep vu

1. Mot nguoi co the cu tru tai mot can ho trong mot thoi diem va co the so huu nhieu can ho. Moi can ho chi co mot chu so huu tai mot thoi diem; lich su cac chu so huu truoc van duoc luu.
2. Cu tru duoc luu rieng voi so huu. Chu so huu khong bat buoc dang cu tru trong can ho minh so huu.
3. Trang thai can ho khong luu thanh cot doc lap. He thong suy ra `OCCUPIED` neu co it nhat mot cu tru con hieu luc; nguoc lai la `EMPTY`. Nguoi co trang thai `ABSENT` van dang cu tru; `MOVED_OUT` khong con la cu tru hieu luc.
4. Don gia co khoang hieu luc. Moi dong hoa don chup lai dien tich va don gia tai thoi diem lap hoa don.
5. Mot lan thu co the phan bo vao nhieu hoa don/khoan dong gop; hoa don va khoan dong gop co the duoc thanh toan nhieu lan. Trang thai con no duoc tinh tu cac giao dich da xac nhan.
6. V1 moi tai khoan co mot trong hai vai tro: `MANAGER` hoac `RESIDENT`. `MANAGER` bao gom cac thao tac quan tri, ke toan va thu quy.

## 3. Mo hinh bang

### `apartments`

Thong tin can ho, khong chua trang thai cu tru tinh toan.

| Cot             | Kieu          | Rang buoc / y nghia                  |
| --------------- | ------------- | ------------------------------------ |
| `id`          | BIGINT        | PK                                   |
| `room_number` | VARCHAR(20)   | NOT NULL, UNIQUE                     |
| `floor`       | INTEGER       | NOT NULL                             |
| `area_m2`     | NUMERIC(10,2) | NOT NULL, CHECK > 0                  |
| `room_type`   | VARCHAR(30)   | KIOT, PODIUM, RESIDENTIAL, PENTHOUSE |
| `created_at`  | TIMESTAMPTZ   | NOT NULL                             |

### `people`

Ho so mot ca nhan. Nguoi co the la cu dan, chu so huu hoac ca hai.

| Cot               | Kieu         | Rang buoc / y nghia            |
| ----------------- | ------------ | ------------------------------ |
| `id`            | BIGINT       | PK                             |
| `full_name`     | VARCHAR(100) | NOT NULL                       |
| `national_id`   | VARCHAR(20)  | UNIQUE khi khong NULL          |
| `date_of_birth` | DATE         | NULL                           |
| `phone_number`  | VARCHAR(20)  | NULL                           |
| `gender`        | VARCHAR(10)  | MALE, FEMALE, OTHER; NULL duoc |
| `created_at`    | TIMESTAMPTZ  | NOT NULL                       |

### `residencies`

Lich su cu tru cua mot nguoi tai mot can ho. Tach bang nay khoi `people` de ho tro lich su chuyen den/chuyen di va nguoi khong cu tru tai can ho minh so huu.

| Cot                        | Kieu        | Rang buoc / y nghia                     |
| -------------------------- | ----------- | --------------------------------------- |
| `id`                     | BIGINT      | PK                                      |
| `person_id`              | BIGINT      | FK -> `people.id`, NOT NULL           |
| `apartment_id`           | BIGINT      | FK -> `apartments.id`, NOT NULL       |
| `relationship_with_head` | VARCHAR(50) | NOT NULL                                |
| `is_household_head`      | BOOLEAN     | NOT NULL, mac dinh FALSE                |
| `residence_status`       | VARCHAR(20) | PERMANENT, TEMPORARY, ABSENT, MOVED_OUT |
| `valid_from`             | DATE        | NOT NULL                                |
| `valid_to`               | DATE        | NULL khi dang hieu luc                  |
| `created_at`             | TIMESTAMPTZ | NOT NULL                                |

Nguoi dung co the co nhieu dong cu tru lich su, nhung toi da mot dong dang hieu luc. Moi can ho co toi da mot chu ho dang hieu luc. Hai quy tac nay can duoc bao ve bang partial unique index tren PostgreSQL.

### `apartment_ownerships`

Bang luu lich su so huu. Mot nguoi co the so huu nhieu can; moi can co the co nhieu ban ghi chu so huu qua cac thoi diem, nhung chi toi da mot ban ghi dang hieu luc.

| Cot              | Kieu        | Rang buoc / y nghia               |
| ---------------- | ----------- | --------------------------------- |
| `id`           | BIGINT      | PK                                |
| `person_id`    | BIGINT      | FK -> `people.id`, NOT NULL     |
| `apartment_id` | BIGINT      | FK -> `apartments.id`, NOT NULL |
| `valid_from`   | DATE        | NOT NULL                          |
| `valid_to`     | DATE        | NULL khi dang so huu              |
| `created_at`   | TIMESTAMPTZ | NOT NULL                          |

Moi can ho chi co toi da mot dong so huu dang hieu luc. Bao ve bang partial unique index tren `apartment_id` voi dieu kien `valid_to IS NULL`; khong tao unique constraint tren `person_id`, nen mot nguoi co the so huu nhieu can ho. Khi doi chu, dong hien tai duoc dong bang cach dien `valid_to`, sau do tao dong so huu moi.

### `registered_vehicles`

Luu phuong tien Manager dang ky cho can ho. Phi gui xe tinh theo xe co khoang dang ky bao gom ngay dau ky thu; khong tinh ty le giua thang.

| Cot | Kieu | Rang buoc / y nghia |
|---|---|---|
| `id` | BIGINT | PK |
| `apartment_id` | BIGINT | FK -> `apartments.id`, NOT NULL |
| `vehicle_type` | VARCHAR(20) | `MOTORCYCLE` hoac `CAR` |
| `plate_number` | VARCHAR(20) | NOT NULL |
| `valid_from` | DATE | Ngay bat dau dang ky |
| `valid_to` | DATE NULL | NULL neu dang dang ky |
| `created_at` | TIMESTAMP | NOT NULL |

### `utility_charges`

Luu so tien dien, nuoc va internet do Manager nhap theo thong bao nha cung cap cho tung can ho va ky thu. Neu chua co ban ghi, cac khoan nay duoc lap hoa don voi so tien 0.

| Cot | Kieu | Rang buoc / y nghia |
|---|---|---|
| `id` | BIGINT | PK |
| `apartment_id` | BIGINT | FK -> `apartments.id`, NOT NULL |
| `billing_year`, `billing_month` | INTEGER | Ky thu |
| `electricity_amount`, `water_amount`, `internet_amount` | NUMERIC(14,2) | NOT NULL, mac dinh 0, khong am |
| `provider_reference` | VARCHAR(200) | Ma tham chieu thong bao nha cung cap |
| `recorded_by_user_id` | BIGINT | Tai khoan Manager nhap |
| `updated_at` | TIMESTAMPTZ | Thoi diem cap nhat |

Moi can ho co toi da mot ban ghi utility cho mot ky thu.

### `app_users`

Tai khoan xac thuc; khong luu mat khau goc.

| Cot               | Kieu         | Rang buoc / y nghia                                                  |
| ----------------- | ------------ | -------------------------------------------------------------------- |
| `id`            | BIGINT       | PK                                                                   |
| `username`      | VARCHAR(100) | NOT NULL, UNIQUE                                                     |
| `password_hash` | VARCHAR(255) | NOT NULL, BCrypt hash                                                |
| `person_id`     | BIGINT       | FK -> `people.id`, UNIQUE, NULL cho nhan vien chua co ho so cu dan |
| `role`          | VARCHAR(20)  | MANAGER, RESIDENT                                                    |
| `active`        | BOOLEAN      | NOT NULL, mac dinh TRUE                                              |
| `created_at`    | TIMESTAMPTZ  | NOT NULL                                                             |
| `updated_at`    | TIMESTAMPTZ  | NOT NULL                                                             |

JWT chi chua dinh danh va vai tro can thiet; server van phai kiem tra quyen truy cap tai moi API. Cu dan chi duoc xem du lieu ho gia dinh theo quan he `residencies` dang hieu luc.

### `fee_types` va `fee_rates`

`fee_types` la danh muc khoan thu bat buoc; `fee_rates` luu lich su don gia.

| Bang          | Cot chinh                                                                                                         |
| ------------- | ----------------------------------------------------------------------------------------------------------------- |
| `fee_types` | `id` PK, `code` UNIQUE, `name`, `description`, `active`                                                 |
| `fee_rates` | `id` PK, `fee_type_id` FK, `rate_per_m2 NUMERIC(14,2)`, `effective_from DATE`, `effective_to DATE NULL` |

Khoang hieu luc cua cung mot `fee_type_id` khong duoc chong lan. Khi lap hoa don, chon don gia hieu luc tai ky thu va sao chep gia tri vao dong hoa don.

Trong v2, đơn giá gửi xe lấy theo mức cố định của đề bài (70.000 VNĐ/xe máy/tháng; 1.200.000 VNĐ/ô tô/tháng) tại `InvoiceService`. Đây chưa phải mức phí cấu hình theo thời gian trong `fee_rates`.

### `invoices` va `invoice_lines`

| Bang              | Cot chinh                                                                                                                                          |
| ----------------- | -------------------------------------------------------------------------------------------------------------------------------------------------- |
| `invoices`      | `id` PK, `apartment_id` FK, `billed_to_person_id`, `billed_to_name_snapshot`, `billing_year`, `billing_month`, `adjustment_sequence` (0=hoá đơn chính, >0=điều chỉnh), `adjustment_of_invoice_id`, `created_at`, UNIQUE(`apartment_id`, `billing_year`, `billing_month`, `adjustment_sequence`) |
| `invoice_lines` | `id` PK, `invoice_id` FK, `fee_type_id` FK, `fee_rate_id` FK NULL, `area_snapshot` NULL, `quantity_snapshot`, `unit_label_snapshot`, `description_snapshot`, `source_reference_snapshot`, `unit_price_snapshot`, `amount` |

Tong hoa don la tong `amount` cua cac dong. Cac dong co the tinh theo m², theo xe, hoac la so tien thu ho nhap tu nha cung cap. Cac gia tri snapshot khong cap nhat khi can ho doi dien tich, don gia, phuong tien hay thong bao tien ich thay doi. Trang thai `UNPAID`, `PARTIAL`, `PAID` duoc tinh tu cac phan bo thanh toan da xac nhan, khong can cot trang thai sua tay.

### `campaigns` va `contributions`

| Bang              | Cot chinh                                                                                                                                      |
| ----------------- | ---------------------------------------------------------------------------------------------------------------------------------------------- |
| `campaigns`     | `id` PK, `name`, `description`, `start_date`, `end_date`, `suggested_amount`, `status` (`OPEN`, `CLOSED`, `CANCELLED`)     |
| `contributions` | `id` PK, `campaign_id` FK, `apartment_id` FK, `amount`, `status` (`PENDING`, `PARTIAL`, `PAID`, `CANCELLED`), `created_at` |

`contributions` la khoan dong gop can thu/da cam ket cua mot can ho trong mot dot. Khoan dong gop phat sinh tai luc thu tien co the duoc tao va phan bo trong cung mot transaction.

### `payments` va `payment_allocations`

| Bang                    | Cot chinh                                                                                                                                                                |
| ----------------------- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------ |
| `payments`            | `id` PK, `receipt_number` UNIQUE, `apartment_id` FK, `payment_method`, `total_amount`, `paid_at`, `received_by_user_id` FK -> `app_users.id`, `status` |
| `payment_allocations` | `id` PK, `payment_id` FK, `invoice_id` FK NULL, `contribution_id` FK NULL, `amount`                                                                            |

Moi allocation tham chieu **dung mot** trong `invoice_id` hoac `contribution_id` (CHECK XOR). Tong allocation phai bang `payments.total_amount`; tong tien da phan bo cho mot hoa don/khoan dong gop khong duoc vuot qua so tien phai thu. Cac dieu kien lien quan nhieu dong duoc kiem tra trong transaction service.

### `expenses`

| Cot                     | Kieu / y nghia                    |
| ----------------------- | --------------------------------- |
| `id`                  | BIGINT PK                         |
| `category`            | VARCHAR(100) NOT NULL             |
| `description`         | VARCHAR(500) NULL                 |
| `amount`              | NUMERIC(14,2) NOT NULL, lon hon 0 |
| `expense_date`        | DATE NOT NULL                     |
| `recorded_by_user_id` | FK -> `app_users.id`, NOT NULL  |
| `created_at`          | TIMESTAMPTZ NOT NULL              |

Khoan chi chi duoc tao boi `MANAGER`; tao moi duoc ghi `AuditLog`. Bao cao thu tinh tu cac payment da xac nhan trong khoang ngay, bao cao chi tinh tu `expense_date`; so thuần = tổng thu - tổng chi.

### `audit_logs`

| Cot                            | Kieu / y nghia                                     |
| ------------------------------ | -------------------------------------------------- |
| `id`                         | BIGINT PK                                          |
| `actor_user_id`              | FK -> `app_users.id`; NULL neu thao tac he thong |
| `entity_type`, `entity_id` | Loai va ID doi tuong thay doi                      |
| `action`                     | CREATE, UPDATE, DELETE, PAYMENT_CONFIRM, ...       |
| `old_values`, `new_values` | JSONB; cac truong truoc/sau                        |
| `created_at`                 | TIMESTAMPTZ NOT NULL                               |

Khong ghi mat khau, JWT hoac thong tin bi mat vao audit log. CCCD va du lieu nhay cam khac can duoc han che/che khi ghi log.

## 4. Quan he tong the

```mermaid
erDiagram
    PEOPLE ||--o{ RESIDENCIES : registers
    APARTMENTS ||--o{ RESIDENCIES : houses
    PEOPLE ||--o{ APARTMENT_OWNERSHIPS : owns
    APARTMENTS ||--o{ APARTMENT_OWNERSHIPS : owner_history
    PEOPLE o|--o| APP_USERS : account
    FEE_TYPES ||--o{ FEE_RATES : priced_by
    APARTMENTS ||--o{ INVOICES : billed
    INVOICES ||--|{ INVOICE_LINES : contains
    FEE_TYPES ||--o{ INVOICE_LINES : describes
    FEE_RATES ||--o{ INVOICE_LINES : snapshot_of
    APARTMENTS ||--o{ CONTRIBUTIONS : donates
    CAMPAIGNS ||--o{ CONTRIBUTIONS : receives
    APARTMENTS ||--o{ PAYMENTS : pays
    APP_USERS ||--o{ PAYMENTS : receives
    PAYMENTS ||--|{ PAYMENT_ALLOCATIONS : allocates
    INVOICES o|--o{ PAYMENT_ALLOCATIONS : settles
    CONTRIBUTIONS o|--o{ PAYMENT_ALLOCATIONS : settles
    APP_USERS ||--o{ EXPENSES : records
    APP_USERS ||--o{ AUDIT_LOGS : acts
```

## 5. Rang buoc va transaction

- `apartments.area_m2 > 0`; cac so tien va don gia khong am.
- Moi can ho co toi da mot chu so huu hien tai; mot nguoi co the la chu so huu hien tai cua nhieu can ho.
- `national_id`, `room_number`, `username`, `receipt_number` duy nhat theo quy tac cho phep NULL.
- Khong xoa vat ly hoa don, thanh toan, phan bo, lich su cu tru/so huu sau khi da phat sinh nghiep vu; dung trang thai hoac `valid_to`.
- Lap hoa don, tao dong hoa don va snapshot don gia/dien tich trong mot transaction.
- Xac nhan thanh toan, tao receipt, tao allocations va cap nhat audit log trong mot transaction.
- Khi thu tiền, dùng PostgreSQL transaction-scoped advisory lock theo căn hộ; khóa dựa trên hash `bigint` của namespace và apartment ID để tránh hai request đồng thời cùng tính công nợ cũ.
- Moi allocation phai thuoc cung can ho voi payment; can kiem tra o service va database neu co the.
- Thay doi thong tin cu tru/so huu phai giu lich su thoi gian va tao audit log cho cac truong nhay cam.

## 6. Lo trinh migration

1. Tao `people` va `residencies`; chuyen du lieu tu bang `residents` hien tai. Moi resident cu tro thanh mot person; neu co `apartment_id`, tao residency tuong ung. Giu `MOVED_OUT` lam residency da ket thuc.
2. Tao `apartment_ownerships`; khong tu dong suy dien chu so huu tu `is_household_head` hoac `relationship_with_head`. Chi import ownership khi co nguon du lieu xac thuc.
3. Them `app_users`, BCrypt, JWT va phan quyen; khong de endpoint quan tri mo truoc khi authorization co hieu luc.
4. Them `fee_types`, `fee_rates`, `invoices`, `invoice_lines` va luong lap bang ke.
5. Them `campaigns`, `contributions`, `payments`, `payment_allocations`, receipt va audit trail.
6. Chuyen `Apartment.status` hien tai thanh gia tri suy ra trong response; sau khi doi chieu du lieu, bo cot status va logic ghi truc tiep.

Migration can co backup, kiem tra du lieu orphan/duplicate truoc khi them UNIQUE/NOT NULL va chay tren database test truoc production.
