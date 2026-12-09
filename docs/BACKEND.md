# Backend - Blue Moon Management System

## 1. Tong quan

Backend la ung dung REST API quan ly chung cu BlueMoon, viet bang Java va Spring Boot. Ma nguon nam trong `backend/`; package goc la `com.example.demo`.

Theo dac ta BlueMoon, backend can ho tro 5 nhom: quan ly can ho/cu dan (EP-01), danh muc khoan thu (EP-02), lap hoa don va thu phi (EP-03), tra cuu/bao cao (EP-04), tai khoan va bao mat (EP-05). Hien trang:

| Nhom | API da co | Ghi chu |
|---|---|---|
| EP-01 | `/api/apartments` (PBI-01), `/api/residents` (PBI-02) | Can ho day du CRUD; cu dan da co them/xem/sua/xoa mem |
| EP-02 | `/api/fee-configs` (PBI-03), `/api/campaigns`, `/api/contributions` (PBI-04) | |
| EP-03 | Chua co | Lap bang ke, thanh toan, bien lai |
| EP-04 | Chua co | Tra cuu cong no, bao cao, ket xuat Excel/PDF |
| EP-05 | `/api/auth/login` (PBI-09, phan dang nhap) | Chua co doi mat khau; phan quyen moi ap dung cho `/api/fee-configs` |

Chi tiet cac muc chua hoan thien o muc 9. Thu muc frontend khong thuoc pham vi tai lieu nay.

## 2. Cong nghe

- Java 17.
- Spring Boot 4.1.1, build bang Maven (wrapper `mvnw` o thu muc goc repository).
- Spring Web MVC cho REST API; Jackson 3 (`tools.jackson`) cho JSON.
- Spring Data JPA va Hibernate cho truy cap du lieu; PostgreSQL JDBC driver.
- Spring Security da bat: `SecurityConfig` stateless, tat CSRF, gan `JwtAuthenticationFilter`. Hien `authorizeHttpRequests` van `permitAll`, quyen chi duoc kiem tra o cac method co `@PreAuthorize` (hien chi `FeeConfigController`).
- JWT bang thu vien `jjwt` 0.12.6; mat khau bam bang BCrypt (`PasswordEncoderConfig`).
- Spring Validation: dung `@Valid` o Auth, Campaign, Contribution, FeeConfig. Module can ho va cu dan kiem tra du lieu trong service va nem `ResponseStatusException`.
- Lombok cho getter/setter, constructor va builder.

## 3. Cau truc ma nguon

```text
backend/
├── pom.xml
└── src/
    ├── main/
    │   ├── java/com/example/demo/
    │   │   ├── config/       # CORS, Security, PasswordEncoder, Clock (mui gio Asia/Ho_Chi_Minh)
    │   │   ├── controller/   # REST controllers
    │   │   ├── dto/          # Du lieu request/response, ErrorResponse, PageResponse
    │   │   ├── entity/       # JPA entities va enums
    │   │   ├── exception/    # Exception rieng va GlobalExceptionHandler
    │   │   ├── repository/   # Spring Data repositories
    │   │   ├── security/     # JwtAuthenticationFilter
    │   │   ├── service/      # Xu ly nghiep vu
    │   │   └── DemoApplication.java
    │   └── resources/
    │       └── application.properties
    └── test/
        └── java/com/example/demo/
            ├── controller/   # ApartmentControllerTest (MockMvc standalone)
            ├── service/      # ApartmentServiceTest (Mockito)
            └── DemoApplicationTests.java
```

Luong xu ly chinh:

```text
HTTP request -> JwtAuthenticationFilter -> Controller -> Service -> Repository -> PostgreSQL
                                                            |
                                                            +-> Entity / DTO mapping
Loi -> GlobalExceptionHandler -> ErrorResponse (JSON)
```

## 4. Mo hinh du lieu

Thiet ke day du cua tung bang nam trong `DATABASE_SCHEMA.md`. Muc nay chi mo ta cac entity cua EP-01.

