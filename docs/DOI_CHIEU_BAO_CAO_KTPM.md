# Đối chiếu Báo cáo KTPM với source dự án

**Ngày đối chiếu:** 14/12/2026  
**Tài liệu được rà soát:** `Báo cáo KTPM.pdf` và bản Markdown cùng tên.  
**Nguồn đối chiếu:** `BACKEND.md`, `AUTHORIZATION_MATRIX.md`, `DATABASE_SCHEMA.md`, source backend và frontend hiện tại.

> PDF có 86 trang và các sơ đồ đã được xem trực quan. Trong thư mục hiện có `Đặc tả project.docx` là tài liệu yêu cầu/bài tập nền; báo cáo mới được đối chiếu ở đây là `Báo cáo KTPM.pdf`.
>
> Các nội dung yêu cầu chưa được triển khai hoặc chưa có kết quả kiểm thử được ghi riêng, không mặc định xem chúng là lỗi mô tả của báo cáo.

## 1. Sai lệch nghiệp vụ và API cần sửa

| Mức độ | Vị trí trong báo cáo | Báo cáo đang mô tả | Source hiện tại / nội dung cần chỉnh |
|---|---|---|---|
| Cao | Ch. 1.3(a), Ch. 2.4.6–2.4.10; sơ đồ use case cấu hình phí, lập hóa đơn, thu tiền | Phân quyền có `ACCOUNTANT`, `CASHIER` bên cạnh `MANAGER`, `RESIDENT`. | Backend chỉ khai báo hai role `MANAGER` và `RESIDENT`. Manager thực hiện các nghiệp vụ cấu hình phí, lập hóa đơn, đóng góp tổng quát, thu tiền, khoản chi và báo cáo. Không có API role `ACCOUNTANT`/`CASHIER`; nếu bốn role là yêu cầu bắt buộc thì đây là khoảng cách triển khai cần nêu rõ. |
| Cao | Ch. 1.3(a), UC001; sơ đồ đăng nhập | Đăng nhập có kiểm tra mật khẩu tối thiểu 8 ký tự. | `UserService.login` chỉ yêu cầu username/password không rỗng và kiểm tra BCrypt. Độ dài tối thiểu 8 ký tự thuộc tạo tài khoản/đổi mật khẩu, không phải đăng nhập. |
| Cao | Ch. 1.3(b), UC001, UC005 | CCCD trùng luôn gây 409; đặt `isHouseholdHead=true` luôn gây 409. | Cư dân có CCCD hiện hữu nhưng không còn residency hiệu lực có thể dùng lại hồ sơ `People`. Lỗi chủ hộ chỉ xảy ra khi căn hộ đã có chủ hộ đang cư trú hiệu lực. |
| Cao | Ch. 1.3(c2), UC007, bảng API | `GET /api/campaigns/{id}` được mô tả là chỉ dành cho Manager hoặc có tác dụng cập nhật trạng thái. | Đây là API đọc chi tiết, cho `MANAGER` và `RESIDENT`; không cập nhật trạng thái. Đổi trạng thái là `PATCH /api/campaigns/{id}/status`, chỉ Manager. |
| Cao | UC005 – phần tác nhân Resident | Use case “Quản lý cư dân và tình trạng cư trú” có phần Resident mô tả xem chi tiết/xuất PDF biên lai và dùng `PaymentResponseDTO`. | Đây là nội dung biên lai bị chép nhầm. Cư dân dùng `GET /api/residents/me` để xem residency hiện tại. |
| Cao | UC014, API báo cáo | Financial response được ghi là có `totalExpense`, `transactionCount`; hậu điều kiện nói trả dữ liệu biên lai hoặc PDF chứng từ. | `FinancialReportResponseDTO` dùng `totalExpenses`, `receiptCount`, cùng `fromDate`, `toDate`, `totalIncome`, `netAmount`, `expenseCount`. API JSON là `GET /api/reports/financial`; PDF mới là `GET /api/reports/financial/export.pdf?fromDate=&toDate=` và chỉ tổng hợp thu, chi, thuần, số lượng giao dịch/khoản chi — không phải biên lai hay bảng chi tiết khoản chi. |
| Cao | UC008, UC010; sơ đồ sequence thu tiền | Chiến dịch sai trạng thái/ngày trả 400; advisory lock dùng `pg_advisory_xact_lock(hashtext('payments'), apartmentId)`. | Payment service trả 409 khi chiến dịch không nhận đóng góp. Lock đã được sửa: dùng advisory lock một khóa `bigint` được tạo bằng `hashtextextended` từ namespace và ID căn hộ. Câu SQL hai tham số trong báo cáo là dạng từng gây lỗi 500 `function pg_advisory_xact_lock(integer, bigint) does not exist`. |
| Trung bình | UC011, sơ đồ xuất biên lai | Có chỗ ghi tên file `Receipt-{receiptNumber}.pdf`. | Controller hiện trả tên `bien-lai-{id}.pdf`; một số phần khác trong chính báo cáo đã ghi đúng tên này. Nên thống nhất. |
| Trung bình | UC012 và bảng API thanh toán | Lịch sử payment trả `allocations[]` trong từng phần tử. | API danh sách `/api/payments` và `/api/payments/mine` trả response tóm tắt với allocations rỗng; allocations được trả ở API chi tiết `/api/payments/{id}` và `/api/payments/mine/{id}`. |
| Trung bình | UC013 / phần mô tả cư trú | Có thể diễn giải rằng cư dân tra cứu được lịch sử lưu trú đầy đủ. | Residency history được lưu trong bảng `residencies`, nhưng chưa có API liệt kê lịch sử theo người/căn hộ; `/api/residents` và `/api/residents/me` chỉ trả dữ liệu hiện hành. `/api/residents/{id}` trả một bản ghi theo ID và DTO không có `validFrom`/`validTo`. |
| Trung bình | Ch. 3.1, sơ đồ component/sequence | Gọi các module `invoiceApi.js` và `paymentApi.js`. | Hai file này không có trong frontend hiện tại. API hóa đơn/thanh toán được gom trong `frontend/src/api/historyApi.js`. |

