# Checklist cập nhật Báo cáo KTPM

Tài liệu này liệt kê các phần cần sửa trong `docs/Báo cáo KTPM (1).pdf`, đối chiếu theo:

1. `docs/De tai bai tap lon (1).pdf` — phạm vi và nghiệp vụ gốc.
2. Source hiện tại trong `backend/` và `frontend/`.
3. Các quyết định V2 đã chốt trong trao đổi: chủ sở hữu chịu phí; phí gửi xe tính đủ tháng nếu thời hạn đăng ký giao với tháng; tiền tiện ích nhập theo từng căn hộ, không có dữ liệu thì bằng 0; hóa đơn đã thanh toán đủ được tạo hóa đơn điều chỉnh cùng kỳ.

> **Cập nhật trạng thái source:** luồng xe đăng ký muộn và tiện ích nhập sau khi lập hóa đơn hiện đã được nối vào `InvoiceService`: hóa đơn chưa trả đủ được cập nhật; hóa đơn đã trả đủ tạo adjustment cùng kỳ. Cần giữ test case cho cả hai nhánh khi chạy lại test/ghi kết quả vào báo cáo.

## 1. Việc cần sửa theo thứ tự ưu tiên

- [ ] Sửa đặc tả lập hóa đơn: chỉ căn hộ có chủ sở hữu hiệu lực vào ngày đầu kỳ và diện tích lớn hơn 0 được lập hóa đơn. Căn `EMPTY` vẫn bị tính nếu có chủ sở hữu; căn không có chủ sở hữu bị loại.
- [ ] Bổ sung đầy đủ nghiệp vụ V2: phương tiện, đơn giá xe máy/ô tô, khoản điện/nước/internet theo căn hộ/kỳ, dòng hóa đơn snapshot và luồng đăng ký xe muộn.
- [ ] Nêu rõ luồng hóa đơn điều chỉnh cùng kỳ khi xe được đăng ký sau khi hóa đơn đã thanh toán đủ.
- [ ] **Chưa tuyên bố đã hỗ trợ nhập tiện ích sau khi phát hành hóa đơn:** source hiện chưa tự đồng bộ khoản tiện ích vào hóa đơn; phải hoàn thiện và kiểm thử phần này trước khi báo cáo là “đã đạt”.
- [ ] Sửa các mô tả sai với source: role `ADMIN`, quyền xem campaign chi tiết, đăng nhập yêu cầu mật khẩu 8 ký tự, quy tắc CCCD/chủ hộ, trường DTO báo cáo tài chính.
- [ ] Cập nhật các sơ đồ, bảng API, mô hình CSDL, số lượng package/class và ảnh giao diện.
- [ ] Hoàn thiện các phần đang trống: 5.1–5.3, toàn bộ Chương 6, hướng dẫn triển khai, kết luận, tài liệu tham khảo và thông tin bìa.

## 2. Các sửa đổi cụ thể theo chương/trang PDF

### Bìa và phân công — trang 1–4

- Điền mã nhóm/lớp, ngày hoàn thành và các thông tin đang để dấu chấm.
- Bảng phân công hiện thiếu phần “Công việc chính”; điền đầu việc thực tế, không chỉ vai trò và tỷ lệ đánh giá.
- Thống nhất tên môn học, tên nhóm và cách viết “BlueMoon/Blue Moon” trong toàn báo cáo.

### Chương 1 — Khảo sát bài toán — trang 5–23

