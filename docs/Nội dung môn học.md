

Trong quy trình phát triển phần mềm (đặc biệt là mô hình Agile/Scrum mà nhóm bạn đang áp dụng cho dự án **BlueMoon**), các khái niệm **Feature**, **User Story (US)**, **PBI** và **Ma trận truy vết** chính là **các bước "băm nhỏ" yêu cầu của khách hàng thành từng task code cụ thể** và kiểm soát xem có làm sót việc nào không[cite: 1].

Dòng chảy từ trên xuống dưới trong file `.docx` của nhóm bạn đi theo đúng thứ tự này:

$$
\text{Mong muốn thô (RAW)} \longrightarrow \text{Epic (EP)} \longrightarrow \text{Feature (FT)} \longrightarrow \text{User Story (US)} \longrightarrow \text{Đưa vào bảng PBI để chia Sprint}
$$

---

### 1. Feature (FT – Tính năng)

* **Bản chất:** Là một nhóm các chức năng liên quan mật thiết với nhau, nằm dưới **Epic** (chủ đề lớn)[cite: 1]. Nếu Epic là "một chương sách" thì Feature là "từng mục nhỏ" trong chương đó. Feature vẫn mang tính khái quát, chưa đủ chi tiết để lập trình viên ngồi vào code ngay.
* **Trong file `.docx` của nhóm:**
  * Nhóm chia dự án thành 4 Epic lớn (`EP-01` đến `EP-04`), mỗi Epic tách thành 2 Feature (`FT-01` đến `FT-08`)[cite: 1].
  * *Ví dụ:* Từ `EP-01: Quản lý Căn hộ & Cư dân`, nhóm tách ra `FT-01: Quản lý thông tin căn hộ (phòng, loại phòng, diện tích)` và `FT-02: Quản lý nhân khẩu và tình trạng cư trú`[cite: 1].

### 2. User Story (US – Câu chuyện người dùng)

* **Bản chất:** Là bước băm nhỏ **Feature** thành một hành động cụ thể đứng từ **góc nhìn của người sử dụng phần mềm** (Trưởng BQT, Kế toán, Thủ quỹ, Cư dân...)[cite: 1]. Một US chuẩn gồm 2 phần:
  1. **Mô tả nhu cầu:** Viết theo công thức *"As a [Vai trò], I want to [Hành động], so that [Mục đích/Lợi ích]"*[cite: 1].
  2. **Acceptance Criteria (AC – Tiêu chí chấp nhận):** Viết theo cấu trúc **Given – When – Then** (Bối cảnh – Hành động – Kết quả mong đợi)[cite: 1]. Đây là "đề bài" để dev biết phải code logic thế nào và tester biết phải kiểm thử ra sao.
* **Trong file `.docx` của nhóm:**
  * *Ví dụ `US-01` (thuộc `FT-01`):* *"As a Trưởng Ban Quản trị, I want to thêm mới hồ sơ thông tin căn hộ, so that hệ thống có dữ liệu mặt bằng chính xác."*[cite: 1]
  * Đi kèm AC: **Given** đang ở màn hình Quản lý Căn hộ $\rightarrow$ **When** nhập mã phòng, diện tích, loại phòng và bấm Lưu $\rightarrow$ **Then** căn hộ được lưu vào database với trạng thái `VACANT` và hiện lên danh sách[cite: 1].

### 3. PBI (Product Backlog Item – Hạng mục tồn đọng sản phẩm)

* **Bản chất:** **Product Backlog** là danh sách toàn bộ những việc cần làm để hoàn thiện sản phẩm; mỗi dòng trong danh sách đó gọi là một **PBI**[cite: 1].
* **PBI khác gì với User Story (US)?**
  * **User Story** là *cách viết nội dung* mô tả một tính năng cho người dùng[cite: 1].
  * **PBI** là *đơn vị quản lý công việc* trong bảng kế hoạch[cite: 1]. Phần lớn PBI chính là các User Story đã được chốt đưa vào kế hoạch, ngoài ra PBI còn có thể là các task kỹ thuật (như dựng database, cấu hình bảo mật JWT) hoặc sửa lỗi.
  * Khi đưa một US vào bảng PBI, nhóm trưởng sẽ gắn thêm 2 thông tin quản lý: **Độ ưu tiên (MoSCoW)** (*Must-have*: bắt buộc phải có; *Should-have*: nên có) và **Thời điểm làm (Sprint dự kiến)**[cite: 1].
* **Lưu ý lỗi nhỏ trong file `.docx` của nhóm:** Ở bảng 3.3, nhóm liệt kê `PBI-01` đến `PBI-08` tương ứng với 8 tính năng, nhưng ở mục 3.2 nhóm mới viết chi tiết đến `US-04`[cite: 1]. Vì vậy các dòng `PBI-04, PBI-05, PBI-06, PBI-07` đang bị khuyết phần mô tả User Story và tiêu chí Given-When-Then bên trên[cite: 1].

### 4. Ma trận truy vết yêu cầu (Traceability Matrix)

* **Bản chất:** Là một bảng ánh xạ 1-1 xuyên suốt từ **lời nói ban đầu của khách hàng (`RAW`)** cho tới **tiêu chí kiểm thử cuối cùng (`AC`)**[cite: 1].
* **Tại sao phải làm bảng này?**
  1. **Chống làm sót việc:** Đảm bảo mọi mong muốn của Ban quản trị chung cư (`RAW-01` đến `RAW-08`) đều đã được chuyển thành code trong hệ thống[cite: 1].
  2. **Chống làm thừa việc (Scope Creep):** Đảm bảo nhóm không tự ý code những tính năng ngoài đề bài.
  3. **Dễ khoanh vùng khi sửa đổi:** Sau này nếu giảng viên hoặc BQT yêu cầu đổi cách tính phí (`RAW-04`), bạn chỉ cần nhìn ngang theo hàng của `RAW-04` là biết ngay phải sửa ở `EP-03` $\rightarrow$ `FT-05` $\rightarrow$ `US-03` mà không phải dò lại từ đầu[cite: 1].

---

### Tóm tắt nhanh cho Nhóm trưởng

| Khái niệm                  | Câu hỏi cốt lõi nó trả lời                                                            | Vai trò với Nhóm trưởng                                                                                                 |
| :--------------------------- | :------------------------------------------------------------------------------------------- | :--------------------------------------------------------------------------------------------------------------------------- |
| **Feature (FT)**       | Hệ thống có những **cụm chức năng** gì?                                        | Dùng để chia module cho các thành viên (ví dụ: người làm module Căn hộ, người làm module Thu phí)[cite: 1]. |
| **User Story (US)**    | Người dùng **thao tác cụ thể** ra sao và hệ thống phản hồi thế nào?       | Dùng để giao việc cho Dev code đúng nghiệp vụ và giao Tester viết test case[cite: 1].                              |
| **PBI**                | Việc này **quan trọng mức nào** và **tuần nào (Sprint nào)** thì làm? | Dùng để lập kế hoạch tiến độ, cái gì *Must-have* thì đẩy lên Sprint 1–2 làm trước[cite: 1].             |
| **Ma trận truy vết** | Nhóm đã làm **đủ và đúng** yêu cầu đề bài chưa?                         | Dùng để nghiệm thu sản phẩm và bảo vệ đồ án trước giảng viên[cite: 1].                                       |
