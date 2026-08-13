package org.example.demo1;

import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.Pane;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.HashMap;
import java.util.Map;

public class SimpleGameController {

    @FXML private Pane leftQuan, rightQuan;
    @FXML private Pane cell1, cell2, cell3, cell4, cell5;
    @FXML private Pane cell6, cell7, cell8, cell9, cell10;
    @FXML private Label scorePlayer1, scorePlayer2, currentPlayerLabel;
    @FXML private Button btnExit;

    private Pane[] cells;
    private int[] scores = new int[2];
    private final int INITIAL_PIECES = 5;
    private final double PIECE_RADIUS = 8;
    private final double QUAN_RADIUS = 15;
    private Map<Pane, Label> pieceLabels = new HashMap<>();

    private NetworkManager network;
    private boolean isHost = false;
    private boolean isMyTurn = false;
    private int myPlayerNumber;
    private boolean gameStarted = false;
    private static final int SERVER_PORT = 12345;

    public void setAsHost() {
        isHost = true;
        isMyTurn = true;
        myPlayerNumber = 1;
        System.out.println("🎮 [HOST] Thiết lập làm Host");
    }

    public void setAsClient() {
        isHost = false;
        isMyTurn = false;
        myPlayerNumber = 2;
        System.out.println("🎮 [CLIENT] Thiết lập làm Client");
    }

    public void initialize() {
        cells = new Pane[]{
                leftQuan, cell1, cell2, cell3, cell4, cell5, cell6,
                cell7, cell8, cell9, cell10, rightQuan
        };

        Platform.runLater(() -> {
            initializeGame();
            // Đợi 2 giây trước khi setup network
            new Thread(() -> {
                try {
                    Thread.sleep(2000);
                    setupNetwork();
                } catch (InterruptedException e) {
                    e.printStackTrace();
                }
            }).start();
        });
    }

    private void initializeGame() {
        System.out.println("🎯 Khởi tạo game...");

        // Thêm quân vào các ô dân (1-10)
        for (int i = 1; i <= 10; i++) {
            addPiecesToCell(cells[i], INITIAL_PIECES);
        }

        // Thêm quan vào 2 ô quan
        addQuan(leftQuan);
        addQuan(rightQuan);

        // Tạo label hiển thị số quân
        for (int i = 0; i < cells.length; i++) {
            Label label = new Label();
            label.setStyle("-fx-text-fill: white; -fx-font-size: 12px; -fx-font-weight: bold; -fx-background-color: rgba(0,0,0,0.7); -fx-padding: 2px;");
            label.setLayoutX(5);
            label.setLayoutY(5);
            cells[i].getChildren().add(label);
            pieceLabels.put(cells[i], label);
        }

        updateAllPieceCounts();
        updateScore();
        updateCurrentPlayerDisplay();

        btnExit.setOnAction(e -> System.exit(0));

        System.out.println("✅ Game đã được khởi tạo");
    }

    private void setupNetwork() {
        System.out.println("🌐 Bắt đầu setup network...");

        if (isHost) {
            setupServer();
        } else {
            setupClient();
        }
    }

    private void setupServer() {
        System.out.println("🌐 [SERVER] Bắt đầu tạo server...");

        new Thread(() -> {
            try {
                System.out.println("🌐 [SERVER] Đang bind port " + SERVER_PORT + "...");

                // Kiểm tra port trước
                try (ServerSocket testSocket = new ServerSocket(SERVER_PORT)) {
                    System.out.println("✅ [SERVER] Port " + SERVER_PORT + " khả dụng");
                } catch (IOException e) {
                    System.err.println("❌ [SERVER] Port " + SERVER_PORT + " đã được sử dụng: " + e.getMessage());
                    final String errorMsg = "Port " + SERVER_PORT + " đã được sử dụng!\nHãy đóng ứng dụng khác đang dùng port này.";
                    Platform.runLater(() -> showError(errorMsg));
                    return;
                }

                ServerSocket serverSocket = new ServerSocket(SERVER_PORT);
                System.out.println("✅ [SERVER] ServerSocket đã được tạo thành công");

                final String readyMsg = "✅ Server đã sẵn sàng trên port " + SERVER_PORT +
                        "\n\n🔥 BÂY GIỜ HÃY CHẠY CLIENT!";
                Platform.runLater(() -> {
                    showInfo("Server Ready", readyMsg);
                });

                System.out.println("🔄 [SERVER] Đang chờ client kết nối...");
                System.out.println("🔄 [SERVER] Listening on " + serverSocket.getLocalSocketAddress());

                Socket clientSocket = serverSocket.accept();
                System.out.println("✅ [SERVER] Client đã kết nối: " + clientSocket.getRemoteSocketAddress());

                network = new NetworkManager(clientSocket);
                System.out.println("✅ [SERVER] NetworkManager đã được tạo");

                // Set game state
                gameStarted = true;
                isMyTurn = true;

                final String successMsg = "✅ Client đã kết nối!\n🎮 BẠN ĐI TRƯỚC!";
                Platform.runLater(() -> {
                    updateCurrentPlayerDisplay();
                    showInfo("Kết nối thành công!", successMsg);
                });

                // Gửi tín hiệu bắt đầu
                Thread.sleep(1000);
                network.send("GAME_START");
                System.out.println("📤 [SERVER] Đã gửi GAME_START");

                startListening();

            } catch (Exception e) {
                System.err.println("❌ [SERVER] Lỗi: " + e.getMessage());
                e.printStackTrace();
                final String errorMsg = "Lỗi Server: " + e.getMessage();
                Platform.runLater(() -> showError(errorMsg));
            }
        }).start();
    }