- **Mục 1.2:** báo cáo nói nhóm đã phỏng vấn Ban quản lý, kế toán, cư dân và thu thập biểu mẫu. Cần dẫn bằng chứng/phụ lục khảo sát; nếu không có thì đổi thành “giả định nghiệp vụ theo đề bài”.
- **Mục 1.3, phần tài khoản:** dùng “cấp tài khoản” thay cho “đăng ký” nếu nói về API hiện tại. Source không có self-registration; Manager tạo tài khoản. Tài khoản Manager đầu tiên được provision ngoài API.
- **Mục 1.3, CCCD và chủ hộ:** CCCD đã tồn tại không phải lúc nào cũng trả `409`; hồ sơ `People` có thể được tái sử dụng nếu không còn residency hiệu lực. Chỉ xung đột khi đang cư trú hiệu lực ở nơi khác hoặc căn hộ đã có chủ hộ hiệu lực.
- **Mục 1.3, lập hóa đơn:** bỏ mô tả “mọi căn hộ có diện tích > 0” hoặc “bao gồm căn EMPTY”. Sửa thành căn hộ **có chủ sở hữu hiệu lực vào ngày đầu kỳ** và diện tích > 0.
- **Mục 1.3, V2:** thêm hai bước:
  - Manager đăng ký/ngừng phương tiện cho căn hộ; xe máy 70.000 VNĐ/xe/tháng, ô tô 1.200.000 VNĐ/xe/tháng.
  - Manager nhập tiền điện/nước/internet theo căn hộ và kỳ từ thông báo nhà cung cấp; bản ghi chưa có được tính 0.
- **Phí xe trong tháng:** xe đăng ký có thời hạn giao với bất kỳ ngày nào trong tháng thì tính đủ tháng, không prorate. Ngừng trong tháng không hoàn phí tháng đó; không tính kỳ sau nếu đăng ký đã kết thúc trước tháng sau.
- **Xe đăng ký sau khi lập hóa đơn:** hóa đơn chưa trả đủ được bổ sung dòng xe; nếu hóa đơn đã trả đủ, tạo hóa đơn điều chỉnh cùng kỳ. Bổ sung quy tắc này vào bảng IPO và quy trình nghiệp vụ.
- **Tiền tiện ích nhập sau khi lập hóa đơn:** `UtilityChargeService.save()` gọi `InvoiceService.syncUtilityCharges()`. Nếu hóa đơn chưa trả đủ thì các dòng tiện ích được đồng bộ; nếu đã trả đủ thì tạo adjustment cùng kỳ. Mô tả đúng hành vi này và đưa test tương ứng vào Chương 6.
- **Phạm vi V2 của đề gốc:** ghi rõ phí gửi xe và điện/nước/internet là phần V2. Source sử dụng PostgreSQL thay vì MySQL Server ghi trong đề; giải thích đây là quyết định thay đổi công nghệ, không viết như hai nội dung đồng nhất.
- **Mục kế hoạch:** thêm các PBI/Sprint cho phương tiện, khoản tiện ích, điều chỉnh hóa đơn và migration; tránh ghi là đã làm nếu chưa có test/nghiệm thu.

### Chương 2 — Đặc tả yêu cầu — trang 24–58

