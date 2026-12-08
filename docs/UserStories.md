
#### 3.2. User Stories & Acceptance Criteria (GWT)

 *(Đầy** đủ** 10** User** Stories** tương** ứng** với** 10** Features,** đạt** chuẩn**$\ge 10$** US** theo** mục** tiêu*`<i><span data-citation-id="inline_citations_3">OBJ-06</span></i>` *)* .

**US-01 (FT-01): Thêm mới thông tin căn hộ**

* **User Story:** As a Trưởng Ban Quản trị, I want to thêm mới hồ sơ thông tin căn hộ, so that hệ thống có dữ liệu mặt bằng chính xác.
* **Acceptance Criteria:**

  * **Given:** Đang ở màn hình Quản lý Căn hộ và đã đăng nhập quyền BQT.
  * **When:** Nhập mã phòng (không trùng lặp), số tầng, diện tích ($> 0$), chọn loại phòng (`KIOT`, `PODIUM`, `RESIDENTIAL`, `PENTHOUSE`) và bấm  **Lưu** .
  * **Then:** Căn hộ được lưu vào cơ sở dữ liệu với trạng thái mặc định`<span data-citation-id="inline_citations_4">EMPTY</span>` (trống) và hiển thị trên danh sách căn hộ.

**US-02 (FT-02): Cập nhật nhân khẩu và tình trạng cư trú**

* **User Story:** As a Cán bộ Quản lý, I want to thêm mới hoặc cập nhật tình trạng cư trú của cư dân trong căn hộ, so that quản lý được biến động nhân khẩu thực tế.
* **Acceptance Criteria:**

  * **Given:** Căn hộ đã tồn tại trên hệ thống.
  * **When:** Nhập thông tin nhân khẩu (Họ tên, CCCD, quan hệ với chủ hộ), chọn trạng thái cư trú (`PERMANENT`, `TEMPORARY`, `ABSENT`, `MOVED_OUT`) và bấm **Cập** ** nhật** .
  * **Then:** Hệ thống lưu thông tin cư dân, tự động cập nhật trạng thái căn hộ sang`<span data-citation-id="inline_citations_5">OCCUPIED</span>` (nếu có người ở) và ghi lại lịch sử thay đổi (Audit Log).

**US-03 (FT-03): Cấu hình đơn giá phí dịch vụ và phí quản lý**

* **User Story:** As a Kế toán BQT, I want to thiết lập và điều chỉnh đơn giá các khoản phí bắt buộc theo $m^2$, so that làm căn cứ tính tiền hàng tháng cho toàn chung cư.
* **Acceptance Criteria:**

  * **Given:** Đang ở màn hình Danh mục Khoản thu bắt buộc.
  * **When:** Nhập tên khoản thu (Phí dịch vụ / Phí quản lý), đơn giá áp dụng (ví dụ: 7.000 VNĐ/$m^2$), chu kỳ thu và bấm **Lưu**** cấu** ** hình** .
  * **Then:** Biểu phí mới được lưu thành công và áp dụng cho các kỳ lập bảng kê tiếp theo mà không làm sai lệch hóa đơn của các tháng cũ.

**US-04 (FT-04): Tạo đợt vận động đóng góp tự nguyện**

* **User Story:** As a Trưởng Ban Quản trị, I want to khởi tạo các đợt vận động đóng góp tự nguyện, so that tổ chức thu các quỹ cộng đồng minh bạch và có thời hạn rõ ràng.
* **Acceptance Criteria:**

  * **Given:** Đang ở màn hình Quản lý Quỹ tự nguyện.
  * **When:** Nhập tên đợt vận động (ví dụ: *Quỹ** vì** người* * nghèo* ), mô tả, ngày bắt đầu, ngày kết thúc, mức ủng hộ gợi ý (nếu có) và bấm **Tạo**** đợt** ** thu** .
  * **Then:** Đợt vận động hiển thị ở trạng thái*Đang** mở* để Thủ quỹ có thể ghi nhận khoản đóng góp từ các hộ gia đình.

**US-05 (FT-05): Tự động lập bảng kê thu phí định kỳ hàng tháng**

* **User Story:** As a Kế toán BQT, I want to hệ thống tự động sinh bảng kê nộp tiền phí hàng tháng cho tất cả căn hộ đang sử dụng, so that giảm thiểu sai sót tính tay trên Excel.
* **Acceptance Criteria:**

  * **Given:** Các căn hộ đã có diện tích sàn chuẩn và biểu phí bắt buộc đã được cấu hình.
  * **When:** Chọn kỳ thu (Tháng/Năm) và bấm **Lập**** bảng**** kê**** thu**** phí** ** tháng** .
  * **Then:** Hệ thống tự động tính công nợ cho từng căn hộ theo công thức$\text{Tổng tiền} = \text{Diện tích} \times \text{Đơn giá}$, tạo hóa đơn ở trạng thái*Chưa** thanh* * toán* .

