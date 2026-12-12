
#### 3.2. User Stories & Acceptance Criteria (GWT)

**US-01 (FT-01): Quản lý thông tin căn hộ**

- **User Story:** As a Trưởng Ban Quản trị, I want to thêm mới và quản lý hồ sơ căn hộ, so that hệ thống có dữ liệu mặt bằng chính xác.
- **Acceptance Criteria:**
  - **Given:** Người dùng BQT đã đăng nhập và đang ở màn hình Quản lý Căn hộ.
  - **When:** Nhập mã phòng không trùng lặp, số tầng, diện tích lớn hơn 0, chọn loại phòng (`KIOT`, `PODIUM`, `RESIDENTIAL`, `PENTHOUSE`) và bấm **Lưu**.
  - **Then:** Căn hộ được lưu với trạng thái mặc định `EMPTY` (trống) và hiển thị trong danh sách căn hộ.

**US-02 (FT-02): Quản lý nhân khẩu và tình trạng cư trú**

- **User Story:** As a Cán bộ Quản lý, I want to thêm mới hoặc cập nhật nhân khẩu và tình trạng cư trú, so that quản lý chính xác biến động cư dân.
- **Acceptance Criteria:**
  - **Given:** Căn hộ đã tồn tại trên hệ thống.
  - **When:** Nhập họ tên, CCCD, quan hệ với chủ hộ và chọn trạng thái (`PERMANENT`, `TEMPORARY`, `ABSENT`, `MOVED_OUT`), sau đó bấm **Cập nhật**.
  - **Then:** Thông tin cư dân được lưu, trạng thái căn hộ chuyển thành `OCCUPIED` nếu có người ở và thay đổi được ghi vào Audit Log.

**US-03 (FT-03): Cấu hình đơn giá phí dịch vụ và phí quản lý**

- **User Story:** As a Kế toán BQT, I want to thiết lập và điều chỉnh đơn giá các khoản phí bắt buộc theo $m^2$, so that làm căn cứ tính tiền hàng tháng cho toàn chung cư.
- **Acceptance Criteria:**
  - **Given:** Người dùng đang ở màn hình Danh mục Khoản thu bắt buộc.
  - **When:** Nhập tên khoản thu, đơn giá, chu kỳ thu và bấm **Lưu cấu hình**.
  - **Then:** Biểu phí mới được lưu và áp dụng cho các kỳ tiếp theo, không làm thay đổi hóa đơn của kỳ đã lập.

**US-04 (FT-04): Quản lý các đợt vận động đóng góp tự nguyện**

- **User Story:** As a Trưởng Ban Quản trị, I want to khởi tạo các đợt vận động đóng góp tự nguyện, so that tổ chức thu quỹ cộng đồng minh bạch và có thời hạn rõ ràng.
- **Acceptance Criteria:**
  - **Given:** Người dùng đang ở màn hình Quản lý Quỹ tự nguyện.
  - **When:** Nhập tên đợt, mô tả, ngày bắt đầu, ngày kết thúc và mức ủng hộ gợi ý (nếu có), sau đó bấm **Tạo đợt thu**.
  - **Then:** Đợt vận động được tạo ở trạng thái **Đang mở** để Thủ quỹ ghi nhận đóng góp.

**US-05 (FT-05): Lập bảng kê thu phí định kỳ hàng tháng**

- **User Story:** As a Kế toán BQT, I want hệ thống tự động sinh bảng kê phí hàng tháng cho các căn hộ, so that giảm sai sót tính thủ công.
- **Acceptance Criteria:**
  - **Given:** Căn hộ có diện tích chuẩn và biểu phí bắt buộc đã được cấu hình.
  - **When:** Chọn tháng/năm và bấm **Lập bảng kê thu phí tháng**.
  - **Then:** Hệ thống tính tổng tiền theo công thức $\text{Tổng tiền} = \text{Diện tích} \times \text{Đơn giá}$ và tạo hóa đơn ở trạng thái **Chưa thanh toán**.

**US-06 (FT-06): Ghi nhận thanh toán và xuất biên lai**

