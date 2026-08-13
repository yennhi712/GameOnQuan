package org.example.demo1;

public class GameClientLauncher {
    public static void main(String[] args) {
        HelloApplication.playerName = "Người chơi 2 (Client)";
        HelloApplication.isClient = true;
        HelloApplication.launch(HelloApplication.class);
    }
}