- Thống nhất role kỹ thuật là `MANAGER` và `RESIDENT`. Thay các chỗ gọi role `ADMIN`; “kế toán/thủ quỹ” có thể mô tả là nhiệm vụ của người dùng `MANAGER`, không phải role source.
- **UC001, trang 32–33:** tách quy trình cấp tài khoản khỏi đăng nhập; đổi “email” thành “username”; bỏ điều kiện đăng nhập từ chối mật khẩu dưới 8 ký tự. Source chỉ kiểm tra username/password không rỗng khi login; tối thiểu 8 ký tự áp dụng khi tạo/đổi mật khẩu.
- **UC001, trang 32:** sửa quy tắc CCCD trùng và `isHouseholdHead=true` theo điều kiện nêu ở Chương 1; không ghi hai trường hợp này là lỗi vô điều kiện.
- **UC005, trang 38–41:** giữ mô tả audit log cho create/PATCH/delete vì source hiện đã ghi audit. Ghi đúng ngoại lệ: PATCH/DELETE không tìm thấy cư trú hiện vẫn ném `RuntimeException`, chưa trả `404` nhất quán.
- **UC006:** phân biệt cấu hình phí theo m² với phí xe theo phương tiện; fee xe hiện lấy theo mức cố định của đề bài, chưa có màn hình quản lý lịch sử rate riêng.
- **UC007, trang 9 của phần IPO:** quyền xem danh sách **và chi tiết campaign** đều cho `MANAGER` và `RESIDENT`; tạo/đổi trạng thái chỉ `MANAGER`.
- **UC009:** thay hậu điều kiện “mỗi căn hộ hợp lệ tạo đúng 2 dòng” thành: hóa đơn có phí dịch vụ, phí quản lý, các dòng xe đăng ký giao với tháng và ba dòng điện/nước/internet. Giá trị diện tích/đơn giá/số lượng/thành tiền phải được snapshot.
- **UC009:** bổ sung chủ sở hữu nhận hóa đơn tại ngày đầu kỳ; căn trống có owner vẫn bị tính, căn không owner không được lập hóa đơn.
- **UC009:** cập nhật uniqueness: một hóa đơn chính cho mỗi căn hộ/kỳ (`adjustmentSequence=0`), nhưng có thể có hóa đơn điều chỉnh cùng kỳ với sequence lớn hơn 0.
- **UC010–UC011:** mô tả payment vẫn phân bổ vào invoice; biên lai nêu rõ loại hóa đơn và các dòng phí. Hóa đơn điều chỉnh phải nhận diện riêng.
- **UC012–UC013:** Resident tự tra cứu invoice theo residency hiện hành hoặc invoice đã lập cho chính mình theo snapshot chủ sở hữu. Không mô tả quyền như chỉ dựa vào residency nữa.
- **UC014, trang 54–56:** đối chiếu chính xác response fields: `totalIncome`, `totalExpenses`, `netAmount`, `receiptCount`, `expenseCount`; báo cáo không tự động chứng minh hiệu năng hay đáp ứng 4 clicks.
- **UC015:** giữ nội dung xuất PDF/XLSX nếu vẫn khớp giao diện/source; không mô tả chức năng export trên màn hình khác.
- **Mục 2.5 phi chức năng:** phân biệt “yêu cầu mục tiêu” với “đã kiểm chứng”. Mốc 3 giây/10.000 bản ghi và 4 thao tác cần có test/biên bản; source hiện chưa có benchmark hoặc usability test trong báo cáo.

### Chương 3 — Phân tích — trang 59–77

- Cập nhật các sơ đồ lớp, trình tự và hoạt động để thêm:
  - `RegisteredVehicle`, `VehicleType`, lịch sử `validFrom/validTo`.
  - `UtilityCharge` theo căn hộ/kỳ.
  - Invoice lines đa đơn vị: m², xe, khoản tiền nhà cung cấp.
  - Snapshot người chịu phí, `adjustmentSequence` và liên kết hóa đơn điều chỉnh.
  - Quy trình bổ sung phí xe khi hóa đơn đã tạo.
- Mục traceability hiện chưa có ownership, khoản chi và toàn bộ phần V2. Thêm PBI/US/AC tương ứng để nối đề bài → source → test.
- Đề bài nói phí theo căn hộ sở hữu; giữ riêng khái niệm ownership và residency. Không suy diễn owner từ chủ hộ hoặc trạng thái `OCCUPIED`.

### Chương 4 — Thiết kế — trang 78–96

- **Mục 4.1, trang 78–80:** cập nhật số lượng theo source hiện tại:
  - 13 controller;
  - 18 service;
  - 17 repository;
  - 17 entity và 11 enum;
  - 41 DTO.
