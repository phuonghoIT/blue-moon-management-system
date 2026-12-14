# Backend - Blue Moon Management System

## 0. Trang thai doi chieu source (cap nhat 2026-12-14)

Tai lieu duoc doi chieu truc tiep voi ma nguon hien tai trong `backend/src/main/java` va `backend/pom.xml`:

| Nhom chuc nang | Trang thai |
|---|---|
| Căn hộ | Da co CRUD REST `/api/apartments` |
| Cư dân/cư trú | Da co tạo, danh sách, xem, PATCH, xóa mềm `/api/residents`; create/update/delete ghi audit log |
| Sở hữu căn hộ | Đã có API xem lịch sử, tạo ownership, chuyển chủ và đóng ownership `/api/ownerships` |
| Cấu hình phí | Da co current, history, create/cap nhat `/api/fee-configs` |
| Chiến dịch | Da co tạo, danh sách, xem và đổi trạng thái `/api/campaigns` |
| Đóng góp | Da co tạo, danh sách, xem và đổi trạng thái `/api/contributions` |
| Đăng nhập JWT | Da co `/api/auth/login` va Bearer filter |
| Hóa đơn định kỳ | Đã có tạo bảng kê theo tháng cho căn hộ có chủ sở hữu hiệu lực ở đầu kỳ; gồm phí theo m², xe đăng ký giao với tháng và điện/nước/internet |
| V2 phương tiện/tiện ích | Đã có quản lý đăng ký xe và nhập tiền tiện ích theo căn hộ/kỳ; khoản chưa nhập mặc định bằng 0 khi lập hóa đơn |
| Thanh toán/biên lai | Đã có ghi nhận tiền mặt/chuyển khoản, phân bổ vào hóa đơn/đóng góp, audit và xuất PDF |
| Tra cứu lịch sử/công nợ | Đã có API riêng cho manager và cư dân; lọc kỳ, căn hộ, trạng thái và còn nợ |
| Báo cáo/export | Đã có báo cáo thu-chi và export nhân khẩu PDF/XLSX |
| Khoản chi | Đã có ghi nhận và truy vấn theo ngày; chỉ manager, có audit log |
| Tạo tài khoản/đổi mật khẩu | Đã có manager-provisioned account và đổi mật khẩu cá nhân |
| Phân quyền theo URL/vai trò | Đã bật xác thực mặc định và role checks cho API hiện có; resident data có endpoint riêng |

## 1. Tong quan

Backend la ung dung REST API quan ly cu dan va can ho, duoc viet bang Java va Spring Boot. Ma nguon nam trong `backend/`; package goc la `com.example.demo`.

Theo source hiện tại, backend đã có REST API cho căn hộ, cư dân/cư trú, ownership, cấu hình phí, chiến dịch/đóng góp, phương tiện, tiện ích, hóa đơn, thanh toán, khoản chi, báo cáo và export nhân khẩu. Hệ thống chỉ có hai role `MANAGER` và `RESIDENT`; các nghiệp vụ quản trị/kế toán/thu quỹ do `MANAGER` thực hiện. Resident xem dữ liệu thuộc căn hộ đang cư trú hoặc đang sở hữu.

### Giao diện frontend hiện có

Frontend là ứng dụng React 19/Vite trong `frontend/`, gọi API qua Axios và tự đính kèm Bearer token cho các request cần xác thực. Các màn hình hiện có:

| Màn hình | Chức năng |
|---|---|
| Căn hộ | CRUD căn hộ; xem lịch sử sở hữu, thêm chủ sở hữu, chuyển chủ và đóng quyền sở hữu |
| Nhân khẩu | Manager quản lý hồ sơ cư trú và xuất danh sách PDF/XLSX; cư dân xem các residency hiện hành của mình |
| Biểu phí | Manager xem/sửa biểu phí, xem lịch sử và lập hóa đơn theo tháng/năm; cư dân chỉ xem biểu phí và lịch sử |
| Quỹ đóng góp | Manager quản lý chiến dịch và khoản đóng góp; cư dân xem chiến dịch và khoản đóng góp thuộc hộ mình |
| Phí gửi xe và tiện ích V2 | Manager đăng ký/ngừng phương tiện, nhập tiền điện/nước/internet theo căn hộ và kỳ thu |
| Lịch sử nộp phí | Tra cứu công nợ, hóa đơn, lịch sử thanh toán và mở PDF biên lai; manager có thêm luồng ghi nhận thanh toán |
| Báo cáo tài chính | Xem và xuất PDF báo cáo thu-chi, ghi nhận khoản chi |
| Tài khoản | Đăng nhập, manager tạo tài khoản và người dùng đổi mật khẩu |

Luồng ghi nhận thanh toán cho manager cho phép chọn căn hộ, chọn các hóa đơn/khoản đóng góp còn nợ hoặc chiến dịch đang mở, nhập số tiền phân bổ, chọn tiền mặt/chuyển khoản và mở PDF biên lai sau khi thành công.

Hóa đơn định kỳ chỉ được tạo cho căn hộ có chủ sở hữu hiệu lực tại ngày đầu kỳ thu và diện tích lớn hơn 0. Căn `EMPTY` vẫn được tính nếu có chủ sở hữu. Hóa đơn ghi snapshot chủ sở hữu, đơn giá, diện tích, số phương tiện và tiền tiện ích tại kỳ đó. Phí gửi xe tính đủ tháng nếu thời gian đăng ký giao với bất kỳ ngày nào trong tháng (xe máy 70.000 VNĐ/tháng, ô tô 1.200.000 VNĐ/tháng); tiền điện, nước và internet do Manager nhập theo từng căn hộ. Khoản tiện ích chưa nhập được tính bằng 0.

