package org.example.demo1;

import java.sql.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

public class DatabaseManager {
    private static final String DB_URL = "jdbc:sqlite:game_results.db";
    private static DatabaseManager instance;

    private DatabaseManager() {
        initializeDatabase();
    }

    public static DatabaseManager getInstance() {
        if (instance == null) {
            instance = new DatabaseManager();
        }
        return instance;
    }

    private void initializeDatabase() {
        try (Connection conn = DriverManager.getConnection(DB_URL)) {
            if (conn != null) {
                System.out.println("✅ Đã kết nối SQLite database: " + DB_URL);
                createTables(conn);
            }
        } catch (SQLException e) {
            System.err.println("❌ Lỗi kết nối database: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private void createTables(Connection conn) throws SQLException {
        String createGameResultsTable = """
            CREATE TABLE IF NOT EXISTS game_results (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                room_code TEXT,
                player1_name TEXT NOT NULL,
                player1_score INTEGER NOT NULL,
                player2_name TEXT NOT NULL,
                player2_score INTEGER NOT NULL,
                winner TEXT NOT NULL,
                game_duration TEXT,
                created_at TEXT NOT NULL,
                game_mode TEXT DEFAULT 'NETWORK'
            )
        """;

        String createGameSessionsTable = """
            CREATE TABLE IF NOT EXISTS game_sessions (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                session_id TEXT UNIQUE NOT NULL,
                host_player TEXT NOT NULL,
                client_player TEXT,
                port_number INTEGER,
                status TEXT DEFAULT 'WAITING',
                created_at TEXT NOT NULL,
                ended_at TEXT
            )
        """;

        String createPlayerStatsTable = """
            CREATE TABLE IF NOT EXISTS player_stats (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                player_name TEXT UNIQUE NOT NULL,
                total_games INTEGER DEFAULT 0,
                wins INTEGER DEFAULT 0,
                losses INTEGER DEFAULT 0,
                draws INTEGER DEFAULT 0,
                total_score INTEGER DEFAULT 0,
                avg_score REAL DEFAULT 0.0,
                win_rate REAL DEFAULT 0.0,
                last_played TEXT,
                created_at TEXT NOT NULL
            )
        """;

        try (Statement stmt = conn.createStatement()) {
            stmt.execute(createGameResultsTable);
            stmt.execute(createGameSessionsTable);
            stmt.execute(createPlayerStatsTable);
            System.out.println("✅ Đã tạo/kiểm tra tables thành công");
        }
    }

    // Lưu kết quả game và cập nhật stats
    public boolean saveGameResult(String roomCode, String player1Name, int player1Score,
                                  String player2Name, int player2Score, String gameDuration) {
        String sql = """
            INSERT INTO game_results (room_code, player1_name, player1_score, 
                                    player2_name, player2_score, winner, game_duration, created_at)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?)
        """;

        try (Connection conn = DriverManager.getConnection(DB_URL);
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            // Xác định người thắng
            String winner;
            if (player1Score > player2Score) {
                winner = player1Name + " (Thắng)";
            } else if (player2Score > player1Score) {
                winner = player2Name + " (Thắng)";
            } else {
                winner = "Hòa";
            }

            pstmt.setString(1, roomCode);
            pstmt.setString(2, player1Name);
            pstmt.setInt(3, player1Score);
            pstmt.setString(4, player2Name);
            pstmt.setInt(5, player2Score);
            pstmt.setString(6, winner);
            pstmt.setString(7, gameDuration);
            pstmt.setString(8, LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));

            int result = pstmt.executeUpdate();

            if (result > 0) {
                System.out.println("✅ Đã lưu kết quả game vào database");

                // Cập nhật player stats
                updatePlayerStats(player1Name, player1Score, player2Score);
                updatePlayerStats(player2Name, player2Score, player1Score);

                return true;
            }

        } catch (SQLException e) {
            System.err.println("❌ Lỗi lưu kết quả game: " + e.getMessage());
            e.printStackTrace();
        }

        return false;
    }

    // Cập nhật thống kê player
    private void updatePlayerStats(String playerName, int playerScore, int opponentScore) {
        try (Connection conn = DriverManager.getConnection(DB_URL)) {

            // Kiểm tra player đã tồn tại chưa
            String checkSql = "SELECT * FROM player_stats WHERE player_name = ?";
            try (PreparedStatement checkStmt = conn.prepareStatement(checkSql)) {
                checkStmt.setString(1, playerName);
                ResultSet rs = checkStmt.executeQuery();

                if (rs.next()) {
                    // Cập nhật stats hiện có
                    updateExistingPlayerStats(conn, playerName, playerScore, opponentScore, rs);
                } else {
                    // Tạo stats mới
                    createNewPlayerStats(conn, playerName, playerScore, opponentScore);
                }
            }

        } catch (SQLException e) {
            System.err.println("❌ Lỗi cập nhật player stats: " + e.getMessage());
        }
    }

    private void updateExistingPlayerStats(Connection conn, String playerName, int playerScore,
                                           int opponentScore, ResultSet currentStats) throws SQLException {
        int totalGames = currentStats.getInt("total_games") + 1;
        int wins = currentStats.getInt("wins");
        int losses = currentStats.getInt("losses");
        int draws = currentStats.getInt("draws");
        int totalScore = currentStats.getInt("total_score") + playerScore;

        // Xác định kết quả
        if (playerScore > opponentScore) {
            wins++;
        } else if (playerScore < opponentScore) {
            losses++;
        } else {
            draws++;
        }

        double avgScore = (double) totalScore / totalGames;
        double winRate = (double) wins / totalGames * 100;

        String updateSql = """
            UPDATE player_stats 
            SET total_games = ?, wins = ?, losses = ?, draws = ?, 
                total_score = ?, avg_score = ?, win_rate = ?, last_played = ?
            WHERE player_name = ?
        """;

        try (PreparedStatement updateStmt = conn.prepareStatement(updateSql)) {
            updateStmt.setInt(1, totalGames);
            updateStmt.setInt(2, wins);
            updateStmt.setInt(3, losses);
            updateStmt.setInt(4, draws);
            updateStmt.setInt(5, totalScore);
            updateStmt.setDouble(6, avgScore);
            updateStmt.setDouble(7, winRate);
            updateStmt.setString(8, LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));
            updateStmt.setString(9, playerName);

            updateStmt.executeUpdate();
        }
    }

