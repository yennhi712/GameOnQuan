package org.example.demo1;

public class RoomInfo {
    private final String roomCode;
    private final String hostName;
    private final int port;
    private String clientName;
    private String status;
    private final long createdTime;

    public RoomInfo(String roomCode, String hostName, int port) {
        this.roomCode = roomCode;
        this.hostName = hostName;
        this.port = port;
        this.status = "WAITING";
        this.createdTime = System.currentTimeMillis();
    }

    // Getters
    public String getRoomCode() { return roomCode; }
    public String getHostName() { return hostName; }
    public int getPort() { return port; }
    public String getClientName() { return clientName; }
    public String getStatus() { return status; }
    public long getCreatedTime() { return createdTime; }

    // Setters
    public void setClientName(String clientName) { this.clientName = clientName; }
    public void setStatus(String status) { this.status = status; }

    @Override
    public String toString() {
        return String.format("Room[%s] Host:%s Client:%s Port:%d Status:%s Created:%d",
                roomCode, hostName, clientName, port, status, createdTime);
    }
}
