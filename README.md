# PTIT Connect

Mã nguồn và hướng dẫn chạy đầy đủ nằm trong [consulting-booking/README.md](consulting-booking/README.md).

```powershell
cd consulting-booking
Copy-Item .env.example .env
docker compose up --build -d
```

Kiểm thử đầy đủ: `mvn verify` trong `consulting-booking/backend` (Docker đang chạy).