## 2. Sai lệch bảng API, giao diện và sơ đồ

1. **Bảng REST API cuối báo cáo (Ch. 4.3.2) chưa đầy đủ:**
   - Thiếu toàn bộ nhóm `/api/ownerships` (xem lịch sử, tạo, chuyển chủ, đóng ownership).
   - Thiếu `GET /api/reports/financial/export.pdf?fromDate=&toDate=`.
   - Thiếu `GET /api/reports/residents/export.xlsx`.
   - Dòng `GET /api/reports/financial` cần ghi rõ `fromDate` và `toDate` là tham số bắt buộc.

2. **Vị trí nút xuất nhân khẩu đã thay đổi:** UC015 và sơ đồ báo cáo mô tả nút PDF ở trang Báo cáo tài chính. Hiện nút xuất PDF/Excel nằm trên trang **Nhân khẩu** và chỉ Manager thấy. Trang **Báo cáo tài chính** có nút xuất PDF báo cáo thu-chi.

3. **Điều hướng cư dân đã có mục Biểu phí:** phần GUI mô tả menu Resident chỉ có Nhân khẩu, Lịch sử nộp phí, Quỹ đóng góp và Tài khoản. Menu hiện còn có **Biểu phí** để cư dân xem đơn giá và lịch sử.

4. **Sơ đồ use case tổng quan có “Xem nhật ký quản trị”:** source có entity/repository `AuditLog`, nhưng không có API/controller cho người dùng tra cứu toàn bộ audit logs; không nên mô tả đây là tính năng đang dùng được.

5. **Sơ đồ trình tự báo cáo (3.2.8) còn luồng cũ:** mô tả FinancePage gọi xuất nhân khẩu PDF/XLSX. Cần chuyển nhánh export cư dân sang ResidentPage và bổ sung nhánh financial PDF.

6. **Sơ đồ phân quyền/phí:** các actor Accountant/Cashier không khớp role hiện hành. Các sơ đồ nên thống nhất về Manager/Resident hoặc ghi rõ đây là vai trò mục tiêu chưa triển khai.

7. **Sơ đồ kiến trúc và bảng đếm lớp (Ch. 4.1) đã cũ:** báo cáo ghi 10 controller, 13 service, 14 repository, 33 DTO. Source hiện có 11 controller, 16 service, 15 repository, 35 DTO. Con số 15 entity và 10 enum hiện khớp. Danh sách service còn thiếu `ApartmentOwnershipService`, `ResidentExportXlsxService`, `FinancialReportPdfService`; controller thiếu `ApartmentOwnershipController`.

8. **Sơ đồ/database audit:** bảng `audit_logs` chỉ nêu CREATE/UPDATE/DELETE như thể là toàn bộ action, trong khi code còn ghi `PAYMENT_CONFIRM`. Nên ghi đây là ví dụ hoặc bổ sung action thực tế.

9. **Sơ đồ payment/ownership:** sơ đồ payment cần phân biệt người dân là người nộp tiền với Manager là người được phép gọi API ghi nhận. Sơ đồ ownership cần liên kết các thao tác trên với API `/api/ownerships` đã có.