### Apartment

Entity `Apartment` map toi bang `apartments`:

| Truong | Mo ta |
|---|---|
| `id` | Khoa chinh tu tang |
| `roomNumber` | So can ho, bat buoc va duy nhat, toi da 20 ky tu, phan biet hoa/thuong |
| `floor` | Tang, bat buoc |
| `areaM2` | Dien tich m2, `BigDecimal`, cot `NUMERIC(10,2)`, bat buoc, lon hon 0 |
| `roomType` | Loai can ho, mac dinh `RESIDENTIAL` |
| `status` | Khong luu thanh cot; `@Transient getStatus()` tra `OCCUPIED` neu co it nhat mot `Residencies` con hieu luc (`validTo` null va khac `MOVED_OUT`), nguoc lai `EMPTY` |
| `createdAt` | Thoi diem tao, gan truoc khi insert |
| `residents` | Lich su cu tru, quan he mot-nhieu toi `Residencies` (lazy, khong cascade) |
| `ownershipHistory` | Lich su so huu, quan he mot-nhieu toi `ApartmentOwnership` |
| `contributions` | Cac khoan dong gop, quan he mot-nhieu toi `Contribution` |

Enum:

- `ApartmentRoomType`: `KIOT`, `PODIUM`, `RESIDENTIAL`, `PENTHOUSE`.
- `ApartmentStatus`: `OCCUPIED`, `EMPTY`.

### People va Residencies (cu dan)

"Cu dan" khong con la mot entity rieng. Theo `DATABASE_SCHEMA.md`, danh tinh con nguoi va noi cu tru tach thanh hai bang:

- `People` (bang `people`): `fullName` (bat buoc, toi da 100 ky tu), `nationalId` (CCCD, unique neu co, toi da 20 ky tu), `dateOfBirth`, `phoneNumber`, `gender` (`MALE`, `FEMALE`, `OTHER`), `createdAt`.
- `Residencies` (bang `residencies`): `person` va `apartment` (deu bat buoc), `relationshipWithHead` (bat buoc, toi da 50 ky tu), `isHouseholdHead` (mac dinh `false`), `residenceStatus` (`PERMANENT`, `TEMPORARY`, `ABSENT`, `MOVED_OUT`; mac dinh `PERMANENT`), `validFrom`, `validTo` (null khi con hieu luc), `createdAt`.

Mot cu tru con hieu luc khi `validTo` null va trang thai khac `MOVED_OUT`; nguoi `ABSENT` van tinh la dang cu tru. Chuyen di (`MOVED_OUT`) la xoa mem: dien `validTo`, giu lai lich su.

Database tao tu code cu co the con bang `residents` va cot `apartments.area`/`apartments.status`. Code hien tai khong dung chung; xem muc 7 ve script migration.

## 5. REST API hien co

Moi loi deu tra body `ErrorResponse`:

```json
{ "error": "CONFLICT", "message": "Số phòng đã tồn tại", "timestamp": "2026-12-09T10:00:00", "details": [] }
```

- `ResourceNotFoundException` -> `404`, `error` = `RESOURCE_NOT_FOUND`.
- `ResponseStatusException` -> dung status da nem, `error` = ten HTTP status (`BAD_REQUEST`, `UNAUTHORIZED`, `NOT_FOUND`, `CONFLICT`, ...).
- JSON sai cu phap/rong -> `400 MALFORMED_REQUEST`; sai kieu hoac sai enum -> `400 VALIDATION_FAILED`, `details` chua truong loi; loi `@Valid` -> `400 VALIDATION_FAILED`.
- `message` la thong bao tieng Viet de frontend hien thi.

### 5.1. Can ho (PBI-01)

Base path: `/api/apartments`. Tai lieu day du cho frontend: `PBI_01_API.md`.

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
- `GET /api/apartments` nap kem cu tru bang `@EntityGraph` (override `findAll(Sort)` trong `ApartmentRepository`) de tinh `status` ma khong bi loi N+1 query.
- Chua yeu cau dang nhap; phan quyen thuoc PBI-10.

