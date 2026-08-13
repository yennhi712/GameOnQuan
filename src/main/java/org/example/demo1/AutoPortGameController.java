package org.example.demo1;

import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.layout.Pane;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.stage.Stage;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.*;

public class AutoPortGameController {

    @FXML
    private Pane leftQuan, rightQuan;
    @FXML
    private Pane cell1, cell2, cell3, cell4, cell5;
    @FXML
    private Pane cell6, cell7, cell8, cell9, cell10;
    @FXML
    private Label scorePlayer1, scorePlayer2, currentPlayerLabel;
    @FXML
    private Button btnExit;
    @FXML
    private Label roomCodeLabel;
    @FXML
    private Button btnToggleSound;

    private Pane[] cells;
    private int[] scores = new int[2];
    private final int INITIAL_PIECES = 5;
    private final double PIECE_RADIUS = 8;
    private final double QUAN_RADIUS = 15;
    private Map<Pane, Label> pieceLabels = new HashMap<>();

    // Network và game state
    private NetworkManager network;
    private volatile boolean isHost = false;
    private volatile boolean isMyTurn = false;
    private volatile int myPlayerNumber;
    private volatile boolean gameStarted = false;
    private volatile int actualPort = -1;
    private volatile int currentActivePlayer = 1;

    // Room management
    private RoomManager roomManager;
    private String currentRoomCode;

    // Database integration
    private DatabaseManager dbManager;
    private String currentSessionId;
    private long gameStartTime;

    // ✅ Sound Manager
    private SoundManager soundManager;

    // Thuật toán rải quân
    private final int[] CLOCKWISE_ORDER = {1, 2, 3, 4, 5, 11, 6, 7, 8, 9, 10, 0};
    private final int[] COUNTER_CLOCKWISE_ORDER = {1, 0, 10, 9, 8, 7, 6, 11, 5, 4, 3, 2};

    public enum Direction {
        LEFT, RIGHT
    }

    private void debugCurrentScores(String location) {
        System.out.println("DEBUG [" + location + "] - Diem hien tai:");
        System.out.println("   scores[0] (Player 1): " + scores[0]);
        System.out.println("   scores[1] (Player 2): " + scores[1]);
        System.out.println("   gameStarted: " + gameStarted);
        System.out.println("   currentRoomCode: " + currentRoomCode);
    }

    @FXML
    protected void previousPage() {
        try {
            System.out.println("previousPage() duoc goi - Quay lai trang truoc...");
            debugCurrentScores("previousPage()");

            if (myPlayerNumber == 2) {
                Platform.runLater(() -> {
                    resetRotationBeforeExit();
                });
            }

            if (roomManager != null && currentRoomCode != null) {
                roomManager.removeRoom(currentRoomCode);
                System.out.println("Đã xóa phòng: " + currentRoomCode);
            }

            if (dbManager != null && currentSessionId != null) {
                dbManager.endGameSession(currentSessionId);
                System.out.println("Đã kết thúc session trong database");
            }

            if (network != null && network.socket != null) {
                try {
                    network.socket.close();
                    System.out.println("Đã đóng kết nối network");
                } catch (IOException ex) {
                    ex.printStackTrace();
                }
            }

            // ✅ Cleanup sound manager
            if (soundManager != null) {
                soundManager.shutdown();
            }

            FXMLLoader loader = new FXMLLoader(getClass().getResource("/org/example/demo1/hello-view.fxml"));
            Parent root = loader.load();

            Stage stage = null;
            if (btnExit != null && btnExit.getScene() != null) {
                stage = (Stage) btnExit.getScene().getWindow();
            } else if (currentPlayerLabel != null && currentPlayerLabel.getScene() != null) {
                stage = (Stage) currentPlayerLabel.getScene().getWindow();
            }

            if (stage != null) {
                Scene mainScene = new Scene(root, 800, 600);
                stage.setScene(mainScene);
                stage.setTitle("Ô ăn quan - Menu chính");
                stage.centerOnScreen();
                stage.show();
                System.out.println("Đã quay lại menu chính thành công");
            } else {
                System.err.println("Không thể lấy Stage để quay lại");
                showError("Không thể quay lại menu chính - không tìm thấy của số");
            }

        } catch (IOException e) {
            System.err.println("Lỗi khi quay lại menu chinh:");
            e.printStackTrace();
            showError("Không thể quay lại menu chính: " + e.getMessage());
        } catch (Exception e) {
            System.err.println("Lỗi không xác định khi quay lại:");
            e.printStackTrace();
            showError("Lỗi không xác định: " + e.getMessage());
        }
    }

    @FXML
    private void toggleSound() {
        if (soundManager != null) {
            boolean currentState = soundManager.isSoundEnabled();
            soundManager.setSoundEnabled(!currentState);

            if (btnToggleSound != null) {
                btnToggleSound.setText(soundManager.isSoundEnabled() ? "🔊 Âm thanh" : "🔇 Tắt tiếng");
            }

            if (soundManager.isSoundEnabled()) {
                soundManager.playPieceDropSound();
            }
        }
    }

    private void resetRotationBeforeExit() {
        try {
            javafx.scene.Node gameBoardContainer = findGameBoardContainer();
            if (gameBoardContainer != null) {
                gameBoardContainer.setRotate(0);
                System.out.println("Đã reset rotation của game board container");
            }

            if (scorePlayer1 != null) scorePlayer1.setRotate(0);
            if (scorePlayer2 != null) scorePlayer2.setRotate(0);
            if (currentPlayerLabel != null) currentPlayerLabel.setRotate(0);
            if (btnExit != null) btnExit.setRotate(0);

            for (Label label : pieceLabels.values()) {
                if (label != null) {
                    label.setRotate(0);
                }
            }

            System.out.println("Đã reset toàn bộ rotation trước khi thoát");

        } catch (Exception e) {
            System.err.println("Lỗi khi reset rotation: " + e.getMessage());
        }
    }

    private String generateSessionId() {
        return "GAME_" + System.currentTimeMillis() + "_" + (int) (Math.random() * 1000);
    }

    private String formatDuration(long durationMs) {
        long seconds = durationMs / 1000;
        long minutes = seconds / 60;
        seconds = seconds % 60;

        if (minutes > 0) {
            return String.format("%d phút %d giây", minutes, seconds);
        } else {
            return String.format("%d giây", seconds);
        }
    }

