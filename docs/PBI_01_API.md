# API Quản lý căn hộ (PBI-01 / US-01)

Base URL: `http://localhost:8080/api/apartments`

Tất cả request và response dùng JSON. Tên enum phải viết đúng chữ hoa như dưới đây.

**Xác thực:** hiện API này chưa yêu cầu đăng nhập (`SecurityConfig` đang `permitAll`). Phân quyền theo vai trò thuộc PBI-10 (US-10); khi PBI-10 hoàn thành, frontend cần gửi header `Authorization: Bearer <token>` và xử lý thêm `401`/`403`.

## Đối tượng căn hộ

```json
{
  "id": 1,
  "roomNumber": "A101",
  "floor": 1,
  "areaM2": 75.5,
  "roomType": "RESIDENTIAL",
  "status": "EMPTY",
  "createdAt": "2026-12-09T10:00:00"
}
```

| Trường | Kiểu | Ghi chú |
|---|---|---|
| `id` | number | Do server sinh |
| `roomNumber` | string | Mã phòng, bắt buộc, không trùng, tối đa 20 ký tự. Khoảng trắng đầu/cuối bị bỏ đi. Phân biệt chữ hoa/thường: `a101` và `A101` là hai mã khác nhau |
| `floor` | number | Số tầng, bắt buộc, số nguyên (chấp nhận `0` và số âm cho tầng trệt/tầng hầm) |
| `areaM2` | number | Diện tích m², bắt buộc, lớn hơn 0, tối đa 2 chữ số thập phân |
| `roomType` | enum | `KIOT`, `PODIUM`, `RESIDENTIAL`, `PENTHOUSE` |
| `status` | enum | Chỉ đọc. `OCCUPIED` nếu đang có cư dân ở, ngược lại `EMPTY`. Server tự tính, client không gửi |
| `createdAt` | string | Thời điểm tạo, do server sinh |

## Endpoint

### Lấy danh sách căn hộ

`GET /api/apartments` → `200 OK`, mảng căn hộ sắp theo tầng rồi mã phòng.

### Xem một căn hộ

`GET /api/apartments/{id}` → `200 OK`, hoặc `404` nếu không tồn tại.

### Thêm căn hộ

`POST /api/apartments`

```json
{ "roomNumber": "A101", "floor": 1, "areaM2": 75.5, "roomType": "RESIDENTIAL" }
```

- `roomType` không gửi thì mặc định `RESIDENTIAL`.
- Căn hộ mới luôn có `status` là `EMPTY`.
- Thành công: `201 Created`, body là căn hộ vừa tạo, header `Location` là URL đầy đủ của căn hộ mới, ví dụ `http://localhost:8080/api/apartments/1`.

### Sửa căn hộ

`PUT /api/apartments/{id}`. Đây là thay thế toàn bộ nên phải gửi đủ cả 4 trường:

```json
{ "roomNumber": "A101", "floor": 1, "areaM2": 80.0, "roomType": "RESIDENTIAL" }
```

Thành công: `200 OK`, body là căn hộ sau khi sửa.

Được sửa cả căn hộ đang có cư dân ở. `status` không sửa được qua API này vì nó được suy ra từ cư trú (thêm/chuyển đi cư dân ở API cư dân). Đổi `areaM2` không làm thay đổi hóa đơn đã lập, vì mỗi dòng hóa đơn lưu lại diện tích tại thời điểm lập (xem `DATABASE_SCHEMA.md`).

### Xóa căn hộ

`DELETE /api/apartments/{id}` → `204 No Content`, không có body.

Chỉ xóa được căn hộ chưa từng phát sinh dữ liệu: không có cư dân đang ở, chưa có lịch sử cư trú (kể cả người đã chuyển đi), lịch sử sở hữu hay khoản đóng góp. Các lịch sử này phải được giữ lại nên căn hộ đã có chúng không xóa được.

## Lỗi

Mọi lỗi đều có chung một dạng body (`ErrorResponse` của backend):

```json
{
  "error": "RESOURCE_NOT_FOUND",
  "message": "Không tìm thấy căn hộ với ID: 99",
  "timestamp": "2026-12-09T10:00:00",
  "details": []
}
```

Frontend nên phân loại lỗi theo **HTTP status code** và hiển thị trường `message` cho người dùng. Trường `error` là mã lỗi dạng chữ, dùng khi cần phân biệt chi tiết hơn (ví dụ JSON sai cú pháp và sai kiểu dữ liệu cùng là `400`). Với lỗi sai kiểu hoặc sai enum, `details` cho biết trường bị lỗi: `[{"field": "roomType", "code": "INVALID_TYPE", "message": "Sai kiểu dữ liệu"}]`.

| Mã | `error` | Khi nào | `message` |
|---|---|---|---|
| `400` | `BAD_REQUEST` | Thiếu `roomNumber` hoặc `floor` | Số phòng và tầng không được để trống |
| `400` | `BAD_REQUEST` | `roomNumber` dài hơn 20 ký tự | Số phòng không được vượt quá 20 ký tự |
| `400` | `BAD_REQUEST` | Thiếu `areaM2` hoặc `areaM2 <= 0` | Diện tích phải lớn hơn 0 |
| `400` | `BAD_REQUEST` | `areaM2` có hơn 2 chữ số thập phân | Diện tích chỉ được có tối đa 2 chữ số thập phân |
| `400` | `BAD_REQUEST` | `areaM2` lớn hơn 99999999.99 | Diện tích không được vượt quá 99999999.99 m² |
| `400` | `BAD_REQUEST` | `PUT` thiếu `roomType` | Loại phòng không được để trống |
| `400` | `VALIDATION_FAILED` | Giá trị enum sai hoặc sai kiểu dữ liệu | Dữ liệu không hợp lệ |
| `400` | `MALFORMED_REQUEST` | Body rỗng hoặc JSON sai cú pháp | Body không phải JSON hợp lệ hoặc rỗng |
| `404` | `RESOURCE_NOT_FOUND` | Không tìm thấy căn hộ | Không tìm thấy căn hộ với ID: {id} |
| `409` | `CONFLICT` | `roomNumber` trùng với căn hộ khác | Số phòng đã tồn tại |
| `409` | `CONFLICT` | `DELETE` căn hộ đang có cư dân ở | Không thể xóa căn hộ đang có cư dân sinh sống |
| `409` | `CONFLICT` | `DELETE` căn hộ đã có lịch sử cư trú, sở hữu hoặc đóng góp | Không thể xóa căn hộ đã có lịch sử cư trú, sở hữu hoặc đóng góp |
| `409` | `CONFLICT` | `DELETE` khi dữ liệu khác vẫn tham chiếu căn hộ | Không thể xóa căn hộ đang được dữ liệu khác tham chiếu |