### 5.2. Cu dan (PBI-02)

Base path: `/api/residents`. `id` cua cu dan la `id` cua ban ghi `Residencies`.

| Method | Endpoint | Mo ta | Thanh cong |
|---|---|---|---|
| `POST` | `/api/residents` | Tao cu dan moi (tao/tai su dung `People` va tao `Residencies`) | `201 Created` |
| `GET` | `/api/residents` | Lay danh sach cu dan dang cu tru | `200 OK` |
| `GET` | `/api/residents?apartmentId={id}` | Lay cu dan dang cu tru cua mot can ho | `200 OK` |
| `GET` | `/api/residents/{id}` | Xem mot cu dan | `200 OK` |
| `PATCH` | `/api/residents/{id}` | Cap nhat mot phan thong tin cu dan | `200 OK` |
| `DELETE` | `/api/residents/{id}` | Xoa mem: chuyen `MOVED_OUT` va dien `validTo` | `204 No Content` |

Chi tiet hanh vi:

- `POST` bat buoc `fullName`, `relationshipWithHead` va `apartmentId`; thieu tra `400`. `apartmentId` khong ton tai tra `404`. `POST` hien khong tra header `Location`.
- Neu `nationalId` da thuoc mot nguoi trong `people`: nguoi do dang co cu tru hieu luc thi tra `409`; neu khong thi tai su dung ho so `People` do (cap nhat ho ten va cac truong duoc gui).
- Moi can ho chi co toi da mot chu ho dang hieu luc; vi pham tra `409` (ap dung cho ca `POST` va `PATCH`).
- `isHouseholdHead` mac dinh `false`, `residenceStatus` mac dinh `PERMANENT`.
- `GET` (danh sach, theo can ho, theo id), `PATCH` va `DELETE` deu bo qua cu tru da ket thuc; khong tim thay hoac da chuyen di deu tra `404`.
- `PATCH` bo qua truong `null`. Cap nhat duoc `fullName`, `dateOfBirth`, `gender`, `phoneNumber`, `relationshipWithHead`, `isHouseholdHead`, `residenceStatus`; dat `residenceStatus=MOVED_OUT` se dien `validTo`. Khong cap nhat `nationalId` hoac `apartmentId`, du hai truong nay co trong `ResidentRequestDTO`.

Vi du:

```bash
curl "http://localhost:8080/api/residents?apartmentId=1"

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

curl -X PATCH "http://localhost:8080/api/residents/1" \
  -H "Content-Type: application/json" \
  -d '{"phoneNumber":"0900000000","residenceStatus":"TEMPORARY"}'
```

Ten enum trong JSON phai khop voi ten enum trong Java, vi du `FEMALE`, `PERMANENT` hoac `RESIDENTIAL`.

### 5.3. Cac API khac

| Base path | Endpoint | Ghi chu |
|---|---|---|
| `/api/auth` | `POST /login` | Tra JWT (`accessToken`, `tokenType`, `expiresInSeconds`, `role`). Chua co API tao tai khoan: user phai duoc tao truc tiep trong bang `app_users` voi mat khau BCrypt |
| `/api/fee-configs` | `GET /current`, `POST`, `GET /history?page=&size=` | `POST` yeu cau vai tro `ACCOUNTANT`; `GET` yeu cau da dang nhap |
| `/api/campaigns` | `POST`, `GET`, `GET /{id}`, `PATCH /{id}/status` | Chua phan quyen |
| `/api/contributions` | `POST`, `GET`, `GET /{id}`, `PATCH /{id}/status` | Chua phan quyen |

## 6. DTO va repository

