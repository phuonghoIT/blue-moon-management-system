# Backend - Blue Moon Management System

## 0. Trang thai doi chieu source (cap nhat 2026-12-10)

Tai lieu duoc doi chieu truc tiep voi ma nguon hien tai trong `backend/src/main/java` va `backend/pom.xml`:

| Nhom chuc nang | Trang thai |
|---|---|
| Căn hộ | Da co CRUD REST `/api/apartments` |
| Cư dân/cư trú | Da co tạo, danh sách, xem, PATCH và xóa mềm `/api/residents` |
| Cấu hình phí | Da co current, history, create/cap nhat `/api/fee-configs` |
| Chiến dịch | Da co tạo, danh sách, xem và đổi trạng thái `/api/campaigns` |
| Đóng góp | Da co tạo, danh sách, xem và đổi trạng thái `/api/contributions` |
| Đăng nhập JWT | Da co `/api/auth/login` va Bearer filter |
| Hóa đơn/thanh toán/biên lai | Chưa triển khai endpoint hoặc entity nghiệp vụ |
| Tạo tài khoản/đổi mật khẩu | Đã có manager-provisioned account và đổi mật khẩu cá nhân |
| Phân quyền theo URL/vai trò | Đã bật xác thực mặc định và role checks cho API hiện có; resident data có endpoint riêng |

## 1. Tong quan

Backend la ung dung REST API quan ly cu dan va can ho, duoc viet bang Java va Spring Boot. Ma nguon nam trong `backend/`; package goc la `com.example.demo`.

Theo source hiện tại, backend đã có REST API quản lý căn hộ, cư dân/cư trú, cấu hình phí, chiến dịch/đóng góp và xác thực tài khoản. Login JWT, account provisioning do manager kiểm soát, đổi mật khẩu BCrypt, role authorization và giới hạn dữ liệu cư dân theo account đã được triển khai. Hóa đơn, thanh toán, công nợ, báo cáo/export chưa có trong source; chưa có authorization cho các module đó.

Thu muc frontend khong thuoc pham vi tai lieu nay.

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

### Tai khoan

Entity `User` map toi `app_users`, gom `username` unique, `passwordHash`, lien ket mot-mot tuy chon toi `People`, `role`, `active`, `createdAt` va `updatedAt`. Cac role la `MANAGER`, `ACCOUNTANT`, `CASHIER`, `RESIDENT`. Chi hash BCrypt duoc luu, khong luu mat khau goc.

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

Các endpoint campaign yêu cầu đăng nhập; tạo/cập nhật campaign giới hạn `MANAGER` hoặc `ACCOUNTANT`. API contributions tổng quát giới hạn `MANAGER`, `ACCOUNTANT`, `CASHIER`; cư dân chỉ dùng `/api/contributions/mine` để xem khoản đóng góp thuộc căn hộ đang cư trú.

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

| Chức năng | MANAGER | ACCOUNTANT | CASHIER | RESIDENT |
|---|---|---|---|---|
| Login | Có | Có | Có | Có |
| Tạo account | Có | Không | Không | Không |
| Đổi mật khẩu của mình | Có | Có | Có | Có |
| Đọc danh sách/chi tiết căn hộ | Có | Có | Có | Không |
| Tạo/sửa/xóa căn hộ | Có | Không | Không | Không |
| Đọc danh sách/chi tiết cư dân | Có | Có | Có | Không |
| Tạo/sửa/xóa cư trú | Có | Không | Không | Không |
| Đọc cư trú của chính mình | Không áp dụng | Không áp dụng | Không áp dụng | Có, qua `/api/residents/me` |
| Đọc campaign | Có | Có | Có | Có |
| Tạo/đổi trạng thái campaign | Có | Có | Không | Không |
| Quản lý contributions | Có | Có | Có | Không |
| Đọc contributions thuộc hộ mình | Không áp dụng | Không áp dụng | Không áp dụng | Có, qua `/api/contributions/mine` |
| Đọc fee config | Người dùng đã xác thực | Người dùng đã xác thực | Người dùng đã xác thực | Người dùng đã xác thực |
| Tạo fee config | Không | Có | Không | Không |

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

### Khoi dong backend

Tai thu muc goc repository:

```bash
./mvnw -f backend/pom.xml spring-boot:run
```

Backend mac dinh chay tai `http://localhost:8080`. Cau hinh local hien co JWT secret trong `application.properties`; chi dung cho local, moi moi truong khac phai override bang bien `JWT_SECRET`. Co the cau hinh thoi han bang `JWT_EXPIRATION_MS` (mac dinh 3.600.000 ms).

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
- JWT secret nen duoc override bang bien moi truong `JWT_SECRET`; khong dung secret local trong production.

`CorsConfig` dang ap dung cho tat ca path, cho phep moi origin pattern, cac HTTP method pho bien va moi header; dong thoi cho phep credentials. Can gioi han origin truoc khi dua vao moi truong production.

Spring Security stateless, mặc định yêu cầu xác thực và chỉ cho login/preflight public. Method authorization giới hạn vai trò trên các endpoint nghiệp vụ. Cư dân chỉ đọc hồ sơ cư trú và contributions thuộc các residency hiện hành gắn với `User.person`; chưa có API hóa đơn/thanh toán để áp dụng quyền dữ liệu cho các phần đó.

