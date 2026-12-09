-- =====================================================================
-- Migration PBI-01: đưa bảng apartments từ schema cũ về schema v1
-- (xem docs/DATABASE_SCHEMA.md, mục `apartments` và lộ trình migration bước 6)
--
-- Khi nào cần chạy: database đã được tạo từ code cũ, bảng `apartments` còn cột
-- `area` (double precision) và chưa có `area_m2`. Khi đó Hibernate (ddl-auto=update)
-- không thêm được cột `area_m2 NOT NULL` vì bảng đã có dữ liệu, và API căn hộ lỗi 500.
-- Database tạo mới hoàn toàn từ code hiện tại thì KHÔNG cần chạy script này.
--
-- Cách chạy (nên backup trước, ví dụ: pg_dump -U <user> bluemoon_db > backup.sql):
--   psql -h localhost -U <user> -d bluemoon_db -f docs/migrations/pbi01_apartments_area_m2.sql
--
-- Script chạy trong một transaction: nếu dữ liệu không hợp lệ (diện tích <= 0,
-- loại phòng không xác định...) thì báo lỗi và rollback, không thay đổi gì.
-- Chạy lại nhiều lần vẫn an toàn.
-- =====================================================================

BEGIN;

-- 1. Diện tích: area (double) -> area_m2 NUMERIC(10,2)
ALTER TABLE apartments ADD COLUMN IF NOT EXISTS area_m2 NUMERIC(10, 2);

DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM information_schema.columns
               WHERE table_schema = current_schema()
                 AND table_name = 'apartments' AND column_name = 'area') THEN
        UPDATE apartments SET area_m2 = ROUND(area::numeric, 2) WHERE area_m2 IS NULL;
        -- Cột cũ NOT NULL không có default: phải bỏ, nếu không mọi INSERT mới đều lỗi
        ALTER TABLE apartments DROP COLUMN area;
    END IF;
END $$;

ALTER TABLE apartments ALTER COLUMN area_m2 SET NOT NULL;
ALTER TABLE apartments DROP CONSTRAINT IF EXISTS chk_apartments_area_m2_positive;
ALTER TABLE apartments ADD CONSTRAINT chk_apartments_area_m2_positive CHECK (area_m2 > 0);

-- 2. Loại phòng: giá trị cũ STANDARD và NULL -> RESIDENTIAL (mặc định của schema v1)
UPDATE apartments SET room_type = 'RESIDENTIAL'
WHERE room_type IS NULL OR room_type = 'STANDARD';

DO $$
DECLARE
    invalid_rooms TEXT;
BEGIN
    SELECT string_agg(room_number || '=' || room_type, ', ') INTO invalid_rooms
    FROM apartments
    WHERE room_type NOT IN ('KIOT', 'PODIUM', 'RESIDENTIAL', 'PENTHOUSE');
    IF invalid_rooms IS NOT NULL THEN
        RAISE EXCEPTION 'Loại phòng không hợp lệ, cần sửa tay trước khi chạy lại: %', invalid_rooms;
    END IF;
END $$;

-- 3. Thời điểm tạo: bắt buộc có giá trị
UPDATE apartments SET created_at = now() WHERE created_at IS NULL;
ALTER TABLE apartments ALTER COLUMN created_at SET NOT NULL;

-- 4. Cột `status` cũ (nếu có) không còn được dùng: trạng thái giờ suy ra từ `residencies`.
--    Giữ lại để đối chiếu; xóa bằng lệnh dưới đây sau khi đã đối chiếu xong dữ liệu cư trú.
--    ALTER TABLE apartments DROP COLUMN IF EXISTS status;

COMMIT;
