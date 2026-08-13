package org.example.demo1;

import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.layout.Pane;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.util.Duration;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.*;

public class CompleteGameController {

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

    // Network và game state
    private NetworkManager network;
    private boolean isHost = false;
    private boolean isMyTurn = false;
    private int myPlayerNumber;
    private boolean gameStarted = false;
    private static final int SERVER_PORT = 12345;

    // Game logic
    private final int[] curvedOrder = {1, 2, 3, 4, 5, 0, 6, 7, 8, 9, 10, 11};

    public void setAsHost() {
        isHost = true;
        isMyTurn = true;
        myPlayerNumber = 1;
        System.out.println("🎮 [HOST] Thiết lập làm Host - Player " + myPlayerNumber);
    }

    public void setAsClient() {
        isHost = false;
        isMyTurn = false;
        myPlayerNumber = 2;
        System.out.println("🎮 [CLIENT] Thiết lập làm Client - Player " + myPlayerNumber);
    }

    public void initialize() {
        cells = new Pane[]{
                leftQuan, cell1, cell2, cell3, cell4, cell5, cell6,
                cell7, cell8, cell9, cell10, rightQuan
        };

        Platform.runLater(() -> {
            initializeGame();
            setupGameHandlers();

            // Setup network sau khi UI đã sẵn sàng
            new Thread(() -> {
                try {
                    Thread.sleep(1000);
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

        System.out.println("✅ Game đã được khởi tạo");
    }

    private void setupGameHandlers() {
        System.out.println("🎮 Thiết lập game handlers...");

        // Thêm click handlers cho các ô có thể chơi (1-10)
        for (int i = 1; i <= 10; i++) {
            final int cellIndex = i;
            cells[i].setOnMouseClicked(e -> handleCellClick(cellIndex));

            // Thêm hover effect
            cells[i].setOnMouseEntered(e -> {
                if (canClickCell(cellIndex)) {
                    cells[cellIndex].setStyle(cells[cellIndex].getStyle() + "; -fx-opacity: 0.8;");
                }
            });

            cells[i].setOnMouseExited(e -> {
                cells[cellIndex].setStyle(cells[cellIndex].getStyle().replace("; -fx-opacity: 0.8;", ""));
            });
        }

        btnExit.setOnAction(e -> {
            if (network != null && network.socket != null) {
                try {
                    network.socket.close();
                } catch (IOException ex) {
                    ex.printStackTrace();
                }
            }
            System.exit(0);
        });

        System.out.println("✅ Game handlers đã được thiết lập");
    }

    private void handleCellClick(int cellIndex) {
        System.out.println("🖱️ Click vào ô " + cellIndex);

        if (!gameStarted) {
            showInfo("Thông báo", "Game chưa bắt đầu! Đang chờ kết nối...");
            return;
        }

        if (!isMyTurn) {
            showInfo("Thông báo", "Chưa đến lượt của bạn!");
            return;
        }

        if (!canClickCell(cellIndex)) {
            showInfo("Thông báo", "Không thể chọn ô này!");
            return;
        }

        // Hỏi hướng di chuyển
        Direction direction = askDirection();
        if (direction != null) {
            System.out.println("🎯 Thực hiện nước đi: ô " + cellIndex + " hướng " + direction);
            makeMove(cellIndex, direction);
        }
    }

    private boolean canClickCell(int cellIndex) {
        // Kiểm tra ô có quân không
        long pieceCount = countPiecesInCell(cellIndex);
        if (pieceCount == 0) return false;

        // Kiểm tra ô thuộc về người chơi hiện tại
        if (myPlayerNumber == 1) {
            return cellIndex >= 1 && cellIndex <= 5; // Ô dưới
        } else {
            return cellIndex >= 6 && cellIndex <= 10; // Ô trên
        }
    }

    private long countPiecesInCell(int cellIndex) {
        return cells[cellIndex].getChildren().stream()
                .filter(n -> n instanceof Circle && ((Circle) n).getRadius() == PIECE_RADIUS)
                .count();
    }

    private Direction askDirection() {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle("Chọn hướng");
        alert.setHeaderText("Bạn muốn rải quân theo hướng nào?");
        alert.setContentText("Chọn trái hoặc phải");

        ButtonType leftBtn = new ButtonType("⬅ Trái");
        ButtonType rightBtn = new ButtonType("➡ Phải");
        alert.getButtonTypes().setAll(leftBtn, rightBtn);

        Optional<ButtonType> result = alert.showAndWait();
        return result.map(r -> r == leftBtn ? Direction.LEFT : Direction.RIGHT).orElse(null);
    }

    private void makeMove(int cellIndex, Direction direction) {
        // Thực hiện nước đi
        executeMove(cellIndex, direction);

        // Chuyển lượt
        isMyTurn = false;
        updateCurrentPlayerDisplay();

        // Gửi nước đi qua network
        if (network != null) {
            sendGameState(cellIndex, direction);
        }
    }

    private void executeMove(int startCell, Direction direction) {
        System.out.println("⚡ Thực hiện nước đi từ ô " + startCell + " hướng " + direction);

        // Lấy tất cả quân từ ô bắt đầu
        List<Circle> pieces = new ArrayList<>();
        cells[startCell].getChildren().removeIf(node -> {
            if (node instanceof Circle && ((Circle) node).getRadius() == PIECE_RADIUS) {
                pieces.add((Circle) node);
                return true;
            }
            return false;
        });

        updatePieceCount(startCell);

        // Rải quân
        distributeAndEat(pieces, startCell, direction);
    }

    private void distributeAndEat(List<Circle> pieces, int startCell, Direction direction) {
        if (pieces.isEmpty()) return;

        int currentCell = startCell;

        // Rải từng quân
        for (Circle piece : pieces) {
            currentCell = getNextCell(currentCell, direction);

            // Đặt quân vào ô mới
            placePieceInCell(piece, currentCell);
            updatePieceCount(currentCell);
        }

        // Kiểm tra ăn quân
        checkAndEat(currentCell, direction);
    }

    private int getNextCell(int currentCell, Direction direction) {
        // Tìm vị trí hiện tại trong curvedOrder
        int pos = -1;
        for (int i = 0; i < curvedOrder.length; i++) {
            if (curvedOrder[i] == currentCell) {
                pos = i;
                break;
            }
        }

        if (pos == -1) return currentCell;

        // Di chuyển theo hướng
        if (direction == Direction.RIGHT) {
            return curvedOrder[(pos + 1) % curvedOrder.length];
        } else {
            return curvedOrder[(pos - 1 + curvedOrder.length) % curvedOrder.length];
        }
    }

    private void placePieceInCell(Circle piece, int cellIndex) {
        Pane cell = cells[cellIndex];

        // Tính toán vị trí ngẫu nhiên trong ô
        double maxX = Math.max(cell.getWidth() - 2 * PIECE_RADIUS, PIECE_RADIUS);
        double maxY = Math.max(cell.getHeight() - 2 * PIECE_RADIUS, PIECE_RADIUS);

        double x = PIECE_RADIUS + Math.random() * (maxX - PIECE_RADIUS);
        double y = PIECE_RADIUS + Math.random() * (maxY - PIECE_RADIUS);

        piece.setLayoutX(x);
        piece.setLayoutY(y);
        cell.getChildren().add(piece);
    }

    private void checkAndEat(int lastCell, Direction direction) {
        int nextCell = getNextCell(lastCell, direction);
        long nextCellPieces = countPiecesInCell(nextCell);

        if (nextCellPieces > 0 && nextCell != 0 && nextCell != 11) {
            // Ăn quân
            int eatenPieces = (int) nextCellPieces;

            // Xóa quân khỏi ô bị ăn
            cells[nextCell].getChildren().removeIf(node ->
                    node instanceof Circle && ((Circle) node).getRadius() == PIECE_RADIUS);

            updatePieceCount(nextCell);

            // Cộng điểm
            int playerIndex = myPlayerNumber - 1;
            scores[playerIndex] += eatenPieces;
            updateScore();

            System.out.println("🍽️ Ăn " + eatenPieces + " quân từ ô " + nextCell);
            showInfo("Ăn quân!", "Bạn đã ăn " + eatenPieces + " quân!");

            // Tiếp tục ăn nếu ô tiếp theo trống
            int nextNextCell = getNextCell(nextCell, direction);
            if (countPiecesInCell(nextNextCell) == 0 && nextNextCell != 0 && nextNextCell != 11) {
                checkAndEat(nextNextCell, direction);
            }
        }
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
                ServerSocket serverSocket = new ServerSocket(SERVER_PORT);
                System.out.println("✅ [SERVER] Server đã sẵn sàng trên port " + SERVER_PORT);

                Platform.runLater(() -> {
                    final String msg = "✅ Server đã sẵn sàng!\n🔥 Hãy chạy Client ngay!";
                    showInfo("Server Ready", msg);
                });

                Socket clientSocket = serverSocket.accept();
                System.out.println("✅ [SERVER] Client đã kết nối!");

                network = new NetworkManager(clientSocket);

                // Kích hoạt game
                Platform.runLater(() -> {
                    gameStarted = true;
                    isMyTurn = true;
                    updateCurrentPlayerDisplay();
                    final String successMsg = "🎮 Kết nối thành công!\nBẠN ĐI TRƯỚC!";
                    showInfo("Đã kết nối!", successMsg);
                });

                // Gửi tín hiệu bắt đầu
                Thread.sleep(1000);
                network.send("GAME_START:1"); // Server đi trước

                startNetworkListener();

            } catch (Exception e) {
                System.err.println("❌ [SERVER] Lỗi: " + e.getMessage());
                e.printStackTrace();
            }
        }).start();
    }

    private void setupClient() {
        System.out.println("🌐 [CLIENT] Bắt đầu kết nối...");

        new Thread(() -> {
            try {
                Thread.sleep(2000);

                Platform.runLater(() -> {
                    final String msg = "🔍 Đang tìm server...";
                    showInfo("Đang kết nối", msg);
                });

                Socket socket = new Socket("localhost", SERVER_PORT);
                System.out.println("✅ [CLIENT] Đã kết nối đến server!");

                network = new NetworkManager(socket);

                Platform.runLater(() -> {
                    final String successMsg = "🎮 Kết nối thành công!\nĐợi đối thủ đi trước...";
                    showInfo("Đã kết nối!", successMsg);
                });

                startNetworkListener();

            } catch (Exception e) {
                System.err.println("❌ [CLIENT] Lỗi: " + e.getMessage());
                final String errorMsg = "Không thể kết nối!\nHãy chạy Server trước!";
                Platform.runLater(() -> showError(errorMsg));
            }
        }).start();
    }

    private void startNetworkListener() {
        final String role = isHost ? "[SERVER]" : "[CLIENT]";
        System.out.println("🎧 " + role + " Bắt đầu lắng nghe...");

        new Thread(() -> {
            while (network != null && network.socket != null && !network.socket.isClosed()) {
                try {
                    String message = network.receive();
                    if (message == null) break;

                    System.out.println("📥 " + role + " Nhận: " + message);
                    handleNetworkMessage(message);

                } catch (IOException e) {
                    System.out.println("❌ " + role + " Lỗi nhận: " + e.getMessage());
                    break;
                }
            }
        }).start();
    }

    private void handleNetworkMessage(String message) {
        if (message.startsWith("GAME_START:")) {
            Platform.runLater(() -> {
                gameStarted = true;
                isMyTurn = false; // Client đi sau
                updateCurrentPlayerDisplay();
                final String startMsg = "🎮 Game đã bắt đầu!\nĐợi lượt của bạn...";
                showInfo("Game bắt đầu!", startMsg);
            });
        } else if (message.startsWith("MOVE:")) {
            // Format: MOVE:cellIndex:direction:gameState
            handleOpponentMove(message);
        }
    }

    private void handleOpponentMove(String message) {
        try {
            String[] parts = message.split(":");
            int cellIndex = Integer.parseInt(parts[1]);
            Direction direction = Direction.valueOf(parts[2]);

            System.out.println("🎯 Đối thủ đi: ô " + cellIndex + " hướng " + direction);

            Platform.runLater(() -> {
                // Thực hiện nước đi của đối thủ
                executeMove(cellIndex, direction);

                // Đến lượt mình
                isMyTurn = true;
                updateCurrentPlayerDisplay();

                showInfo("Đối thủ đã đi!", "Đến lượt của bạn!");
            });

        } catch (Exception e) {
            System.err.println("❌ Lỗi xử lý nước đi đối thủ: " + e.getMessage());
        }
    }

    private void sendGameState(int cellIndex, Direction direction) {
        if (network != null) {
            String message = "MOVE:" + cellIndex + ":" + direction + ":END";
            network.send(message);
            System.out.println("📤 Đã gửi nước đi: " + message);
        }
    }

    // UI Helper methods
    private void addPiecesToCell(Pane cell, int count) {
        for (int i = 0; i < count; i++) {
            Circle piece = new Circle(PIECE_RADIUS);
            piece.setFill(Color.LIGHTBLUE);
            piece.setStroke(Color.DARKBLUE);
            piece.setStrokeWidth(1);

            double x = PIECE_RADIUS + Math.random() * (cell.getWidth() - 2 * PIECE_RADIUS);
            double y = PIECE_RADIUS + Math.random() * (cell.getHeight() - 2 * PIECE_RADIUS);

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

    private void updatePieceCount(int cellIndex) {
        if (cellIndex >= 0 && cellIndex < cells.length) {
            Pane cell = cells[cellIndex];
            Label label = pieceLabels.get(cell);
            if (label != null) {
                long count = countPiecesInCell(cellIndex);

                if (cellIndex == 0 || cellIndex == 11) {
                    // Quan cells
                    boolean hasQuan = cell.getChildren().stream()
                            .anyMatch(n -> n instanceof Circle && ((Circle) n).getRadius() == QUAN_RADIUS);
                    int total = (hasQuan ? 5 : 0) + (int) count;
                    label.setText(String.valueOf(total));
                } else {
                    label.setText(String.valueOf(count));
                }
            }
        }
    }

    private void updateAllPieceCounts() {
        for (int i = 0; i < cells.length; i++) {
            updatePieceCount(i);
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
            String text;
            String style;

            if (!gameStarted) {
                if (isHost) {
                    text = "🔄 Đang chờ đối thủ kết nối...";
                } else {
                    text = "🔄 Đang kết nối đến server...";
                }
                style = "-fx-text-fill: orange; -fx-font-weight: bold; -fx-font-size: 16px;";
            } else if (isMyTurn) {
                text = "🟢 LƯỢT CỦA BẠN (Người chơi " + myPlayerNumber + ")";
                style = "-fx-text-fill: green; -fx-font-weight: bold; -fx-font-size: 16px;";
            } else {
                int opponent = (myPlayerNumber == 1) ? 2 : 1;
                text = "🔴 Lượt đối thủ (Người chơi " + opponent + ")";
                style = "-fx-text-fill: red; -fx-font-weight: bold; -fx-font-size: 16px;";
            }

            currentPlayerLabel.setText(text);
            currentPlayerLabel.setStyle(style);

            System.out.println("🔄 UI cập nhật: " + text);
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
}