Giao diện ownership gợi ý hồ sơ cư dân hiện hành và cho phép nhập `personId` thủ công. Backend yêu cầu `personId` phải tồn tại trong `people`; hiện chưa có màn hình frontend riêng để tìm kiếm/tạo hồ sơ người không cư trú.

## 2. Cong nghe

- Java 17.
- Spring Boot 4.1.1, build bang Maven.
- Spring Web MVC cho REST API.
- Spring Data JPA va Hibernate cho truy cap du lieu.
- PostgreSQL JDBC driver.
- Spring Security cho stateless security va method authorization; BCrypt `PasswordEncoder`; JJWT 0.12.6 de tao va xac minh JWT.
- Spring Validation duoc dung tai mot so request DTO/controller thong qua annotation va `@Valid`.
- Lombok cho getter/setter, constructor va builder.

## 3. Cau truc ma nguon

```text
backend/
├── pom.xml
└── src/
    ├── main/
    │   ├── java/com/example/demo/
    │   │   ├── config/       # Cau hinh CORS, security, password encoder va time
    │   │   ├── controller/   # REST controllers
    │   │   ├── dto/          # Du lieu request/response
    │   │   ├── entity/       # JPA entities va enums
    │   │   ├── exception/    # Exception rieng
    │   │   ├── repository/   # Spring Data repositories
    │   │   ├── service/      # Xu ly nghiep vu va JWT
    │   │   ├── security/     # JWT authentication filter
    │   │   └── DemoApplication.java
    │   └── resources/
    │       └── application.properties
    └── test/
        └── java/com/example/demo/
```

Luong xu ly chinh:

```text
HTTP request -> Controller -> Service -> Repository -> PostgreSQL
                                  |
                                  +-> Entity / DTO mapping
```

## 4. Mo hinh du lieu

### Apartment

Entity `Apartment` map toi bang `apartments`:

| Truong         | Mo ta                                                                         |
| -------------- | ----------------------------------------------------------------------------- |
| `id`         | Khoa chinh tu tang                                                            |
| `roomNumber` | So can ho, bat buoc va duy nhat, toi da 20 ky tu                              |
| `floor`      | Tang, bat buoc                                                                |
| `areaM2`     | Dien tich m², `BigDecimal`, bat buoc                                       |
| `roomType`   | Loai can ho, mac dinh `RESIDENTIAL`                                         |
| `status`     | Gia tri `@Transient`, tinh tu cu tru hien hanh: `OCCUPIED` hoac `EMPTY` |
| `createdAt`  | Thoi diem tao, gan truoc khi insert                                           |
| `residents`  | Danh sach `Residencies`, quan he mot-nhieu                                  |

Enum:

- `ApartmentRoomType`: `KIOT`, `PODIUM`, `RESIDENTIAL`, `PENTHOUSE`.
- `ApartmentStatus`: `OCCUPIED`, `EMPTY`.

### People va residencies

Thong tin ca nhan duoc luu trong entity `People` (bang `people`); lich su cu tru duoc luu rieng trong entity `Residencies` (bang `residencies`). `ResidentService` map cac entity nay sang resident DTO cho API cu dan.

`People` gom `fullName`, `nationalId`, `dateOfBirth`, `phoneNumber`, `gender` va `createdAt`. `nationalId` unique neu duoc cung cap.

`Residencies` gom cac truong:

| Truong                     | Mo ta                                                      |
| -------------------------- | ---------------------------------------------------------- |
| `id`                     | Khoa chinh tu tang                                         |
| `person`                 | Quan he nhieu-mot toi `People`, bat buoc                 |
| `apartment`              | Quan he nhieu-mot toi `Apartment`, bat buoc              |
| `relationshipWithHead`   | Quan he voi chu ho, bat buoc, toi da 50 ky tu              |
| `isHouseholdHead`        | Co phai chu ho khong, mac dinh `false`                   |
| `residenceStatus`        | Tinh trang cu tru, bat buoc, mac dinh `PERMANENT`        |
| `validFrom`, `validTo` | Khoang thoi gian cu tru; `validTo=null` la chua ket thuc |
| `createdAt`              | Thoi diem tao, gan truoc khi insert                        |

Enum:

- `Gender`: `MALE`, `FEMALE`, `OTHER`.
- `ResidenceStatus`: `PERMANENT`, `TEMPORARY`, `ABSENT`, `MOVED_OUT`.

`MOVED_OUT` duoc su dung cho cu dan da chuyen di. `Residencies.isCurrent()` xem mot dong la hien hanh khi `validTo == null` va trang thai khong phai `MOVED_OUT`.

### So huu can ho

`ApartmentOwnership` map toi `apartment_ownerships`, luu `person`, `apartment`, `validFrom`, `validTo` va `createdAt`. Chu so huu hien tai duoc tinh tu dong so huu chua co `validTo`; khong suy ra chu so huu tu chu ho.

Tạo, chuyển hoặc đóng ownership ghi `AuditLog` với `entityType=APARTMENT_OWNERSHIP`; chỉ manager được thao tác qua REST API.

### Tai khoan

Entity `User` map toi `app_users`, gom `username` unique, `passwordHash`, lien ket mot-mot tuy chon toi `People`, `role`, `active`, `createdAt` va `updatedAt`. Source hien chi cho phep hai role `MANAGER` (quản trị) va `RESIDENT` (người dân). Chi hash BCrypt duoc luu, khong luu mat khau goc.