    private void setupClient() {
        System.out.println("🌐 [CLIENT] Bắt đầu kết nối...");

        new Thread(() -> {
            try {
                Thread.sleep(3000); // Đợi server khởi động

                final String connectingMsg = "🔍 Đang tìm server trên localhost:" + SERVER_PORT;
                Platform.runLater(() -> {
                    showInfo("Đang kết nối...", connectingMsg);
                });

                Thread.sleep(2000);

                System.out.println("🔌 [CLIENT] Đang thử kết nối đến localhost:" + SERVER_PORT);

                Socket socket = null;
                Exception lastException = null;

                for (int attempt = 1; attempt <= 3; attempt++) {
                    try {
                        System.out.println("🔄 [CLIENT] Lần thử " + attempt + "/3");
                        socket = new Socket("localhost", SERVER_PORT);
                        System.out.println("✅ [CLIENT] Kết nối thành công!");
                        break;
                    } catch (IOException e) {
                        lastException = e;
                        System.out.println("❌ [CLIENT] Lần thử " + attempt + " thất bại: " + e.getMessage());
                        if (attempt < 3) {
                            Thread.sleep(2000);
                        }
                    }
                }

                if (socket == null) {
                    System.err.println("❌ [CLIENT] Không thể kết nối sau 3 lần thử");
                    final Exception finalException = lastException;
                    Platform.runLater(() -> {
                        String errorMsg = "Không thể kết nối đến server!\n\n" +
                                "Lỗi: " + (finalException != null ? finalException.getMessage() : "Unknown") + "\n\n" +
                                "Hãy kiểm tra:\n" +
                                "1. Server đã được khởi động chưa?\n" +
                                "2. Firewall có chặn không?\n" +
                                "3. Port " + SERVER_PORT + " có bị chiếm không?";
                        showError(errorMsg);
                    });
                    return;
                }

                network = new NetworkManager(socket);
                System.out.println("✅ [CLIENT] NetworkManager đã được tạo");

                final String successMsg = "✅ Đã kết nối đến server!\n⏳ Đợi server đi trước...";
                Platform.runLater(() -> {
                    showInfo("Kết nối thành công!", successMsg);
                });

                startListening();

            } catch (Exception e) {
                System.err.println("❌ [CLIENT] Lỗi: " + e.getMessage());
                e.printStackTrace();
                final String errorMsg = "Lỗi Client: " + e.getMessage();
                Platform.runLater(() -> showError(errorMsg));
            }
        }).start();
    }

    private void startListening() {
        final String role = isHost ? "[SERVER]" : "[CLIENT]";
        System.out.println("🎧 " + role + " Bắt đầu lắng nghe messages...");

        new Thread(() -> {
            while (network != null && network.socket != null && !network.socket.isClosed()) {
                try {
                    String message = network.receive();
                    if (message == null) {
                        System.out.println("❌ " + role + " Nhận null message - connection closed");
                        break;
                    }

                    System.out.println("📥 " + role + " Nhận: " + message);

                    if (message.equals("GAME_START")) {
                        System.out.println("🎮 " + role + " Nhận GAME_START signal");
                        final String startMsg = "🎮 Game đã bắt đầu!\n⏳ Đợi lượt của bạn...";
                        Platform.runLater(() -> {
                            gameStarted = true;
                            isMyTurn = false; // Client đi sau
                            updateCurrentPlayerDisplay();
                            showInfo("Game bắt đầu!", startMsg);
                        });
                    }

                } catch (IOException e) {
                    System.out.println("❌ " + role + " Lỗi nhận message: " + e.getMessage());
                    break;
                }
            }
            System.out.println("🔚 " + role + " Kết thúc listening");
        }).start();
    }

