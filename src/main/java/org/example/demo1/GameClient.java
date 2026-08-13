package org.example.demo1;

import java.io.IOException;
import java.net.Socket;

public class GameClient extends NetworkManager {
    public GameClient(String host, int port) {
        super(null);
        try {
            this.socket = new Socket(host, port);
            setupStreams();
            GameViewController.setNetworkManager(this);
            System.out.println("Đã kết nối tới server!");
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}