### Danh muc va don gia

`FeeType` map toi `fee_types`; hai ma phi bat buoc hien dung la `SERVICE_FEE` va `MANAGEMENT_FEE`. `FeeRate` map toi `fee_rates`, luu `ratePerM2` bang `NUMERIC(14,2)` va khoang `effectiveFrom`/`effectiveTo`; `effectiveTo=null` la khoang dang mo.

### Dot dong gop va audit

`Campaign` map toi `campaigns`; `Contribution` map toi `contributions` va lien ket mot dot voi mot can ho. Trang thai mac dinh cua campaign la `OPEN`, cua contribution la `PENDING`. `AuditLog` map toi `audit_logs`, luu gia tri cu/moi dang JSONB cho thay doi cau hinh phi.

### Quan he

Mot can ho co nhieu dong cu tru va lich su so huu. Trang thai can ho (`OCCUPIED`/`EMPTY`) la gia tri `@Transient`, duoc tinh tu cac dong cu tru hien hanh; khong duoc luu thanh cot trong bang `apartments`.

`Apartment.areaM2` la `BigDecimal`, bat buoc va duoc map toi cot `area_m2`. API CRUD can ho đã được triển khai trong `ApartmentController`.

## 5. REST API hien co

### 5.1. Can ho (PBI-01)

Base path: `/api/apartments`.

| Method | Endpoint | Mo ta | Thanh cong |
|---|---|---|---|
| `GET` | `/api/apartments` | Lay danh sach can ho, sap theo `floor` roi `roomNumber` | `200 OK` |
| `GET` | `/api/apartments/{id}` | Xem mot can ho | `200 OK` |
| `POST` | `/api/apartments` | Tao can ho moi | `201 Created` + header `Location` |
| `PUT` | `/api/apartments/{id}` | Thay the toan bo thong tin can ho | `200 OK` |
| `DELETE` | `/api/apartments/{id}` | Xoa vat ly can ho | `204 No Content` |

Chi tiet hanh vi:

- `POST` va `PUT` yeu cau `roomNumber`, `floor`, `areaM2`; thieu tra `400`. `PUT` con bat buoc `roomType`.
- `roomNumber` duoc trim khoang trang dau/cuoi truoc khi kiem tra va luu; dai hon 20 ky tu tra `400`; trung voi can ho khac tra `409`. Service luu bang `saveAndFlush` va doi `DataIntegrityViolationException` thanh `409`, nen hai request trung so phong gui dong thoi khong lam lot loi `500`.
- `areaM2` phai lon hon 0, toi da 2 chu so thap phan va khong vuot `99999999.99` (gioi han cot `NUMERIC(10,2)`); sai tra `400`.
- `POST` khong nhan `status`: can ho moi chua co cu tru nen luon la `EMPTY`. `roomType` khong truyen thi mac dinh `RESIDENTIAL`.
- `DELETE` tra `409` neu can ho dang `OCCUPIED`, hoac da co lich su cu tru (ke ca `MOVED_OUT`), lich su so huu hay khoan dong gop: cac bang nay co `apartment_id NOT NULL` va lich su phai duoc giu lai. Neu bang khac con tham chieu luc flush, service cung tra `409` thay vi `500`.
- `GET /api/apartments` nap kem danh sach cu tru trong cung mot query (`@EntityGraph` tren `findAll(Sort)` cua `ApartmentRepository`) de tinh `status` cho tung can ho ma khong bi loi N+1 query.
- Khong tim thay can ho: `ResourceNotFoundException` -> `404`. Loi `400`/`409` dung `ResponseStatusException`. Ca hai deu duoc `GlobalExceptionHandler` chuyen thanh body `ErrorResponse` (`error`, `message`, `timestamp`, `details`), trong do `message` la thong bao tieng Viet.

### 5.2. Cu dan

Base path: `/api/residents`

| Method     | Endpoint                            | Mo ta                                        |
| ---------- | ----------------------------------- | -------------------------------------------- |
| `POST`   | `/api/residents`                  | Tao cu dan moi                               |
| `GET`    | `/api/residents`                  | Lay danh sach cu dan chua chuyen di          |
| `GET`    | `/api/residents?apartmentId={id}` | Lay cu dan chua chuyen di cua mot can ho     |
| `GET`    | `/api/residents/{id}`             | Tim cu dan theo ID                           |
| `PATCH`  | `/api/residents/{id}`             | Cap nhat mot phan thong tin cu dan           |
| `DELETE` | `/api/residents/{id}`             | Xoa mem cu dan bang trang thai `MOVED_OUT` |
| `GET`    | `/api/residents/me`               | Cư dân xem hồ sơ cư trú hiện tại của mình     |

### Chi tiet hanh vi