    private void addPiecesToCell(Pane cell, int count) {
        if (cell.getWidth() <= 0 || cell.getHeight() <= 0) {
            Platform.runLater(() -> addPiecesToCell(cell, count));
            return;
        }

        for (int i = 0; i < count; i++) {
            Circle piece = new Circle(PIECE_RADIUS);
            piece.setFill(Color.LIGHTBLUE);
            piece.setStroke(Color.DARKBLUE);
            piece.setStrokeWidth(1);

            double maxX = Math.max(cell.getWidth() - 2 * PIECE_RADIUS, PIECE_RADIUS);
            double maxY = Math.max(cell.getHeight() - 2 * PIECE_RADIUS, PIECE_RADIUS);

            double x = PIECE_RADIUS + Math.random() * (maxX - PIECE_RADIUS);
            double y = PIECE_RADIUS + Math.random() * (maxY - PIECE_RADIUS);

            piece.setLayoutX(x);
            piece.setLayoutY(y);
            cell.getChildren().add(piece);
        }
    }

    private void addQuan(Pane cell) {
        Circle quan = new Circle(QUAN_RADIUS);
        quan.setFill(Color.GOLD);
        quan.setStroke(Color.ORANGE);
        quan.setStrokeWidth(2);

        quan.layoutXProperty().bind(cell.widthProperty().divide(2));
        quan.layoutYProperty().bind(cell.heightProperty().divide(2));

        cell.getChildren().add(quan);
    }

    private void updateAllPieceCounts() {
        for (int i = 0; i < cells.length; i++) {
            Pane cell = cells[i];
            if (cell != null && pieceLabels.containsKey(cell)) {
                long smallPiecesCount = cell.getChildren().stream()
                        .filter(n -> n instanceof Circle && ((Circle) n).getRadius() == PIECE_RADIUS)
                        .count();

                if (i == 0 || i == 11) {
                    boolean hasQuan = cell.getChildren().stream()
                            .anyMatch(n -> n instanceof Circle && ((Circle) n).getRadius() == QUAN_RADIUS);
                    int total = (hasQuan ? 5 : 0) + (int) smallPiecesCount;
                    pieceLabels.get(cell).setText(String.valueOf(total));
                } else {
                    pieceLabels.get(cell).setText(String.valueOf(smallPiecesCount));
                }
            }
        }
    }

    private void updateScore() {
        Platform.runLater(() -> {
            scorePlayer1.setText("Người chơi 1: " + scores[0]);
            scorePlayer2.setText("Người chơi 2: " + scores[1]);
        });
    }

    private void updateCurrentPlayerDisplay() {
        Platform.runLater(() -> {
            System.out.println("🔄 [DEBUG] Updating UI - gameStarted=" + gameStarted + ", isMyTurn=" + isMyTurn + ", myPlayerNumber=" + myPlayerNumber);

            String currentPlayerText;
            if (!gameStarted) {
                if (isHost) {
                    currentPlayerText = "Đang chờ đối thủ kết nối...";
                } else {
                    currentPlayerText = "Đang kết nối đến server...";
                }
                currentPlayerLabel.setStyle("-fx-text-fill: orange; -fx-font-weight: bold; -fx-font-size: 16px;");
            } else if (isMyTurn) {
                currentPlayerText = "🟢 LƯỢT CỦA BẠN (Người chơi " + myPlayerNumber + ")";
                currentPlayerLabel.setStyle("-fx-text-fill: green; -fx-font-weight: bold; -fx-font-size: 16px;");
            } else {
                int opponentNumber = (myPlayerNumber == 1) ? 2 : 1;
                currentPlayerText = "🔴 Lượt đối thủ (Người chơi " + opponentNumber + ")";
                currentPlayerLabel.setStyle("-fx-text-fill: red; -fx-font-weight: bold; -fx-font-size: 16px;");
            }
            currentPlayerLabel.setText(currentPlayerText);
            System.out.println("🔄 [DEBUG] UI updated to: " + currentPlayerText);
        });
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

    @FXML
    private void handleGameOver() {

        // Ghi kết quả người chơi ra file
        FileExporterExcel.exportGameResult("Người chơi 1", scores[0], "Người chơi 2", scores[1]);

        // Hiển thị thông báo kết thúc game
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("Trò chơi kết thúc");
        alert.setHeaderText("Kết quả:");
        alert.setContentText("Người chơi 1: " + scores[0] + " điểm\nNgười chơi 2: " + scores[1] + " điểm");
        alert.showAndWait();
    }

    @FXML
    private void handleEndButtonClick() {
        // Xuất kết quả ra file
        FileExporterExcel.exportGameResult("Người chơi 1", scores[0], "Người chơi 2", scores[1]);

        // Hiển thị thông báo
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("Trò chơi kết thúc");
        alert.setHeaderText("Kết quả:");
        alert.setContentText("Người chơi 1: " + scores[0] + " điểm\nNgười chơi 2: " + scores[1] + " điểm");
        alert.showAndWait();
    }

}