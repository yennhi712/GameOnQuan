package org.example.demo1;

import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;
import javafx.scene.layout.HBox;

import java.net.URL;
import java.util.ResourceBundle;

public class GiaoDienController implements Initializable {

    // Khai báo các biến bị thiếu
    private boolean isClient = false;
    private String playerName = "";
    private AudioManager audioManager;

    @FXML
    private VBox mainContainer;

    @FXML
    private Label titleLabel;

    @FXML
    private TextField playerNameField;

    @FXML
    private Button startButton;

    @FXML
    private Button clientButton;

    @FXML
    private Button serverButton;

    @FXML
    private Button muteButton;

    @FXML
    private Label statusLabel;

    // Xóa prevButton nếu không sử dụng hoặc thêm logic sử dụng
    @FXML
    private Button prevButton;

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        audioManager = new AudioManager();

        // Thiết lập UI
        setupUI();

        // Bắt đầu phát nhạc nền
        audioManager.playBackgroundMusic("nhac_nen.mp3");

        // Cập nhật trạng thái
        updateUI();
    }

    private void setupUI() {
        // Thiết lập các thành phần UI
        if (titleLabel != null) {
            titleLabel.setText("GIAO DIỆN GAME");
        }

        if (statusLabel != null) {
            statusLabel.setText("Chọn chế độ chơi");
        }

        if (playerNameField != null) {
            playerNameField.setPromptText("Nhập tên người chơi");
        }

        // Thiết lập nút mute
        if (muteButton != null) {
            muteButton.setText("🔊");
            muteButton.setStyle(
                    "-fx-background-color: #27ae60; " +
                            "-fx-text-fill: white; " +
                            "-fx-background-radius: 25; " +
                            "-fx-cursor: hand;"
            );
        }

        // Sử dụng prevButton để tránh warning
        if (prevButton != null) {
            prevButton.setText("QUAY LẠI");
            prevButton.setVisible(false); // Ẩn ban đầu
        }
    }

    @FXML
    private void onClientButtonClick() {
        isClient = true;
        playerName = getPlayerName();

        if (playerName.isEmpty()) {
            showError("Vui lòng nhập tên người chơi!");
            return;
        }

        System.out.println("Chế độ Client - Tên: " + playerName);
        updateUI();

        // Logic kết nối client
        connectAsClient();
    }

    @FXML
    private void onServerButtonClick() {
        isClient = false;
        playerName = getPlayerName();

        if (playerName.isEmpty()) {
            showError("Vui lòng nhập tên người chơi!");
            return;
        }

        System.out.println("Chế độ Server - Tên: " + playerName);
        updateUI();

        // Logic tạo server
        createServer();
    }

    @FXML
    private void onStartButtonClick() {
        if (playerName.isEmpty()) {
            showError("Vui lòng nhập tên và chọn chế độ chơi!");
            return;
        }

        // Dừng nhạc nền khi bắt đầu game
        audioManager.stopBackgroundMusic();

        System.out.println("Bắt đầu game - " + (isClient ? "Client" : "Server") + " - " + playerName);

        // Chuyển sang màn hình game
        startGame();
    }

    @FXML
    private void onMuteButtonClick() {
        audioManager.toggleMute();
        updateMuteButton();
    }

    @FXML
    private void onPrevButtonClick() {
        // Logic quay lại màn hình trước
        showMainMenu();
    }



    private void updateUI() {
        if (statusLabel != null) {
            if (!playerName.isEmpty()) {
                String mode = isClient ? "Client" : "Server";
                statusLabel.setText("Chế độ: " + mode + " - Người chơi: " + playerName);

                // Hiển thị nút quay lại
                if (prevButton != null) {
                    prevButton.setVisible(true);
                }
            } else {
                statusLabel.setText("Chọn chế độ chơi");
                if (prevButton != null) {
                    prevButton.setVisible(false);
                }
            }
        }

        updateMuteButton();
    }

    private void updateMuteButton() {
        if (muteButton != null) {
            if (audioManager.isMuted()) {
                muteButton.setText("🔇");
                muteButton.setStyle(
                        "-fx-background-color: #e74c3c; " +
                                "-fx-text-fill: white; " +
                                "-fx-background-radius: 25; " +
                                "-fx-cursor: hand;"
                );
            } else {
                muteButton.setText("🔊");
                muteButton.setStyle(
                        "-fx-background-color: #27ae60; " +
                                "-fx-text-fill: white; " +
                                "-fx-background-radius: 25; " +
                                "-fx-cursor: hand;"
                );
            }
        }
    }

    private void connectAsClient() {
        // TODO: Thêm logic kết nối client
        System.out.println("Đang kết nối đến server...");

        if (statusLabel != null) {
            statusLabel.setText("Đang kết nối đến server...");
        }

        // Simulate connection
        javafx.concurrent.Task<Void> task = new javafx.concurrent.Task<Void>() {
            @Override
            protected Void call() throws Exception {
                Thread.sleep(2000); // Simulate connection time
                return null;
            }

            @Override
            protected void succeeded() {
                if (statusLabel != null) {
                    statusLabel.setText("Đã kết nối thành công!");
                }
            }

            @Override
            protected void failed() {
                if (statusLabel != null) {
                    statusLabel.setText("Kết nối thất bại!");
                }
            }
        };

        new Thread(task).start();
    }

    private void createServer() {
        // TODO: Thêm logic tạo server
        System.out.println("Đang tạo server...");

        if (statusLabel != null) {
            statusLabel.setText("Đang tạo server...");
        }

        // Simulate server creation
        javafx.concurrent.Task<Void> task = new javafx.concurrent.Task<Void>() {
            @Override
            protected Void call() throws Exception {
                Thread.sleep(1500); // Simulate server creation time
                return null;
            }

            @Override
            protected void succeeded() {
                if (statusLabel != null) {
                    statusLabel.setText("Server đã sẵn sàng!");
                }
            }

            @Override
            protected void failed() {
                if (statusLabel != null) {
                    statusLabel.setText("Tạo server thất bại!");
                }
            }
        };

        new Thread(task).start();
    }

    private void startGame() {
        // TODO: Chuyển sang màn hình game
        System.out.println("Chuyển sang màn hình game...");

        // Ẩn giao diện hiện tại
        if (mainContainer != null) {
            mainContainer.setVisible(false);
        }

        // Logic chuyển scene hoặc load game controller khác
    }

    private void showMainMenu() {
        // Reset về trạng thái ban đầu
        isClient = false;
        playerName = "";

        if (playerNameField != null) {
            playerNameField.clear();
        }

        // Phát lại nhạc nền
        audioManager.playBackgroundMusic("nhac_nen.mp3");

        updateUI();
    }

    private void showError(String message) {
        javafx.scene.control.Alert alert = new javafx.scene.control.Alert(javafx.scene.control.Alert.AlertType.ERROR);
        alert.setTitle("Lỗi");
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    // Method để cleanup khi đóng ứng dụng
    public void cleanup() {
        if (audioManager != null) {
            audioManager.dispose();
        }
    }

    // Getter methods
    public boolean isClient() {
        return isClient;
    }

    public String getPlayerName() {
        return playerName;
    }

    // Setter methods
    public void setClient(boolean client) {
        isClient = client;
        updateUI();
    }

    public void setPlayerName(String name) {
        playerName = name;
        if (playerNameField != null) {
            playerNameField.setText(name);
        }
        updateUI();
    }
}
