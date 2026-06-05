# Phần 1 - Thiết kế Kiến trúc

## 1. Kiến trúc tổng thể

Hệ thống sử dụng cơ chế xác thực dựa trên JWT gồm:

- Access Token (thời gian sống ngắn: 5-15 phút)
- Refresh Token (thời gian sống dài: 7 ngày)
- Refresh Token được lưu trong Database
- Trạng thái thu hồi (Revoke) được quản lý tại Database
- Spring Security + JWT Filter chịu trách nhiệm xác thực yêu cầu

### Thành phần chính

```text
Client
   |
   v
Spring Security Filter
   |
   v
Authentication Service
   |
   +---- JWT Service
   |
   +---- RefreshToken Service
   |
   +---- Database
```

---

# 2. Kịch bản 1 - Đăng nhập và cấp cặp Token

## Sequence Diagram

```mermaid
sequenceDiagram

Client->>AuthController: POST /login
AuthController->>AuthenticationManager: authenticate()

AuthenticationManager->>Database: Verify username/password
Database-->>AuthenticationManager: User

AuthenticationManager-->>AuthController: Authentication Success

AuthController->>JwtService: Generate Access Token
JwtService-->>AuthController: Access Token

AuthController->>RefreshTokenService: Create Refresh Token
RefreshTokenService->>Database: Save Refresh Token

Database-->>RefreshTokenService: Saved

RefreshTokenService-->>AuthController: Refresh Token

AuthController-->>Client: Access Token + Refresh Token
```

## Luồng xử lý

### Bước 1

Người dùng gửi:

```http
POST /login
```

kèm:

```json
{
  "username": "employee01",
  "password": "123456"
}
```

---

### Bước 2

Spring Security xác thực tài khoản.

---

### Bước 3

Nếu thành công:

Sinh:

```text
Access Token
```

Ví dụ:

```text
Hết hạn sau 15 phút
```

và

```text
Refresh Token
```

Ví dụ:

```text
Hết hạn sau 7 ngày
```

---

### Bước 4

Refresh Token được lưu trong Database.

Ví dụ:

```text
id
token
user_id
expires_at
revoked = false
```

---

### Bước 5

Trả về cho Client:

```json
{
  "accessToken": "...",
  "refreshToken": "..."
}
```

---

# 3. Kịch bản 2 - Dùng Refresh Token cấp Access Token mới

## Sequence Diagram

```mermaid
sequenceDiagram

Client->>AuthController: POST /refresh-token

AuthController->>RefreshTokenService: verifyToken()

RefreshTokenService->>Database: Find Refresh Token

Database-->>RefreshTokenService: Token

RefreshTokenService-->>AuthController: Valid

AuthController->>JwtService: Generate Access Token

JwtService-->>AuthController: New Access Token

AuthController-->>Client: New Access Token
```

## Luồng xử lý

### Bước 1

Access Token hết hạn.

Client nhận:

```http
401 Unauthorized
```

---

### Bước 2

Client gửi:

```http
POST /refresh-token
```

kèm Refresh Token.

---

### Bước 3

Hệ thống kiểm tra:

```text
Token tồn tại?
```

```text
Token hết hạn?
```

```text
Token đã bị revoke?
```

---

### Bước 4

Nếu hợp lệ:

Sinh Access Token mới.

---

### Bước 5

Trả về:

```json
{
  "accessToken": "new_access_token"
}
```

Người dùng không cần đăng nhập lại.

---

# 4. Kịch bản 3 - Revoke Token (Panic Button)

## Sequence Diagram

```mermaid
sequenceDiagram

Admin->>AuthController: POST /logout-all

AuthController->>RefreshTokenService: revokeAll(user)

RefreshTokenService->>Database: Update revoked=true

Database-->>RefreshTokenService: Success

RefreshTokenService-->>AuthController: Success

AuthController-->>Admin: 200 OK
```

## Luồng xử lý

### Bước 1

Admin hoặc người dùng nhấn:

```text
Logout All Devices
```

---

### Bước 2

API:

```http
POST /logout-all
```

---

### Bước 3

RefreshTokenService thực hiện:

```sql
UPDATE refresh_token
SET revoked = true
WHERE user_id = ?
```

---

### Bước 4

Toàn bộ Refresh Token của người dùng bị vô hiệu hóa.

---

### Bước 5

Từ thời điểm đó:

```text
Không thể tạo Access Token mới
```

từ các Refresh Token cũ.

---

# 5. Chiến lược lưu trữ trạng thái Revoke

## Giải pháp lựa chọn

Lưu trạng thái thu hồi trực tiếp trong bảng Refresh Token.

Cấu trúc:

```text
refresh_token
-------------
id
token
user_id
expires_at
revoked
created_at
```

Ví dụ:

| token | revoked |
|---------|---------|
| RT1 | true |
| RT2 | false |

---

## Lý do lựa chọn

### Đơn giản

Không cần Redis hoặc Blacklist riêng.

---

### Dễ triển khai

Spring Data JPA hỗ trợ trực tiếp.

Ví dụ:

```java
Optional<RefreshToken> findByToken(String token);
```

---

### Dễ mở rộng

Có thể thêm:

```text
device_id
user_agent
ip_address
```

trong tương lai.

---

# 6. Kiểm tra Revoke nhanh nhất

Khi nhận Refresh Token:

```java
public boolean verifyToken(String token) {

    RefreshToken refreshToken =
            repository.findByToken(token)
                      .orElse(null);

    if(refreshToken == null) {
        return false;
    }

    if(refreshToken.getRevoked()) {
        return false;
    }

    if(refreshToken.getExpiresAt().before(new Date())) {
        return false;
    }

    return true;
}
```

Quá trình kiểm tra:

```text
Receive Refresh Token
          |
          v
Find By Token
          |
          v
Exists ?
          |
     Yes / No
          |
          v
Revoked ?
          |
     Yes / No
          |
          v
Expired ?
          |
     Yes / No
          |
          v
Generate New Access Token
```

---

# 7. Đề xuất tối ưu nâng cao

Nếu hệ thống có lượng truy cập lớn:

```text
Database
+
Redis Cache
```

Khi revoke:

```text
Token ID
```

được lưu vào Redis.

Khi kiểm tra:

```text
Check Redis trước
```

thay vì truy vấn Database.

Ưu điểm:

- O(1) lookup.
- Giảm tải Database.
- Phù hợp hệ thống lớn.

Tuy nhiên đối với hệ thống HR Portal nội bộ của doanh nghiệp, việc lưu trạng thái revoke trực tiếp trong Database là đủ đáp ứng yêu cầu nghiệp vụ và đơn giản hơn trong triển khai.

---

# 8. Kết luận

Kiến trúc đề xuất sử dụng mô hình Access Token ngắn hạn kết hợp Refresh Token dài hạn nhằm cân bằng giữa trải nghiệm người dùng và bảo mật hệ thống. Refresh Token được lưu trong Database cùng trạng thái revoke để hỗ trợ cơ chế thu hồi phiên làm việc tức thời. Khi Admin hoặc người dùng kích hoạt chức năng "Panic Button", toàn bộ Refresh Token liên quan sẽ bị đánh dấu thu hồi, ngăn chặn hoàn toàn việc tạo Access Token mới và đảm bảo quyền truy cập bị vô hiệu hóa ngay lập tức.
