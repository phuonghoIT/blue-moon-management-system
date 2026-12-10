# Huong dan Security, JWT, Dang nhap va Phan quyen

Tai lieu nay danh cho nguoi moi bat dau voi bao mat backend. Vi du va trang thai hien tai duoc doi chieu voi backend BlueMoon trong repository.

## 1. Muc tieu hoc

Sau khi hoc xong, ban nen giai thich duoc:

- Khac nhau giua xac thuc danh tinh va phan quyen.
- Vi sao khong luu mat khau goc, BCrypt hoat dong the nao.
- JWT gom nhung phan nao, server kiem tra token ra sao.
- Request di qua Spring Security filter chain nhu the nao.
- `401 Unauthorized` khac `403 Forbidden` ra sao.
- Role-based access control (RBAC) va kiem tra quyen du lieu khac nhau the nao.
- Phan nao cua PBI-09/10 da co trong backend va phan nao chua co.

## 2. Biet truoc nhung gi

Ban khong can hoc mat ma hoc truoc. Nen quen voi cac kien thuc sau:

- Java class, interface, enum, constructor va dependency injection cua Spring.
- REST API, HTTP method, header, JSON va status code.
- Controller, service, repository va JPA entity.
- Maven dependency va application properties.

Neu cac khai niem nay con moi, hay doc tung muc va thu nghiem tren mot endpoint nho truoc khi them bao mat cho ca ung dung.

## 3. Bon khai niem can tach bach

### Xac thuc (authentication)

Tra loi cau hoi: **Nguoi gui request la ai?** Vi du, user dang nhap bang username va password; server xac minh danh tinh va tao token.

### Phan quyen (authorization)

Tra loi cau hoi: **Nguoi nay duoc lam gi?** Vi du, ke toan duoc thay doi don gia, con cu dan khong duoc sua don gia.

Xac thuc thanh cong khong tu dong co nghia la duoc phep truy cap moi tai nguyen. Moi API can co chinh sach quyen ro rang.

### Role va authority

Role la nhom quyen gan cho tai khoan, vi du `ACCOUNTANT`. Spring Security thuong bieu dien role thanh authority co tien to `ROLE_`, nen `hasRole('ACCOUNTANT')` se tim `ROLE_ACCOUNTANT`.

### RBAC va quyen theo tai nguyen

RBAC gioi han theo vai tro, vi du `ACCOUNTANT` duoc vao API cau hinh phi. Kiem tra theo tai nguyen gioi han du lieu cu the, vi du `RESIDENT` chi doc cac cu tru thuoc ho gia dinh cua minh. Chi kiem tra role la chua du cho du lieu theo tung can ho.

## 4. Mat khau va BCrypt

Mat khau khong duoc luu nguyen van va cung khong nen ma hoa theo cach co the giai ma nguoc. Backend nen luu **password hash**.

BCrypt la ham bam mat khau co salt va chi phi tinh toan duoc dieu chinh. Salt lam cho cung mot mat khau co the tao ra hash khac nhau. Khi dang nhap, khong tu bam password roi so sanh chuoi; dung `PasswordEncoder.matches(passwordNhap, passwordHashDaLuu)`.

Trong project, `PasswordEncoderConfig` tao `BCryptPasswordEncoder`, con `UserService.login` goi `matches`. Khi cap tai khoan, service can luu gia tri tu `passwordEncoder.encode(password)` vao `User.passwordHash`; khong tra hash ve client.

Vi du ve nguyen tac:

```java
String hash = passwordEncoder.encode(rawPassword);
boolean correct = passwordEncoder.matches(rawPassword, hash);
```

Khong tu viet BCrypt, khong log password, khong de password trong JWT, va khong tao tai khoan production voi mat khau mac dinh.

## 5. JWT tu co ban den chi tiet

JWT (JSON Web Token) la mot token co the ky so de server kiem tra token co bi sua hay khong. JWT thong thuong **khong ma hoa payload**. Nguoi cam token co the doc payload, nen khong dua password, CCCD, thong tin nhay cam hoac secret vao claims.