- `ApartmentRequestDTO` / `ApartmentResponseDTO`: dau vao (`roomNumber`, `floor`, `areaM2`, `roomType`) va du lieu tra ve can ho (them `id`, `status`, `createdAt`).
- `ResidentRequestDTO` / `ResidentResponseDTO`: dau vao va du lieu tra ve cu dan, gop thong tin tu `People` va `Residencies`; tra `apartmentId` thay vi serialize ca entity can ho.
- `ErrorResponse` / `FieldErrorDetail`: body loi chung. `PageResponse`: phan trang (dang dung o FeeConfig).
- `ApartmentRepository`: CRUD, kiem tra trung `roomNumber` (`existsByRoomNumber`, `existsByRoomNumberAndIdNot`), `findAll(Sort)` nap kem cu tru.
- `ResidentRepository` (repository cua `Residencies`): truy van cu tru con hieu luc theo can ho/nguoi va kiem tra chu ho. `PeopleRepository`: tim nguoi theo CCCD.

## 7. Cau hinh va chay local

### Yeu cau

- JDK 17.
- PostgreSQL: dung Docker Compose cua repository hoac PostgreSQL cai san tren may.

### Khoi dong database

Tai thu muc goc repository:

```bash
docker compose up -d
```

`docker-compose.yml` chay PostgreSQL 15, tao database `bluemoon_db` voi user `bluemoon_admin`, expose port `5432` va luu du lieu trong Docker volume `postgres_data`.

### Cau hinh ket noi

`application.properties` doc bien moi truong, mac dinh khop voi Docker Compose:

| Bien | Mac dinh |
|---|---|
| `DB_URL` | `jdbc:postgresql://localhost:5432/bluemoon_db` |
| `DB_USERNAME` | `bluemoon_admin` |
| `DB_PASSWORD` | `bluemoon_password123` |
| `JWT_SECRET` | Gia tri `app.jwt.secret` (chi dung local) |
| `JWT_EXPIRATION_MS` | `3600000` |

Dung PostgreSQL cai san voi user khac thi dat bien moi truong (hoac Environment variables trong run configuration cua IDE), khong sua mat khau truc tiep vao file roi commit. Vi du PowerShell:

```powershell
$env:DB_USERNAME="postgres"; $env:DB_PASSWORD="<mat-khau-cua-ban>"
```

### Database tao tu code cu

Neu bang `apartments` con cot `area` (double) va chua co `area_m2`, Hibernate khong tu them duoc cot `area_m2 NOT NULL` (log bao `column "area_m2" ... contains null values`) va API can ho loi `500`. Backup roi chay:

```bash
psql -h localhost -U <user> -d bluemoon_db -f docs/migrations/pbi01_apartments_area_m2.sql
```

Script chuyen `area` sang `area_m2`, them `CHECK (area_m2 > 0)`, doi `room_type` cu `STANDARD` thanh `RESIDENTIAL` va chay trong mot transaction (loi thi rollback). Database moi tao tu code hien tai khong can chay.

### Khoi dong backend

```bash
./mvnw -f backend/pom.xml spring-boot:run
```

Backend mac dinh chay tai `http://localhost:8080`.

### Build va test

```bash
./mvnw -f backend/pom.xml test
```

- `DemoApplicationTests.contextLoads` khoi dong toan bo Spring context nen can PostgreSQL dang chay.
- `service/ApartmentServiceTest`: unit test nghiep vu can ho (Mockito), chia thanh cac class `@Nested`.
- `controller/ApartmentControllerTest`: test tang HTTP cua API can ho (status code, header `Location`, body `ErrorResponse`) bang MockMvc standalone, khong can database.
- Luu y: loc test bang `-Dtest=...` se KHONG chay cac test trong class `@Nested` (bao cao `Tests run: 0` cho `ApartmentServiceTest`). Hay chay ca bo test nhu lenh tren.

## 8. Cau hinh hien tai va luu y