- `POST` yeu cau `fullName`, `relationshipWithHead` va `apartmentId`; neu thieu mot trong cac truong nay thi tra `400 Bad Request`.
- `POST` tra `201 Created`, body la cu dan vua tao. `isHouseholdHead` mac dinh `false`, `residenceStatus` mac dinh `PERMANENT`; controller chua tao header `Location`.
- `POST` tra `404 Not Found` neu khong tim thay can ho. Neu nguoi co CCCD nay da co cu tru dang hieu luc, tra `409 Conflict`; neu khong, ho so `People` co the duoc dung lai.
- `GET /api/residents` va truy van co `apartmentId` deu loai tru cu dan co `residenceStatus=MOVED_OUT`.
- `GET /api/residents/{id}` hien khong loc `MOVED_OUT`, nen van co the tra ve cu dan da chuyen di.
- `PATCH` bo qua cac truong co gia tri `null`. Cac truong duoc cap nhat la `fullName`, `dateOfBirth`, `gender`, `phoneNumber`, `relationshipWithHead`, `isHouseholdHead`, `residenceStatus`.
- `PATCH` khong cap nhat `nationalId` hoac `apartmentId`, du hai truong nay co trong `ResidentRequestDTO`.
- `PATCH` tu choi cu dan da chuyen di. Khi khong tim thay cu dan hoac cu dan da chuyen di, service hien nem `RuntimeException`.
- `DELETE` danh dau `MOVED_OUT` va dien `validTo`; neu khong tim thay cu tru hien hanh, service nem `RuntimeException` (chua duoc chuan hoa thanh response 404).
- Xoa mem cap nhat ban ghi thay vi xoa vat ly. Khi thanh cong, endpoint tra `204 No Content`.
- Tạo, cập nhật và chuyển đi ghi `AuditLog` (`entityType=RESIDENCY`) với người thao tác cùng ảnh chụp giá trị cũ/mới; ghi audit và thay đổi cư trú nằm trong cùng transaction.

Vi du:

```bash
curl "http://localhost:8080/api/residents"
curl "http://localhost:8080/api/residents?apartmentId=1"
curl "http://localhost:8080/api/residents/1"
```

Tao cu dan:

```bash
curl -X POST "http://localhost:8080/api/residents" \
  -H "Content-Type: application/json" \
  -d '{
    "apartmentId": 1,
    "fullName": "Nguyen Van A",
    "nationalId": "012345678901",
    "dateOfBirth": "1990-01-15",
    "gender": "MALE",
    "phoneNumber": "0900000000",
    "relationshipWithHead": "CHU HO",
    "isHouseholdHead": true,
    "residenceStatus": "PERMANENT"
  }'
```

Cap nhat mot phan:

```bash
curl -X PATCH "http://localhost:8080/api/residents/1" \
  -H "Content-Type: application/json" \
  -d '{"phoneNumber":"0900000000","residenceStatus":"TEMPORARY"}'
```

Ten enum trong JSON phai khop voi ten enum trong Java, vi du `FEMALE`, `PERMANENT` hoac `RESIDENTIAL`.

### So huu can ho

Base path: `/api/ownerships` (chi `MANAGER`).

| Method | Endpoint | Mo ta |
|---|---|---|
| `GET` | `/api/ownerships?apartmentId=&personId=` | Xem lịch sử, có thể lọc theo căn hộ/người |
| `GET` | `/api/ownerships/{id}` | Xem một bản ghi |
| `POST` | `/api/ownerships` | Tạo ownership nếu căn hộ chưa có chủ hiện tại |
| `POST` | `/api/ownerships/transfer` | Đóng ownership hiện tại rồi tạo chủ mới |
| `PATCH` | `/api/ownerships/{id}/close` | Đóng ownership đang hiệu lực |

Tạo, chuyển và đóng ownership đều ghi `AuditLog` (`entityType=APARTMENT_OWNERSHIP`). `validFrom` bỏ trống mặc định là ngày hiện tại; khi chuyển chủ, ngày bắt đầu mới phải sau ngày bắt đầu của chủ hiện tại.

### Cau hinh phi (PBI-03)

Base path: `/api/fee-configs`

| Method   | Endpoint                                    | Mo ta                                                   |
| -------- | ------------------------------------------- | ------------------------------------------------------- |
| `GET`  | `/api/fee-configs/current`                | Lay don gia phi dich vu va phi quan ly dang co hieu luc |
| `POST` | `/api/fee-configs`                        | Tao/cap nhat cau hinh cho ky tiep theo                  |
| `GET`  | `/api/fee-configs/history?page=0&size=10` | Xem lich su thay doi co phan trang                      |

`POST` nhan `serviceFee` trong khoang 2.500-16.500 va `managementFee` tu 7.000 tro len (VNĐ/m²). Don gia moi co hieu luc tu ngay dau thang tiep theo theo mui gio `Asia/Ho_Chi_Minh`; neu ca hai don gia khong thay doi, API tra `409 Conflict`. `GET current` tra `404` neu chua co du ca hai don gia dang hieu luc. Thay doi duoc ghi vao `audit_logs`.

### Dot dong gop (PBI-04)

Base path: `/api/campaigns`

| Method    | Endpoint                       | Mo ta                                     |
| --------- | ------------------------------ | ----------------------------------------- |
| `POST`  | `/api/campaigns`             | Tao dot dong gop, tra `201 Created`     |
| `GET`   | `/api/campaigns`             | Liet ke, co the loc bang `?status=OPEN` |
| `GET`   | `/api/campaigns/{id}`        | Lay chi tiet dot                          |
| `PATCH` | `/api/campaigns/{id}/status` | Cap nhat trang thai                       |

Base path: `/api/contributions`

| Method    | Endpoint                                                | Mo ta                                                             |
| --------- | ------------------------------------------------------- | ----------------------------------------------------------------- |
| `POST`  | `/api/contributions`                                  | Tao khoan dong gop cho campaign va apartment, tra `201 Created` |
| `GET`   | `/api/contributions?campaignId={id}&apartmentId={id}` | Liet ke va loc khoan dong gop                                     |
| `GET`   | `/api/contributions/mine`                         | Cư dân xem đóng góp thuộc căn hộ của mình                         |
| `GET`   | `/api/contributions/{id}`                             | Lay chi tiet khoan dong gop                                       |
| `PATCH` | `/api/contributions/{id}/status`                      | Cap nhat trang thai                                               |

