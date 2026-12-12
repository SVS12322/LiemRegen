# LiemRegen

Block tái tạo theo region cho Paper 1.20.4 – 1.21.x. Tích hợp WorldGuard (ghi đè `block-break: deny` cho block nông trại), Multiverse-Core (world load muộn), PlaceholderAPI.

## Y?u c?u

- Paper/Purpur 1.20.4 - 1.21.x
- Java 21
- WorldGuard (tuy chon)
- Multiverse-Core (tuy chon)
- PlaceholderAPI (tuy chon)

## C?i ??t

1. T?i `LiemRegen-1.0.0.jar` t? m?c **Releases** (ho?c build ? d??i).
2. B? v?o th? m?c `plugins/`.
3. Kh?i ??ng l?i server.
4. Ch?nh `plugins/LiemRegen/config.yml` n?u c?n r?i `/reload confirm`.

## Tính năng

**Vùng & wand**
- `/lr wand` — wand riêng (PersistentDataContainer key `liemregen:wand`), không trùng rìu gỗ WorldEdit. Chuột trái = A, chuột phải = B.
- `/lr create <tên>` — tạo vùng custom từ A/B, tự xoá wand + vị trí.
- Wand tự biến mất khi quit hoặc drop.
- `/lr linkwg <tên_wg> [world]` — trỏ thẳng tới region WorldGuard có sẵn.

**Block tái tạo**
- Mỗi vùng có danh sách Material + thời gian khôi phục riêng (giây, `0` = dùng `default-regen-seconds`).
- Phá block → drop vanilla đầy đủ (kể cả Fortune, vì để Bukkit tự xử lý `BlockBreakEvent`).
- Cây trồng `Ageable` (WHEAT, CARROTS, POTATOES, BEETROOTS...): đặt tạm age 0, khôi phục đúng `BlockData` gốc (chín, hướng...). `only-harvest-when-ripe` chặn thu hoạch cây non.
- Khôi phục đúng `BlockData` gốc, không phải Material thô.
- Chunk chưa load khi đến hạn → hẹn lại + khôi phục sớm qua `ChunkLoadEvent`.
- Tắt server → `restoreAllNow()` trả toàn bộ block về trạng thái gốc ngay, map không bị lỗ.

**Bảo vệ vùng custom**
- Block ngoài danh sách tái tạo: chặn phá/đặt.
- Chặn nhảy dẫm nát `FARMLAND` (trừ người có `liemregen.bypass`).
- Chặn nước/lava chảy vào từ ngoài, chặn bucket, chặn lửa, chặn piston, lọc block khỏi vụ nổ.

**WorldGuard ghi đè — cơ chế cốt lõi**

WorldGuard đăng ký `BlockBreakEvent` tại `EventPriority.HIGH` với `ignoreCancelled = true` (đã xác nhận qua bytecode `EventAbstractionListener`). Hệ quả: nếu event đã bị huỷ **trước** HIGH, WorldGuard không chạy → không kiểm tra flag → không gửi "Hey! Sorry, but you can't break that block here".

```
LOWEST   LiemRegen.onBreakPreempt   → nếu block thuộc vùng tái tạo: setCancelled(true)
HIGH     WorldGuard                 → ignoreCancelled=true ⇒ BỎ QUA, không message
HIGHEST  LiemRegen.onBreakHandle    → block hợp lệ: setCancelled(false), đặt placeholder, hẹn giờ;
                                      block không hợp lệ (vùng custom): giữ cancel
```

Kết quả: nhà cửa xung quanh vẫn bị `block-break: deny` bảo vệ tuyệt đối, chỉ block trong danh sách tái tạo đi xuyên qua. Không cần tắt flag WG nào.

## Lệnh

| Lệnh | Quyền |
|---|---|
| `/lr wand` | `liemregen.use` hoặc `liemregen.admin` |
| `/lr create <tên>` | `liemregen.admin` |
| `/lr linkwg <tên_wg> [world]` | `liemregen.admin` |
| `/lr delete <tên>` | `liemregen.admin` |
| `/lr addblock <vùng> <material> [giây]` | `liemregen.admin` |
| `/lr removeblock <vùng> <material>` | `liemregen.admin` |
| `/lr settime <vùng> <material> <giây\|reset>` | `liemregen.admin` |
| `/lr edit <vùng>` — GUI | `liemregen.admin` |
| `/lr list` | `liemregen.admin` |
| `/lr reload` | `liemregen.admin` |

`liemregen.bypass` — bỏ qua mọi bảo vệ vùng.

## Placeholder

`%liemregen_region%` — vùng custom chứa player (hoặc `-`)
`%liemregen_pending_region%` — số block đang chờ trong vùng đó
`%liemregen_total_blocks%` — tổng block đang chờ toàn server
`%liemregen_regions%` — tổng số vùng

## Cấu hình

`config.yml`: `default-regen-seconds`, `placeholder-block` (AIR/COBBLESTONE/...), `crop-placeholder-age-0`, `only-harvest-when-ripe`, `max-restores-per-tick`, `max-pending-blocks`, `restore-on-disable`, `wand.*`, `messages.*`.

`regions.yml` — tự sinh, dễ đọc, sửa tay được khi server tắt:

```yaml
regions:
  farm:
    world: farming
    type: custom
    min: {x: 10, y: 60, z: 20}
    max: {x: 30, y: 64, z: 40}
    blocks:
      WHEAT: 30
      CARROTS: 0
```

## Build

```bat
build-jar.bat
```
Jar → `build/LiemRegen-1.0.0.jar`. Hoặc `mvn package`.

## Ghi chú kiến trúc

- **WorldGuard hook tách đôi**: `WorldGuardHooks.create()` (import `com.sk89q.*`) chỉ được class-load khi WG có mặt. `LiemRegenPlugin` không tham chiếu `com.sk89q` trực tiếp — server không có WG vẫn enable sạch. Đã verify bằng byte-scan constant pool: `LiemRegenPlugin` = false, `WorldGuardHookImpl` = true.
- **Chống trùng block**: `PendingBlock` clone `BlockData`; map `world|xyz → PendingBlock` đảm bảo phá lại block chưa hồi không tạo 2 entry. `PriorityQueue` sắp theo `dueTick`.
- **Toàn bộ trên main thread**: schedule từ `BlockBreakEvent`, tick từ scheduler, restore từ `onDisable`. Không cần lock; các getter cho PAPI đồng bộ nhẹ bằng `synchronized`.
- **An toàn tắt server**: `onDisable` gọi `restoreAllNow()` trước khi lưu `regions.yml`.