- Sửa mô tả Audit Log: source ghi audit trực tiếp trong service, không dùng AOP.
- **Mục 4.2, trang 81–88:** thêm `registered_vehicles`, `utility_charges`; cập nhật `invoices` và `invoice_lines`. `fee_rate_id`/`area_snapshot` có thể null với các dòng không tính theo m²; thêm quantity/unit/description/source snapshot. Ghi uniqueness có `adjustment_sequence`.
- **Mục 4.3, trang 89–90:** Manager có thêm mục “Xe & tiện ích V2”; menu hiện có 8 mục Manager. Cập nhật ảnh/screenshot, không giữ mô tả 7 mục.
- **Mục API, trang 90–96:** bổ sung:
  - `GET/POST /api/vehicles`, `PATCH /api/vehicles/{id}/close`;
  - `GET/PUT /api/utility-charges`;
  - cập nhật API hóa đơn để trả chủ sở hữu, adjustment sequence và snapshot dòng phí.
- Ghi rõ API xe/tiện ích chỉ Manager; Resident xem hóa đơn qua residency hiện hành hoặc snapshot người nhận hóa đơn; lịch sử payment/biên lai giới hạn theo căn hộ đang cư trú hoặc đang sở hữu.

### Chương 5 — Xây dựng chương trình — trang 97–98

- **5.1:** điền công nghệ và phiên bản thực tế; không ghi AOP. Audit log là service-level.
- **5.2:** điền từng module và trạng thái, bao gồm quản lý xe, nhập tiện ích, hóa đơn V2 và hóa đơn điều chỉnh. Chỉ ghi “đạt” nếu có test/demo chứng minh.
- **5.3:** thay phần trống bằng screenshot mới: màn hình xe & tiện ích, khoản thu đã lập, dòng hóa đơn xe/tiện ích, hóa đơn điều chỉnh và receipt.

### Chương 6–7, kết luận và phụ lục — trang 98–99

- Có hai tiêu đề “CHƯƠNG 6”; hướng dẫn cài đặt phải là **Chương 7**.
- Điền dữ liệu test, lệnh chạy, test case, kết quả pass/fail và test NFR; source hiện có test nhưng PDF chưa đưa kết quả vào.
- Hoàn thiện yêu cầu DB/backend/frontend; thêm cách chạy migration V2 rồi seed mẫu `20261214_seed_v2_demo.sql`.
- Ghi rõ `ddl-auto=create` xóa dữ liệu khi khởi động lại; demo phải chuyển sang `update`/`validate` sau khi tạo schema và nạp data.
- Viết kết luận, giới hạn hiện tại, hướng phát triển và tài liệu tham khảo; điền link GitHub và thông tin nhóm.

## 3. Các sai lệch source cụ thể cần sửa trong PDF

| PDF | Nội dung cần chỉnh |
|---|---|
| Trang 9 (IPO Campaign) | Báo cáo nói chỉ Manager xem chi tiết campaign; source cho cả hai role xem danh sách và chi tiết. |
| Trang 17 | `totalExpense`/`transactionCount` không khớp DTO; dùng `totalExpenses`/`receiptCount`/`expenseCount`. |
| Trang 32 | CCCD trùng và đặt chủ hộ không phải lúc nào cũng conflict; conflict phụ thuộc residency/chủ hộ đang hiệu lực. |
| Trang 33 | Login không áp dụng kiểm tra min 8 ký tự và dùng username, không phải email. |
| Trang 78–79 | Số lượng package/class cũ; cập nhật theo các con số tại Chương 4 phía trên. |
| Trang 98 | Role `ADMIN` không tồn tại trong source; đổi thành `MANAGER`. |
| Trang 97–99 | Bảng thư viện, kết quả, kiểm thử và triển khai còn trống; không thể khẳng định báo cáo hoàn chỉnh trước khi điền. |

Ngoài ra, trang 8 có dòng “Cập nhật trạng thái cư trú” bị lặp trong mục cấu hình phí; cần chuyển về phần quản lý cư trú hoặc bỏ.

## 4. Điều kiện để báo cáo được xem là khớp sản phẩm

