# ROMS - Restaurant Ordering Management System

Khách quét QR trên bàn để gọi món, bếp nhận order ngay, nhân viên phục vụ theo dõi và tính tiền, quản trị viên quản lý menu, bàn, nhân viên và doanh thu.

| Vai trò | Màn hình | Đường dẫn |
|---|---|---|
| Khách | Menu, giỏ hàng, theo dõi order, gọi nhân viên, thanh toán QR | `/table/{mã QR}` |
| Phục vụ | Sơ đồ bàn, gọi món giúp khách, phục vụ, thu tiền | `/waiter` |
| Bếp | Bảng order theo trạng thái, đánh dấu xong từng món | `/kitchen` |
| Quản trị | Tổng quan, menu, bàn và mã QR, nhân viên, thanh toán, báo cáo | `/admin` |

**Công nghệ:** Java 21, Spring Boot 4.1 (Web MVC, Security, Data JPA, WebSocket/STOMP), SQL Server 2022, Flyway, React 19, TypeScript, Vite, Tailwind CSS, TanStack Query, Zustand.

## Chạy bằng Docker

```bash
cp .env.example .env
cp apps/api/.env.example apps/api/.env   # rồi điền JWT_SECRET (từ 32 ký tự)
docker compose up -d --build
```

- Web: http://localhost:5173
- Swagger: http://localhost:8080/swagger-ui.html

Tài khoản mẫu, chỉ có khi `SEED_DEMO_DATA=true`:

| Vai trò | Tên đăng nhập | Mật khẩu |
|---|---|---|
| Quản trị | `admin` | `Admin@123` (hoặc `ADMIN_PASSWORD` nếu có đặt) |
| Phục vụ | `waiter` | `Waiter@123` |
| Bếp | `kitchen` | `Kitchen@123` |

Để thử vai khách: đăng nhập quản trị, vào **Bàn và mã QR**, mở mã QR của một bàn rồi bấm vào link bên dưới mã.

### Quét QR bằng điện thoại thật

Điện thoại và máy tính cùng wifi. Đặt trong `.env` ở thư mục gốc rồi chạy lại `docker compose up -d`:

```
FRONTEND_URL=http://<IP máy tính>:5173
```

Sau đó mở web bằng chính địa chỉ này. `FRONTEND_URL` cũng là origin duy nhất được phép gọi API và WebSocket.

## Chạy khi phát triển

```bash
docker compose up -d db db-init          # SQL Server ở cổng 1433
cd apps/api && ./mvnw spring-boot:run    # đọc cấu hình từ apps/api/.env
npm install && npm run dev:web           # http://localhost:5173, tự chuyển /api và /ws sang 8080
```

`DB_PASSWORD` trong `apps/api/.env` phải giống trong `.env` ở thư mục gốc.

## Test

```bash
cd apps/api
./mvnw test      # unit test
./mvnw verify    # thêm integration test, cần Docker (Testcontainers tự mở SQL Server)
```

Ở thư mục gốc: `npm run lint`, `npm run typecheck`, `npm run build:web`. GitHub Actions chạy tất cả các bước trên.

## Cấu trúc

```
apps/api          Backend, chia package theo feature (order, payment, table, food...)
  src/main/resources/db/migration   Schema do Flyway quản lý
apps/web          Frontend (pages/guest, waiter, kitchen, admin)
packages/shared   Kiểu TypeScript của API
```

## Quy tắc nghiệp vụ

**Trạng thái order**

```
PENDING -> CONFIRMED -> PREPARING -> READY -> SERVED -> COMPLETED
   |           |
   +-----------+--> CANCELLED
```

- Bếp điều khiển `CONFIRMED`, `PREPARING`, `READY`. Phục vụ điều khiển `SERVED`. `COMPLETED` chỉ đến từ thanh toán.
- Từng món có trạng thái riêng: bếp báo xong từng món, phục vụ mang ra từng món. Order tự chuyển khi mọi món đã xong.

**Lượt khách (table session)**

- Mã QR cố định theo bàn. Khi vào bàn, khách nhận một `sessionToken` riêng cho lượt đó, nên khách cũ không xem hay gọi món vào lượt sau.
- Mỗi bàn tối đa một lượt đang mở, được bảo đảm bằng unique index trong DB.
- Thanh toán theo cả lượt, khi mọi order chưa hủy đã được phục vụ. Trong lúc chờ thanh toán, bàn không gọi thêm món được.

**Tính đúng đắn**

- Giá và tên món được lưu lại tại thời điểm order. Backend không nhận giá từ client.
- `clientRequestId` chống tạo trùng order khi client gửi lại request.
- Mọi thao tác ghi của một bàn khóa dòng của bàn đó trước, nên không có order lọt vào giữa lúc thanh toán.
- Sự kiện WebSocket chỉ gửi sau khi transaction commit.

## Real-time

Kết nối STOMP tại `/ws`. Nhân viên gửi header `Authorization: Bearer <token>` khi CONNECT.

| Topic | Ai nghe được |
|---|---|
| `/topic/kitchen` | Bếp, quản trị |
| `/topic/waiter` | Phục vụ, quản trị |
| `/topic/sessions/{sessionToken}` | Khách của lượt đó |

## Dịch vụ tùy chọn

- **PayOS**: điền `PAYOS_CLIENT_ID`, `PAYOS_API_KEY`, `PAYOS_CHECKSUM_KEY` để bật chuyển khoản QR. Khi deploy, đăng ký webhook `https://<domain>/api/payments/payos/webhook` trên trang PayOS. Khi chạy local PayOS không gọi webhook được, dùng nút **Kiểm tra đã nhận tiền**.
- **Cloudinary**: điền `CLOUDINARY_*` để tải ảnh món lên. Không có thì vẫn dùng được link ảnh.

## Trước khi chạy thật

- Đặt `SEED_DEMO_DATA=false` và `ADMIN_PASSWORD` mạnh trước lần khởi động đầu tiên.
- Đổi `DB_PASSWORD`, `JWT_SECRET`, và dùng một tài khoản SQL Server riêng thay cho `sa`.
- Đặt HTTPS phía trước và trỏ `FRONTEND_URL` về domain thật.
- Không mở cổng 1433 và 8080 ra internet; web đã chuyển tiếp API qua nginx.