Các endpoint campaign yêu cầu đăng nhập; tạo/cập nhật campaign chỉ dành cho `MANAGER`. API contributions tổng quát chỉ dành cho `MANAGER`; cư dân chỉ dùng `/api/contributions/mine` để xem khoản đóng góp thuộc căn hộ đang cư trú.

### Hoa don, thanh toan va cong no (PBI-05/06/07)

| Method | Endpoint | Quyền | Mô tả |
|---|---|---|---|
| `POST` | `/api/invoices/generate` | `MANAGER` | Lập hóa đơn chính theo `billingYear`/`billingMonth`, chặn lập trùng và snapshot các khoản |
| `GET` | `/api/invoices` | `MANAGER` | Lọc theo `year`, `month`, `apartmentId`, `status`, `outstandingOnly`; có phân trang |
| `GET` | `/api/invoices/mine` | `RESIDENT` | Lịch sử hóa đơn của căn hộ cư trú hoặc sở hữu hiện hành; hỗ trợ kỳ và trạng thái |
| `GET` | `/api/payments/apartments/{id}/payable-items` | `MANAGER` | Hóa đơn và đóng góp còn phải thu của căn hộ |
| `POST` | `/api/payments` | `MANAGER` | Ghi nhận tiền mặt/chuyển khoản, phân bổ khoản thu, lưu người thu và audit |
| `GET` | `/api/payments` | `MANAGER` | Lọc lịch sử theo căn hộ/khoảng ngày; có phân trang |
| `GET` | `/api/payments/mine` | `RESIDENT` | Lịch sử thanh toán thuộc căn hộ cư trú hoặc sở hữu hiện hành |
| `GET` | `/api/payments/{id}/receipt/pdf` | `MANAGER` | Xem/tải PDF biên lai |
| `GET` | `/api/payments/mine/{id}/receipt/pdf` | `RESIDENT` | Xem/tải PDF biên lai của chính hộ |

`InvoiceStatus` được suy ra từ tổng dòng hóa đơn và payment allocations đã xác nhận (`UNPAID`, `PARTIAL`, `PAID`). `outstandingOnly=true` lọc cả hóa đơn chưa trả và trả một phần ngay trong truy vấn phân trang.

### Phương tiện và khoản tiện ích (V2)

| Method | Endpoint | Quyền | Mô tả |
|---|---|---|---|
| `GET` | `/api/vehicles?apartmentId=` | `MANAGER` | Xem lịch sử đăng ký phương tiện, lọc theo căn hộ |
| `POST` | `/api/vehicles` | `MANAGER` | Đăng ký xe máy/ô tô cho căn hộ |
| `PATCH` | `/api/vehicles/{id}/close` | `MANAGER` | Kết thúc đăng ký xe; giữ lịch sử |
| `GET` | `/api/utility-charges?apartmentId=&year=&month=` | `MANAGER` | Xem các khoản điện/nước/internet; chưa có dữ liệu trả về 0 |
| `PUT` | `/api/utility-charges` | `MANAGER` | Ghi/cập nhật tiền tiện ích theo căn hộ và kỳ thu |

Khi lập hóa đơn, xe được tính đủ tháng nếu thời hạn đăng ký giao với bất kỳ ngày nào trong tháng. Đăng ký xe sau khi hóa đơn đã tạo sẽ bổ sung dòng phí vào hóa đơn chưa thanh toán đủ; nếu hóa đơn đã thanh toán đủ, hệ thống tạo hóa đơn điều chỉnh riêng cùng kỳ. Nếu chưa có bản ghi tiện ích cho căn hộ/kỳ thu, hệ thống tạo các dòng điện/nước/internet bằng 0. Khi Manager cập nhật tiền tiện ích sau khi hóa đơn đã lập, service đồng bộ các dòng tương ứng vào hóa đơn chưa trả đủ hoặc tạo adjustment cùng kỳ nếu các hóa đơn đã trả đủ; không cho giảm tổng hóa đơn xuống thấp hơn số đã thu. Các khoản V2 trở thành dòng của hóa đơn nên payment vẫn phân bổ vào invoice như trước.

Khi ghi payment, service lấy PostgreSQL transaction-scoped advisory lock theo căn hộ trước khi tính công nợ và ghi allocation. Lock key là `bigint` hash của namespace `payments` cùng `apartmentId`, giúp serialize các request thu tiền đồng thời trên cùng căn hộ. Integration test kiểm tra lock với ID kiểu `bigint`.

### Bao cao va xuat du lieu (PBI-08)

| Method | Endpoint | Quyền | Mô tả |
|---|---|---|---|
| `POST` | `/api/expenses` | `MANAGER` | Ghi nhận khoản chi; mỗi khoản có người tạo và AuditLog |
| `GET` | `/api/expenses?fromDate=&toDate=` | `MANAGER` | Danh sách khoản chi có phân trang |
| `GET` | `/api/reports/financial?fromDate=&toDate=` | `MANAGER` | Tổng thu từ payment xác nhận, tổng chi, thuần và số lượng giao dịch/khoản chi |
| `GET` | `/api/reports/financial/export.pdf?fromDate=&toDate=` | `MANAGER` | Xuất PDF tổng hợp thu, chi, thuần và số lượng giao dịch trong kỳ |
| `GET` | `/api/reports/residents/export.pdf` | `MANAGER` | PDF danh sách nhân khẩu hiện đang cư trú, gồm mã phòng, họ tên, ngày sinh, CCCD và tình trạng |
| `GET` | `/api/reports/residents/export.xlsx` | `MANAGER` | XLSX danh sách nhân khẩu hiện đang cư trú, có lọc và cố định hàng tiêu đề |

