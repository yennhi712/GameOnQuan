package org.example.demo1;

import java.io.*;
import java.nio.file.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.Random;
import java.util.Properties;
import java.util.Map; // ✅ THÊM import này

public class RoomManager {
    private static RoomManager instance;
    private final ConcurrentHashMap<String, RoomInfo> activeRooms = new ConcurrentHashMap<>();
    private final Random random = new Random();

    // File-based storage để chia sẻ giữa các instance
    private static final String ROOMS_FILE = "active_rooms.properties";
    private static final String ROOM_CODE_CHARS = "ABCDEFGHJKMNPQRSTUVWXYZ123456789";

    private RoomManager() {
        loadRoomsFromFile();
    }

    public static RoomManager getInstance() {
        if (instance == null) {
            instance = new RoomManager();
        }
        return instance;
    }

    // Load rooms từ file
    private void loadRoomsFromFile() {
        try {
            File file = new File(ROOMS_FILE);
            if (!file.exists()) {
                System.out.println("Tao file rooms moi: " + ROOMS_FILE);
                return;
            }

            Properties props = new Properties();
            try (FileInputStream fis = new FileInputStream(file)) {
                props.load(fis);
            }

            for (String roomCode : props.stringPropertyNames()) {
                String roomData = props.getProperty(roomCode);
                RoomInfo room = parseRoomData(roomCode, roomData);
                if (room != null) {
                    activeRooms.put(roomCode, room);
                    System.out.println("Loaded room: " + roomCode + " -> " + room);
                }
            }

            System.out.println("Da load " + activeRooms.size() + " phong tu file");

        } catch (Exception e) {
            System.err.println("Loi load rooms tu file: " + e.getMessage());
            // ✅ SỬA: Thay printStackTrace() bằng logging đơn giản
            System.err.println("Chi tiet loi: " + e.toString());
        }
    }

    // Save rooms vào file
    private void saveRoomsToFile() {
        try {
            Properties props = new Properties();

            for (Map.Entry<String, RoomInfo> entry : activeRooms.entrySet()) {
                String roomCode = entry.getKey();
                RoomInfo room = entry.getValue();
                String roomData = formatRoomData(room);
                props.setProperty(roomCode, roomData);
            }

            try (FileOutputStream fos = new FileOutputStream(ROOMS_FILE)) {
                props.store(fos, "Active Game Rooms - " + new java.util.Date());
            }

            System.out.println("Da save " + activeRooms.size() + " phong vao file");

        } catch (Exception e) {
            System.err.println("Loi save rooms vao file: " + e.getMessage());
            System.err.println("Chi tiet loi: " + e.toString());
        }
    }

    // Parse room data từ string
    private RoomInfo parseRoomData(String roomCode, String roomData) {
        try {
            String[] parts = roomData.split("\\|");
            if (parts.length >= 3) {
                String hostName = parts[0];
                int port = Integer.parseInt(parts[1]);
                long createdTime = Long.parseLong(parts[2]);
                String status = parts.length > 3 ? parts[3] : "WAITING";
                String clientName = parts.length > 4 ? parts[4] : null;

                RoomInfo room = new RoomInfo(roomCode, hostName, port);
                room.setStatus(status);
                if (clientName != null && !clientName.equals("null")) {
                    room.setClientName(clientName);
                }

                return room;
            }
        } catch (Exception e) {
            System.err.println("Loi parse room data: " + roomCode + " -> " + roomData);
        }
        return null;
    }

    // Format room data thành string
    private String formatRoomData(RoomInfo room) {
        return room.getHostName() + "|" +
                room.getPort() + "|" +
                room.getCreatedTime() + "|" +
                room.getStatus() + "|" +
                (room.getClientName() != null ? room.getClientName() : "null");
    }

