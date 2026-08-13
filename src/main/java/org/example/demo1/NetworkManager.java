package org.example.demo1;

import java.io.*;
import java.net.Socket;

public class NetworkManager {
    public Socket socket; // Thay đổi thành public để có thể đóng từ bên ngoài
    private BufferedReader in;
    private PrintWriter out;

    public NetworkManager(Socket socket) {
        this.socket = socket;
        if (socket != null) setupStreams();
    }

    protected void setupStreams() {
        try {
            in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
            out = new PrintWriter(socket.getOutputStream(), true);
            System.out.println("✅ Network streams đã được thiết lập");
        } catch (IOException e) {
            System.out.println("❌ Lỗi thiết lập network streams: " + e.getMessage());
            e.printStackTrace();
        }
    }

    public void send(String message) {
        if (out != null) {
            out.println(message);
            out.flush(); // Đảm bảo message được gửi ngay
            System.out.println("📤 Đã gửi: " + message);
        } else {
            System.out.println("❌ Không thể gửi - out stream null");
        }
    }

    public String receive() throws IOException {
        if (in != null) {
            String message = in.readLine();
            if (message != null) {
                System.out.println("📥 Đã nhận: " + message);
            }
            return message;
        }
        System.out.println("❌ Không thể nhận - in stream null");
        return null;
    }

    public void sendMove(String move) {
        send(move);
    }

    public String receiveMove() throws IOException {
        return receive();
    }
}
