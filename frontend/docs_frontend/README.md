Cấu trúc folder frontend
apartment-management/
└── frontend/
    ├── .env     
    ├── node_modules/
    ├── public/
    ├── src/
    │   ├── api/
    │   ├── components/
    │   ├── pages/
    │   ├── App.jsx
    │   └── main.jsx
    ├── package.json
    └── vite.config.js

Trong đó file:
A. Folder api/ – Giao tiếp với Backend
Đây là nơi viết code gọi API từ Spring Boot.

B. Folder components/ – Các thành phần giao diện
Chứa những thành phần có thể sử dụng ở nhiều trang khác nhau.

C. Folder pages/ – Các trang của website
Đây là nơi chứa nội dung chính của từng trang.

D. App.jsx – Quản lý ứng dụng
Đây là nơi kết hợp các trang và thiết lập Router(điều hướng giống trong mạng máy tính á).

E. main.jsx – Điểm khởi chạy React