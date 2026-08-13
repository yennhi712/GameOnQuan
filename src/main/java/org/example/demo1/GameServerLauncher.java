package org.example.demo1;

public class GameServerLauncher {
    public static void main(String[] args) {
        HelloApplication.playerName = "Người chơi 1 (Server)";

        // Khởi chạy server trong thread riêng
        new Thread(() -> {
            GameServer server = new GameServer(12346);
            server.start();
        }).start();

        // Khởi chạy JavaFX application
        HelloApplication.launch(HelloApplication.class);
    }
}
