<div align="center">
 
# 🎵 Wonder Music — Backend API
 
**REST API cho ứng dụng nghe nhạc Wonder Music**<br>
Tài khoản người dùng · Playlist · Khu vực quản trị
 
![Java](https://img.shields.io/badge/Java-25-ED8B00?style=for-the-badge&logo=openjdk&logoColor=white)
![Spring Boot](https://img.shields.io/badge/Spring_Boot-3.5-6DB33F?style=for-the-badge&logo=springboot&logoColor=white)
![PostgreSQL](https://img.shields.io/badge/PostgreSQL-4169E1?style=for-the-badge&logo=postgresql&logoColor=white)
![Redis](https://img.shields.io/badge/Redis-DC382D?style=for-the-badge&logo=redis&logoColor=white)
![Docker](https://img.shields.io/badge/Docker-2496ED?style=for-the-badge&logo=docker&logoColor=white)
 
[Tính năng](#-tính-năng) •
[Kiến trúc](#️-kiến-trúc) •
[Bắt đầu nhanh](#-bắt-đầu-nhanh) •
[Cấu hình](#️-cấu-hình) •
[Kiểm thử](#-kiểm-thử) •
[Cấu trúc](#-cấu-trúc-dự-án)
 
</div>
 
---
 
## ✨ Tính năng
 
| Nhóm | Mô tả |
| :--- | :--- |
| 🔐 **Xác thực** | Đăng ký, đăng nhập bằng JWT và Google OAuth2 |
| 🎧 **Âm nhạc** | Quản lý hồ sơ, nghệ sĩ, album, bài hát, thể loại và playlist |
| ⭐ **Tương tác** | Theo dõi, đánh giá và lưu lịch sử nghe |
| 🛡️ **Kiểm duyệt** | Gửi yêu cầu nghệ sĩ, kiểm duyệt bài hát, xử lý báo cáo |
| 🧰 **Quản trị** | Người dùng, nội dung, thông báo, banner, media, nhật ký hoạt động |
| 💾 **Lưu trữ** | Metadata trong PostgreSQL, schema quản lý bằng Flyway, media qua Cloudinary |
 
## 🏗️ Kiến trúc
 
```mermaid
flowchart LR
    Client["🖥️ Frontend<br/>localhost:3000"] -->|"/api/**"| Security
 
    subgraph API["⚙️ Spring Boot API :8080"]
        direction LR
        Security["🔐 Security<br/>JWT · OAuth2"] --> Controller --> Service --> Repository
    end
 
    Repository --> DB[("🐘 PostgreSQL")]
    Service --> Cloud["☁️ Cloudinary"]
    API -.-> Redis[("⚡ Redis")]
    Security -.-> Google["🔑 Google OAuth2"]
```
 
## 🧩 Công nghệ
 
| Thành phần | Công nghệ |
| :--- | :--- |
| Ngôn ngữ & framework | Java 25, Spring Boot 3.5 |
| Web & bảo mật | Spring Web, Spring Security, OAuth2 Client |
| Dữ liệu | Spring Data JPA, PostgreSQL, Flyway, Redis |
| Build & kiểm thử | Maven, Spring Boot Test, JUnit |
 
## 🚀 Bắt đầu nhanh
 
### 🐳 Cách 1: Chạy bằng Docker
 
> [!NOTE]
> PostgreSQL và các dịch vụ phụ trợ cần sẵn sàng trước khi chạy container.
 
**1. Build image** (từ thư mục gốc repository)
 
```bash
docker build -t wonder-music-api ./api
```
 
**2. Chạy container**
 
```bash
docker run --rm -p 8080:8080 \
  -e DATABASE_URL=jdbc:postgresql://host.docker.internal:5432/music_app \
  -e DATABASE_USERNAME=postgres \
  -e DATABASE_PASSWORD=change-me \
  -e JWT_SECRET=replace-with-a-long-random-secret \
  wonder-music-api
```
 
> [!TIP]
> Trên Linux (Docker Engine), thêm `--add-host=host.docker.internal:host-gateway` để container truy cập được PostgreSQL trên máy host.
 
### 💻 Cách 2: Chạy local
 
**Yêu cầu:** JDK 25, Maven, PostgreSQL.
 
Cấu hình [biến môi trường](#️-cấu-hình), rồi chạy từ thư mục `api`:
 
```bash
# macOS / Linux
./mvnw spring-boot:run
```
 
```powershell
# Windows PowerShell
.\mvnw.cmd spring-boot:run
```
 
🌐 API mặc định chạy tại **http://localhost:8080**
 
> [!NOTE]
> Frontend hiện được cấu hình cho origin `http://localhost:3000` khi gọi các route `/api/**`.
 
## ⚙️ Cấu hình
 
| Biến môi trường | Nhóm | Mô tả |
| :--- | :--- | :--- |
| `DATABASE_URL` | 🐘 Database | JDBC URL của PostgreSQL |
| `DATABASE_USERNAME` | 🐘 Database | Tên đăng nhập database |
| `DATABASE_PASSWORD` | 🐘 Database | Mật khẩu database |
| `JWT_SECRET` | 🔐 Bảo mật | Khóa bí mật cho JWT |
| `GOOGLE_CLIENT_ID` | 🔑 Google OAuth2 | Client ID |
| `GOOGLE_CLIENT_SECRET` | 🔑 Google OAuth2 | Client secret |
| `CLOUDINARY_CLOUD_NAME` | ☁️ Cloudinary | Tên cloud |
| `CLOUDINARY_API_KEY` | ☁️ Cloudinary | API key |
| `CLOUDINARY_API_SECRET` | ☁️ Cloudinary | API secret |
 
Ngoài ra, cần cấu hình thêm thông tin cho **tài khoản seed**.
 
> [!WARNING]
> Không commit secret thật vào Git hoặc đưa vào Docker image. Hãy thay mọi giá trị ví dụ bằng cấu hình riêng của môi trường chạy.
 
> [!IMPORTANT]
> Flyway tự động cập nhật schema database khi ứng dụng khởi động.
 
## 🧪 Kiểm thử
 
Chạy từ thư mục `api`:
 
```bash
# macOS / Linux
./mvnw test
```
 
```powershell
# Windows PowerShell
.\mvnw.cmd test
```
 
## 📁 Cấu trúc dự án
 
```text
api/
└── src/
    ├── main/
    │   ├── java/com/ms/app/
    │   │   ├── controller/   # REST controllers
    │   │   ├── service/      # Nghiệp vụ ứng dụng
    │   │   ├── repository/   # Truy cập dữ liệu
    │   │   ├── model/        # Entity và mô hình dữ liệu
    │   │   └── Security/     # JWT và cấu hình bảo mật
    │   └── resources/        # Cấu hình và migration database
    └── test/                 # Kiểm thử backend
```
 