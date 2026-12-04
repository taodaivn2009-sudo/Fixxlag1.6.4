# MaliOptBTW (MC 1.6.4 — BTW CE 3.1.1)

Mod tối ưu FPS **100% phía Client** cho **Minecraft 1.6.4 + Better Than Wolves: Community Edition (BTW CE) 3.1.1**, tinh chỉnh riêng cho GPU di động **ARM Mali-G68** chạy qua **GL4ES** (chỉ dùng OpenGL 1.5 / 2.1 chuẩn của 1.6.4, không đụng ánh sáng Gloom, không tắt Mặt Trăng/Bầu Trời, không sửa logic server).

## 1. Tự động build file `.jar` bằng GitHub Actions

1. Đẩy toàn bộ thư mục dự án này lên repository GitHub (nhánh `main` hoặc `master`):
   ```bash
   git init
   git add .
   git commit -m "Initial MaliOptBTW"
   git branch -M main
   git remote add origin https://github.com/<user>/<repo>.git
   git push -u origin main
   ```
2. Vào tab **Actions** trên GitHub -> chọn lượt chạy **Build MaliOptBTW Mod** mới nhất -> kéo xuống mục **Artifacts** để tải `MaliOptBTW-mc1.6.4-btw3.1.1` (giải nén ra file `MaliOptBTW-1.0.0-mc1.6.4-btw3.1.1.jar`).
3. Để tự động tạo **GitHub Release** đính kèm trực tiếp file `.jar`:
   ```bash
   git tag v1.0.0
   git push origin v1.0.0
   ```
   Sau vài phút, file `.jar` sẽ xuất hiện ngay trong mục **Releases** của repo.

## 2. Cài đặt vào game

- Chép file `MaliOptBTW-1.0.0-mc1.6.4-btw3.1.1.jar` vào thư mục `mods/` của profile Minecraft 1.6.4 đã cài Legacy Fabric + BTW CE 3.1.1 (PojavLauncher, ZalithLauncher, PrismLauncher, MultiMC...).
- File cấu hình tự sinh tại `config/maliopt.properties` sau lần chạy đầu tiên.

## 3. Chỉnh menu trong game

Vào **Options -> Video Settings -> MaliOpt...** (mọi thay đổi lưu ngay lập tức, có nút **Reset Defaults** và **Done**):

- **Trang 1/3 — Smart Animations & Leaves**:
  - `Smart Animations`: Bật/tắt giãn nhịp texture động (giảm nghẽn `glTexSubImage2D` trên Mali-G68).
  - `Anim Interval`: Chu kỳ cập nhật `1 / 2 / 3 / 4 / 5 / 8 / 10` tick (mặc định `3t`).
  - Công tắc riêng: `Water`, `Lava`, `Fire/Campfire`, `Portal`, `Clock/Compass`, `Other (BTW)`.
  - `Cull Leaves`: Ẩn mặt lá bên trong khi bật đồ họa Fancy (tự tải lại chunk ngay khi bật/tắt).
  - `Entity Shadows`: Bật/tắt bóng tròn dưới chân thực thể (mặc định **OFF** để giảm draw call qua GL4ES).
- **Trang 2/3 — Render Limits, Chunks & Occlusion**:
  - `Entity Dist Limit` & `Entity Dist`: Giới hạn tầm hiển thị thực thể `16–128` block (mặc định `48`; tự bảo vệ người chơi, thú cưỡi và máy cơ học BTW như WindMill, WaterWheel, MovingPlatform, MovingAnchor).
  - `TileEntity Limit` & `TileEntity Dist`: Giới hạn tầm hiển thị TileEntity `16–128` block (mặc định `48`; luôn giữ Beacon).
  - `Chunk Budget` & `Chunks/Frame`: Số chunk tối đa được dựng lại mỗi khung hình (`0` = không giới hạn, `1–8`, mặc định `2`), ưu tiên chunk gần người chơi.
  - `Entity Occlusion`, `TileEntity Occlusion`, `Occlusion Cache TTL (2–4 ticks)`: Culling thực thể & TileEntity bị che khuất hoàn toàn sau khối đặc (luôn giữ trong bán kính `< 8` block và bảo vệ toàn bộ cơ chế BTW).
- **Trang 3/3 — Particle Controls**:
  - `Particle Control` & `Max Particles`: Giới hạn tổng số hạt `50–2000` (mặc định `300`).
  - Công tắc tắt riêng: `No Rain Splash`, `No Block Break FX`, `No Smoke / Torch Flame FX`.
