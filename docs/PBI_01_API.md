# API Quản lý căn hộ (PBI-01 / US-01)

Base URL: `http://localhost:8080/api/apartments`

Tất cả request và response dùng JSON. Tên enum phải viết đúng chữ hoa như dưới đây.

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
| `roomNumber` | string | Mã phòng, bắt buộc, không trùng, tối đa 20 ký tự. Khoảng trắng đầu/cuối bị bỏ đi |
| `floor` | number | Số tầng, bắt buộc |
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

Frontend nên phân loại lỗi theo **HTTP status code** và hiển thị trường `message` cho người dùng. Trường `error` hiện chưa phân biệt được mọi trường hợp; ví dụ lỗi `409` vẫn có `error` là `BAD_REQUEST`.

| Mã | Khi nào | `message` |
|---|---|---|
| `400` | Thiếu `roomNumber` hoặc `floor` | Số phòng và tầng không được để trống |
| `400` | `roomNumber` dài hơn 20 ký tự | Số phòng không được vượt quá 20 ký tự |
| `400` | Thiếu `areaM2` hoặc `areaM2 <= 0` | Diện tích phải lớn hơn 0 |
| `400` | `areaM2` có hơn 2 chữ số thập phân | Diện tích chỉ được có tối đa 2 chữ số thập phân |
| `400` | `areaM2` lớn hơn 99999999.99 | Diện tích không được vượt quá 99999999.99 m² |
| `400` | `PUT` thiếu `roomType` | Loại phòng không được để trống |
| `400` | Giá trị enum sai, sai kiểu dữ liệu, JSON sai cú pháp | Dữ liệu không hợp lệ / Body không phải JSON hợp lệ hoặc rỗng |
| `404` | Không tìm thấy căn hộ | Không tìm thấy căn hộ với ID: {id} |
| `409` | `roomNumber` trùng với căn hộ khác | Số phòng đã tồn tại |
| `409` | `DELETE` căn hộ đang có cư dân ở | Không thể xóa căn hộ đang có cư dân sinh sống |
| `409` | `DELETE` căn hộ đã có lịch sử cư trú, sở hữu hoặc đóng góp | Không thể xóa căn hộ đã có lịch sử cư trú, sở hữu hoặc đóng góp |
| `409` | `DELETE` khi dữ liệu khác vẫn tham chiếu căn hộ | Không thể xóa căn hộ đang được dữ liệu khác tham chiếu |
