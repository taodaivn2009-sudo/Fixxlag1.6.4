# MaliOptBTW (MC 1.6.4 — BTW CE 3.1.1)

Mod tối ưu FPS **100% phía Client** cho **Minecraft 1.6.4 + Better Than Wolves: Community Edition (BTW CE) 3.1.1**, tích hợp giao diện Cài đặt Video phẳng phong cách **Sodium** và đa ngôn ngữ tự động (**Tiếng Việt / Tiếng Anh**), tối ưu riêng cho GPU di động **ARM Mali-G68** chạy qua **GL4ES** (chỉ dùng OpenGL 1.5 / 2.1, không blur shader, không can thiệp ánh sáng Gloom, không tắt Mặt Trăng/Bầu Trời, không chỉnh logic server).

## 1. Tự động build file `.jar` bằng GitHub Actions

1. Đẩy toàn bộ thư mục dự án lên repository GitHub (nhánh `main` hoặc `master`):
   ```bash
   git init
   git add .
   git commit -m "MaliOptBTW with Sodium-style UI and vi_VN/en_US"
   git branch -M main
   git remote add origin https://github.com/<user>/<repo>.git
   git push -u origin main
   ```
2. Vào tab **Actions** trên GitHub -> chọn lượt chạy **Build MaliOptBTW Mod** mới nhất -> tải Artifact `MaliOptBTW-mc1.6.4-btw3.1.1` (chứa file `MaliOptBTW-1.0.0-mc1.6.4-btw3.1.1.jar`).
3. Để tự động tạo **GitHub Release** đính kèm trực tiếp file `.jar`:
   ```bash
   git tag v1.0.0
   git push origin v1.0.0
   ```

## 2. Cài đặt vào game

- Chép file `MaliOptBTW-1.0.0-mc1.6.4-btw3.1.1.jar` vào thư mục `mods/` của profile Minecraft 1.6.4 đã cài Legacy Fabric + BTW CE 3.1.1 (PojavLauncher, ZalithLauncher, PrismLauncher, MultiMC...).
- File cấu hình tự sinh tại `config/maliopt.properties` sau lần chạy đầu tiên.

## 3. Giao diện Cài đặt Video phong cách Sodium & Đa ngôn ngữ

Mở **Cài đặt -> Cài đặt hình ảnh (Options -> Video Settings)** để vào thẳng giao diện phẳng kiểu Sodium. Khi chọn **Tiếng Việt (`vi_VN`)** trong Minecraft, toàn bộ tab, tùy chọn, khung mô tả và nút bấm tự động chuyển sang Tiếng Việt ngay lập tức không cần khởi động lại game.

- **Tab 1 — Chung (General):** Tầm nhìn, Độ sáng (tôn trọng trần Gamma/Gloom BTW 3.1.1), Giới hạn FPS, VSync, Tỷ lệ giao diện, Đung đưa góc nhìn, Toàn màn hình.
- **Tab 2 — Chất lượng (Quality):** Đồ họa (Nhanh/Đẹp), Ánh sáng mượt, Mây, Hạt mặc định, Cắt mặt khuất lá cây (Cull Leaves), Đổ bóng thực thể, và nhóm Animation thông minh (Nước, Dung nham, Lửa/Lửa trại, Cổng Nether, Đồng hồ/La bàn, Animation khác của BTW).
- **Tab 3 — Hiệu năng (Performance):** Chu kỳ texture động (`1–10` tick), Ngân sách dựng Chunk/khung hình (`1–8` hoặc Không giới hạn), Khoảng cách hiển thị Thực thể & TileEntity (`16–128` khối), Cắt khuất Thực thể & TileEntity (Occlusion Culling kèm Whitelist BTW + cache `2–4` tick), Kiểm soát tổng số hạt (`50–2000`) và tắt chọn lọc hạt mưa văng / vỡ block / khói & lửa.
- **Tab 4 — Nâng cao (Advanced):** Hiện FPS gọn góc màn hình, Công tắc tổng tắt khẩn cấp toàn bộ tối ưu, và Khôi phục mặc định Mali-G68.
- **Nút hành động:** Thay đổi được giữ ở dạng nháp cho đến khi bấm **Áp dụng (Apply)** (hoặc hủy bằng **Hoàn tác / Undo**). Bấm **Cài đặt gốc... (Vanilla...)** ở góc trên phải để mở màn hình Video Settings gốc của MC 1.6.4/BTW khi cần truy cập nút của addon khác (như Neodymium).