Thong tin ket noi va secrets nen duoc quan ly qua environment variables hoac secret store theo tung moi truong; khong nen dung credentials mac dinh trong Compose cho production.

## 9. Cac diem chua hoan thien

- **EP-01 - Căn hộ và cư dân:** CRUD căn hộ đã có tại `/api/apartments`; service kiểm tra số phòng, diện tích, trùng mã và ràng buộc khóa ngoại khi xóa. Resident API đã có tạo/xem/PATCH/xóa mềm, nhưng chưa chuẩn hóa exception cho PATCH/DELETE khi không tìm thấy cư trú và chưa có audit thay đổi cư trú.
- **EP-02 - Danh muc khoan thu:** Da co entity/repository/API cau hinh phi dich vu va phi quan ly theo m2, lich su don gia va audit log (PBI-03). Da co API campaign/contribution (PBI-04); chua co luong thanh toan thuc te cho cac khoan nay.
- **EP-03 - Lap hoa don va thu phi:** Chua co lap bang ke dinh ky, ghi nhan thanh toan, cap nhat cong no hoac xuat/in bien lai.
- **EP-04 - Tra cuu va bao cao:** Chua co API tra cuu lich su phi, danh sach ho no, thong ke thu chi hay ket xuat Excel/PDF.
- **EP-05 - Tài khoản:** Đã có login, manager-provisioned account creation, đổi mật khẩu BCrypt, JWT và role checks. Chưa có refresh token hoặc revoke access token tức thời.
- **NFR-01 - Bảo mật:** URL mặc định yêu cầu xác thực; controller dùng role checks. Cư dân chỉ truy cập dữ liệu của mình qua endpoint `/me` và `/mine`. Chưa có authorization cho invoice/payment vì các module này chưa triển khai.
- **NFR-02 - Hieu nang:** Chua co kiem thu/xac nhan muc tieu tim kiem va nap bang ke duoi 3 giay voi 10.000 ban ghi.
- **NFR-03 - Audit Trail:** Da co `AuditLog` va ghi nhat ky thay doi cau hinh phi; chua co audit trail day du cho cu tru, tai khoan, hoa don va thanh toan. Endpoint fee config hien gui actor mac dinh `system`, chua gan danh tinh user that vao log.
- **NFR-04 - Kha nang su dung:** Giao dien 100% tieng Viet va muc tieu xac nhan thu tien trong toi da 4 thao tac thuoc pham vi frontend; backend chua co luong thanh toan de xac nhan tieu chi nay.
- Da co `GlobalExceptionHandler` cho validation, JSON khong hop le, fee config va `ResourceNotFoundException`; 401/403 security responses là JSON nhưng chưa đồng nhất hoàn toàn với `ErrorResponse`. `PATCH`/`DELETE` cư dân vẫn ném `RuntimeException` khi không tìm thấy cư trú, nên chưa trả 404 nhất quán.
- Chua co migration schema hoac cau hinh profiles rieng cho local/test/production; `ddl-auto=update` khong nen dung production.
- Test hiện có gồm context load, controller test căn hộ (11 ca), unit tests `UserService` (5 ca), method-security tests xác nhận resident bị từ chối ở endpoint staff-only (2 ca), và JWT filter tests cho login/preflight (2 ca). Các module cư dân, phí, campaign/contribution vẫn chưa có test nghiệp vụ đầy đủ.

## 10. Vi tri file quan trong

- `backend/pom.xml`: dependencies, Java version va cau hinh Maven.
- `backend/src/main/resources/application.properties`: cau hinh ung dung va datasource.
- `backend/src/main/java/com/example/demo/controller/ApartmentController.java`: REST endpoints can ho.
- `backend/src/main/java/com/example/demo/service/ApartmentService.java`: validate, kiem tra trung `roomNumber`, chan xoa can ho co cu dan/lich su va map DTO.
- `backend/src/main/java/com/example/demo/controller/ResidentController.java`: REST endpoints cu dan.
- `backend/src/main/java/com/example/demo/service/ResidentService.java`: logic truy van, `PATCH`, xoa mem va map DTO.
- `backend/src/main/java/com/example/demo/controller/FeeConfigController.java` va `service/FeeConfigService.java`: API cau hinh don gia, ngay hieu luc va audit.
- `backend/src/main/java/com/example/demo/controller/CampaignController.java`, `ContributionController.java`: API dot dong gop va khoan dong gop.
- `backend/src/main/java/com/example/demo/controller/AuthController.java`: endpoint `POST /api/auth/login`.
- `backend/src/main/java/com/example/demo/service/UserService.java`: xac minh mat khau va tao response login.
- `backend/src/main/java/com/example/demo/service/JwtService.java`, `security/JwtAuthenticationFilter.java`, `config/SecurityConfig.java`: tao/xac minh JWT va method security.
- `backend/src/main/java/com/example/demo/entity/`: entity va enum.
- `backend/src/main/java/com/example/demo/dto/`: request/response DTO.
- `backend/src/main/java/com/example/demo/repository/`: repository JPA.
- `backend/src/main/java/com/example/demo/config/CorsConfig.java`: cau hinh CORS.
- `backend/src/test/java/com/example/demo/DemoApplicationTests.java`: test context Spring.
- `backend/src/test/java/com/example/demo/service/ApartmentServiceTest.java`, `controller/ApartmentControllerTest.java`: test module can ho.
