package org.example.demo1;

public class GameViewController {
    private static NetworkManager networkManager;

    public static void setNetworkManager(NetworkManager manager) {

        networkManager = manager;
    }

    public void initialize() {
        if (networkManager != null) {
            System.out.println("Đã sẵn sàng trao đổi dữ liệu.");
        } else {
            System.out.println("CHƯA CÓ KẾT NỐI MẠNG.");
        }
    }

}