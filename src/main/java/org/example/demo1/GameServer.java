package org.example.demo1;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;

public class  GameServer {
    private ServerSocket serverSocket;

    public GameServer(int port) {
        try {
            serverSocket = new ServerSocket(port);
            System.out.println("Server đang chờ kết nối trên port " + port + "...");
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public void start() {
        try {
            while (true) {
                Socket clientSocket = serverSocket.accept();
                NetworkManager manager = new NetworkManager(clientSocket);
                System.out.println("Client đã kết nối!");
                // Server chỉ chờ kết nối, logic game được xử lý trong GameController
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}