    private void createNewPlayerStats(Connection conn, String playerName, int playerScore, int opponentScore) throws SQLException {
        int wins = 0, losses = 0, draws = 0;

        if (playerScore > opponentScore) {
            wins = 1;
        } else if (playerScore < opponentScore) {
            losses = 1;
        } else {
            draws = 1;
        }

        double winRate = wins * 100.0;
        String currentTime = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));

        String insertSql = """
            INSERT INTO player_stats (player_name, total_games, wins, losses, draws, 
                                    total_score, avg_score, win_rate, last_played, created_at)
            VALUES (?, 1, ?, ?, ?, ?, ?, ?, ?, ?)
        """;

        try (PreparedStatement insertStmt = conn.prepareStatement(insertSql)) {
            insertStmt.setString(1, playerName);
            insertStmt.setInt(2, wins);
            insertStmt.setInt(3, losses);
            insertStmt.setInt(4, draws);
            insertStmt.setInt(5, playerScore);
            insertStmt.setDouble(6, playerScore);
            insertStmt.setDouble(7, winRate);
            insertStmt.setString(8, currentTime);
            insertStmt.setString(9, currentTime);

            insertStmt.executeUpdate();
        }
    }

    // Tạo session game mới
    public boolean createGameSession(String sessionId, String hostPlayer, int port) {
        String sql = """
            INSERT INTO game_sessions (session_id, host_player, port_number, created_at)
            VALUES (?, ?, ?, ?)
        """;

        try (Connection conn = DriverManager.getConnection(DB_URL);
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setString(1, sessionId);
            pstmt.setString(2, hostPlayer);
            pstmt.setInt(3, port);
            pstmt.setString(4, LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));

            int result = pstmt.executeUpdate();
            if (result > 0) {
                System.out.println("✅ Đã tạo game session: " + sessionId);
                return true;
            }

        } catch (SQLException e) {
            System.err.println("❌ Lỗi tạo game session: " + e.getMessage());
        }

        return false;
    }

    // Cập nhật client join session
    public boolean updateGameSession(String sessionId, String clientPlayer) {
        String sql = "UPDATE game_sessions SET client_player = ?, status = 'PLAYING' WHERE session_id = ?";

        try (Connection conn = DriverManager.getConnection(DB_URL);
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setString(1, clientPlayer);
            pstmt.setString(2, sessionId);

            int result = pstmt.executeUpdate();
            if (result > 0) {
                System.out.println("✅ Đã cập nhật session với client: " + clientPlayer);
                return true;
            }

        } catch (SQLException e) {
            System.err.println("❌ Lỗi cập nhật game session: " + e.getMessage());
        }

        return false;
    }

    // Kết thúc session
    public boolean endGameSession(String sessionId) {
        String sql = "UPDATE game_sessions SET status = 'ENDED', ended_at = ? WHERE session_id = ?";

        try (Connection conn = DriverManager.getConnection(DB_URL);
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setString(1, LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));
            pstmt.setString(2, sessionId);

            int result = pstmt.executeUpdate();
            if (result > 0) {
                System.out.println("✅ Đã kết thúc session: " + sessionId);
                return true;
            }

        } catch (SQLException e) {
            System.err.println("❌ Lỗi kết thúc game session: " + e.getMessage());
        }

        return false;
    }

    // Lấy lịch sử game
    public void printGameHistory() {
        String sql = "SELECT * FROM game_results ORDER BY created_at DESC LIMIT 10";

        try (Connection conn = DriverManager.getConnection(DB_URL);
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {

            System.out.println("\n📊 === LỊCH SỬ 10 GAME GẦN NHẤT ===");
            System.out.println("ID | Mã phòng | Player 1 | Điểm | Player 2 | Điểm | Người thắng | Thời gian");
            System.out.println("---|----------|----------|------|----------|------|------------|----------");

            while (rs.next()) {
                System.out.printf("%d | %s | %s | %d | %s | %d | %s | %s%n",
                        rs.getInt("id"),
                        rs.getString("room_code"),
                        rs.getString("player1_name"),
                        rs.getInt("player1_score"),
                        rs.getString("player2_name"),
                        rs.getInt("player2_score"),
                        rs.getString("winner"),
                        rs.getString("created_at")
                );
            }

        } catch (SQLException e) {
            System.err.println("❌ Lỗi lấy lịch sử game: " + e.getMessage());
        }
    }

    // Thống kê players
    public void printPlayerStats() {
        String sql = """
            SELECT player_name, total_games, wins, losses, draws, 
                   ROUND(avg_score, 2) as avg_score, ROUND(win_rate, 2) as win_rate, last_played
            FROM player_stats 
            ORDER BY win_rate DESC, total_games DESC
            LIMIT 10
        """;

        try (Connection conn = DriverManager.getConnection(DB_URL);
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {

            System.out.println("\n🏆 === TOP 10 PLAYERS ===");
            System.out.println("Player | Games | W | L | D | Avg Score | Win Rate | Last Played");
            System.out.println("-------|-------|---|---|---|-----------|----------|------------");

            while (rs.next()) {
                System.out.printf("%s | %d | %d | %d | %d | %.1f | %.1f%% | %s%n",
                        rs.getString("player_name"),
                        rs.getInt("total_games"),
                        rs.getInt("wins"),
                        rs.getInt("losses"),
                        rs.getInt("draws"),
                        rs.getDouble("avg_score"),
                        rs.getDouble("win_rate"),
                        rs.getString("last_played")
                );
            }

        } catch (SQLException e) {
            System.err.println("❌ Lỗi lấy thống kê players: " + e.getMessage());
        }
    }

    // Lấy thống kê tổng quan
    public void printOverallStats() {
        try (Connection conn = DriverManager.getConnection(DB_URL)) {

            // Tổng số game
            String countSql = "SELECT COUNT(*) as total FROM game_results";
            try (Statement stmt = conn.createStatement();
                 ResultSet rs = stmt.executeQuery(countSql)) {
                if (rs.next()) {
                    System.out.println("\n📈 === THỐNG KÊ TỔNG QUAN ===");
                    System.out.println("📊 Tổng số game đã chơi: " + rs.getInt("total"));
                }
            }

            // Tổng số players
            String playerCountSql = "SELECT COUNT(*) as total FROM player_stats";
            try (Statement stmt = conn.createStatement();
                 ResultSet rs = stmt.executeQuery(playerCountSql)) {
                if (rs.next()) {
                    System.out.println("👥 Tổng số players: " + rs.getInt("total"));
                }
            }

            // Game sessions
            String sessionsSql = "SELECT status, COUNT(*) as count FROM game_sessions GROUP BY status";
            try (Statement stmt = conn.createStatement();
                 ResultSet rs = stmt.executeQuery(sessionsSql)) {
                System.out.println("🎮 Game Sessions:");
                while (rs.next()) {
                    System.out.println("   " + rs.getString("status") + ": " + rs.getInt("count"));
                }
            }

        } catch (SQLException e) {
            System.err.println("❌ Lỗi lấy thống kê tổng quan: " + e.getMessage());
        }
    }
}