JWT signed thuong co ba phan, noi voi nhau bang dau cham:

```text
header.payload.signature
```

- **Header:** loai token va thuat toan ky.
- **Payload:** claims, tuc cac thong tin nhu `sub`, `role`, `iat`, `exp`.
- **Signature:** chu ky tao tu header, payload va secret/key. Server tinh lai de phat hien token bi sua.

Claims dang duoc tao trong `JwtService`:

- `sub`: ID tai khoan.
- `username`: ten dang nhap.
- `role`: role tai thoi diem cap token.
- `iat`: thoi diem phat hanh.
- `exp`: thoi diem het han.

JWT la bearer credential: ai so huu token co the dung token. Chi gui qua HTTPS trong header:

```http
Authorization: Bearer <access-token>
```

Khong gui token trong URL, khong ghi token vao log, va khong chia se token. Khi role cua user thay doi, token cu van co claim role cu cho den khi het han, tru khi he thong them co che thu hoi hoac tra cuu trang thai tai khoan.

## 6. Luong dang nhap va request

### Luong dang nhap du kien

1. Client gui username/password qua HTTPS.
2. Service tim user theo username.
3. Tu choi neu khong tim thay, tai khoan `active=false`, hoac BCrypt khong khop. Loi username/password nen giong nhau de tranh tiet lo username co ton tai hay khong.
4. Neu hop le, server tao JWT co `sub`, role va `exp`.
5. Response tra access token, loai token, thoi han va thong tin profile an toan; khong tra password/hash.

Project da co `UserService.login(UserLoginRequestDTO)` va `UserLoginResponseDTO`, nhung **chua co controller/API HTTP de goi service**. Vi vay chua the dang nhap qua REST API cho den khi co `AuthController`/endpoint va tai khoan da duoc provision.

Request minh hoa cho endpoint sau nay, khong phai endpoint hien da ton tai:

```http
POST /api/auth/login
Content-Type: application/json
```

```json
{
  "username": "accountant1",
  "password": "<password>"
}
```

Response dang ky trong `UserLoginResponseDTO` co cac truong `accessToken`, `tokenType`, `expiresInSeconds`, `userId`, `username`, `role`.

### Luong request co token

1. Request di qua `SecurityFilterChain`.
2. `JwtAuthenticationFilter` tim header `Authorization` co dang `Bearer`.
3. `JwtService` kiem tra chu ky va thoi han, sau do doc claims.
4. Filter tao `Authentication` va dat authority `ROLE_<role>` vao `SecurityContext`.
5. Method security kiem tra `@PreAuthorize` neu endpoint co annotation.
6. Controller/service xu ly request neu du quyen.

Khong co Bearer token thi filter tiep tuc request voi danh tinh anonymous. Token sai/het han bi tu choi. Chi khi endpoint co chinh sach bat buoc dang nhap thi request khong co danh tinh moi bi chan.

## 7. Spring Security trong project

### Cac thanh phan

| File/class                                | Vai tro                                                     |
| ----------------------------------------- | ----------------------------------------------------------- |
| `config/PasswordEncoderConfig.java`     | Tao bean BCrypt `PasswordEncoder`                         |
| `config/SecurityConfig.java`            | Cau hinh stateless session, filter chain va method security |
| `security/JwtAuthenticationFilter.java` | Doc Bearer token va tao Authentication cho request          |
| `service/JwtService.java`               | Tao token va verify/parse token                             |
| `service/UserService.java`              | Tim tai khoan, kiem tra BCrypt va tao login response        |
| `entity/User.java`                      | Luu username, password hash, role va active                 |
| `entity/UserRole.java`                  | Danh sach role duoc khai bao                                |

`SecurityConfig` dung `SessionCreationPolicy.STATELESS`: server khong luu session dang nhap; moi request can gui access token neu endpoint yeu cau xac thuc. `@EnableMethodSecurity` bat `@PreAuthorize`.

Vi du:

```java
@PreAuthorize("hasRole('ACCOUNTANT')")
public ResponseEntity<?> updateFee(...) { ... }
```

