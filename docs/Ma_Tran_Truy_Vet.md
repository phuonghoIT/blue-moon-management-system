
#### 3.4. Ma trận truy vết yêu cầu (Traceability Matrix)

| Mã yêu cầu | Epic | Feature | User Story | Tiêu chí chấp nhận (AC) tương ứng |
| --- | --- | --- | --- | --- |
| RAW-01 | EP-01 | FT-01 | US-01 | Quản lý danh sách căn hộ; diện tích phải lớn hơn 0 và mã phòng không được trùng. |
| RAW-02 | EP-01 | FT-02 | US-02 | Gắn nhân khẩu và chủ hộ với căn hộ; cập nhật đúng trạng thái cư trú. |
| RAW-03 | EP-02 | FT-03 | US-03 | Cấu hình đơn giá phí dịch vụ và phí quản lý theo $m^2$ cho các kỳ thu. |
| RAW-04 | EP-03 | FT-05 | US-05 | Tự động nhân diện tích căn hộ với đơn giá để lập bảng kê phí hàng tháng. |
| RAW-05 | EP-02 | FT-04 | US-04 | Tạo và quản lý các đợt đóng góp tự nguyện theo thời hạn. |
| RAW-06 | EP-03 | FT-06 | US-06 | Thủ quỹ chọn căn hộ, xác nhận nộp trong tối đa 4 thao tác; lưu thời gian giao dịch và xuất biên lai. |
| RAW-07 | EP-04 | FT-07 | US-07 | Cư dân tra cứu các khoản đã nộp; BQT tra cứu được các hộ còn nợ phí. |
| RAW-08 | EP-04 | FT-08 | US-08 | Kết xuất danh sách nhân khẩu ra Excel/PDF với các trường CCCD và tình trạng cư trú. |
| NFR-01 | EP-05 | FT-09, FT-10 | US-09, US-10 | Băm mật khẩu bằng BCrypt, xác thực bằng JWT và phân quyền theo vai trò. |
| NFR-02 | EP-03, EP-04 | FT-05, FT-07 | US-05, US-07 | Tìm kiếm và nạp bảng kê không quá 3 giây với 10.000 bản ghi. |
| NFR-03 | EP-01, EP-03 | FT-02, FT-06 | US-02, US-06 | Ghi Audit Log gồm người dùng, thời gian và giá trị cũ/mới cho thay đổi dữ liệu nhạy cảm. |
| NFR-04 | EP-03 | FT-06 | US-06 | Giao diện tiếng Việt; thao tác xác nhận thu tiền hoàn thành trong tối đa 4 lần nhấp. |