## 3. Yêu cầu nền chưa được chứng minh là đã đáp ứng

Các điểm dưới đây là yêu cầu trong tài liệu nền, không thể kết luận đã đạt chỉ từ việc có endpoint hoặc giao diện:

- **NFR hiệu năng:** mục tiêu tìm kiếm/lập bảng kê dưới 3 giây với 10.000 bản ghi chưa có kết quả benchmark được mô tả trong báo cáo. Backend docs cũng ghi chưa kiểm thử hiệu năng với bộ dữ liệu đại diện.
- **NFR usability:** mục tiêu thu tiền tối đa 4 thao tác nhấp cần kiểm thử thủ công và ghi lại kết quả; hiện chưa có minh chứng trong Chương 6.
- **NFR Audit Trail:** code đang ghi audit cho cư trú, ownership, phí, batch hóa đơn, payment và khoản chi; chưa thấy audit cho CRUD căn hộ, campaign/contribution và tài khoản. Cần xác định phạm vi yêu cầu “dữ liệu nhạy cảm” rồi ghi rõ phần đạt/chưa đạt.
- **“100% tiếng Việt”:** một số màn hình hiện hiển thị trực tiếp mã enum tiếng Anh như `OPEN`, `PENDING`, `PARTIAL`, `PERMANENT`; cần Việt hóa hoặc ghi nhận đây là phần chưa hoàn thiện.
- **Vai trò riêng Accountant/Cashier:** yêu cầu nền mô tả bốn vai trò; bản triển khai gộp nghiệp vụ vào Manager. Báo cáo cần trình bày đây là quyết định thay đổi phạm vi hay tính năng chưa đạt, không đồng thời khẳng định cả hai mô hình.

## 4. Nội dung báo cáo chưa hoàn chỉnh hoặc không nhất quán nội bộ

- UC012 có tiêu đề “Tra cứu lịch sử nộp phí” nhưng một bảng đặc tả lại ghi tên “Xem chi tiết và xuất/in biên lai thanh toán PDF”.
- UC014 có hậu điều kiện copy nhầm nội dung biên lai PDF.
- UC015 chỉ mô tả xuất PDF; chưa mô tả XLSX và đặt nút ở sai trang.
- Sơ đồ/thuyết minh phần đóng góp đôi chỗ gán thao tác tạo/cập nhật cho Cashier, nhưng API thực tế chỉ cho Manager.
- Bìa còn trống ngày, mã lớp; bảng phân công còn thiếu công việc và một số MSSV.
- Nội dung khảo sát có nêu phỏng vấn/thu thập biểu mẫu nhưng báo cáo chưa dẫn minh chứng tương ứng.
- Chương 6 (dữ liệu thử nghiệm, công cụ, bảng test case, NFR testing) và phần lớn Chương 7 (cài đặt, triển khai, hướng dẫn sử dụng) còn để trống. Báo cáo cũng chưa đưa kết quả chạy test cụ thể.
- Bảng phân công công việc để trống cột “Công việc chính”; các tỷ lệ đóng góp đều 20% nhưng chưa có minh chứng/phân công chi tiết.

## 5. Đề xuất thứ tự chỉnh sửa

1. Chốt và thống nhất mô hình role (2 role hiện hành hay 4 role mục tiêu).
2. Sửa các use case sai nghiệp vụ/API: campaign detail, UC005 Resident, login/change-password, payment status/lock, báo cáo tài chính.
3. Cập nhật API inventory, sơ đồ component/sequence và vị trí export theo giao diện hiện tại.
4. Tách rõ **đã triển khai**, **yêu cầu nền**, và **chưa có bằng chứng kiểm thử**.
5. Hoàn thiện chương kiểm thử, hướng dẫn chạy `.env`/Docker/Backend/Frontend, ngày/mã lớp và phân công nhóm.

### Nguồn kiểm chứng trong source

- `backend/src/main/java/com/example/demo/entity/UserRole.java`
- `backend/src/main/java/com/example/demo/config/SecurityConfig.java`
- `backend/src/main/java/com/example/demo/controller/CampaignController.java`
- `backend/src/main/java/com/example/demo/controller/ReportController.java`
- `backend/src/main/java/com/example/demo/dto/FinancialReportResponseDTO.java`
- `backend/src/main/java/com/example/demo/service/PaymentService.java`
- `backend/src/main/java/com/example/demo/repository/PaymentRepository.java`
- `frontend/src/pages/ResidentPage.jsx`
- `frontend/src/pages/FinancePage.jsx`
- `frontend/src/api/historyApi.js`
- `frontend/src/api/reportApi.js`