`isAuthenticated()` chi kiem tra da co principal xac thuc; `hasRole('ACCOUNTANT')` kiem tra role. Khong nham `hasAuthority('ACCOUNTANT')` voi `hasRole('ACCOUNTANT')`: role duoc them tien to `ROLE_` trong Spring.

### Cau hinh hien tai va ranh gioi bao mat

`SecurityConfig` dang dat `anyRequest().permitAll()`. Dieu nay co nghia la URL khong tu dong bi bat dang nhap; quyen chi ap dung o method co `@PreAuthorize`.

Hien tai `FeeConfigController` co cac quy tac:

- `GET /api/fee-configs/current`: can authenticated user.
- `GET /api/fee-configs/history`: can authenticated user.
- `POST /api/fee-configs`: can role `ACCOUNTANT`.

Controllers residents, campaigns va contributions chua co annotation phan quyen nen van cong khai. Dac biet, chua co kiem tra de cu dan chi doc du lieu ho gia dinh cua minh. Day la trang thai dang lam, **khong phai muc tieu bao mat production**.

## 8. Role va ma tran quyen

Enum hien co: `MANAGER`, `ACCOUNTANT`, `CASHIER`, `RESIDENT`. De hoan thanh PBI-10, team can chot ma tran API-role truoc khi gan annotation. Goi y de thao luan, khong phai toan bo da duoc enforce:

| Chuc nang                   |         MANAGER |      ACCOUNTANT |                        CASHIER |                    RESIDENT |
| --------------------------- | --------------: | --------------: | -----------------------------: | --------------------------: |
| Quan ly ho so can ho/cu tru | Co the cho phep |  Khong/mac dinh |                 Khong/mac dinh |             Chi xem ho minh |
| Cau hinh don gia            | Co the cho phep |        Cho phep |                          Khong |                       Khong |
| Lap bang ke/bao cao cong no | Co the cho phep |        Cho phep |                 Co the chi xem |             Chi xem ho minh |
| Ghi nhan thu tien           | Co the cho phep | Co the cho phep |                       Cho phep |                       Khong |
| Quan ly dot dong gop        |        Cho phep |  Co the chi xem | Co the cap nhat theo quy trinh | Chi xem thong tin cong khai |

Quyen cuoi cung phai theo PO/nhom. Ap dung least privilege: mac dinh tu choi, chi mo dung role can thiet. Với REST API, co the dat rule theo URL trong `SecurityFilterChain`, va/hoac `@PreAuthorize` tren method. Kiem tra quyen theo can ho/ho gia dinh phai nam trong service/repository, khong tin `apartmentId` do client gui.

## 9. Hieu dung 401 va 403

- **401 Unauthorized:** request chua cung cap credential hop le (thieu token, token sai hoac het han). Ten status code co chu “Unauthorized” nhung nghia thuc te la chua xac thuc.
- **403 Forbidden:** da xac thuc nhung khong du quyen cho thao tac/tai nguyen.

Voi Spring Security, can cau hinh `AuthenticationEntryPoint` cho 401 va `AccessDeniedHandler` cho 403 neu muon response JSON dong bo voi `ErrorResponse`. Hien tai `GlobalExceptionHandler` co comment ve viec nay nhung `SecurityConfig` chua cau hinh hai handler.

## 10. Secret, CORS va cac rui ro van hanh

`JwtService` doc `JWT_SECRET` (uu tien) hoac fallback `app.jwt.secret`; token expiration doc tu `JWT_EXPIRATION_MS` (fallback 3.600.000 ms). Secret HMAC phai du dai; voi khoa 256-bit co the tao cho local bang:

```bash
openssl rand -base64 32
```

Dat secret bang environment variable khi chay backend, khong commit secret that, khong dung chung secret giua local/test/production, va rotate secret khi nghi bi lo. Doi secret lam cac token da phat hanh khong con verify duoc. File `application.properties` hien co secret local; chi dung cho local va nen duoc thay bang secret manager/environment cho moi truong that.

