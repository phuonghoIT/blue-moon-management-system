# Ma trận phân quyền hiện tại

_Cập nhật theo source code ngày 2026-12-12._

Tài liệu này mô tả quyền đang được enforce trong backend, không phải ma trận mục tiêu cho các chức năng chưa triển khai.

## Quy ước xác thực

- Vai trò: `MANAGER` (quản trị) và `RESIDENT` (người dân).
- `POST /api/auth/login` là endpoint công khai.
- Các request `OPTIONS` được phép đi qua để xử lý CORS preflight.
- Mọi request khác cần Bearer JWT hợp lệ. Không có token hoặc token không hợp lệ trả `401 Unauthorized`.
- Người dùng đã xác thực nhưng không đúng role nhận `403 Forbidden`.
- JWT filter kiểm tra account vẫn active và role trong token còn khớp role hiện tại trong database.
- Đổi mật khẩu yêu cầu xác thực; tạo account chỉ dành cho `MANAGER`.

## Ma trận theo chức năng

| Chức năng/API | MANAGER | RESIDENT |
|---|---:|---:|
| `POST /api/auth/login` | Có | Có |
| `POST /api/auth/accounts` | Có | Không |
| `POST /api/auth/change-password` | Có | Có |
| Đọc danh sách/chi tiết căn hộ | Có | Không |
| Tạo/sửa/xóa căn hộ | Có | Không |
| Đọc danh sách/chi tiết cư dân | Có | Không |
| Tạo/cập nhật/xóa cư trú | Có | Không |
| `GET /api/residents/me` | Không áp dụng | Có |
| Đọc danh sách/chi tiết campaign | Có | Có |
| Tạo campaign/đổi trạng thái | Có | Không |
| Đọc và quản lý contributions tổng quát | Có | Không |
| `GET /api/contributions/mine` | Không áp dụng | Có |
| Đọc fee config hiện hành/lịch sử | Có | Có |
| Tạo fee config | Có | Không |
| Quản lý phương tiện và khoản tiện ích | Có | Không |
| Lập và tra cứu hóa đơn toàn hệ thống | Có | Không |
| Tra cứu hóa đơn của nơi cư trú/căn hộ sở hữu hiện hành | Không áp dụng | Có |
| Ghi nhận/tra cứu thanh toán và xuất biên lai toàn hệ thống | Có | Không |
| Tra cứu thanh toán/biên lai của hộ mình | Không áp dụng | Có |
| Lọc hóa đơn theo kỳ, căn hộ, trạng thái/còn nợ | Có | Chỉ dữ liệu hộ mình |
| Ghi nhận khoản chi, xem báo cáo thu chi, xuất danh sách nhân khẩu PDF | Có | Không |

## Quy tắc dữ liệu của cư dân

Tài khoản `RESIDENT` phải được liên kết với một hồ sơ `People` khi account được tạo. Endpoint `/api/residents/me` chỉ trả các residency hiện hành của hồ sơ đó. Endpoint `/api/contributions/mine` chỉ trả contributions thuộc các căn hộ trong residency hiện hành; tra cứu invoice/payment còn bao gồm căn hộ người dùng sở hữu hiệu lực. Các endpoint self-service không nhận `personId` hoặc `apartmentId` từ client để chọn dữ liệu người khác.

Các endpoint đọc danh sách/chi tiết cư dân, căn hộ hoặc contributions tổng quát không cho role `RESIDENT` truy cập.

## Chi tiết cần lưu ý

- `GET /api/campaigns` và `GET /api/campaigns/{id}` không có giới hạn role riêng; chúng yêu cầu đăng nhập và cho cả hai role truy cập.
- Các endpoint đọc fee config cũng cho cả hai role đã xác thực truy cập. `POST /api/fee-configs` chỉ cho `MANAGER`.
- Các endpoint lập hóa đơn, thu tiền, truy vấn toàn hệ thống, ghi nhận khoản chi và báo cáo chỉ dành cho `MANAGER`.
- API đăng ký phương tiện và ghi/cập nhật phí tiện ích (`/api/vehicles`, `/api/utility-charges`) chỉ dành cho `MANAGER`.
- `RESIDENT` chỉ dùng các endpoint `/mine` để tra cứu hóa đơn, thanh toán và biên lai thuộc nơi cư trú hoặc căn hộ sở hữu hiệu lực; danh sách/export nhân khẩu và báo cáo thu chi không mở cho cư dân.
- Tạo account role `RESIDENT` bắt buộc có `personId`; account `MANAGER` có thể không gắn hồ sơ người.
- Account `MANAGER` đầu tiên cần được provision ngoài public API theo quy trình quản trị an toàn.
- Trước khi chạy source với enum hai role trên database cũ, chạy `backend/src/main/resources/db/manual/20261212_migrate_to_two_roles.sql`; script chuyển role `ACCOUNTANT` và `CASHIER` thành `MANAGER`.
- Token access chưa bị thu hồi tức thì sau khi đổi mật khẩu; token đã phát hành còn hiệu lực đến thời điểm hết hạn nếu account vẫn active và role không đổi.

## Nguồn kiểm chứng trong code

- `backend/src/main/java/com/example/demo/config/SecurityConfig.java`
- `backend/src/main/java/com/example/demo/controller/AuthController.java`
- `backend/src/main/java/com/example/demo/controller/ApartmentController.java`
- `backend/src/main/java/com/example/demo/controller/ResidentController.java`
- `backend/src/main/java/com/example/demo/controller/FeeConfigController.java`
- `backend/src/main/java/com/example/demo/controller/CampaignController.java`
- `backend/src/main/java/com/example/demo/controller/ContributionController.java`
- `backend/src/main/java/com/example/demo/controller/InvoiceController.java`
- `backend/src/main/java/com/example/demo/controller/PaymentController.java`
- `backend/src/main/java/com/example/demo/controller/ExpenseController.java`
- `backend/src/main/java/com/example/demo/controller/ReportController.java`
- `backend/src/main/java/com/example/demo/security/JwtAuthenticationFilter.java`