**US-06 (FT-06): Ghi nhận thanh toán và in biên lai thu phí**

* **User Story:** As a Thủ quỹ BQT, I want to xác nhận thanh toán khi cư dân đóng tiền mặt hoặc chuyển khoản, so that cập nhật công nợ tức thời và xuất biên lai cho người nộp.
* **Acceptance Criteria:**

  * **Given:** Căn hộ có khoản phí ở trạng thái *Chưa** thanh** toán* hoặc đóng góp quỹ tự nguyện.
  * **When:** Chọn căn hộ, tích chọn các khoản nộp, chọn hình thức thanh toán và bấm **Xác**** nhận**** nộp** (trong tối đa 4 thao tác nhấp chuột).
  * **Then:** Hóa đơn chuyển sang trạng thái*Đã** thanh* * toán* , hệ thống lưu chính xác thời gian giao dịch, người thu và cho phép xuất/in biên lai.

**US-07 (FT-07): Tra cứu lịch sử nộp phí và danh sách hộ nợ phí**

* **User Story:** As a Cư dân (hoặc Kế toán BQT), I want to tra cứu các khoản phí đã nộp và các khoản còn nợ theo căn hộ/kỳ thu, so that nắm rõ tình trạng tài chính minh bạch.
* **Acceptance Criteria:**

  * **Given:** Người dùng đã đăng nhập vào hệ thống.
  * **When:** Cư dân mở mục *Lịch** sử** đóng** phí** của** gia** đình* (hoặc Kế toán lọc danh sách căn hộ theo trạng thái *Chưa** thanh* * toán* ).
  * **Then:** Hệ thống hiển thị danh sách chi tiết từng khoản thu, số tiền, trạng thái nộp và ngày thanh toán trong thời gian dưới 3 giây.

**US-08 (FT-08): Thống kê tài chính và kết xuất danh sách nhân khẩu ra Excel/PDF**

* **User Story:** As a Trưởng Ban Quản trị, I want to xem báo cáo tổng thu và kết xuất danh sách nhân khẩu ra file Excel/PDF, so that theo dõi ngân sách và nộp báo cáo định kỳ cho Công an phường.
* **Acceptance Criteria:**

  * **Given:** Dữ liệu nhân khẩu và giao dịch thu phí đã được cập nhật trên hệ thống.
  * **When:** Chọn chức năng **Xuất**** danh**** sách**** nhân**** khẩu** (hoặc **Báo**** cáo**** thu** ** chi** ) và chọn định dạng `.xlsx` hoặc `.pdf`.
  * **Then:** Trình duyệt tải về tệp báo cáo chứa đầy đủ các trường thông tin (Mã phòng, Họ tên, Ngày sinh, CCCD, Tình trạng cư trú) đúng biểu mẫu quy định.

**US-09 (FT-09): Đăng nhập và đổi mật khẩu tài khoản**

* **User Story:** As a Người dùng hệ thống (BQT / Cư dân), I want to đăng nhập bằng tài khoản được cấp và thay đổi mật khẩu cá nhân, so that bảo vệ an toàn thông tin tài khoản của mình.
* **Acceptance Criteria:**

  * **Given:** Người dùng có tài khoản hợp lệ đã được mã hóa mật khẩu bằng BCrypt.
  * **When:** Nhập đúng tên đăng nhập, mật khẩu tại màn hình Đăng nhập; sau đó vào mục *Tài** khoản** cá** nhân* để nhập mật khẩu cũ và mật khẩu mới.
  * **Then:** Hệ thống cấp JWT Token khi đăng nhập thành công và cập nhật mật khẩu mới được mã hóa khi đổi mật khẩu.

**US-10 (FT-10): Phân quyền truy cập chức năng theo vai trò**

* **User Story:** As a Quản trị viên hệ thống, I want to phân tách quyền hạn giữa Ban Quản trị và Cư dân, so that ngăn chặn việc truy cập hoặc chỉnh sửa trái phép dữ liệu chung cư.
* **Acceptance Criteria:**

  * **Given:** Tài khoản người dùng có vai trò `RESIDENT` (Cư dân) đang đăng nhập.
  * **When:** Cư dân cố gắng truy cập vào các đường dẫn quản trị (thêm căn hộ, sửa biểu phí, xác nhận thu tiền).
  * **Then:** Hệ thống từ chối truy cập (mã lỗi`<span data-citation-id="inline_citations_13">403 Forbidden</span>`) và chỉ cho phép xem thông tin hộ gia đình của chính mình.