    public void setAsHost() {
        isHost = true;
        isMyTurn = true;
        myPlayerNumber = 1;
        currentActivePlayer = 1;

        if (dbManager != null) {
            dbManager.createGameSession(currentSessionId, "Player 1 (Host)", actualPort);
        }

        System.out.println("[HOST] Thiết lập làm Host - Player " + myPlayerNumber + " - Room: " + currentRoomCode);
        debugCurrentScores("setAsHost()");
    }

    public void setAsClient() {
        isHost = false;
        isMyTurn = false;
        myPlayerNumber = 2;
        currentActivePlayer = 1;

        if (dbManager != null) {
            dbManager.updateGameSession(currentSessionId, "Player 2 (Client)");
        }

        System.out.println("[CLIENT] Thiết lập làm Client - Player " + myPlayerNumber + " - Room: " + currentRoomCode);
        debugCurrentScores("setAsClient()");

        rotateInterfaceForPlayer2();
    }

    public void initialize() {
        System.out.println("Initialize() được gọi");

        // ✅ Khởi tạo Sound Manager
        soundManager = SoundManager.getInstance();
        System.out.println("✅ Đã khởi tạo Sound Manager");

        roomManager = RoomManager.getInstance();
        dbManager = DatabaseManager.getInstance();
        currentSessionId = generateSessionId();
        gameStartTime = System.currentTimeMillis();
        System.out.println("Đã khởi tạo database với session: " + currentSessionId);

        cells = new Pane[]{
                rightQuan, cell1, cell2, cell3, cell4, cell5, cell6,
                cell7, cell8, cell9, cell10, leftQuan
        };

        Platform.runLater(() -> {
            if (btnToggleSound != null) {
                btnToggleSound.setText("🔊 Âm thanh");
                btnToggleSound.setOnAction(e -> toggleSound());
            }

            if (roomCodeLabel != null) {
                if (isHost) {
                    roomCodeLabel.setText("🏠 Room: Đang tạo...");
                } else {
                    roomCodeLabel.setText("🏠 Room: Đang tìm...");
                }
            }

            initializeGame();
            setupGameHandlers();
            debugCurrentScores("initialize()");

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

    private void setupNetwork() {
        if (isHost) {
            setupServerWithRoomCode();
        } else {
            setupClientWithRoomCode();
        }
    }

    private void setupServerWithRoomCode() {
        System.out.println("[SERVER] Bắt đàu tạo phòng với room code...");

        new Thread(() -> {
            try {
                actualPort = findAvailablePort();
                if (actualPort == -1) {
                    Platform.runLater(() -> showError("Không thể tìm port khả dụng!"));
                    return;
                }

                currentRoomCode = roomManager.generateRoomCode();

                if (!roomManager.createRoom(currentRoomCode, "Host Player", actualPort)) {
                    Platform.runLater(() -> showError("Không thể tạo phòng!"));
                    return;
                }

                System.out.println("[SERVER] Sử dụng port: " + actualPort + ", Room: " + currentRoomCode);
                ServerSocket serverSocket = new ServerSocket(actualPort);

                final String finalRoomCode = currentRoomCode;
                final int finalActualPort = actualPort;

                Platform.runLater(() -> {
                    if (roomCodeLabel != null) {
                        roomCodeLabel.setText("🏠 Room: " + finalRoomCode);
                    }

                    final String msg = "Phòng đã được tạo!\n\n" +
                            "Room Code: " + finalRoomCode + "\n" +
                            "Port: " + finalActualPort + "\n\n" +
                            "CHIA SẼ ROOM CODE CHO BẠN BÈ:\n" + finalRoomCode + "\n\n" +
                            "Đang cho người chơi khác join...";
                    showInfo("Phòng đã sẵn sàng!", msg);
                });

                System.out.println("[SERVER] Đang cho client kết nối với room code: " + currentRoomCode);
                Socket clientSocket = serverSocket.accept();
                System.out.println("[SERVER] Client đã kết nối vào room: " + currentRoomCode);

                network = new NetworkManager(clientSocket);

                boolean serverGoesFirst = Math.random() < 0.5;
                System.out.println("Random kết quả: " + (serverGoesFirst ? "Server đi trước" : "Client đi trước"));

                gameStarted = true;
                isMyTurn = serverGoesFirst;
                currentActivePlayer = serverGoesFirst ? 1 : 2;

                final boolean finalServerGoesFirst = serverGoesFirst;

                Platform.runLater(() -> {
                    updateCurrentPlayerDisplay();
                    String message = finalServerGoesFirst ?
                            "Kết nối thành công!\nRoom: " + finalRoomCode + "\nBẠN ĐI TRUOC!" :
                            "Ket noi thanh cong!\nRoom: " + finalRoomCode + "\nDOI THU DI TRUOC!";
                    showInfo("Da ket noi!", message);
                });

                Thread.sleep(1000);
                network.send("GAME_START:" + (serverGoesFirst ? "SERVER_FIRST" : "CLIENT_FIRST"));

                startNetworkListener();

            } catch (Exception e) {
                System.err.println("[SERVER] Loi: " + e.getMessage());
                e.printStackTrace();
                final String errorMsg = "Loi Server: " + e.getMessage();
                Platform.runLater(() -> showError(errorMsg));
            }
        }).start();
    }

    private void setupClientWithRoomCode() {
        System.out.println("[CLIENT] Bắt đầu join phòng với room code...");

        new Thread(() -> {
            try {
                Thread.sleep(2000);

                Platform.runLater(() -> {
                    String roomCode = showInputDialog("Nhập Room Code",
                            "Nhập Room Code để join phòng:", "...");

                    if (roomCode != null && !roomCode.trim().isEmpty()) {
                        connectToRoomByCode(roomCode.trim().toUpperCase());
                    }
                });

            } catch (Exception e) {
                System.err.println("[CLIENT] Lỗi: " + e.getMessage());
            }
        }).start();
    }

    private void connectToRoomByCode(String roomCode) {
        new Thread(() -> {
            try {
                System.out.println("[CLIENT] Đang tìm phòng: " + roomCode);

                final String finalRoomCode = roomCode;

                Platform.runLater(() -> {
                    showInfo("Đang tìm phòng", "Đang tìm phòng: " + finalRoomCode + "...");
                });

                RoomInfo roomInfo = roomManager.joinRoom(roomCode, "Client Player");

                if (roomInfo == null) {
                    Platform.runLater(() -> {
                        showError("Không tìm thấy phòng: " + finalRoomCode + "\n\n" +
                                "Hãy kiểm tra:\n" +
                                "1. Room code có dùng không?\n" +
                                "2. Phòng có tồn tại không?\n" +
                                "3. Phòng có đầy chưa?");
                    });
                    return;
                }

                currentRoomCode = roomCode;
                int port = roomInfo.getPort();

                System.out.println("[CLIENT] Tìm thấy phòng: " + roomCode + " (Port: " + port + ")");

                Socket socket = new Socket("localhost", port);
                System.out.println("[CLIENT] Đã kết nối đến phòng: " + roomCode);

                network = new NetworkManager(socket);

                Platform.runLater(() -> {
                    if (roomCodeLabel != null) {
                        roomCodeLabel.setText("🏠 Room: " + finalRoomCode);
                    }

                    showInfo("Đã kết nối!", "Đã join phòng: " + finalRoomCode + "!\nĐổi host bắt đầu game...");
                });

                startNetworkListener();

            } catch (Exception e) {
                System.err.println("[CLIENT] Lỗi kết noi: " + e.getMessage());
                final String errorMsg = "Không thể kết nối đến phòng: " + roomCode + "\n\n" +
                        "Lỗi: " + e.getMessage() + "\n\n" +
                        "Hãy kiểm tra:\n" +
                        "1. Room code có dùng không?\n" +
                        "2. Host đã tạo phòng chưa?\n" +
                        "3. Kết nối mang có ổn định không?";
                Platform.runLater(() -> showError(errorMsg));
            }
        }).start();
    }

    private int getNextCell(int currentCell, Direction direction) {
        System.out.println("getNextCell(" + currentCell + ", " + direction + ")");

        int[] order = (direction == Direction.RIGHT) ? CLOCKWISE_ORDER : COUNTER_CLOCKWISE_ORDER;

        int currentIndex = -1;
        for (int i = 0; i < order.length; i++) {
            if (order[i] == currentCell) {
                currentIndex = i;
                break;
            }
        }

        if (currentIndex == -1) {
            System.err.println("Không tìm thấy ô " + currentCell + " trong order");
            return currentCell;
        }

        int nextIndex = (currentIndex + 1) % order.length;
        int nextCell = order[nextIndex];

        System.out.println(currentCell + " -> " + nextCell + " (hướng " + direction + ")");
        return nextCell;
    }

    // ✅ SỬA: Đảm bảo mỗi quân = 1 tiếng "tạch"
    private void distributeWithAnimation(List<Circle> pieces, int startCell, Direction direction, int pieceIndex, int currentPlayer) {
        if (pieceIndex >= pieces.size()) {
            System.out.println("Đã rải hết " + pieces.size() + " quân");
            handleAfterDistribution(startCell, direction, currentPlayer);
            return;
        }

        int nextCell = getNextCell(startCell, direction);
        Circle piece = pieces.get(pieceIndex);

        // ✅ PHÁT ÂM THANH NGAY LẬP TỨC cho từng quân
        if (soundManager != null) {
            soundManager.playPieceDropSound();
            System.out.println("🔊 Quân " + (pieceIndex + 1) + "/" + pieces.size() + " - TẠCH!");
        }

        // Đặt quân vào ô đích
        placePieceInCell(piece, nextCell);
        updatePieceCount(nextCell);

        System.out.println("Rải quân " + (pieceIndex + 1) + "/" + pieces.size() + " vào ô " + nextCell);

        // ✅ DELAY ĐỦ LÂU để nghe rõ từng tiếng "tạch"
        javafx.animation.Timeline timeline = new javafx.animation.Timeline(
                new javafx.animation.KeyFrame(javafx.util.Duration.millis(400), e -> {
                    distributeWithAnimation(pieces, nextCell, direction, pieceIndex + 1, currentPlayer);
                })
        );
        timeline.play();
    }

    private void handleAfterDistribution(int lastCell, Direction direction, int currentPlayer) {
        System.out.println("Kiểm tra sau khi rải xong tải ô " + lastCell + " - Player " + currentPlayer);

        int nextCell = getNextCell(lastCell, direction);

        if (nextCell == 0 || nextCell == 11) {
            System.out.println("Gắp ô Quan " + nextCell + ", kết thúc lướt");
            endTurn();

        } else {
            long nextCellPieces = countPiecesInCell(nextCell);

            if (nextCellPieces > 0) {
                System.out.println("Ô " + nextCell + " có " + nextCellPieces + " quân, tiếp tục bốcc và rải");

                javafx.animation.Timeline timeline = new javafx.animation.Timeline(
                        new javafx.animation.KeyFrame(javafx.util.Duration.millis(800), e -> {
                            continueFromCell(nextCell, direction, currentPlayer);
                        })
                );
                timeline.play();

            } else {
                System.out.println("Ô " + nextCell + " trong, kiểm tra ăn quan");
                checkEatingSimple(nextCell, direction, currentPlayer);
            }
        }
    }

    private void continueFromCell(int cellIndex, Direction direction, int currentPlayer) {
        System.out.println("Tiếp tục từ ô " + cellIndex + " - Player " + currentPlayer);

        List<Circle> pieces = new ArrayList<>();
        cells[cellIndex].getChildren().removeIf(node -> {
            if (node instanceof Circle && ((Circle) node).getRadius() == PIECE_RADIUS) {
                pieces.add((Circle) node);
                return true;
            }
            return false;
        });

        if (soundManager != null && !pieces.isEmpty()) {
            soundManager.playPiecePickupSound();
            System.out.println("🔊 Nhặt " + pieces.size() + " quân từ ô " + cellIndex);
        }

        updatePieceCount(cellIndex);

        if (!pieces.isEmpty()) {
            distributeWithAnimation(pieces, cellIndex, direction, 0, currentPlayer);
        } else {
            endTurn();
        }
    }

    private void checkEatingSimple(int emptyCell, Direction direction, int currentPlayer) {
        int targetCell = getNextCell(emptyCell, direction);

        System.out.println("Kiểm tra ăn quan tại ô " + targetCell + " - Player " + currentPlayer);

        if (targetCell == 0 || targetCell == 11) {
            System.out.println("Gặp o Quan " + targetCell + ", kiểm tra ăn quan...");
            checkEatingQuan(targetCell, currentPlayer);
        } else {
            long targetPieces = countPiecesInCell(targetCell);

            if (targetPieces > 0) {
                System.out.println("Player " + currentPlayer + " ăn " + targetPieces + " quan từ ô " + targetCell);

                cells[targetCell].getChildren().removeIf(node ->
                        node instanceof Circle && ((Circle) node).getRadius() == PIECE_RADIUS);

                if (soundManager != null) {
                    soundManager.playPiecePickupSound();
                    System.out.println("🔊 Ăn " + targetPieces + " quân!");
                }

                updatePieceCount(targetCell);

                int playerIndex = currentPlayer - 1;
                scores[playerIndex] += (int) targetPieces;
                updateScore();

                System.out.println("Player " + currentPlayer + " được +" + targetPieces + " điểm. Tổng: " + scores[playerIndex]);
                debugCurrentScores("checkEatingSimple() - sau khi ăn quan");

                final int finalTargetPieces = (int) targetPieces;
                final int finalCurrentPlayer = currentPlayer;

                Platform.runLater(() -> {
                    String message = "Player " + finalCurrentPlayer + " đã ăn " + finalTargetPieces + " quan!";
                    showInfo("Ăn quan!", message);
                });

                int nextEmptyCell = getNextCell(targetCell, direction);
                if (countPiecesInCell(nextEmptyCell) == 0 && nextEmptyCell != 0 && nextEmptyCell != 11) {
                    checkEatingSimple(nextEmptyCell, direction, currentPlayer);
                    return;
                }
            } else {
                System.out.println("Không có quan để ăn tại ô " + targetCell);
            }
        }

        endTurn();
    }

    private void checkEatingQuan(int quanCell, int currentPlayer) {
        System.out.println("checkEatingQuan(" + quanCell + ") - Player " + currentPlayer);

        boolean hasQuan = cells[quanCell].getChildren().stream()
                .anyMatch(n -> n instanceof Circle && ((Circle) n).getRadius() == QUAN_RADIUS);

        long smallPieces = countPiecesInCell(quanCell);

        System.out.println("Ô quan " + quanCell + ": hasQuan=" + hasQuan + ", smallPieces=" + smallPieces);

        if (hasQuan || smallPieces > 0) {
            int totalScore = 0;
            String eatMessage = "";

            if (hasQuan) {
                totalScore += 5;
                eatMessage += "1 Quan (5 điểm)";

                cells[quanCell].getChildren().removeIf(node ->
                        node instanceof Circle && ((Circle) node).getRadius() == QUAN_RADIUS);

                System.out.println("Player " + currentPlayer + " đã ăn quan từ ô " + quanCell + " (+5 diem)");
            }

            if (smallPieces > 0) {
                totalScore += (int) smallPieces;
                if (!eatMessage.isEmpty()) eatMessage += " + ";
                eatMessage += smallPieces + " quân nhỏ";

                cells[quanCell].getChildren().removeIf(node ->
                        node instanceof Circle && ((Circle) node).getRadius() == PIECE_RADIUS);

                System.out.println("Player " + currentPlayer + " đã ăn " + smallPieces + " quân nhỏ từ ô quan " + quanCell);
            }

            if (soundManager != null) {
                soundManager.playWinSound();
                System.out.println("🔊 ĂN QUAN! +" + totalScore + " điểm!");
            }

            int playerIndex = currentPlayer - 1;
            scores[playerIndex] += totalScore;
            updateScore();
            updatePieceCount(quanCell);

            System.out.println("Player " + currentPlayer + " duoc +" + totalScore + " diem. Tong: " + scores[playerIndex]);
            debugCurrentScores("checkEatingQuan() - sau khi ăn quan");

            final String finalEatMessage = eatMessage;
            final int finalTotalScore = totalScore;
            final int finalCurrentPlayer = currentPlayer;

            Platform.runLater(() -> {
                String finalMessage = "ĂN QUAN!\n\nPlayer " + finalCurrentPlayer + " đã ăn: " + finalEatMessage +
                        "\nTổng điểm: +" + finalTotalScore;
                showInfo("Ăn Quan!", finalMessage);
            });

        } else {
            System.out.println("Ô quan " + quanCell + " trong, không có gì để ẩn");
        }
    }

    private void executeMove(int startCell, Direction direction, int currentPlayer) {
        System.out.println("executeMove(" + startCell + ", " + direction + ") - Player " + currentPlayer);
        debugCurrentScores("executeMove() - trước khi thực hiện");

        List<Circle> pieces = new ArrayList<>();
        cells[startCell].getChildren().removeIf(node -> {
            if (node instanceof Circle && ((Circle) node).getRadius() == PIECE_RADIUS) {
                pieces.add((Circle) node);
                return true;
            }
            return false;
        });

        if (soundManager != null && !pieces.isEmpty()) {
            soundManager.playPiecePickupSound();
            System.out.println("🔊 Nhặt " + pieces.size() + " quân từ ô " + startCell);
        }

        updatePieceCount(startCell);

        if (pieces.isEmpty()) {
            System.out.println("Không có quan để rải");
            return;
        }

        System.out.println("Player " + currentPlayer + " bắt đầu rải " + pieces.size() + " quân từ ô " + startCell);

        javafx.animation.Timeline startDelay = new javafx.animation.Timeline(
                new javafx.animation.KeyFrame(javafx.util.Duration.millis(500), e -> {
                    distributeWithAnimation(pieces, startCell, direction, 0, currentPlayer);
                })
        );
        startDelay.play();
    }

    private void endTurn() {
        System.out.println("Kết thúc lượt Player " + currentActivePlayer);
        debugCurrentScores("endTurn()");

        if (checkGameEnd()) {
            return;
        }

        currentActivePlayer = (currentActivePlayer == 1) ? 2 : 1;
        System.out.println("Chuyển sang lướt Player " + currentActivePlayer);

        final int finalCurrentActivePlayer = currentActivePlayer;

        javafx.animation.Timeline timeline = new javafx.animation.Timeline(
                new javafx.animation.KeyFrame(javafx.util.Duration.millis(1000), e -> {
                    Platform.runLater(() -> {
                        showInfo("Chuyển lướt", "Đến lượtt Player " + finalCurrentActivePlayer + "!");
                    });
                })
        );
        timeline.play();
    }

    private boolean checkGameEnd() {
        long totalPieces = 0;
        for (int i = 1; i <= 10; i++) {
            totalPieces += countPiecesInCell(i);
        }

        if (totalPieces == 0) {
            System.out.println("Hết quân ô tất cả ô Dân, game kết thúc!");
            endGameWithCurrentScores("Hết quan ô tất cả ô Dân!");
            return true;
        }

        boolean leftQuanEmpty = isQuanCellEmpty(11);
        boolean rightQuanEmpty = isQuanCellEmpty(0);

        if (leftQuanEmpty && rightQuanEmpty) {
            System.out.println("CẢ 2 Ô QUAN ĐỀU TRONG! Thu thập quan còn lại...");
            collectRemainingPieces();
            return true;
        }

        return false;
    }

    private boolean isQuanCellEmpty(int quanCellIndex) {
        boolean hasQuan = cells[quanCellIndex].getChildren().stream()
                .anyMatch(n -> n instanceof Circle && ((Circle) n).getRadius() == QUAN_RADIUS);

        long smallPieces = countPiecesInCell(quanCellIndex);

        boolean isEmpty = !hasQuan && smallPieces == 0;
        System.out.println("O quan " + quanCellIndex + ": hasQuan=" + hasQuan +
                ", smallPieces=" + smallPieces + ", isEmpty=" + isEmpty);

        return isEmpty;
    }

    private void collectRemainingPieces() {
        System.out.println("Bat dau thu thap quan con lai...");
        debugCurrentScores("collectRemainingPieces() - truoc khi thu thap");

        int player1Pieces = 0;
        int player2Pieces = 0;

        for (int i = 1; i <= 5; i++) {
            long pieces = countPiecesInCell(i);
            player1Pieces += (int) pieces;

            if (pieces > 0) {
                System.out.println("Player 1 thu thap " + pieces + " quan tu o " + i);
                cells[i].getChildren().removeIf(node ->
                        node instanceof Circle && ((Circle) node).getRadius() == PIECE_RADIUS);
                updatePieceCount(i);
            }
        }

        for (int i = 6; i <= 10; i++) {
            long pieces = countPiecesInCell(i);
            player2Pieces += (int) pieces;

            if (pieces > 0) {
                System.out.println("Player 2 thu thap " + pieces + " quan tu o " + i);
                cells[i].getChildren().removeIf(node ->
                        node instanceof Circle && ((Circle) node).getRadius() == PIECE_RADIUS);
                updatePieceCount(i);
            }
        }

        if (soundManager != null && (player1Pieces > 0 || player2Pieces > 0)) {
            soundManager.playPiecePickupSound();
            System.out.println("🔊 Thu thập quân còn lại!");
        }

        scores[0] += player1Pieces;
        scores[1] += player2Pieces;

        System.out.println("Player 1 thu thap duoc: " + player1Pieces + " quan");
        System.out.println("Player 2 thu thap duoc: " + player2Pieces + " quan");
        System.out.println("Tong diem Player 1: " + scores[0]);
        System.out.println("Tong diem Player 2: " + scores[1]);

        updateScore();
        debugCurrentScores("collectRemainingPieces() - sau khi thu thap");

        final int finalPlayer1Pieces = player1Pieces;
        final int finalPlayer2Pieces = player2Pieces;

        Platform.runLater(() -> {
            String collectMessage = "CA 2 O QUAN DA TRONG!\n\n" +
                    "Thu thap quan con lai:\n" +
                    "Player 1: +" + finalPlayer1Pieces + " quan\n" +
                    "Player 2: +" + finalPlayer2Pieces + " quan\n\n" +
                    "Dang tinh toan ket qua cuoi...";

            showInfo("Thu thap quan", collectMessage);

            javafx.animation.Timeline timeline = new javafx.animation.Timeline(
                    new javafx.animation.KeyFrame(javafx.util.Duration.millis(2000), e -> {
                        endGameWithCurrentScores("Ca 2 o quan da trong!");
                    })
            );
            timeline.play();
        });
    }

    private void endGameWithCurrentScores(String reason) {
        System.out.println("endGameWithCurrentScores() duoc goi voi ly do: " + reason);
        debugCurrentScores("endGameWithCurrentScores() - truoc khi luu");

        if (soundManager != null) {
            soundManager.playWinSound();
            System.out.println("🔊 Game kết thúc!");
        }

        Platform.runLater(() -> {
            String winner;
            String winnerIcon;

            if (scores[0] > scores[1]) {
                winner = "PLAYER 1 THANG!";
                winnerIcon = "Winner";
            } else if (scores[1] > scores[0]) {
                winner = "PLAYER 2 THANG!";
                winnerIcon = "Winner";
            } else {
                winner = "HOA!";
                winnerIcon = "Draw";
            }

            int scoreDiff = Math.abs(scores[0] - scores[1]);

            long gameEndTime = System.currentTimeMillis();
            long gameDurationMs = gameEndTime - gameStartTime;
            String gameDuration = formatDuration(gameDurationMs);

            String message = "GAME KET THUC!\n\n" +
                    "Room: " + (currentRoomCode != null ? currentRoomCode : "N/A") + "\n" +
                    "Ly do: " + reason + "\n\n" +
                    "DIEM SO CUOI:\n" +
                    "Player 1: " + scores[0] + " diem\n" +
                    "Player 2: " + scores[1] + " diem\n\n" +
                    winnerIcon + " " + winner;

            if (scoreDiff > 0 && !winner.contains("HOA")) {
                message += "\nCach biet: " + scoreDiff + " diem";
            }

            message += "\nThoi gian choi: " + gameDuration;

            if (dbManager != null) {
                System.out.println("Bat dau luu ket qua vao database...");
                System.out.println("   Room: " + currentRoomCode);
                System.out.println("   Player 1: " + scores[0] + " diem");
                System.out.println("   Player 2: " + scores[1] + " diem");

                boolean saved = dbManager.saveGameResult(
                        currentRoomCode != null ? currentRoomCode : currentSessionId,
                        "Player 1",
                        scores[0],
                        "Player 2",
                        scores[1],
                        gameDuration
                );

                if (saved) {
                    message += "\nDa luu ket qua vao database!";

                    dbManager.endGameSession(currentSessionId);

                    if (roomManager != null && currentRoomCode != null) {
                        roomManager.removeRoom(currentRoomCode);
                    }

                    dbManager.printGameHistory();
                    dbManager.printPlayerStats();
                    dbManager.printOverallStats();
                    roomManager.printActiveRooms();
                }
            }

            showInfo("Ket thuc game", message);
        });
    }

    private long countPiecesInCell(int cellIndex) {
        return cells[cellIndex].getChildren().stream()
                .filter(n -> n instanceof Circle && ((Circle) n).getRadius() == PIECE_RADIUS)
                .count();
    }

    private void placePieceInCell(Circle piece, int cellIndex) {
        if (cellIndex < 0 || cellIndex >= cells.length) {
            System.err.println("Invalid cell index: " + cellIndex);
            return;
        }

        Pane targetCell = cells[cellIndex];

        double cellWidth = targetCell.getWidth();
        double cellHeight = targetCell.getHeight();

        double minWidth = PIECE_RADIUS * 4;
        double minHeight = PIECE_RADIUS * 4;

        if (cellWidth <= 0) cellWidth = 60;
        if (cellHeight <= 0) cellHeight = 60;

        double maxX = Math.max(cellWidth - PIECE_RADIUS * 2, minWidth);
        double maxY = Math.max(cellHeight - PIECE_RADIUS * 2, minHeight);

        double x = PIECE_RADIUS + Math.random() * Math.max(maxX - PIECE_RADIUS * 2, PIECE_RADIUS);
        double y = PIECE_RADIUS + Math.random() * Math.max(maxY - PIECE_RADIUS * 2, PIECE_RADIUS);

        piece.setLayoutX(x);
        piece.setLayoutY(y);

        targetCell.getChildren().add(piece);

        System.out.println("Da dat quan vao o " + cellIndex + " tai (" + x + ", " + y + ")");
    }

    private void initializeGame() {
        System.out.println("Khoi tao game...");

        scores[0] = 0;
        scores[1] = 0;

        for (int i = 1; i <= 10; i++) {
            addPiecesToCell(cells[i], INITIAL_PIECES);
        }

        addQuan(cells[0]);
        addQuan(cells[11]);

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

        System.out.println("Game da duoc khoi tao voi vi tri quan dung");
        debugCurrentScores("initializeGame()");
    }

    private void setupGameHandlers() {
        for (int i = 1; i <= 10; i++) {
            final int cellIndex = i;
            cells[i].setOnMouseClicked(e -> handleCellClick(cellIndex));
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
    }

    private void handleCellClick(int cellIndex) {
        System.out.println("Click o " + cellIndex + " - gameStarted=" + gameStarted + ", isMyTurn=" + isMyTurn);
        debugCurrentScores("handleCellClick()");

        if (!gameStarted) {
            showInfo("Thong bao", "Game chua bat dau! Dang cho ket noi...");
            return;
        }

        if (!isMyTurn) {
            showInfo("Thong bao", "Chua den luot cua ban!");
            return;
        }

        if (!canClickCell(cellIndex)) {
            showInfo("Thong bao", "Khong the chon o nay!");
            return;
        }

        Direction direction = askDirection();
        if (direction != null) {
            makeMove(cellIndex, direction);
        }
    }

    private boolean canClickCell(int cellIndex) {
        if (cellIndex == 0 || cellIndex == 11) {
            return false;
        }

        long pieceCount = countPiecesInCell(cellIndex);
        if (pieceCount == 0) return false;

        if (myPlayerNumber == 1) {
            return cellIndex >= 1 && cellIndex <= 5;
        } else {
            return cellIndex >= 6 && cellIndex <= 10;
        }
    }

    private Direction askDirection() {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle("Chon huong");
        alert.setHeaderText("Ban muon rai quan theo huong nao?");
        alert.setContentText("TRAI: Ve phia o quan trai\nPHAI: Ve phia o quan phai");

        ButtonType leftBtn = new ButtonType("Trai (ve quan trai)");
        ButtonType rightBtn = new ButtonType("Phai (ve quan phai)");
        alert.getButtonTypes().setAll(leftBtn, rightBtn);

        Optional<ButtonType> result = alert.showAndWait();
        return result.map(r -> r == leftBtn ? Direction.LEFT : Direction.RIGHT).orElse(null);
    }

    private void makeMove(int cellIndex, Direction direction) {
        currentActivePlayer = myPlayerNumber;
        executeMove(cellIndex, direction, currentActivePlayer);
        isMyTurn = false;
        updateCurrentPlayerDisplay();

        if (network != null) {
            sendGameState(cellIndex, direction);
        }
    }

    private int findAvailablePort() {
        for (int port = 12345; port <= 12355; port++) {
            try (ServerSocket testSocket = new ServerSocket(port)) {
                System.out.println("Port " + port + " kha dung");
                return port;
            } catch (IOException e) {
                System.out.println("Port " + port + " da duoc su dung");
            }
        }

        try (ServerSocket testSocket = new ServerSocket(0)) {
            int port = testSocket.getLocalPort();
            System.out.println("Su dung port tu dong: " + port);
            return port;
        } catch (IOException e) {
            System.err.println("Khong the tim port kha dung!");
            return -1;
        }
    }

    private String showInputDialog(String title, String header, String defaultValue) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle(title);
        alert.setHeaderText(header);

        javafx.scene.control.TextField textField = new javafx.scene.control.TextField(defaultValue);
        alert.getDialogPane().setContent(textField);

        Optional<ButtonType> result = alert.showAndWait();
        if (result.isPresent() && result.get() == ButtonType.OK) {
            return textField.getText();
        }
        return null;
    }

    private void startNetworkListener() {
        final String role = isHost ? "[SERVER]" : "[CLIENT]";
        System.out.println(role + " Bat dau lang nghe...");

        new Thread(() -> {
            while (network != null && network.socket != null && !network.socket.isClosed()) {
                try {
                    String message = network.receive();
                    if (message == null) break;

                    System.out.println(role + " Nhan: " + message);
                    handleNetworkMessage(message);

                } catch (IOException e) {
                    System.out.println(role + " Loi nhan: " + e.getMessage());
                    break;
                }
            }
        }).start();
    }

    private void handleNetworkMessage(String message) {
        if (message.startsWith("GAME_START:")) {
            String[] parts = message.split(":");
            boolean clientGoesFirst = parts[1].equals("CLIENT_FIRST");

            final boolean finalClientGoesFirst = clientGoesFirst;

            Platform.runLater(() -> {
                gameStarted = true;
                isMyTurn = finalClientGoesFirst;
                currentActivePlayer = finalClientGoesFirst ? 2 : 1;
                updateCurrentPlayerDisplay();

                if (myPlayerNumber == 2) {
                    rotateInterfaceForPlayer2();
                }

                String startMessage = finalClientGoesFirst ?
                        "Game da bat dau!\nRoom: " + currentRoomCode + "\nBAN DI TRUOC!" :
                        "Game da bat dau!\nRoom: " + currentRoomCode + "\nDOI THU DI TRUOC!";
                showInfo("Game bat dau!", startMessage);
            });
        } else if (message.startsWith("MOVE:")) {
            handleOpponentMove(message);
        } else if (message.startsWith("GAME_END:")) {
            handleGameEndMessage(message);
        }
    }

    private void handleGameEndMessage(String message) {
        try {
            System.out.println("Nhan thong bao ket thuc tu doi thu: " + message);

            String[] parts = message.split(":");
            if (parts.length >= 4) {
                String reason = parts[1];
                int opponentPlayer1Score = Integer.parseInt(parts[2]);
                int opponentPlayer2Score = Integer.parseInt(parts[3]);

                System.out.println("Doi thu bao cao diem so:");
                System.out.println("   Player 1: " + opponentPlayer1Score);
                System.out.println("   Player 2: " + opponentPlayer2Score);
                System.out.println("   Diem so cua minh:");
                System.out.println("   Player 1: " + scores[0]);
                System.out.println("   Player 2: " + scores[1]);

                scores[0] = opponentPlayer1Score;
                scores[1] = opponentPlayer2Score;

                Platform.runLater(() -> {
                    updateScore();
                    endGameManually("Doi thu da bam ket thuc");
                });
            }

        } catch (Exception e) {
            System.err.println("Loi xu ly thong bao ket thuc: " + e.getMessage());
            Platform.runLater(() -> {
                endGameManually("Doi thu da bam ket thuc (loi dong bo diem)");
            });
        }
    }

    private void handleOpponentMove(String message) {
        try {
            String[] parts = message.split(":");
            int cellIndex = Integer.parseInt(parts[1]);
            Direction direction = Direction.valueOf(parts[2]);

            Platform.runLater(() -> {
                int opponentPlayer = (myPlayerNumber == 1) ? 2 : 1;
                currentActivePlayer = opponentPlayer;

                executeMove(cellIndex, direction, currentActivePlayer);
                isMyTurn = true;
                updateCurrentPlayerDisplay();
                showInfo("Doi thu da di!", "Den luot cua ban!");
            });

        } catch (Exception e) {
            System.err.println("Loi xu ly nuoc di: " + e.getMessage());
        }
    }

    private void sendGameState(int cellIndex, Direction direction) {
        if (network != null) {
            String message = "MOVE:" + cellIndex + ":" + direction + ":END";
            network.send(message);
            System.out.println("Da gui: " + message);
        }
    }

    private void addPiecesToCell(Pane cell, int count) {
        for (int i = 0; i < count; i++) {
            Circle piece = new Circle(PIECE_RADIUS);
            piece.setFill(Color.LIGHTBLUE);
            piece.setStroke(Color.DARKBLUE);
            piece.setStrokeWidth(1);

            double x = PIECE_RADIUS + Math.random() * Math.max(cell.getWidth() - 2 * PIECE_RADIUS, PIECE_RADIUS);
            double y = PIECE_RADIUS + Math.random() * Math.max(cell.getHeight() - 2 * PIECE_RADIUS, PIECE_RADIUS);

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
                    boolean hasQuan = cell.getChildren().stream()
                            .anyMatch(n -> n instanceof Circle && ((Circle) n).getRadius() == QUAN_RADIUS);
                    int total = (hasQuan ? 5 : 0) + (int) count;
                    label.setText(String.valueOf(total));
                    System.out.println("O quan " + cellIndex + ": hasQuan=" + hasQuan +
                            ", smallPieces=" + count + ", total=" + total);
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
            scorePlayer1.setText("Player 1: " + scores[0] + " diem");
            scorePlayer2.setText("Player 2: " + scores[1] + " diem");
            debugCurrentScores("updateScore()");
        });
    }

    private void updateCurrentPlayerDisplay() {
        Platform.runLater(() -> {
            String text;
            String style;

            if (!gameStarted) {
                if (isHost) {
                    text = "Dang cho doi thu ket noi...";
                } else {
                    text = "Dang ket noi den server...";
                }
                style = "-fx-text-fill: orange; -fx-font-weight: bold; -fx-font-size: 16px;";
            } else if (isMyTurn) {
                text = "LUOT CUA BAN (Player " + myPlayerNumber + ") - CLICK DE CHOI!";
                style = "-fx-text-fill: green; -fx-font-weight: bold; -fx-font-size: 16px;";
            } else {
                int opponent = (myPlayerNumber == 1) ? 2 : 1;
                text = "Luot doi thu (Player " + opponent + ") - DOI...";
                style = "-fx-text-fill: red; -fx-font-weight: bold; -fx-font-size: 16px;";
            }

            currentPlayerLabel.setText(text);
            currentPlayerLabel.setStyle(style);
        });
    }

    private void rotateInterfaceForPlayer2() {
        if (myPlayerNumber == 2) {
            System.out.println("XOAY TOAN BO BANG CO 180 DO CHO PLAYER 2...");

            Platform.runLater(() -> {
                javafx.scene.Node gameBoardContainer = findGameBoardContainer();

                if (gameBoardContainer != null) {
                    gameBoardContainer.setRotate(180);
                    System.out.println("DA XOAY TOAN BO BANG CO 180 DO CHO PLAYER 2!");
                } else {
                    System.err.println("Khong tim thay game board container, fallback xoay tung o");
                    rotateIndividualCells();
                }
            });
        }
    }

    private javafx.scene.Node findGameBoardContainer() {
        javafx.scene.Node[] gameCells = {leftQuan, rightQuan, cell1, cell2, cell3, cell4, cell5,
                cell6, cell7, cell8, cell9, cell10};

        for (javafx.scene.Node cell : gameCells) {
            if (cell != null && cell.getParent() != null) {
                javafx.scene.Node parent = cell.getParent();

                boolean containsAllCells = true;
                for (javafx.scene.Node checkCell : gameCells) {
                    if (checkCell != null && checkCell.getParent() != parent) {
                        containsAllCells = false;
                        break;
                    }
                }

                if (containsAllCells) {
                    System.out.println("Tim thay Game Board Container: " + parent.getClass().getSimpleName());
                    return parent;
                }
            }
        }

        for (javafx.scene.Node cell : gameCells) {
            if (cell != null && cell.getScene() != null) {
                javafx.scene.Node sceneRoot = cell.getScene().getRoot();
                if (sceneRoot != null) {
                    System.out.println("Fallback: Su dung Scene Root: " + sceneRoot.getClass().getSimpleName());
                    return sceneRoot;
                }
            }
        }

        return null;
    }

    private void rotateIndividualCells() {
        System.out.println("Fallback: Xoay tung o game rieng le...");

        if (leftQuan != null) leftQuan.setRotate(180);
        if (rightQuan != null) rightQuan.setRotate(180);

        if (cell1 != null) cell1.setRotate(180);
        if (cell2 != null) cell2.setRotate(180);
        if (cell3 != null) cell3.setRotate(180);
        if (cell4 != null) cell4.setRotate(180);
        if (cell5 != null) cell5.setRotate(180);
        if (cell6 != null) cell6.setRotate(180);
        if (cell7 != null) cell7.setRotate(180);
        if (cell8 != null) cell8.setRotate(180);
        if (cell9 != null) cell9.setRotate(180);
        if (cell10 != null) cell10.setRotate(180);

        for (Map.Entry<Pane, Label> entry : pieceLabels.entrySet()) {
            Label label = entry.getValue();
            if (label != null) {
                label.setRotate(180);
            }
        }

        System.out.println("Da xoay cac o game rieng le cho Player 2");
    }

    private void showError(String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Loi");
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
    private void handleEndButtonClick() {
        System.out.println("=== NGUOI CHOI BAM KET THUC ===");
        System.out.println("Room Code: " + currentRoomCode);
        System.out.println("Diem hien tai (KHONG cong quan con lai):");
        System.out.println("   Player 1: " + scores[0]);
        System.out.println("   Player 2: " + scores[1]);

        if (network != null) {
            network.send("GAME_END:MANUAL_END:" + scores[0] + ":" + scores[1]);
            System.out.println("Da gui thong bao ket thuc cho doi thu");
        }

        endGameManually("Mot nguoi choi da bam ket thuc");
    }

    private void endGameManually(String reason) {
        System.out.println("endGameManually() - Ly do: " + reason);
        System.out.println("Diem so HIEN TAI (khong cong quan con lai):");
        System.out.println("   Player 1: " + scores[0]);
        System.out.println("   Player 2: " + scores[1]);

        gameStarted = false;
        isMyTurn = false;

        if (soundManager != null) {
            soundManager.playWinSound();
        }

        Platform.runLater(() -> {
            String winner;
            String winnerMessage;

            if (scores[0] > scores[1]) {
                winner = "PLAYER 1 THANG!";
                winnerMessage = "🏆 Player 1 thang voi " + scores[0] + " diem!";
            } else if (scores[1] > scores[0]) {
                winner = "PLAYER 2 THANG!";
                winnerMessage = "🏆 Player 2 thang voi " + scores[1] + " diem!";
            } else {
                winner = "HOA!";
                winnerMessage = "🤝 Ket qua hoa! Ca 2 deu co " + scores[0] + " diem!";
            }

            int scoreDiff = Math.abs(scores[0] - scores[1]);

            long gameEndTime = System.currentTimeMillis();
            long gameDurationMs = gameEndTime - gameStartTime;
            String gameDuration = formatDuration(gameDurationMs);

            String message = "GAME KET THUC!\n\n" +
                    "Room: " + (currentRoomCode != null ? currentRoomCode : "N/A") + "\n" +
                    "Ly do: " + reason + "\n\n" +
                    "DIEM SO CUOI (khong cong quan con lai):\n" +
                    "Player 1: " + scores[0] + " diem\n" +
                    "Player 2: " + scores[1] + " diem\n\n" +
                    winnerMessage;

            if (scoreDiff > 0 && !winner.contains("HOA")) {
                message += "\nCach biet: " + scoreDiff + "diem";
            }

            message += "\nThoi gian choi: " + gameDuration;

            if (dbManager != null) {
                System.out.println("Luu ket qua vao database...");
                boolean saved = dbManager.saveGameResult(
                        currentRoomCode != null ? currentRoomCode : currentSessionId,
                        "Player 1",
                        scores[0],
                        "Player 2",
                        scores[1],
                        gameDuration
                );

                if (saved) {
                    message += "\n✅ Da luu ket qua vao database!";
                    dbManager.endGameSession(currentSessionId);

                    if (roomManager != null && currentRoomCode != null) {
                        roomManager.removeRoom(currentRoomCode);
                    }
                }
            }

            try {
                FileExporterExcel.exportGameResult(
                        currentRoomCode,
                        "Player 1",
                        scores[0],
                        "Player 2",
                        scores[1],
                        gameDuration
                );
                message += "\n📁 Da xuat file ket qua!";
                System.out.println("Da xuat file ket qua thanh cong");
            } catch (Exception e) {
                System.err.println("Loi khi xuat file: " + e.getMessage());
            }

            currentPlayerLabel.setText("🛑 GAME DA KET THUC - " + winner);
            currentPlayerLabel.setStyle("-fx-text-fill: red; -fx-font-weight: bold; -fx-font-size: 18px;");

            showInfo("Game ket thuc!", message);
        });
    }
}