    public String generateRoomCode() {
        String roomCode;
        int attempts = 0;

        do {
            roomCode = generateRandomCode();
            attempts++;

            if (attempts > 100) {
                roomCode = generateRandomCode() + System.currentTimeMillis() % 1000;
                break;
            }
        } while (activeRooms.containsKey(roomCode));

        System.out.println("Da tao room code: " + roomCode);
        return roomCode;
    }

    private String generateRandomCode() {
        StringBuilder code = new StringBuilder();

        for (int i = 0; i < 3; i++) {
            code.append(ROOM_CODE_CHARS.charAt(random.nextInt(23)));
        }
        for (int i = 0; i < 3; i++) {
            code.append(ROOM_CODE_CHARS.charAt(23 + random.nextInt(9)));
        }

        return code.toString();
    }

    // Tạo phòng và save vào file
    public boolean createRoom(String roomCode, String hostName, int port) {
        // Reload từ file trước khi check
        loadRoomsFromFile();

        if (activeRooms.containsKey(roomCode)) {
            System.err.println("Room code da ton tai: " + roomCode);
            return false;
        }

        RoomInfo room = new RoomInfo(roomCode, hostName, port);
        activeRooms.put(roomCode, room);

        // Save vào file ngay lập tức
        saveRoomsToFile();

        System.out.println("Da tao phong: " + roomCode + " (Host: " + hostName + ", Port: " + port + ")");
        return true;
    }

    // Join phòng với reload từ file
    public RoomInfo joinRoom(String roomCode, String clientName) {
        // Reload từ file trước khi tìm phòng
        loadRoomsFromFile();

        System.out.println("Tim phong: " + roomCode);
        System.out.println("Danh sach phong hien tai:");
        for (String code : activeRooms.keySet()) {
            System.out.println("   - " + code + " -> " + activeRooms.get(code));
        }

        RoomInfo room = activeRooms.get(roomCode.toUpperCase());

        if (room == null) {
            System.err.println("Khong tim thay phong: " + roomCode);
            System.err.println("Cac phong co san: " + activeRooms.keySet());
            return null;
        }

        if (room.getClientName() != null) {
            System.err.println("Phong da day: " + roomCode);
            return null;
        }

        room.setClientName(clientName);
        room.setStatus("PLAYING");

        // Save lại vào file
        saveRoomsToFile();

        System.out.println(clientName + " da join phong: " + roomCode);
        return room;
    }

    // Xóa phòng và update file
    public void removeRoom(String roomCode) {
        RoomInfo removed = activeRooms.remove(roomCode);
        if (removed != null) {
            saveRoomsToFile();
            System.out.println("Da xoa phong: " + roomCode);
        }
    }

    public RoomInfo getRoomInfo(String roomCode) {
        loadRoomsFromFile(); // Reload trước khi get
        return activeRooms.get(roomCode.toUpperCase());
    }

    public void printActiveRooms() {
        loadRoomsFromFile(); // Reload trước khi print

        System.out.println("\n=== DANH SACH PHONG DANG HOAT DONG ===");
        if (activeRooms.isEmpty()) {
            System.out.println("   Khong co phong nao dang hoat dong");
        } else {
            activeRooms.forEach((code, room) -> {
                System.out.println("   " + code + " - Host: " + room.getHostName() +
                        " - Client: " + (room.getClientName() != null ? room.getClientName() : "Dang cho") +
                        " - Status: " + room.getStatus() + " - Port: " + room.getPort());
            });
        }
    }

    public void cleanupOldRooms() {
        loadRoomsFromFile();

        long currentTime = System.currentTimeMillis();
        boolean hasChanges = false;

        var iterator = activeRooms.entrySet().iterator();
        while (iterator.hasNext()) {
            var entry = iterator.next();
            RoomInfo room = entry.getValue();

            if (currentTime - room.getCreatedTime() > 3600000) { // 1 giờ
                System.out.println("Don dep phong cu: " + entry.getKey());
                iterator.remove();
                hasChanges = true;
            }
        }

        if (hasChanges) {
            saveRoomsToFile();
        }
    }
}