- [ ] Xác nhận source thực hiện đúng utility-sync: thay dòng trên hóa đơn chưa trả đủ; tạo adjustment nếu tất cả hóa đơn cùng kỳ đã trả đủ; từ chối giảm tiền xuống thấp hơn khoản đã thu.
- [ ] Chạy lại backend tests và ghi kết quả cho utility-sync unpaid/partial/paid, vehicle register bất kỳ ngày nào trong tháng, adjustment cùng kỳ và chống tính trùng biển số.
- [ ] Chạy UI demo với seed V2 và chụp ảnh kết quả thật.
- [ ] Cập nhật `ProductBacklog.md`, `UserStories.md`, `Ma_Tran_Truy_Vet.md` cùng báo cáo để không để source, yêu cầu và tài liệu lệch nhau.
- [ ] Trong báo cáo, ghi chính xác phạm vi: không kết nối API nhà cung cấp; Manager nhập tiền tiện ích theo căn hộ; khoản chưa nhập = 0; phí xe đang dùng mức cố định của đề bài.

## 5. Hình ảnh và sơ đồ cần vẽ lại

Không nên chỉ sửa nhãn trên hình cũ. Hãy dựng lại sơ đồ từ source hiện tại, sau đó xuất hình rõ nét, đúng chiều và thay vào PDF.

| Sơ đồ/hình trong báo cáo | Việc cần làm |
|---|---|
| Sơ đồ phân cấp chức năng, mục 1.4, trang 18 | Bổ sung quản lý ownership, đăng ký/ngừng xe, nhập tiền tiện ích theo kỳ và lập/điều chỉnh hóa đơn. Phân biệt chức năng V1 và V2. |
| Use case tổng quan, mục 2.3.1, trang 24 | Dùng hai role `MANAGER`/`RESIDENT`; không gán quyền self-registration. Thêm nghiệp vụ V2 và tra cứu hóa đơn theo trách nhiệm sở hữu. |
| Các use case phân rã, trang 25–30 | Vẽ lại nhánh tài khoản, ownership, lập hóa đơn, payment và báo cáo theo quyền/endpoint hiện hành. Thêm sơ đồ cho xe, tiện ích và adjustment invoice. |
| Activity/workflow diagrams, mục 1.5, trang 19–21 | Thể hiện rằng Manager nhập tiện ích theo căn hộ/kỳ; thiếu số tiền thì là 0. Phí xe tính đủ tháng nếu thời gian đăng ký giao với tháng. |
| Sequence diagrams, mục 3.2, trang 61–69 | Sửa sequence lập hóa đơn để lấy owner ở đầu kỳ, lấy các vehicle registration giao với tháng, lấy utility amount hoặc 0 và snapshot invoice lines. Thêm sequence đăng ký xe muộn: bổ sung dòng khi invoice còn nợ; tạo adjustment khi invoice đã trả đủ. |
| Entity ERD và các diagram lớp, mục 3.3, trang 70–77 | Thêm `registered_vehicles`, `utility_charges`; mở rộng `invoices`/`invoice_lines`; thể hiện owner snapshot, adjustment sequence, quantity/unit/source snapshot. |
| Sơ đồ package/architecture, mục 4.1, trang 78–80 | Bổ sung `RegisteredVehicleController/Service/Repository`, `UtilityChargeController/Service/Repository`; cập nhật số package/class. Audit được ghi trực tiếp trong service, không vẽ AOP. |
| Mockup/giao diện, mục 4.3 và 5.3 | Chụp giao diện chạy thật: trang Xe & tiện ích V2; hóa đơn có chi tiết phí; hóa đơn điều chỉnh; resident xem hóa đơn; receipt PDF sau payment. Không dùng mockup cũ nếu khác UI hiện tại. |
| Bảng API, mục 4.3.2, trang 90–97 | Bổ sung endpoint xe/tiện ích và cập nhật mô tả `POST /api/invoices/generate`, invoice response, payment/receipt. |

### Cấu trúc dữ liệu cần xuất hiện trên ERD

