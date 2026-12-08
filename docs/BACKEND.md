# Backend - Blue Moon Management System

## 1. Tong quan

Backend la ung dung REST API quan ly cu dan va can ho, duoc viet bang Java va Spring Boot. Ma nguon nam trong `backend/`; package goc la `com.example.demo`.

Hien tai API moi tap trung vao cu dan. Mo hinh va repository cho can ho da co, nhung chua co controller/service de cung cap API quan ly can ho. Thu muc frontend khong thuoc pham vi tai lieu nay.

## 2. Cong nghe

- Java 17.
- Spring Boot 4.1.1, build bang Maven.
- Spring Web MVC cho REST API.
- Spring Data JPA va Hibernate cho truy cap du lieu.
- PostgreSQL JDBC driver.
- Spring Security va Spring Validation co trong dependencies; chua thay cau hinh bao mat, xac thuc hay validation API rieng.
- Lombok cho getter/setter, constructor va builder.

## 3. Cau truc ma nguon

```text
backend/
├── pom.xml
└── src/
    ├── main/
    │   ├── java/com/example/demo/
    │   │   ├── config/       # Cau hinh CORS
    │   │   ├── controller/   # REST controllers
    │   │   ├── dto/          # Du lieu request/response
    │   │   ├── entity/       # JPA entities va enums
    │   │   ├── exception/    # Exception rieng
    │   │   ├── repository/   # Spring Data repositories
    │   │   ├── service/      # Xu ly nghiep vu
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

| Truong | Mo ta |
|---|---|
| `id` | Khoa chinh tu tang |
| `roomNumber` | So can ho, bat buoc va duy nhat, toi da 20 ky tu |
| `floor` | Tang, bat buoc |
| `area` | Dien tich, bat buoc |
| `roomType` | Loai can ho, mac dinh `RESIDENTIAL` |
| `status` | Trang thai, mac dinh `OCCUPIED` |
| `createdAt` | Thoi diem tao, gan truoc khi insert |
| `residents` | Danh sach cu dan, quan he mot-nhieu toi `Resident` |

Enum:

- `ApartmentRoomType`: `KIOT`, `PODIUM`, `RESIDENTIAL`, `PENTHOUSE`.
- `ApartmentStatus`: `OCCUPIED`, `EMPTY`.

### Resident

Entity `Resident` map toi bang `residents`:

| Truong | Mo ta |
|---|---|
| `id` | Khoa chinh tu tang |
| `apartment` | Quan he nhieu-mot toi `Apartment`, khoa ngoai `apartment_id`; co the null |
| `fullName` | Ho ten, bat buoc, toi da 100 ky tu |
| `nationalId` | So CCCD, unique neu duoc cung cap, toi da 20 ky tu |
| `dateOfBirth` | Ngay sinh |
| `phoneNumber` | So dien thoai, toi da 20 ky tu |
| `relationshipWithHead` | Quan he voi chu ho, bat buoc, toi da 50 ky tu |
| `isHouseholdHead` | Co phai chu ho khong, mac dinh `false` |
| `gender` | Gioi tinh |
| `residenceStatus` | Tinh trang cu tru, bat buoc, mac dinh `PERMANENT` |
| `createdAt` | Thoi diem tao, gan truoc khi insert |

Enum:

- `Gender`: `MALE`, `FEMALE`, `OTHER`.
- `ResidenceStatus`: `PERMANENT`, `TEMPORARY`, `ABSENT`, `MOVED_OUT`.

`MOVED_OUT` duoc su dung cho cu dan da chuyen di va la trang thai danh dau xoa mem.

### Quan he

Mot can ho co the co nhieu cu dan; moi cu dan co the thuoc mot can ho. Quan he danh sach cu dan trong `Apartment` co `CascadeType.ALL` va `FetchType.LAZY`.

## 5. REST API hien co

Base path: `/api/residents`

| Method | Endpoint | Mo ta |
|---|---|---|
| `POST` | `/api/residents` | Tao cu dan moi |
| `GET` | `/api/residents` | Lay danh sach cu dan chua chuyen di |
| `GET` | `/api/residents?apartmentId={id}` | Lay cu dan chua chuyen di cua mot can ho |
| `GET` | `/api/residents/{id}` | Tim cu dan theo ID |
| `PATCH` | `/api/residents/{id}` | Cap nhat mot phan thong tin cu dan |
| `DELETE` | `/api/residents/{id}` | Xoa mem cu dan bang trang thai `MOVED_OUT` |

### Chi tiet hanh vi

- `POST` yeu cau `fullName` va `relationshipWithHead`; cac truong nay khong duoc de trong va bi gioi han theo do dai cot trong database.
- `POST` chap nhan `apartmentId` tuy chon. Neu co, can ho phai ton tai; neu khong truyen, cu dan duoc tao khong gan can ho.
- `POST` tra `201 Created`, body la cu dan vua tao va header `Location` tro toi resource moi. `isHouseholdHead` mac dinh `false`, `residenceStatus` mac dinh `PERMANENT`.
- `POST` tra `404 Not Found` neu `apartmentId` khong ton tai va `409 Conflict` neu `nationalId` da duoc su dung.
- `GET /api/residents` va truy van co `apartmentId` deu loai tru cu dan co `residenceStatus=MOVED_OUT`.
- `GET /api/residents/{id}` hien khong loc `MOVED_OUT`, nen van co the tra ve cu dan da chuyen di.
- `PATCH` bo qua cac truong co gia tri `null`. Cac truong duoc cap nhat la `fullName`, `dateOfBirth`, `gender`, `phoneNumber`, `relationshipWithHead`, `isHouseholdHead`, `residenceStatus`.
- `PATCH` khong cap nhat `nationalId` hoac `apartmentId`, du hai truong nay co trong `ResidentRequestDTO`.
- `PATCH` tu choi cu dan da chuyen di. Khi khong tim thay cu dan hoac cu dan da chuyen di, service hien nem `RuntimeException`.
- `DELETE` tu choi neu khong tim thay cu dan hoac cu dan da chuyen di; truong hop nay dung `ResourceNotFoundException`.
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

## 6. DTO va repository

- `ResidentRequestDTO`: cac truong dau vao cho cu dan, gom ca `apartmentId` va `nationalId`; viec khai bao trong DTO khong co nghia la tat ca deu duoc `PATCH` ho tro.
- `ResidentResponseDTO`: du lieu cu dan tra ve, bao gom `apartmentId` thay vi serialize toan bo entity can ho.
- `ApartmentRequestDTO` va `ApartmentResponseDTO`: DTO can ho da duoc khai bao, chua duoc su dung boi API.
- `ResidentRepository`: cac truy van Spring Data JPA tim cu dan theo can ho, CCCD va trang thai cu tru.
- `ApartmentRepository`: CRUD co ban, tim theo so can ho va kiem tra so can ho da ton tai.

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

Backend mac dinh chay tai `http://localhost:8080`.