- **User Story:** As a Thủ quỹ BQT, I want xác nhận thanh toán tiền mặt hoặc chuyển khoản, so that cập nhật công nợ và cấp biên lai cho người nộp.
- **Acceptance Criteria:**
  - **Given:** Căn hộ có khoản phí chưa thanh toán hoặc có khoản đóng góp tự nguyện cần ghi nhận.
  - **When:** Chọn căn hộ, chọn khoản nộp, chọn hình thức thanh toán và bấm **Xác nhận nộp** trong tối đa 4 thao tác nhấp chuột.
  - **Then:** Khoản thu chuyển sang trạng thái **Đã thanh toán**; hệ thống lưu thời gian giao dịch, người thu và cho phép xuất/in biên lai. Giao dịch được ghi vào Audit Log.

**US-07 (FT-07): Tra cứu lịch sử nộp phí và hộ còn nợ phí**

- **User Story:** As a Cư dân hoặc Kế toán BQT, I want tra cứu các khoản đã nộp và còn nợ theo căn hộ/kỳ thu, so that nắm rõ tình trạng tài chính.
- **Acceptance Criteria:**
  - **Given:** Người dùng đã đăng nhập.
  - **When:** Cư dân xem lịch sử đóng phí của hộ gia đình hoặc Kế toán lọc danh sách căn hộ theo kỳ và trạng thái thanh toán.
  - **Then:** Hệ thống hiển thị từng khoản thu, số tiền, trạng thái và ngày thanh toán; tác vụ tìm kiếm đáp ứng trong tối đa 3 giây với 10.000 bản ghi.

**US-08 (FT-08): Báo cáo tài chính và kết xuất danh sách nhân khẩu**

- **User Story:** As a Trưởng Ban Quản trị, I want xem báo cáo thu chi và kết xuất danh sách nhân khẩu, so that theo dõi ngân sách và nộp báo cáo cho Công an phường.
- **Acceptance Criteria:**
  - **Given:** Dữ liệu nhân khẩu và giao dịch đã được cập nhật.
  - **When:** Chọn báo cáo thu chi hoặc xuất danh sách nhân khẩu ở định dạng `.xlsx` hoặc `.pdf`.
  - **Then:** Tệp tải về có các trường mã phòng, họ tên, ngày sinh, CCCD và tình trạng cư trú theo biểu mẫu yêu cầu.

**US-09 (FT-09): Đăng nhập và đổi mật khẩu tài khoản**

- **User Story:** As a Người dùng hệ thống (BQT hoặc Cư dân), I want đăng nhập bằng tài khoản được cấp và đổi mật khẩu cá nhân, so that bảo vệ an toàn tài khoản.
- **Acceptance Criteria:**
  - **Given:** Người dùng có tài khoản hợp lệ với mật khẩu được băm bằng BCrypt.
  - **When:** Nhập đúng tên đăng nhập và mật khẩu; sau đó nhập mật khẩu cũ và mật khẩu mới tại mục Tài khoản cá nhân.
  - **Then:** Hệ thống cấp JWT khi đăng nhập thành công và lưu mật khẩu mới đã được băm khi đổi mật khẩu.

**US-10 (FT-10): Phân quyền truy cập theo vai trò**

- **User Story:** As a Quản trị viên hệ thống, I want phân quyền chức năng theo hai vai trò `MANAGER` và `RESIDENT`, so that ngăn truy cập hoặc chỉnh sửa dữ liệu trái phép. Các nghiệp vụ quản trị, kế toán và thu quỹ đều do `MANAGER` thực hiện; `RESIDENT` chỉ truy cập dữ liệu hộ của mình.
- **Acceptance Criteria:**
  - **Given:** Người dùng đã đăng nhập với role `MANAGER` hoặc `RESIDENT`.
  - **When:** Người dùng truy cập chức năng ngoài quyền hạn của vai trò, chẳng hạn Cư dân truy cập chức năng quản trị hoặc thu tiền.
  - **Then:** Hệ thống từ chối truy cập bằng mã `403 Forbidden`; Cư dân chỉ xem được thông tin hộ gia đình của mình.
