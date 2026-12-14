# Blue Moon Management System

Hệ thống quản lý chung cư Blue Moon gồm REST API Spring Boot và ứng dụng web React. Hệ thống hỗ trợ hai vai trò `MANAGER` và `RESIDENT`.

## Chức năng

- Quản lý căn hộ, hồ sơ cư dân, tình trạng cư trú và lịch sử sở hữu căn hộ.
- Quản lý biểu phí, đăng ký/ngừng đăng ký phương tiện và ghi nhận tiền điện, nước, internet.
- Lập hóa đơn định kỳ, xử lý phí phát sinh/điều chỉnh, ghi nhận thanh toán và phát hành biên lai PDF.
- Quản lý chiến dịch đóng góp, các khoản thu, khoản chi và báo cáo tài chính.
- Xuất danh sách nhân khẩu đang cư trú thành PDF hoặc Excel (`.xlsx`).
- Xác thực JWT và phân quyền theo vai trò; các thao tác nghiệp vụ quan trọng được ghi Audit Log.

`MANAGER` thực hiện các chức năng quản trị. `RESIDENT` xem thông tin thuộc phạm vi cư trú hoặc sở hữu hiện hành được cấp quyền.

## Công nghệ và yêu cầu

- Java 17, Maven Wrapper và PostgreSQL 15.
- Node.js và npm tương thích với Vite 8.
- Docker Compose để chạy PostgreSQL (hoặc một PostgreSQL 15 có thể truy cập từ máy local).
- Trình duyệt web hiện đại.

## Chạy local

### 1. Cấu hình môi trường

Từ thư mục gốc repository:

```bash
cp .env.example .env
```

Tạo JWT secret dạng Base64 dài ít nhất 32 byte:

```bash
openssl rand -base64 32
```

Thay giá trị `BLUEMOON_JWT_SECRET` trong `.env` bằng kết quả vừa tạo. Đổi `BLUEMOON_DB_PASSWORD` nếu cần. `.env` chỉ dành cho máy local và không được commit hoặc chia sẻ.

### 2. Khởi động PostgreSQL

```bash
docker compose up -d
```

Compose tạo PostgreSQL 15 với thông tin kết nối lấy từ `.env`.

### 3. Khởi tạo schema và dữ liệu demo

Lần đầu chạy với database trống, khởi động backend một lần để Hibernate tạo các bảng cơ sở, rồi dừng backend. Sau đó áp dụng migration và dữ liệu demo theo đúng thứ tự:

```bash
docker compose exec -T postgres_db sh -c 'psql -U "$POSTGRES_USER" -d "$POSTGRES_DB"' < backend/src/main/resources/db/manual/20261214_v2_billing.sql
docker compose exec -T postgres_db sh -c 'psql -U "$POSTGRES_USER" -d "$POSTGRES_DB"' < backend/src/main/resources/db/manual/20261214_seed_v2_demo.sql
```

Hai script này dành cho môi trường demo/local. Script seed đặt mật khẩu demo là `123456` cho tài khoản `manager` và `resident01` đến `resident09`; không dùng các tài khoản này ở môi trường thật.

### 4. Khởi động backend

Từ thư mục gốc:

```bash
./mvnw -f backend/pom.xml spring-boot:run
```

Backend chạy tại `http://localhost:8081`. Frontend Vite chuyển tiếp các request `/api` đến backend này.

Để chạy bộ kiểm thử backend:

```bash
./mvnw -f backend/pom.xml test
```

### 5. Khởi động frontend

Mở terminal khác:

```bash
cd frontend
npm install
npm run dev
```

Mở URL Vite hiển thị trong terminal, thường là `http://localhost:5173`.

Các lệnh frontend khác:

```bash
npm run build
npm run lint
```

## Xác thực và API

- Đăng nhập: `POST /api/auth/login`.
- Các API cần xác thực sử dụng header `Authorization: Bearer <access-token>`.
- Tài khoản cư dân được liên kết với hồ sơ cư dân. Seed demo tạo sẵn tài khoản manager và resident để thử nghiệm.
- Các API báo cáo và xuất file dành cho manager, gồm:
  - `GET /api/reports/financial?fromDate=YYYY-MM-DD&toDate=YYYY-MM-DD`
  - `GET /api/reports/financial/export.pdf?fromDate=YYYY-MM-DD&toDate=YYYY-MM-DD`
  - `GET /api/reports/residents/export.pdf`
  - `GET /api/reports/residents/export.xlsx`

## Tài liệu

- [Tổng quan backend và REST API](docs/BACKEND.md)
- [Database schema](docs/DATABASE_SCHEMA.md)
- [User stories](docs/UserStories.md)
- [Product backlog](docs/ProductBacklog.md)

## Cấu trúc repository

```text
backend/       Spring Boot REST API và migration/seed SQL
frontend/      React/Vite application
docs/          Tài liệu nghiệp vụ, API, database và bảo mật
docker-compose.yml
```

README mô tả cấu hình chạy local. Trước khi triển khai thật, cần thay tài khoản demo, cấu hình secret và thông tin database an toàn, đồng thời chuẩn bị quy trình migration phù hợp.