### Build va test

```bash
./mvnw -f backend/pom.xml test
```

Test hien co la `DemoApplicationTests.contextLoads`, kiem tra Spring context co the khoi dong. Chua thay test rieng cho controller, service, repository hoac logic nghiep vu.

## 8. Cau hinh hien tai va luu y

Trong `application.properties`:

- JDBC URL ket noi PostgreSQL local tai port `5432`.
- `spring.jpa.hibernate.ddl-auto=update`: Hibernate tu dong cap nhat schema; chua thay Flyway/Liquibase.
- `spring.jpa.show-sql=true`: in SQL ra log.
- `server.port=8080`.

`CorsConfig` dang ap dung cho tat ca path, cho phep moi origin pattern, cac HTTP method pho bien va moi header; dong thoi cho phep credentials. Can gioi han origin truoc khi dua vao moi truong production.

Spring Security co trong dependencies, nhung chua thay cau hinh `SecurityFilterChain` hoac API dang nhap/phan quyen tu dinh nghia. Can kiem tra hanh vi bao mat thuc te khi chay ung dung.

Thong tin ket noi va secrets nen duoc quan ly qua environment variables hoac secret store theo tung moi truong; khong nen dung credentials mac dinh trong Compose cho production.

## 9. Cac diem chua hoan thien

- Chua co API CRUD can ho, mac du entity, DTO va repository can ho da co.
- Chua thay `@ControllerAdvice` de chuan hoa response loi.
- Xu ly truong hop khong tim thay cu dan chua thong nhat giua `PATCH` va `DELETE`.
- DTO chua co annotation validation va controller chua kich hoat validation request.
- Chua co migration schema hoac cau hinh profiles rieng cho local/test/production.
- Test hien tai chi kiem tra context khoi dong.

## 10. Vi tri file quan trong

- `backend/pom.xml`: dependencies, Java version va cau hinh Maven.
- `backend/src/main/resources/application.properties`: cau hinh ung dung va datasource.
- `backend/src/main/java/com/example/demo/controller/ResidentController.java`: REST endpoints cu dan.
- `backend/src/main/java/com/example/demo/service/ResidentService.java`: logic truy van, `PATCH`, xoa mem va map DTO.
- `backend/src/main/java/com/example/demo/entity/`: entity va enum.
- `backend/src/main/java/com/example/demo/dto/`: request/response DTO.
- `backend/src/main/java/com/example/demo/repository/`: repository JPA.
- `backend/src/main/java/com/example/demo/config/CorsConfig.java`: cau hinh CORS.
- `backend/src/test/java/com/example/demo/DemoApplicationTests.java`: test context Spring.
