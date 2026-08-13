package org.example.demo1;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.stage.Stage;

import java.io.IOException;
import java.net.URL;
import java.util.Optional;
import java.util.ResourceBundle;

public class HelloController implements Initializable {

    private AudioManager audioManager;

    @FXML
    private Button startButton;

    @FXML
    private Button guideButton;

    @FXML
    private Button muteButton;

    @FXML
    private Label audioStatusLabel;

    // Danh sách mã phòng có sẵn
    private static final String[] ROOM_CODES = {
            "ROOM001", "ROOM002", "ROOM003", "ROOM004", "ROOM005",
            "GAME123", "PLAY456", "OAQUAN1", "OAQUAN2", "OAQUAN3"
    };

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        audioManager = new AudioManager();

        // Bắt đầu phát nhạc nền khi game khởi động
        audioManager.playBackgroundMusic("nhac_nen.mp3");

        // Cập nhật trạng thái âm thanh
        updateAudioStatus();

        System.out.println("✅ HelloController đã được khởi tạo");
    }

    @FXML
    private void onStartButtonClick() {
        System.out.println("🎮 Bấm nút BẮT ĐẦU");

        // Dừng nhạc nền khi bắt đầu chơi
        audioManager.stopBackgroundMusic();

        // Hiển thị dialog chọn chế độ chơi
        showGameModeSelection();
    }

    @FXML
    private void onGuideButtonClick() {
        System.out.println("📖 Bấm nút HƯỚNG DẪN");
        showGuideDialog();
    }

    @FXML
    private void onMuteButtonClick() {
        audioManager.toggleMute();
        updateAudioStatus();
        System.out.println("🔊 Toggle âm thanh: " + (audioManager.isMuted() ? "TẮT" : "BẬT"));
    }

    private void showGameModeSelection() {
        try {
            System.out.println("🎯 Hiển thị dialog chọn chế độ chơi");

            // Tạo dialog chọn chế độ
            Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
            alert.setTitle("Chọn chế độ chơi");
            alert.setHeaderText("Chọn chế độ chơi Ô Ăn Quan");
            alert.setContentText("Bạn muốn chơi theo chế độ nào?");

            // Tạo các nút tùy chọn
            ButtonType twoPlayerButton = new ButtonType("👥 2 Người Chơi");
            ButtonType vsComputerButton = new ButtonType("🤖 Chơi với Máy");
            ButtonType cancelButton = ButtonType.CANCEL;

            alert.getButtonTypes().setAll(twoPlayerButton, vsComputerButton, cancelButton);

            Optional<ButtonType> result = alert.showAndWait();

            if (result.isPresent()) {
                if (result.get() == twoPlayerButton) {
                    showTwoPlayerOptions();
                } else if (result.get() == vsComputerButton) {
                    startVsComputerMode();
                }
                // Nếu Cancel thì phát lại nhạc
                else {
                    audioManager.playBackgroundMusic("nhac_nen.mp3");
                }
            } else {
                // Nếu đóng dialog thì phát lại nhạc
                audioManager.playBackgroundMusic("nhac_nen.mp3");
            }

        } catch (Exception e) {
            System.err.println("❌ Lỗi khi hiển thị dialog chọn chế độ: " + e.getMessage());
            e.printStackTrace();
            showError("Lỗi khi hiển thị dialog: " + e.getMessage());
            audioManager.playBackgroundMusic("nhac_nen.mp3");
        }
    }

    private void showTwoPlayerOptions() {
        try {
            System.out.println("👥 Hiển thị tùy chọn 2 người chơi");

            Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
            alert.setTitle("Chế độ 2 Người Chơi");
            alert.setHeaderText("Tạo phòng mới hoặc tham gia phòng có sẵn");
            alert.setContentText("Chọn một tùy chọn:");

            ButtonType createRoomButton = new ButtonType("🏠 Tạo Phòng Mới (Host)");
            ButtonType joinRoomButton = new ButtonType("🚪 Tham Gia Phòng (Client)");
            ButtonType backButton = new ButtonType("⬅️ Quay Lại");

            alert.getButtonTypes().setAll(createRoomButton, joinRoomButton, backButton);

            Optional<ButtonType> result = alert.showAndWait();

            if (result.isPresent()) {
                if (result.get() == createRoomButton) {
                    startAsHost();
                } else if (result.get() == joinRoomButton) {
                    startAsClient();
                } else if (result.get() == backButton) {
                    showGameModeSelection();
                }
            } else {
                audioManager.playBackgroundMusic("nhac_nen.mp3");
            }

        } catch (Exception e) {
            System.err.println("❌ Lỗi khi hiển thị tùy chọn 2 người chơi: " + e.getMessage());
            e.printStackTrace();
            showError("Lỗi: " + e.getMessage());
        }
    }

    private void startAsHost() {
        try {
            // Nhập tên người chơi
            String playerName = getPlayerNameInput("Chủ phòng (Host)");
            if (playerName == null || playerName.trim().isEmpty()) {
                audioManager.playBackgroundMusic("nhac_nen.mp3");
                return;
            }

            // Thiết lập thông tin game
            HelloApplication.setClientMode(false, playerName); // Host

            System.out.println("🏠 Bắt đầu làm Host - Tên: " + playerName);

            // Load AutoPortGameController và thiết lập làm Host
            loadGameController(true);

        } catch (Exception e) {
            System.err.println("❌ Lỗi khi tạo phòng: " + e.getMessage());
            e.printStackTrace();
            showError("Không thể tạo phòng: " + e.getMessage());
        }
    }

    private void startAsClient() {
        try {
            // Nhập tên người chơi
            String playerName = getPlayerNameInput("Người tham gia (Client)");
            if (playerName == null || playerName.trim().isEmpty()) {
                audioManager.playBackgroundMusic("nhac_nen.mp3");
                return;
            }

            // Thiết lập thông tin game
            HelloApplication.setClientMode(true, playerName); // Client

            System.out.println("🚪 Bắt đầu làm Client - Tên: " + playerName);

            // Load AutoPortGameController và thiết lập làm Client
            loadGameController(false);

        } catch (Exception e) {
            System.err.println("❌ Lỗi khi tham gia phòng: " + e.getMessage());
            e.printStackTrace();
            showError("Không thể tham gia phòng: " + e.getMessage());
        }
    }

    private void startVsComputerMode() {
        try {
            // Nhập tên người chơi
            String playerName = getPlayerNameInput("Người chơi");
            if (playerName == null || playerName.trim().isEmpty()) {
                audioManager.playBackgroundMusic("nhac_nen.mp3");
                return;
            }

            // Thiết lập chế độ chơi với máy
            HelloApplication.setClientMode(false, playerName);
            HelloApplication.setVsComputer(true);

            System.out.println("🤖 Chế độ chơi với máy - Người chơi: " + playerName);

            // TODO: Tạo AI controller hoặc sử dụng AutoPortGameController với AI
            showInfo("Thông báo", "Chế độ chơi với máy đang được phát triển!\nHiện tại chỉ hỗ trợ chế độ 2 người chơi.");
            audioManager.playBackgroundMusic("nhac_nen.mp3");

        } catch (Exception e) {
            System.err.println("❌ Lỗi khi khởi động chế độ chơi với máy: " + e.getMessage());
            e.printStackTrace();
            showError("Không thể khởi động chế độ chơi với máy: " + e.getMessage());
        }
    }

    private void loadGameController(boolean isHost) {
        try {
            System.out.println("🎮 Đang load AutoPortGameController...");

            // Kiểm tra file game-view.fxml có tồn tại không
            URL gameViewUrl = getClass().getResource("/org/example/demo1/game-view.fxml");
            if (gameViewUrl == null) {
                System.err.println("❌ Không tìm thấy file game-view.fxml");
                showError("Không tìm thấy file game-view.fxml trong resources");
                audioManager.playBackgroundMusic("nhac_nen.mp3");
                return;
            }

            System.out.println("📁 Đường dẫn game-view.fxml: " + gameViewUrl.toString());

            // Load FXML
            FXMLLoader loader = new FXMLLoader(gameViewUrl);
            Parent root = loader.load();
            System.out.println("✅ Đã load thành công game-view.fxml");

            // Lấy controller
            Object controllerObj = loader.getController();
            System.out.println("🎯 Controller type: " + (controllerObj != null ? controllerObj.getClass().getName() : "null"));

            if (controllerObj == null) {
                System.err.println("❌ Controller là null");
                showError("Không thể lấy controller từ game-view.fxml");
                audioManager.playBackgroundMusic("nhac_nen.mp3");
                return;
            }

            // Kiểm tra xem có phải AutoPortGameController không
            if (!(controllerObj instanceof AutoPortGameController)) {
                System.err.println("❌ Controller không phải là AutoPortGameController: " + controllerObj.getClass().getName());
                showError("Controller không đúng loại. Cần AutoPortGameController");
                audioManager.playBackgroundMusic("nhac_nen.mp3");
                return;
            }

            AutoPortGameController gameController = (AutoPortGameController) controllerObj;
            System.out.println("✅ Đã lấy thành công AutoPortGameController");

            // Thiết lập Host/Client
            if (isHost) {
                gameController.setAsHost();
                System.out.println("🖥️ Đã thiết lập làm Host");
            } else {
                gameController.setAsClient();
                System.out.println("👤 Đã thiết lập làm Client");
            }

            // Lấy stage và thiết lập scene
            Stage stage = (Stage) startButton.getScene().getWindow();
            if (stage == null) {
                System.err.println("❌ Không thể lấy Stage");
                showError("Không thể lấy cửa sổ hiện tại");
                audioManager.playBackgroundMusic("nhac_nen.mp3");
                return;
            }

            Scene gameScene = new Scene(root, 1000, 720);
            stage.setScene(gameScene);
            stage.setTitle("Ô ăn quan - Game (" + HelloApplication.getPlayerName() + " - " + (isHost ? "Host" : "Client") + ")");
            stage.setResizable(true);
            stage.setMinWidth(1000);
            stage.setMinHeight(720);
            stage.centerOnScreen();
            stage.show();

            System.out.println("✅ Game đã được khởi động thành công với AutoPortGameController");

        } catch (IOException e) {
            System.err.println("❌ Lỗi IOException khi load game-view.fxml:");
            e.printStackTrace();
            showError("Không thể load file game-view.fxml: " + e.getMessage());
            audioManager.playBackgroundMusic("nhac_nen.mp3");
        } catch (Exception e) {
            System.err.println("❌ Lỗi không xác định:");
            e.printStackTrace();
            showError("Lỗi không xác định: " + e.getMessage());
            audioManager.playBackgroundMusic("nhac_nen.mp3");
        }
    }

    private String getPlayerNameInput(String role) {
        TextInputDialog dialog = new TextInputDialog("Người chơi");
        dialog.setTitle("Nhập tên - " + role);
        dialog.setHeaderText("Nhập tên " + role + ":");
        dialog.setContentText("Tên:");

        Optional<String> result = dialog.showAndWait();
        return result.orElse(null);
    }

    private void showGuideDialog() {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("Hướng Dẫn Chơi");
        alert.setHeaderText("Cách chơi Ô Ăn Quan");
        alert.setContentText(
                "🎮 HƯỚNG DẪN CHƠI Ô ĂN QUAN:\n\n" +
                        "📋 CÁC CHỂ ĐỘ CHƠI:\n" +
                        "• 👥 2 Người chơi: \n" +
                        "  - 🏠 Tạo phòng (Host): Tạo phòng và chờ người khác join\n" +
                        "  - 🚪 Tham gia (Client): Nhập mã phòng để join\n" +
                        "• 🤖 Chơi với máy: Đang phát triển\n\n" +
                        "🎯 CÁCH CHƠI:\n" +
                        "1. Mỗi người chơi có 5 ô dân và 1 ô quan\n" +
                        "2. Bắt đầu với 5 quân cờ trong mỗi ô dân\n" +
                        "3. Lần lượt rải quân theo chiều kim đồng hồ\n" +
                        "4. Ăn quân khi rơi vào ô có quân\n" +
                        "5. Thắng khi ăn được nhiều quân nhất\n\n" +
                        "🌐 MẠNG:\n" +
                        "• Host sẽ tự động tạo mã phòng\n" +
                        "• Client nhập mã phòng để kết nối\n" +
                        "• Game tự động đồng bộ giữa 2 người chơi\n\n" +
                        "🎵 Nhạc nền sẽ dừng khi bắt đầu chơi\n" +
                        "🔊 Bấm icon loa để bật/tắt âm thanh"
        );
        alert.showAndWait();
    }

    private void updateAudioStatus() {
        if (muteButton != null) {
            if (audioManager.isMuted()) {
                muteButton.setText("🔇");
                muteButton.setStyle(
                        "-fx-background-color: #e74c3c; " +
                                "-fx-text-fill: white; " +
                                "-fx-background-radius: 25; " +
                                "-fx-cursor: hand; " +
                                "-fx-border-color: #2c3e50; " +
                                "-fx-border-width: 2; " +
                                "-fx-border-radius: 25;"
                );
            } else {
                muteButton.setText("🔊");
                muteButton.setStyle(
                        "-fx-background-color: #27ae60; " +
                                "-fx-text-fill: white; " +
                                "-fx-background-radius: 25; " +
                                "-fx-cursor: hand; " +
                                "-fx-border-color: #2c3e50; " +
                                "-fx-border-width: 2; " +
                                "-fx-border-radius: 25;"
                );
            }
        }

        if (audioStatusLabel != null) {
            if (audioManager.isMuted()) {
                audioStatusLabel.setText("Âm thanh: TẮT");
                audioStatusLabel.setStyle("-fx-text-fill: #e74c3c;");
            } else {
                audioStatusLabel.setText("Âm thanh: BẬT");
                audioStatusLabel.setStyle("-fx-text-fill: #27ae60;");
            }
        }
    }

    private void showError(String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Lỗi");
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    private void showInfo(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    public void cleanup() {
        if (audioManager != null) {
            audioManager.dispose();
        }
    }
}