Rui ro/cau hinh can nho:

- `CorsConfig` dang cho moi origin pattern va `allowCredentials(true)`; can gioi han domain frontend cu the. CORS khong thay the authentication/authorization.
- TLS/HTTPS can duoc bat o reverse proxy/deployment de bao ve password va Bearer token khi truyen.
- Khong log Authorization header, password, JWT, password hash hoac secret.
- Login chua co rate limiting/lockout; can can nhac chong brute force va theo doi dang nhap that bai.
- Chua co refresh token hay thu hoi access token. Logout phia client chi xoa token, khong huy token da phat hanh tren server.
- Filter hien xac thuc chu ky/han va lay role tu token, nhung khong doc lai tai khoan tu DB moi request. Neu tai khoan bi vo hieu hoa hoac role thay doi sau login, token cu van co the hoat dong voi role cu den khi het han.
- Tat CSRF chi phu hop voi API stateless dung Bearer token trong Authorization header; khong dua token vao cookie tu dong gui neu chua danh gia CSRF.

## 11. Trinh tu trien khai PBI-09/10

1. Chot ma tran role va cach cap tai khoan. Khong mo API tu dang ky role tuy y cho client.
2. Tao tai khoan qua quy trinh admin/seed an toan; luu mat khau bang BCrypt.
3. Tao `AuthController` va endpoint login goi `UserService.login`; kiem tra input va response khong lo hash.
4. Them test login thanh cong, sai password, username khong ton tai, user inactive, secret sai va token het han.
5. Chot chinh sach URL va method; bo `permitAll` cho API can bao ve, giu endpoint login cong khai co chu dich.
6. Gan `@PreAuthorize`/URL rules cho tung chuc nang; kiem tra quyen tai nguyen cua `RESIDENT` trong service.
7. Test 401, 403, role hop le va truy cap chéo apartment; sau do moi tich hop frontend.
8. Them doi mat khau neu pham vi PBI yeu cau: bat buoc authenticated user, kiem tra password cu bang `matches`, hash password moi, khong cho user doi role cua minh.

## 12. Checklist kiem thu

- Password luu trong DB la BCrypt hash, khong phai plaintext.
- Dang nhap thanh cong tra token co `sub`, role va `exp`; khong co password/hash.
- Sai password va username khong ton tai tra loi an toan, khong tiet lo username nao ton tai.
- Tai khoan inactive khong dang nhap duoc.
- Token bi sua, het han hoac ky bang secret khac khong duoc chap nhan.
- Request khong co token chi truy cap duoc endpoint public da dinh ro.
- `ACCOUNTANT` duoc goi API cau hinh phi; role khac nhan tu choi.
- `RESIDENT` khong doc/sua duoc du lieu can ho khac bang cach thay ID.
- CORS chi cho phep cac origin da duoc phe duyet.
- Khong co secret/token/password trong log, exception response hoac source control.

## 13. Tom tat trang thai code

Da co: entity `User`/`UserRole`, BCrypt encoder, service dang nhap, response DTO JWT, tao va verify JWT, Bearer filter, stateless SecurityConfig, method security va role checks tren fee config.

Chua co: HTTP endpoint login, tao tai khoan, doi mat khau, refresh/revoke token, ma tran quyen day du, authorization cho residents/campaigns/contributions, kiem tra cu dan chi xem ho minh, handler JSON thong nhat cho 401/403, va test nghiep vu security.

File code nen doc cung:

- `backend/src/main/java/com/example/demo/config/PasswordEncoderConfig.java`
- `backend/src/main/java/com/example/demo/config/SecurityConfig.java`
- `backend/src/main/java/com/example/demo/security/JwtAuthenticationFilter.java`
- `backend/src/main/java/com/example/demo/service/JwtService.java`
- `backend/src/main/java/com/example/demo/service/UserService.java`
- `backend/src/main/java/com/example/demo/controller/FeeConfigController.java`
- `backend/src/main/java/com/example/demo/entity/User.java`
- `backend/src/main/java/com/example/demo/entity/UserRole.java`