- `registered_vehicles` → `apartments`: một căn hộ có nhiều đăng ký xe theo thời gian; lưu loại xe, biển số, `valid_from`, `valid_to`.
- `utility_charges` → `apartments`: tối đa một bộ số tiền điện/nước/internet cho một căn hộ và kỳ thu; chưa có bản ghi thì khi lập hóa đơn dùng 0.
- `invoices`: căn hộ/kỳ, snapshot người chịu phí, `adjustment_sequence` (0 là hóa đơn chính; lớn hơn 0 là hóa đơn điều chỉnh), link hóa đơn gốc nếu là adjustment.
- `invoice_lines`: một hóa đơn có nhiều loại dòng — theo m², theo xe, hoặc khoản tiền nhập từ nhà cung cấp. `fee_rate_id` và `area_snapshot` có thể null với các dòng không tính theo m².
- `payments` → `payment_allocations` → `invoices`: payment vẫn phân bổ vào hóa đơn; không phân bổ trực tiếp vào từng invoice line.

## 6. User Case/PBI còn thiếu cần bổ sung

Các mã dưới đây là **đề xuất tiếp nối** sau UC015/PBI-10; nhóm cần đồng bộ mã cuối cùng giữa PDF, backlog và traceability matrix.

### UC016 — Quản lý lịch sử chủ sở hữu căn hộ

Source đã có tạo, chuyển và kết thúc ownership, đồng thời ghi audit; báo cáo hiện có sơ đồ chuyển chủ nhưng chưa có use case chi tiết và tiêu chí chấp nhận tương ứng. Thêm luồng Manager chọn căn hộ/người sở hữu, thời điểm hiệu lực, chuyển chủ và kết thúc quyền sở hữu.

### UC017 — Quản lý phương tiện đăng ký

- Manager đăng ký xe máy/ô tô cho căn hộ, nhập biển số và ngày bắt đầu; có thể kết thúc đăng ký nhưng giữ lịch sử.
- Không cho trùng biển số đang đăng ký.
- Phí cố định: xe máy 70.000 VNĐ/xe/tháng; ô tô 1.200.000 VNĐ/xe/tháng.
- Nếu thời hạn đăng ký giao với tháng thu, tính đủ tháng; không prorate.
- Nếu invoice tháng đã lập, bổ sung dòng nếu còn nợ; nếu đã thanh toán đủ, tạo invoice adjustment cùng kỳ.

### UC018 — Ghi nhận khoản tiện ích theo căn hộ/kỳ

- Manager nhập số tiền điện, nước, internet theo căn hộ và tháng từ thông báo nhà cung cấp, kèm mã tham chiếu nếu có.
- Giá trị không âm; khoản không phát sinh hoặc chưa có bản ghi được tính bằng 0.
- Không mô tả tính tiền từ chỉ số công tơ hay kết nối tự động nhà cung cấp — source hiện không có các chức năng đó.

### UC019 — Bổ sung/điều chỉnh khoản thu của hóa đơn đã phát hành

Use case này cần mô tả rõ việc bổ sung phí xe muộn và **luồng tiện ích nhập sau khi lập hóa đơn**: cập nhật hóa đơn chưa trả đủ; nếu hóa đơn đã trả đủ thì tạo adjustment cùng kỳ. Source hiện đã nối luồng này qua `UtilityChargeService.save()` → `InvoiceService.syncUtilityCharges()`; cần bảo đảm có test cho unpaid/partial và paid adjustment trước khi ghi UC019 là “đã kiểm thử”.

### Mức chi tiết tối thiểu cho các UC mới

Vì Chương 2 đang đặc tả từng UC bằng tiền điều kiện, hậu điều kiện, luồng chính, luồng ngoại lệ và GWT, không nên chỉ thêm tên UC. Với UC016–UC019 cần ghi:

