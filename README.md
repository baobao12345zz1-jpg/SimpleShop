# SimpleShop – Cửa hàng biến động giá

Plugin cửa hàng vật phẩm dành cho máy chủ Minecraft chạy Spigot/Paper. Người chơi có thể mua và bán vật phẩm thông qua giao diện kho đồ; giá mua và giá bán tự điều chỉnh theo giao dịch.

## Yêu cầu

- Java 21 trở lên.
- Spigot/Paper 1.21.11.
- Plugin [ItemsAdder](https://www.spigotmc.org/resources/itemsadder.73355/) 4.0.13 trở lên (khuyến nghị 4.0.16+), plugin [Vault](https://www.spigotmc.org/resources/vault.34315/) và một plugin kinh tế có hỗ trợ Vault (ví dụ EssentialsX).
- Maven để biên dịch mã nguồn.

## Cài đặt

1. Tải tệp `SimpleShop-1.1.jar` từ mục **Actions / Artifacts** sau khi quy trình biên dịch hoàn tất, hoặc tự biên dịch theo hướng dẫn bên dưới.
2. Đảm bảo máy chủ đã cài Vault và plugin kinh tế tương thích.
3. Chép `SimpleShop-1.0.jar` vào thư mục `plugins` của máy chủ.
4. Khởi động lại máy chủ. Plugin sẽ tạo tệp cấu hình tại `plugins/SimpleShop/config.yml`.
5. Chỉnh giá và vật phẩm trong `config.yml`, sau đó dùng `/shop reload` để tải lại cấu hình.

## Lệnh

| Lệnh | Chức năng |
|---|---|
| `/shop` | Mở giao diện cửa hàng |
| `/shop reload` | Tải lại cấu hình cửa hàng |
| `/shop resetprice` | Đưa giá mua và giá bán về giá gốc |

Hai lệnh quản trị yêu cầu quyền `simpleshop.admin`. Theo cấu hình mặc định, quyền này dành cho quản trị viên (OP).

## Cách giao dịch

- **Chuột trái:** mua số lượng vật phẩm được khai báo trong cấu hình.
- **Chuột phải:** bán số lượng vật phẩm được khai báo trong cấu hình.
- Sau mỗi giao dịch thành công, giá sẽ thay đổi theo mục `price-change` và bị giới hạn trong khoảng giá tối thiểu/tối đa.

## Cấu hình

Tệp: `plugins/SimpleShop/config.yml`

Các mục chính:

- `shop-title`: tiêu đề giao diện cửa hàng.
- `shop-size`: kích thước kho giao diện (bội số của 9, tối đa 54).
- `items`: danh sách vật phẩm trong cửa hàng.
- `slot`: vị trí vật phẩm trong giao diện.
- `material`: mã vật phẩm Minecraft thông thường.
- `itemsadder-id`: ID vật phẩm ItemsAdder, ví dụ `baobao_materials:da_cuong_hoa`.
- `amount`: số lượng vật phẩm mỗi lần mua/bán.
- `base-buy-price`, `base-sell-price`: giá mua/bán ban đầu.
- `current-buy-price`, `current-sell-price`: giá mua/bán hiện tại.
- `min-price`, `max-price`: giới hạn giá.
- `price-change`: mức thay đổi giá sau mỗi giao dịch.

**Lưu ý:** Giữ nguyên tên các khóa cấu hình và mã vật phẩm tiếng Anh. Đây là định danh mà plugin sử dụng để đọc cấu hình; chỉ nên dịch nội dung hiển thị như tên cửa hàng và tên vật phẩm.

## Biên dịch từ mã nguồn

Yêu cầu JDK 21 và Maven. Chạy tại thư mục chứa `pom.xml`:

```bash
mvn clean package
```

Tệp JAR sau khi biên dịch nằm tại:

```
target/SimpleShop-1.1.jar
```

## Công nghệ

- Java 21
- Spigot API
- Vault API
- ItemsAdder API (tùy chọn khi cấu hình vật phẩm ItemsAdder)
- Maven

## Ghi chú

SimpleShop không tạo tài khoản, không quản lý mật khẩu và không cấp token đăng nhập. Danh tính người chơi và quyền truy cập được máy chủ Minecraft/Bukkit quản lý; Vault chỉ cung cấp kết nối tới hệ thống kinh tế.


## Tích hợp ItemsAdder

Bản 1.1 hỗ trợ bán/mua vật phẩm ItemsAdder bằng API chính thức. Cài ItemsAdder, chép pack nguyên liệu vào `plugins/ItemsAdder/contents/baobao_materials`, chạy `/iareload` và `/iazip`, sau đó SimpleShop có thể đọc các ID đã khai báo.

Ví dụ trong `config.yml`:

```yaml
items:
  da_cuong_hoa:
    slot: 10
    itemsadder-id: "baobao_materials:da_cuong_hoa"
    amount: 1
    name: "&b&lĐá Cường Hóa"
    base-buy-price: 500
    base-sell-price: 200
    current-buy-price: 500
    current-sell-price: 200
    min-price: 100
    max-price: 5000
    price-change: 10
```

Chuột trái để mua, chuột phải để bán. Khi bán, plugin đối chiếu đúng ID ItemsAdder, không chỉ so sánh tên hiển thị.