Khoảng ngày báo cáo tính inclusive theo `Asia/Ho_Chi_Minh`. Financial PDF hiển thị tổng thu, tổng chi, thuần và số lượng giao dịch; PDF/XLSX nhân khẩu xuất cùng tập cư dân hiện đang cư trú.

### Dang nhap va JWT (PBI-09/10)

Base path: `/api/auth`

| Method | Endpoint | Mo ta |
|---|---|---|
| `POST` | `/api/auth/login` | Dang nhap bang username/password, tra access token va thong tin user |
| `POST` | `/api/auth/accounts` | Tạo tài khoản; chỉ `MANAGER`, role `RESIDENT` phải gắn `personId` |
| `POST` | `/api/auth/change-password` | Người dùng đã đăng nhập đổi mật khẩu của chính mình |

Login nhận `username` và `password`; response gồm `accessToken`, `tokenType`, `expiresInSeconds`, `userId`, `username`, `role`. Tài khoản không tồn tại, inactive hoặc sai password nhận `401`; input không hợp lệ nhận `400`. Password được lưu bằng BCrypt.

Tạo account nhận `username`, `password`, `role`, và `personId` tùy chọn. Self-registration không được mở. Tài khoản `MANAGER` đầu tiên phải được provision qua quy trình quản trị database đáng tin cậy; sau đó manager mới có thể tạo các account khác. Không đưa mật khẩu mặc định vào source hoặc tài liệu.

Đổi mật khẩu yêu cầu `currentPassword` và `newPassword` tối thiểu 8 ký tự; backend xác minh mật khẩu hiện tại, từ chối mật khẩu mới trùng mật khẩu cũ và lưu BCrypt hash. Token access hiện tại chưa bị revoke sau khi đổi mật khẩu, nên vẫn dùng được đến lúc hết hạn.

`JwtAuthenticationFilter` xác minh chữ ký/hạn JWT, tải account theo username từ DB, từ chối account inactive hoặc role trong token không còn khớp role hiện tại; sau đó gán authority `ROLE_<role>`. Vì filter đọc DB mỗi request, thay đổi role/active có hiệu lực với request tiếp theo. Filter bỏ qua token cho login và CORS preflight để token cũ/hết hạn không chặn đăng nhập lại.

### Ma trận quyền hiện hành

| Chức năng | MANAGER | RESIDENT |
|---|---|---|
| Login | Có | Có |
| Tạo account | Có | Không |
| Đổi mật khẩu của mình | Có | Có |
| Đọc và quản lý căn hộ | Có | Không |
| Đọc danh sách/chi tiết cư dân | Có | Không |
| Tạo/sửa/xóa cư trú | Có | Không |
| Đọc cư trú của chính mình | Không áp dụng | Có, qua `/api/residents/me` |
| Đọc campaign | Có | Có |
| Tạo/đổi trạng thái campaign | Có | Không |
| Quản lý contributions tổng quát | Có | Không |
| Đọc contributions thuộc hộ mình | Không áp dụng | Có, qua `/api/contributions/mine` |
| Đọc fee config | Có | Có |
| Tạo fee config | Có | Không |

`SecurityConfig` chỉ để public `POST /api/auth/login` và CORS preflight `OPTIONS`; tất cả request khác cần Bearer JWT. Các endpoint có `@PreAuthorize` áp role cụ thể như bảng trên. Dữ liệu cư dân không thể tra cứu bằng cách gửi `apartmentId` tùy ý với role `RESIDENT`; service lấy person/apartment từ account hiện tại.

## 6. DTO va repository

- `ResidentRequestDTO`: cac truong dau vao cho cu dan, gom ca `apartmentId` va `nationalId`; viec khai bao trong DTO khong co nghia la tat ca deu duoc `PATCH` ho tro.
- `ResidentResponseDTO`: du lieu cu dan tra ve, bao gom `apartmentId` thay vi serialize toan bo entity can ho.
- `ApartmentRequestDTO` va `ApartmentResponseDTO`: DTO can ho được controller và service map qua các endpoint `/api/apartments`.
- `ResidentRepository`: cac truy van Spring Data JPA tim cu dan theo can ho, CCCD va trang thai cu tru.
- `ApartmentRepository`: CRUD co ban, tim theo so can ho va kiem tra so can ho da ton tai.
- `FeeRateRepository`, `FeeTypeRepository`: truy van don gia theo loai phi va ngay hieu luc.
- `UserRepository`: tim tai khoan theo username.
- `CampaignRepository`, `ContributionRepository`: CRUD va truy van theo trang thai/dot/can ho.
- `UserLoginRequestDTO`/`UserLoginResponseDTO`: DTO dang nhap va token; response khong chua password hash.
- Cac DTO fee config, campaign va contribution: request/response cho API tuong ung.

## 7. Cau hinh va chay local

### Yeu cau

- JDK 17.
- Docker va Docker Compose neu muon chay PostgreSQL local theo cau hinh repository.

### Khoi dong database

Tai thu muc goc repository:

```bash
docker compose up -d
```

`docker-compose.yml` chay PostgreSQL 15, tao database `bluemoon_db`, expose port `5432` va luu du lieu trong Docker volume `postgres_data`. Cau hinh ket noi database trong `backend/src/main/resources/application.properties` can khop voi database nay.

Với database đã có dữ liệu, áp dụng migration V2 để tạo bảng phương tiện/tiện ích, thêm snapshot chủ sở hữu và mở rộng dòng hóa đơn:

```bash
docker compose exec -T postgres_db sh -c 'psql -U "$POSTGRES_USER" -d "$POSTGRES_DB"' \
  < backend/src/main/resources/db/manual/20261214_v2_billing.sql
```

Migration giữ nguyên invoice/payment đã có; các cột snapshot V2 của hóa đơn cũ để `NULL` và API vẫn trả dữ liệu từ snapshot cũ.

Để tạo bộ dữ liệu demo V2 sau khi schema được tạo mới:

```bash
docker compose exec -T postgres_db sh -c 'psql -v ON_ERROR_STOP=1 -U "$POSTGRES_USER" -d "$POSTGRES_DB"' \
  < backend/src/main/resources/db/manual/20261214_seed_v2_demo.sql
```

Sau đó đăng nhập bằng `manager / 123456` và gọi `POST /api/invoices/generate` với `{"billingYear":2027,"billingMonth":1}`. `ddl-auto=create` sẽ xóa và tạo lại schema mỗi lần khởi động; sau khi tạo schema và nạp data, đổi cấu hình sang `update` (hoặc `validate`) trước khi khởi động lại.

### Khoi dong backend

Tai thu muc goc repository:

```bash
./mvnw -f backend/pom.xml spring-boot:run
```

Backend mặc định chạy tại `http://localhost:8081`. Cấu hình database/JWT đọc từ file `.env` ở thư mục gốc hoặc biến môi trường có tiền tố `BLUEMOON_`; `BLUEMOON_JWT_SECRET` phải là secret Base64 đủ dài. Thời hạn token cấu hình bằng `BLUEMOON_JWT_EXPIRATION_MS` (mặc định 3.600.000 ms). Tạo `.env` từ `.env.example` trước khi chạy Compose/backend.

### Build va test

```bash
./mvnw -f backend/pom.xml test
```

Test hien co:

- `DemoApplicationTests.contextLoads`: kiem tra Spring context co the khoi dong (can PostgreSQL dang chay).
- `service/ApartmentServiceTest`: unit test nghiep vu can ho (Mockito, khong can database), chia thanh cac class `@Nested`.
- `controller/ApartmentControllerTest`: test tang HTTP cua API can ho (status code, header `Location`, body `ErrorResponse`) bang MockMvc standalone, khong can database.

Luu y: loc test bang `-Dtest=...` se khong chay cac test trong class `@Nested` (bao `Tests run: 0` cho `ApartmentServiceTest`), nen hay chay ca bo test bang lenh tren.

## 8. Cau hinh hien tai va luu y

Trong `application.properties`:

- JDBC URL ket noi PostgreSQL local tai port `5432`.
- `spring.jpa.hibernate.ddl-auto=update`: Hibernate tu dong cap nhat schema; chua thay Flyway/Liquibase.
- `spring.jpa.show-sql=true`: in SQL ra log.
- `server.port=8080`.
- Jackson va Hibernate dung timezone `Asia/Ho_Chi_Minh`.
- Không commit `.env`; dùng `BLUEMOON_JWT_SECRET` riêng cho từng môi trường và không dùng credentials local trong production.

`CorsConfig` dang ap dung cho tat ca path, cho phep moi origin pattern, cac HTTP method pho bien va moi header; dong thoi cho phep credentials. Can gioi han origin truoc khi dua vao moi truong production.

Spring Security stateless, mặc định yêu cầu xác thực và chỉ cho login/preflight public. Method authorization giới hạn vai trò trên các endpoint nghiệp vụ. `MANAGER` quản lý hóa đơn, thanh toán, khoản chi và báo cáo; `RESIDENT` chỉ đọc dữ liệu tự phục vụ thuộc residency hiện hành hoặc ownership hiện hành gắn với `User.person`.

Nếu database đã có account `ACCOUNTANT` hoặc `CASHIER`, chạy script một lần `backend/src/main/resources/db/manual/20261212_migrate_to_two_roles.sql` trước khi deploy source enum hai role; script chuyển các account này thành `MANAGER`.

Thong tin ket noi va secrets nen duoc quan ly qua environment variables hoac secret store theo tung moi truong; khong nen dung credentials mac dinh trong Compose cho production.

## 9. Cac diem chua hoan thien

