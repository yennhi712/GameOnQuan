# Game Ô Ăn Quan

Game Ô Ăn Quan được xây dựng bằng Java và JavaFX, mô phỏng trò chơi dân gian Việt Nam với giao diện đồ họa trực quan.

Project được thực hiện trong môn Lập trình Java.

## Giới thiệu

Trò chơi hỗ trợ nhiều chế độ:

- Người chơi với AI
- Hai người chơi trên cùng máy
- Hai người chơi qua mạng TCP/IP
- AI với 3 mức độ: Dễ, Trung Bình, Khó
- Lưu kết quả ván chơi ra file `.txt`

Game mô phỏng bàn chơi gồm 12 ô dân và 2 ô quan, đồng thời xử lý các chức năng rải quân, ăn quân, tính điểm và kết thúc ván theo luật chơi.

## Công nghệ sử dụng

- Java 21
- JavaFX 21
- Maven
- TCP Socket cho chế độ chơi online
- FXML cho giao diện
- Git / GitHub

Project sử dụng Maven để quản lý thư viện và chạy ứng dụng.

## Yêu cầu môi trường

Trước khi chạy project, cần cài:

1. JDK 21
2. Git nếu muốn clone project
3. Kết nối Internet để Maven tải các thư viện cần thiết trong lần chạy đầu tiên.

Kiểm tra Java:

```bash
java -version
```

Kiểm tra Maven:

```bash
mvn -version
```

Project đã đi kèm Maven Wrapper (`mvnw` và `mvnw.cmd`), vì vậy có thể chạy Maven mà không cần cài Maven riêng.

## Cách chạy project

### Cách 1: Chạy bằng IntelliJ IDEA

#### Bước 1: Clone project

Mở Terminal và chạy:

```bash
git clone https://github.com/yennhi712/GameOnQuan.git
```

Sau đó:

```bash
cd GameOnQuan
```

#### Bước 2: Mở project

Mở thư mục `GameOnQuan` bằng IntelliJ IDEA.

IntelliJ sẽ nhận diện file `pom.xml` và tự động tải các thư viện Maven cần thiết.

#### Bước 3: Chạy chương trình

Có thể chạy trực tiếp từ IntelliJ bằng class main của chương trình.

Hoặc sử dụng Maven:

```bash
mvn clean javafx:run
```

## Chạy bằng Windows PowerShell

Sau khi clone project:

```powershell
git clone https://github.com/yennhi712/GameOnQuan.git
cd GameOnQuan
```

Chạy chương trình:

```powershell
.\mvnw.cmd clean javafx:run
```

Nếu máy đã cài Maven:

```powershell
mvn clean javafx:run
```

## Các chế độ chơi

### 1. Người chơi với AI

Người chơi có thể lựa chọn 3 mức độ AI:

- Dễ
- Trung Bình
- Khó

Sau khi chọn cấp độ, người chơi thực hiện các lượt đi và AI sẽ tự động xử lý nước đi của mình.

### 2. Hai người chơi

Hai người chơi có thể chơi theo lượt trên cùng máy.

### 3. Chơi online

Game hỗ trợ hai người chơi kết nối thông qua TCP/IP.

Luồng hoạt động:

```text
Player 1
   |
   | Tạo phòng
   v
Game Server
   |
   | Mã phòng
   v
Player 2
   |
   | Tham gia phòng
   v
Bắt đầu trận
```

Server chịu trách nhiệm quản lý kết nối, phòng chơi và đồng bộ trạng thái giữa hai người chơi.

### Quy trình chơi online

1. Người chơi 1 tạo phòng.
2. Server tạo và quản lý phòng.
3. Người chơi 2 nhập mã phòng để tham gia.
4. Server kiểm tra phòng.
5. Hai người chơi được ghép vào cùng phòng.
6. Server đồng bộ nước đi và trạng thái game.
7. Khi trận đấu kết thúc, kết quả được gửi tới người chơi.



## Lưu kết quả

Sau khi kết thúc trận đấu, chương trình hiển thị kết quả và lưu thông tin ván chơi ra file `.txt`.

File kết quả có thể chứa thông tin người chơi và kết quả của ván đấu.

Các file kết quả phát sinh trong quá trình chạy game được loại khỏi repository thông qua `.gitignore`.

## Cấu trúc project

```text
GameOnQuan/
|
├── .mvn/
│   └── wrapper/
|
├── sounds/
│   └── ...
|
├── src/
│   └── main/
│       ├── java/
│       │   └── org/
│       │       └── example/
│       │           └── demo1/
│       |
│       └── resources/
│           └── ...
|
├── .gitignore
├── mvnw
├── mvnw.cmd
├── pom.xml
└── README.md
```

## Chức năng chính

- Màn hình chính
- Hướng dẫn chơi
- Chọn chế độ chơi
- Chơi với AI
- Chơi 2 người
- Tạo phòng
- Tham gia phòng bằng mã phòng
- Kết nối Client/Server
- Đồng bộ dữ liệu giữa người chơi
- Thông báo ăn quân/ăn quan
- Hiển thị điểm số
- Hiển thị kết quả thắng/thua
- Lưu kết quả ván chơi

Các chức năng trên được mô tả và minh họa trong báo cáo của project.

## Lưu ý khi chạy

### Java version

Project sử dụng Java 21 và JavaFX 21.

Nên sử dụng JDK 21 để tránh lỗi tương thích.

### Maven

Trên Windows có thể sử dụng:

```powershell
.\mvnw.cmd clean javafx:run
```

Hoặc nếu đã cài Maven:

```powershell
mvn clean javafx:run
```

### Chế độ online

Để chơi online, cần đảm bảo Server và Client có thể kết nối với nhau qua địa chỉ IP và port mà chương trình sử dụng.

## Hướng phát triển

Một số hướng phát triển của project:

- Bổ sung bảng xếp hạng theo ngày, tuần, tháng.
- Lưu lịch sử nhiều ván chơi bằng MySQL hoặc SQLite.
- Phát triển phiên bản Android/iOS.
- Cải thiện giao diện và thêm nhiều theme.
- Nâng cấp AI để có chiến thuật thông minh hơn.

## Báo cáo

Báo cáo của project trình bày:

- Đặc tả hệ thống
- Flowchart
- Use Case
- State Diagram
- Sequence Diagram
- Class Diagram
- Giao diện chương trình
- Kết quả thực hiện
- Hướng phát triển

## Repository

GitHub:

https://github.com/yennhi712/GameOnQuan

## Môn học

Lập trình Java

Đề tài: Ô Ăn Quan

Trường Đại học Ngoại ngữ – Tin học Thành phố Hồ Chí Minh

Khoa Công nghệ Thông tin