- `spring.jpa.hibernate.ddl-auto=update`: Hibernate tu cap nhat schema nhung khong xoa/doi cot cu va khong tao `CHECK`; chua co Flyway/Liquibase. Script migration thu cong dat trong `docs/migrations/`.
- `spring.jpa.show-sql=true`: in SQL ra log.
- Mui gio Jackson va Hibernate: `Asia/Ho_Chi_Minh`. Jackson tu choi ep kieu so thuc thanh so nguyen va ep kieu scalar.
- `CorsConfig` cho phep moi origin pattern, cac HTTP method pho bien, moi header va credentials. Can gioi han origin truoc khi dua vao production.
- `JwtAuthenticationFilter`: khong co header `Bearer` thi cho qua (an danh); token sai/het han tra `401`. Endpoint co `@PreAuthorize` ma goi an danh hoac sai vai tro se bi Spring Security tu choi.
- Secrets: credentials mac dinh trong Compose va `app.jwt.secret` chi dung cho local; moi truong khac phai dat qua bien moi truong.

## 9. Cac diem chua hoan thien

- **EP-01 - Can ho va cu dan:** API can ho (PBI-01) day du. Cu dan chua co API quan ly lich su so huu (`apartment_ownerships`) va chua ghi Audit Log (yeu cau cua US-02).
- **EP-02 - Danh muc khoan thu:** Da co cau hinh phi (`/api/fee-configs`), dot dong gop va khoan dong gop.
- **EP-03 - Lap hoa don va thu phi:** Chua co lap bang ke dinh ky, ghi nhan thanh toan, cap nhat cong no hoac xuat/in bien lai.
- **EP-04 - Tra cuu va bao cao:** Chua co API tra cuu lich su phi, danh sach ho no, thong ke thu chi hay ket xuat Excel/PDF.
- **EP-05 - Tai khoan:** Da co dang nhap JWT; chua co doi mat khau, tao/quan ly tai khoan.
- **NFR-01 - Bao mat:** Da co BCrypt va JWT. Chua phan quyen theo vai tro cho cac API ngoai `/api/fee-configs` (PBI-10); `SecurityConfig` van `permitAll`.
- **NFR-02 - Hieu nang:** Chua co kiem thu/xac nhan muc tieu tim kiem va nap bang ke duoi 3 giay voi 10.000 ban ghi.
- **NFR-03 - Audit Trail:** Moi `FeeConfigService` ghi audit log; cu dan va thanh toan chua ghi.
- **NFR-04 - Kha nang su dung:** Giao dien tieng Viet va xac nhan thu tien trong toi da 4 thao tac thuoc pham vi frontend.
- Chua co migration tu dong hoac cau hinh profiles rieng cho local/test/production.
- Test moi co cho module can ho; cac module khac chua co test.

## 10. Vi tri file quan trong

- `backend/pom.xml`: dependencies, Java version va cau hinh Maven.
- `backend/src/main/resources/application.properties`: cau hinh ung dung, datasource, JWT.
- `backend/src/main/java/com/example/demo/controller/ApartmentController.java`: REST endpoints can ho.
- `backend/src/main/java/com/example/demo/service/ApartmentService.java`: validate, kiem tra trung `roomNumber`, chan xoa can ho co cu dan/lich su va map DTO.
- `backend/src/main/java/com/example/demo/controller/ResidentController.java`: REST endpoints cu dan.
- `backend/src/main/java/com/example/demo/service/ResidentService.java`: tao cu dan (People + Residencies), `PATCH`, xoa mem va map DTO.
- `backend/src/main/java/com/example/demo/exception/GlobalExceptionHandler.java`: chuyen exception thanh `ErrorResponse`.
- `backend/src/main/java/com/example/demo/config/SecurityConfig.java`, `security/JwtAuthenticationFilter.java`, `service/JwtService.java`: xac thuc JWT.
- `backend/src/main/java/com/example/demo/entity/`: entity va enum.
- `backend/src/main/java/com/example/demo/dto/`: request/response DTO.
- `backend/src/main/java/com/example/demo/repository/`: repository JPA.
- `backend/src/test/java/com/example/demo/`: test.
- `docs/migrations/`: script migration thu cong.
