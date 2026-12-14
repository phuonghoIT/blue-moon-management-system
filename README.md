# Blue Moon Management System

Hệ thống quản lý chung cư Blue Moon, gồm REST API quản lý căn hộ, cư dân, biểu phí, hóa đơn, thanh toán, quỹ đóng góp và báo cáo; frontend cung cấp giao diện theo vai trò **MANAGER** và **RESIDENT**.

## Công nghệ

- **Backend:** Java 17, Spring Boot, Spring Security, Spring Data JPA, PostgreSQL, JWT.
- **Frontend:** React 19, Vite, Axios.
- **Xuất báo cáo:** PDF và Excel (XLSX).

## Chức năng chính

- Quản lý căn hộ, cư dân/cư trú và lịch sử sở hữu căn hộ.
- Cấu hình biểu phí, đăng ký phương tiện, ghi nhận phí điện/nước/internet và lập hóa đơn định kỳ.
- Quản lý chiến dịch, khoản đóng góp và ghi nhận thanh toán.
- Tra cứu công nợ, hóa đơn, lịch sử thanh toán và biên lai PDF.
- Ghi nhận khoản chi, xem và xuất báo cáo thu-chi dạng PDF.
- Xuất danh sách nhân khẩu PDF/XLSX từ tab **Nhân khẩu** (manager).
- Đăng nhập JWT; manager tạo tài khoản, người dùng đổi mật khẩu.

`MANAGER` thực hiện các nghiệp vụ quản trị và thu chi. `RESIDENT` xem dữ liệu gắn với nơi cư trú hoặc quyền sở hữu hiện hành của mình, cùng các màn hình tự phục vụ được cấp quyền.

## Yêu cầu

- JDK 17 trở lên.
- Node.js và npm.
- Docker Desktop hoặc PostgreSQL tương thích với cấu hình local.

## Chạy môi trường local

### 1. Khởi động PostgreSQL

Từ thư mục gốc:

```bash
cp .env.example .env
```

Tạo secret JWT riêng cho local:

```bash
openssl rand -base64 32
```

Đặt kết quả vào `BLUEMOON_JWT_SECRET` trong `.env`, sau đó chạy:

```bash
docker compose up -d
```

Trước lần chạy đầu tiên, chỉnh `BLUEMOON_DB_PASSWORD` trong `.env` nếu cần. Compose và Spring Boot cùng đọc cấu hình từ file này. `.env` đã được Git ignore; không commit hoặc chia sẻ file này.

### 2. Khởi động backend

Từ thư mục gốc:

```bash
./mvnw -f backend/pom.xml spring-boot:run
```

Backend chạy tại `http://localhost:8081`. Để chạy test:

```bash
./mvnw -f backend/pom.xml test
```

API xuất PDF báo cáo tài chính:

```text
GET /api/reports/financial/export.pdf?fromDate=YYYY-MM-DD&toDate=YYYY-MM-DD
```

Endpoint yêu cầu quyền `MANAGER`; giao diện có nút **Xuất báo cáo PDF** trong trang Báo cáo tài chính.

### 3. Khởi động frontend

Mở terminal khác:

```bash
cd frontend
npm install
npm run dev
```

Mở URL Vite hiển thị trong terminal (thường là `http://localhost:5173`). Cấu hình Vite chuyển tiếp các request `/api` đến backend trên cổng `8081`.

Các lệnh frontend khác:

```bash
npm run build
npm run lint
```

## Tài khoản và xác thực

- API đăng nhập: `POST /api/auth/login`.
- Các API khác yêu cầu JWT trong header `Authorization: Bearer <access-token>`.
- Tài khoản cư dân được manager tạo và liên kết với hồ sơ cư dân.
- Không có tài khoản manager mặc định được khai báo trong README. Tài khoản `MANAGER` đầu tiên cần được provision qua quy trình quản trị database đáng tin cậy.
- Các cấu hình nhạy cảm dùng tiền tố `BLUEMOON_` (ví dụ `BLUEMOON_DB_PASSWORD`, `BLUEMOON_JWT_SECRET`). Không dùng secret hoặc credentials local trong môi trường production.

## Tài liệu

- [Tổng quan backend và REST API](docs/BACKEND.md)
- [Database schema](docs/DATABASE_SCHEMA.md)
- [Ma trận phân quyền](docs/AUTHORIZATION_MATRIX.md)
- [Hướng dẫn JWT và bảo mật](docs/SECURITY_JWT_GUIDE.md)
- [User stories](docs/UserStories.md)
- [Product backlog](docs/ProductBacklog.md)

## Cấu trúc repository

```text
backend/       Spring Boot REST API
frontend/      React/Vite application
docs/          Tài liệu nghiệp vụ, API, database và bảo mật
docker-compose.yml
```

> Cấu hình trong repository hướng đến chạy local. Trước khi triển khai thật, cần cấu hình secret, database credentials, CORS và migration phù hợp với môi trường.