| UC | Luồng chính cần thể hiện | Acceptance Criteria/ngoại lệ cần có |
|---|---|---|
| UC016 — Ownership | Manager xem lịch sử, thêm owner, chuyển owner, đóng ownership (`/api/ownerships`). | Không có hai owner hiệu lực cho cùng căn hộ; ngày chuyển hợp lệ; audit log; không suy ra owner từ chủ hộ/cư dân. |
| UC017 — Phương tiện | Manager chọn căn hộ, loại xe, biển số, ngày đăng ký; có thể kết thúc đăng ký (`/api/vehicles`). | Biển số không trùng khi đang đăng ký; kỳ có bất kỳ ngày đăng ký nào thì tính đủ tháng; hủy giữa tháng không hoàn phí, không tính kỳ sau; xử lý khi hóa đơn kỳ đó đã tồn tại. |
| UC018 — Tiện ích | Manager chọn căn hộ/kỳ, nhập điện, nước, internet và mã tham chiếu nhà cung cấp (`/api/utility-charges`). | Số tiền không âm; chưa có bản ghi/không phát sinh là 0; audit thay đổi; không mô tả tự đọc chỉ số hoặc tích hợp nhà cung cấp. |
| UC019 — Điều chỉnh hóa đơn | Hệ thống phản ứng khi xe đăng ký muộn hoặc phí tiện ích kỳ đó được cập nhật sau khi lập hóa đơn. | Invoice chưa trả đủ thì bổ sung line và tính lại công nợ; invoice đã trả đủ thì tạo adjustment cùng kỳ, tăng `adjustmentSequence`, giữ snapshot người chịu phí; không tạo trùng cùng biển số/kỳ. Luồng tiện ích đang chờ hoàn thiện code. |

### Cập nhật các User Story/traceability/PBI hiện có

- Sửa US-05/UC009: căn hộ có owner hiệu lực tại đầu kỳ; thêm phí xe theo thời gian đăng ký và các dòng tiện ích; snapshot các giá trị trên invoice.
- Sửa US-06/UC010–UC011: payment/receipt cho invoice có nhiều loại dòng và adjustment invoice.
- Sửa US-07/UC012–UC013: phân biệt invoice của cư dân theo residency và invoice được phát hành cho người sở hữu theo owner snapshot.
- Thêm PBI/US/AC cho UC016–UC019; liên kết với các requirement mới trong traceability matrix.
- Bổ sung test case cho: ownerless/EMPTY-owned, xe đăng ký ngày 2 rồi hủy ngày 29, xe đăng ký sau invoice unpaid, xe đăng ký sau invoice paid, tiền tiện ích bằng 0, tiện ích nhập muộn, hóa đơn adjustment không bị tạo trùng.

## 7. Những hình ảnh/bằng chứng cần thu thập khi hoàn thiện báo cáo

- [ ] Ảnh trang Xe & tiện ích V2 với dữ liệu theo căn hộ/kỳ.
- [ ] Ảnh hóa đơn chính có các dòng service, management, xe và tiện ích.
- [ ] Ảnh đăng ký xe muộn dẫn đến dòng bổ sung hoặc hóa đơn điều chỉnh.
- [ ] Ảnh resident xem hóa đơn của căn hộ/owner được cấp quyền.
- [ ] PDF receipt thể hiện invoice/adjustment và chi tiết khoản thu.
- [ ] Log/kết quả test và dữ liệu demo sau khi seed; không dùng ảnh minh họa không khớp database hiện tại.
- [ ] Kết quả kiểm thử hiệu năng/usability riêng nếu tiếp tục tuyên bố các mốc 10.000 bản ghi/3 giây hoặc tối đa 4 thao tác.
- [ ] Các diagram Mermaid cũ trong `docs/mermaid/` hiện bị xóa khỏi working tree; nếu cần lưu sơ đồ editable, tạo lại source diagram cùng lúc với ảnh thay vì chỉ nhúng hình vào PDF.
