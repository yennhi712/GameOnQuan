package org.example.demo1;

import java.io.FileWriter;
import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.io.File;

public class FileExporterExcel {

    // ✅ THÊM tham số roomCode
    public static void exportGameResult(String roomCode, String player1Name, int player1Score,
                                        String player2Name, int player2Score, String gameDuration) {

        System.out.println("=== BAT DAU XUAT FILE ===");
        System.out.println("Room Code: " + roomCode);
        System.out.println("Player 1: " + player1Name + " = " + player1Score + " diem");
        System.out.println("Player 2: " + player2Name + " = " + player2Score + " diem");

        try {
            // ✅ Tạo tên file với room code và timestamp
            String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss_SSS"));
            String fileName = "game_result_" + (roomCode != null ? roomCode + "_" : "") + timestamp + ".txt";

            String currentDir = System.getProperty("user.dir");
            System.out.println("Thu muc hien tai: " + currentDir);

            File file = new File(fileName);
            String absolutePath = file.getAbsolutePath();
            System.out.println("Duong dan file se tao: " + absolutePath);

            // Kiểm tra quyền ghi
            File parentDir = file.getParentFile();
            if (parentDir == null) {
                parentDir = new File(".");
            }

            if (!parentDir.canWrite()) {
                System.err.println("KHONG CO QUYEN GHI VAO THU MUC: " + parentDir.getAbsolutePath());
                String homeDir = System.getProperty("user.home");
                fileName = homeDir + File.separator + "game_result_" + (roomCode != null ? roomCode + "_" : "") + timestamp + ".txt";
                file = new File(fileName);
                System.out.println("Thu ghi vao thu muc home: " + fileName);
            }

            System.out.println("Bat dau ghi file: " + file.getAbsolutePath());

            FileWriter writer = new FileWriter(file, false);

            // ✅ THÊM Room Code vào nội dung file
            writer.write("=== KET QUA TRO CHOI O AN QUAN ===\n");
            writer.write("Thoi gian: " + LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss")) + "\n");

            // ✅ THÊM thông tin Room Code
            if (roomCode != null && !roomCode.trim().isEmpty()) {
                writer.write("Ma phong (Room Code): " + roomCode + "\n");
            } else {
                writer.write("Ma phong (Room Code): Khong co\n");
            }

            // ✅ THÊM thời gian chơi
            if (gameDuration != null && !gameDuration.trim().isEmpty()) {
                writer.write("Thoi gian choi: " + gameDuration + "\n");
            } else {
                writer.write("Thoi gian choi: Khong xac dinh\n");
            }

            writer.write("=====================================\n");
            writer.write(player1Name + ": " + player1Score + " diem\n");
            writer.write(player2Name + ": " + player2Score + " diem\n");
            writer.write("=====================================\n");

            // Xác định người thắng
            if (player1Score > player2Score) {
                writer.write("Nguoi thang: " + player1Name + "\n");
                writer.write("Cach biet: " + (player1Score - player2Score) + " diem\n");
            } else if (player2Score > player1Score) {
                writer.write("Nguoi thang: " + player2Name + "\n");
                writer.write("Cach biet: " + (player2Score - player1Score) + " diem\n");
            } else {
                writer.write("Ket qua: HOA!\n");
            }

            writer.write("=====================================\n");
            writer.write("Timestamp: " + timestamp + "\n");

            // ✅ THÊM thông tin chi tiết Room
            if (roomCode != null && !roomCode.trim().isEmpty()) {
                writer.write("Room Details:\n");
                writer.write("  - Room Code: " + roomCode + "\n");
                writer.write("  - Game Mode: Network Multiplayer\n");
                if (gameDuration != null) {
                    writer.write("  - Duration: " + gameDuration + "\n");
                }
            }

            writer.flush();
            writer.close();

            if (file.exists()) {
                System.out.println("THANH CONG! File da duoc tao:");
                System.out.println("   Ten file: " + file.getName());
                System.out.println("   Duong dan: " + file.getAbsolutePath());
                System.out.println("   Kich thuoc: " + file.length() + " bytes");
                System.out.println("   Thoi gian tao: " + new java.util.Date(file.lastModified()));
            } else {
                System.err.println("LOI: File khong duoc tao!");
            }

        } catch (IOException e) {
            System.err.println("LOI GHI FILE:");
            System.err.println("   Message: " + e.getMessage());
            System.err.println("   Cause: " + e.getCause());
            e.printStackTrace();

            // Thử phương án dự phòng
            try {
                String desktopPath = System.getProperty("user.home") + File.separator + "Desktop";
                File desktopDir = new File(desktopPath);

                if (desktopDir.exists() && desktopDir.canWrite()) {
                    String backupFileName = desktopPath + File.separator + "game_result_backup_" +
                            (roomCode != null ? roomCode + "_" : "") + System.currentTimeMillis() + ".txt";

                    System.out.println("Thu ghi file du phong vao Desktop: " + backupFileName);

                    FileWriter backupWriter = new FileWriter(backupFileName);
                    backupWriter.write("=== KET QUA GAME (BACKUP) ===\n");
                    if (roomCode != null) {
                        backupWriter.write("Room Code: " + roomCode + "\n");
                    }
                    if (gameDuration != null) {
                        backupWriter.write("Thoi gian choi: " + gameDuration + "\n");
                    }
                    backupWriter.write(player1Name + ": " + player1Score + " diem\n");
                    backupWriter.write(player2Name + ": " + player2Score + " diem\n");
                    backupWriter.flush();
                    backupWriter.close();

                    System.out.println("File du phong da duoc tao: " + backupFileName);
                } else {
                    System.err.println("Khong the ghi file du phong vao Desktop");
                }
            } catch (Exception backupEx) {
                System.err.println("Loi tao file du phong: " + backupEx.getMessage());
            }
        } catch (Exception e) {
            System.err.println("LOI KHONG XAC DINH:");
            e.printStackTrace();
        }

        System.out.println("=== KET THUC XUAT FILE ===");
    }

    // ✅ THÊM: Method overload với gameDuration
    public static void exportGameResult(String roomCode, String player1Name, int player1Score,
                                        String player2Name, int player2Score) {
        exportGameResult(roomCode, player1Name, player1Score, player2Name, player2Score, null);
    }

    // ✅ THÊM: Method overload để backward compatibility
    public static void exportGameResult(String player1Name, int player1Score,
                                        String player2Name, int player2Score) {
        exportGameResult(null, player1Name, player1Score, player2Name, player2Score, null);
    }
}
