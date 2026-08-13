package org.example.demo1;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.io.IOException;

public class HelloApplication extends Application {
    private HelloController helloController;

    // Thêm các biến static để GiaoDienController có thể truy cập
    public static boolean isClient = false;
    public static String playerName = "Người chơi";
    public static String roomCode = "";
    public static boolean vsComputer = false;

    @Override
    public void start(Stage stage) throws IOException {
        FXMLLoader fxmlLoader = new FXMLLoader(HelloApplication.class.getResource("hello-view.fxml"));
        Scene scene = new Scene(fxmlLoader.load(), 800, 600);

        // Lấy reference đến controller
        helloController = fxmlLoader.getController();

        stage.setTitle("Game Ô Ăn Quan - " + playerName);
        stage.setScene(scene);
        stage.show();

        // Xử lý khi đóng ứng dụng
        stage.setOnCloseRequest(event -> {
            if (helloController != null) {
                helloController.cleanup();
            }
        });
    }

    // Method để set client mode
    public static void setClientMode(boolean client, String name) {
        isClient = client;
        playerName = name != null ? name : "Người chơi";
        System.out.println("Đã thiết lập: " + (isClient ? "Client" : "Host") + " - " + playerName);
    }

    // Method để set room code
    public static void setRoomCode(String code) {
        roomCode = code != null ? code : "";
        System.out.println("Đã thiết lập mã phòng: " + roomCode);
    }

    // Method để set vs computer mode
    public static void setVsComputer(boolean vs) {
        vsComputer = vs;
        System.out.println("Chế độ chơi với máy: " + (vsComputer ? "BẬT" : "TẮT"));
    }

    // Getter methods
    public static boolean isClientMode() {
        return isClient;
    }

    public static String getPlayerName() {
        return playerName;
    }

    public static String getRoomCode() {
        return roomCode;
    }

    public static boolean isVsComputer() {
        return vsComputer;
    }

    public static void main(String[] args) {
        launch();
    }
}