- **EP-01 - Căn hộ và cư dân:** CRUD căn hộ đã có tại `/api/apartments`; Resident API đã có tạo/xem/PATCH/xóa mềm và ghi audit. `PATCH`/`DELETE` cư dân vẫn chưa chuẩn hóa lỗi không tìm thấy thành `404`.
- **EP-02 - Danh mục khoản thu:** Đã có cấu hình phí dịch vụ/phí quản lý, campaign và contribution. Thanh toán hỗ trợ phân bổ vào invoice và contribution.
- **EP-03 - Lập hóa đơn và thu phí:** Đã có lập hóa đơn chính cho căn hộ có chủ sở hữu hiệu lực tại đầu kỳ; đăng ký xe đến muộn được bổ sung vào hóa đơn chưa trả đủ hoặc tạo hóa đơn điều chỉnh cùng kỳ nếu hóa đơn đã trả đủ.
- **EP-04 - Tra cứu và báo cáo:** Đã có lịch sử invoice/payment cho Manager và Resident; self-service áp dụng cho căn hộ cư trú hoặc sở hữu hiện hành. Có báo cáo thu-chi và export nhân khẩu PDF/XLSX.
- **EP-05 - Tài khoản:** Đã có login, manager-provisioned account creation, đổi mật khẩu BCrypt, JWT và hai role `MANAGER`/`RESIDENT`. Chưa có refresh token hoặc revoke access token tức thời.
- **NFR-01 - Bảo mật:** Chỉ có role `MANAGER`/`RESIDENT`; controller invoice/payment/report/expense dùng role checks. Cư dân chỉ truy cập dữ liệu của mình qua endpoint `/me` và `/mine`.
- **NFR-02 - Hieu nang:** Chua co kiem thu/xac nhan muc tieu tim kiem va nap bang ke duoi 3 giay voi 10.000 ban ghi.
- **NFR-03 - Audit Trail:** Có audit cho cấu hình phí, batch tạo invoice, payment, khoản chi, cư trú, ownership, đăng ký xe và khoản tiện ích. Quản lý tài khoản chưa có audit log đầy đủ.
- **NFR-04 - Khả năng sử dụng:** Giao diện tiếng Việt; frontend hiện có luồng ghi nhận thanh toán, nhưng tiêu chí tối đa 4 thao tác và các luồng mới cần kiểm thử thủ công trên trình duyệt.
- Da co `GlobalExceptionHandler` cho validation, JSON khong hop le, fee config va `ResourceNotFoundException`; 401/403 security responses là JSON nhưng chưa đồng nhất hoàn toàn với `ErrorResponse`. `PATCH`/`DELETE` cư dân vẫn ném `RuntimeException` khi không tìm thấy cư trú, nên chưa trả 404 nhất quán.
- Chua co migration schema hoac cau hinh profiles rieng cho local/test/production; `ddl-auto=update` khong nen dung production.
- Test hiện có gồm controller/service căn hộ, `UserService`, JWT/method security, kiểm tra tổng thu-chi và tạo PDF nhân khẩu; vẫn cần kiểm thử hiệu năng truy vấn 10.000 bản ghi với PostgreSQL đại diện production.

## 10. Vi tri file quan trong

- `backend/pom.xml`: dependencies, Java version va cau hinh Maven.
- `backend/src/main/resources/application.properties`: cau hinh ung dung va datasource.
- `backend/src/main/java/com/example/demo/controller/ApartmentController.java`: REST endpoints can ho.
- `backend/src/main/java/com/example/demo/service/ApartmentService.java`: validate, kiem tra trung `roomNumber`, chan xoa can ho co cu dan/lich su va map DTO.
- `backend/src/main/java/com/example/demo/controller/ResidentController.java`: REST endpoints cu dan.
- `backend/src/main/java/com/example/demo/service/ResidentService.java`: logic truy van, `PATCH`, xoa mem va map DTO.
- `backend/src/main/java/com/example/demo/controller/FeeConfigController.java` va `service/FeeConfigService.java`: API cau hinh don gia, ngay hieu luc va audit.
- `backend/src/main/java/com/example/demo/controller/CampaignController.java`, `ContributionController.java`: API dot dong gop va khoan dong gop.
- `backend/src/main/java/com/example/demo/controller/InvoiceController.java`, `PaymentController.java`: API bảng kê, công nợ, thanh toán và biên lai.
- `backend/src/main/java/com/example/demo/repository/PaymentRepository.java`: truy vấn thanh toán và advisory lock theo căn hộ.
- `backend/src/main/java/com/example/demo/controller/ExpenseController.java`, `ReportController.java`: API khoản chi, báo cáo và export nhân khẩu.
- `backend/src/main/java/com/example/demo/controller/AuthController.java`: endpoint `POST /api/auth/login`.
- `backend/src/main/java/com/example/demo/service/UserService.java`: xac minh mat khau va tao response login.
- `backend/src/main/java/com/example/demo/service/JwtService.java`, `security/JwtAuthenticationFilter.java`, `config/SecurityConfig.java`: tao/xac minh JWT va method security.
- `backend/src/main/java/com/example/demo/entity/`: entity va enum.
- `backend/src/main/java/com/example/demo/dto/`: request/response DTO.
- `backend/src/main/java/com/example/demo/repository/`: repository JPA.
- `backend/src/main/java/com/example/demo/config/CorsConfig.java`: cau hinh CORS.
- `backend/src/test/java/com/example/demo/DemoApplicationTests.java`: test context Spring.
- `backend/src/test/java/com/example/demo/service/ApartmentServiceTest.java`, `controller/ApartmentControllerTest.java`: test module can ho.
- `backend/src/test/java/com/example/demo/DemoApplicationTests.java`: kiểm tra Spring context và advisory lock cho payment.
- `frontend/src/pages/ApartmentPage.jsx`: CRUD căn hộ và giao diện lịch sử/chuyển quyền sở hữu.
- `frontend/src/pages/FeeConfigPage.jsx`: cấu hình biểu phí và lập hóa đơn định kỳ.
- `frontend/src/pages/CampaignPage.jsx`: quản lý chiến dịch và khoản đóng góp.
- `frontend/src/pages/HistoryPage.jsx`: tra cứu hóa đơn/thanh toán và giao diện manager thu tiền.
- `frontend/src/pages/FinancePage.jsx`: báo cáo thu-chi, ghi nhận khoản chi và xuất PDF báo cáo tài chính.
- `frontend/src/pages/ResidentPage.jsx`: quản lý nhân khẩu và xuất danh sách PDF/XLSX.
- `frontend/src/api/ownershipApi.js`, `contributionApi.js`, `historyApi.js`: các API client ownership, contributions, hóa đơn và thanh toán.
- `frontend/src/App.jsx`, `frontend/src/components/AppSidebar.jsx`: điều hướng trang theo vai trò, bao gồm cư dân xem biểu phí.
