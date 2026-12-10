# Backend - Blue Moon Management System

## 1. Tong quan

Backend la ung dung REST API quan ly cu dan va can ho, duoc viet bang Java va Spring Boot. Ma nguon nam trong `backend/`; package goc la `com.example.demo`.

Theo dac ta BlueMoon, backend can ho tro 5 nhom: quan ly can ho/cu dan (EP-01), danh muc khoan thu (EP-02), lap hoa don va thu phi (EP-03), tra cuu/bao cao (EP-04), tai khoan va bao mat (EP-05). Hien tai backend co API cho cu dan, cau hinh phi bat buoc, dot dong gop, khoan dong gop va dang nhap. Mo hinh tai khoan, BCrypt, phat hanh/xac minh JWT va mot so rang buoc role da co; chua co API doi mat khau, tao tai khoan hay quan ly tai khoan. Hoa don, thanh toan, bao cao va API CRUD can ho chua duoc trien khai. Trang thai cu the duoc cap nhat tai muc 9.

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

`Apartment.areaM2` la `BigDecimal`, bat buoc va duoc map toi cot `area_m2`. API CRUD can ho chua duoc trien khai.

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
| `GET`   | `/api/contributions/{id}`                             | Lay chi tiet khoan dong gop                                       |
| `PATCH` | `/api/contributions/{id}/status`                      | Cap nhat trang thai                                               |

Ca hai API campaign va contribution chua co annotation role tai controller; theo `SecurityConfig` hien tai, cac endpoint nay duoc phep truy cap cong khai.

### Dang nhap va JWT (PBI-09/10, chua hoan tat)

Base path: `/api/auth`

| Method | Endpoint | Mo ta |
|---|---|---|
| `POST` | `/api/auth/login` | Dang nhap bang username/password, tra access token va thong tin user |

Request gom `username` va `password`; response gom `accessToken`, `tokenType`, `expiresInSeconds`, `userId`, `username`, `role`. `UserService.login` tu choi tai khoan khong ton tai, inactive hoac password sai bang `401 Unauthorized`; input rong bi validation tu choi bang `400 Bad Request`. API login la public theo muc dich; cac endpoint khac phai co quy tac phan quyen rieng.

Chua co API tao tai khoan hay doi mat khau. Tai khoan can duoc provision bang quy trinh khac truoc khi co the dang nhap.

`JwtAuthenticationFilter` doc `Authorization: Bearer <token>`, xac minh chu ky va han token, roi gan authority `ROLE_<role>` vao Spring Security context. Cac annotation `@PreAuthorize` hien co tren fee config: GET yeu cau da xac thuc, POST yeu cau `ACCOUNTANT`. Cac controller residents, campaigns va contributions chua co annotation phan quyen.

## 6. DTO va repository

- `ResidentRequestDTO`: cac truong dau vao cho cu dan, gom ca `apartmentId` va `nationalId`; viec khai bao trong DTO khong co nghia la tat ca deu duoc `PATCH` ho tro.
- `ResidentResponseDTO`: du lieu cu dan tra ve, bao gom `apartmentId` thay vi serialize toan bo entity can ho.
- `ApartmentRequestDTO` va `ApartmentResponseDTO`: DTO can ho da duoc khai bao, chua duoc su dung boi API.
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

Spring Security dang stateless va `SecurityConfig` cho phep request di qua o lop URL; quyen duoc ap dung tai endpoint co `@PreAuthorize`. Vi vay cac endpoint chua co annotation van cong khai. `POST /api/auth/login` da phat hanh JWT; chua co luong cap tai khoan, doi mat khau, thu hoi token hoac gioi han cu dan chi xem ho gia dinh cua minh. Can hoan thien cac phan nay truoc khi xem la phan quyen day du.

Thong tin ket noi va secrets nen duoc quan ly qua environment variables hoac secret store theo tung moi truong; khong nen dung credentials mac dinh trong Compose cho production.

## 9. Cac diem chua hoan thien

- **EP-01 - Can ho va cu dan:** Chua co API CRUD can ho, mac du entity, DTO va repository can ho da co. `areaM2` bat buoc nhung chua co validation nghiep vu > 0 trong entity/service. Trang thai hien duoc tinh tu cac `Residencies` dang hieu luc, khong luu thanh cot; US-01 yeu cau them moi can ho co trang thai `EMPTY`.
- **EP-02 - Danh muc khoan thu:** Da co entity/repository/API cau hinh phi dich vu va phi quan ly theo m2, lich su don gia va audit log (PBI-03). Da co API campaign/contribution (PBI-04); chua co luong thanh toan thuc te cho cac khoan nay.
- **EP-03 - Lap hoa don va thu phi:** Chua co lap bang ke dinh ky, ghi nhan thanh toan, cap nhat cong no hoac xuat/in bien lai.
- **EP-04 - Tra cuu va bao cao:** Chua co API tra cuu lich su phi, danh sach ho no, thong ke thu chi hay ket xuat Excel/PDF.
- **EP-05 - Tai khoan:** Da co `POST /api/auth/login`, BCrypt va JWT; chua co tao tai khoan, doi mat khau, refresh/revoke token hoac quan ly tai khoan.
- **NFR-01 - Bao mat:** BCrypt, tao/xac minh JWT va method security da duoc cau hinh. Hien chi fee config duoc gioi han role; cac endpoint khac van cong khai do `anyRequest().permitAll()` va chua co `@PreAuthorize`. Chua gioi han du lieu cu dan theo ho gia dinh.
- **NFR-02 - Hieu nang:** Chua co kiem thu/xac nhan muc tieu tim kiem va nap bang ke duoi 3 giay voi 10.000 ban ghi.
- **NFR-03 - Audit Trail:** Da co `AuditLog` va ghi nhat ky thay doi cau hinh phi; chua co audit trail day du cho cu tru, tai khoan, hoa don va thanh toan. Endpoint fee config hien gui actor mac dinh `system`, chua gan danh tinh user that vao log.
- **NFR-04 - Kha nang su dung:** Giao dien 100% tieng Viet va muc tieu xac nhan thu tien trong toi da 4 thao tac thuoc pham vi frontend; backend chua co luong thanh toan de xac nhan tieu chi nay.
- Da co `GlobalExceptionHandler` cho validation, JSON khong hop le, fee config va `ResourceNotFoundException`; loi 401/403 chua duoc chuan hoa vao `ErrorResponse`. `PATCH`/`DELETE` cu dan nem `RuntimeException` khi khong tim thay cu tru, nen chua tra 404 nhat quan.
- Chua co migration schema hoac cau hinh profiles rieng cho local/test/production; `ddl-auto=update` khong nen dung production.
- Test hien tai chi kiem tra context khoi dong; chua co test nghiep vu/controller cho cac module moi.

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
