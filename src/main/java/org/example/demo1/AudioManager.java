package org.example.demo1;

import javafx.scene.media.Media;
import javafx.scene.media.MediaPlayer;
import java.net.URL;

public class AudioManager {
    private MediaPlayer backgroundMusicPlayer;
    private boolean isMuted = false;
    private double currentVolume = 0.5;

    public AudioManager() {
        // Constructor
    }

    // Phát nhạc nền
    public void playBackgroundMusic(String musicFile) {
        try {
            // Dừng nhạc cũ nếu có
            if (backgroundMusicPlayer != null) {
                backgroundMusicPlayer.stop();
                backgroundMusicPlayer.dispose();
            }

            // Lấy đường dẫn file từ resources
            URL resource = getClass().getResource("/org/example/demo1/audio/" + musicFile);
            if (resource == null) {
                System.err.println("Không tìm thấy file nhạc: " + musicFile);
                return;
            }

            Media media = new Media(resource.toString());
            backgroundMusicPlayer = new MediaPlayer(media);

            // Lặp lại nhạc nền
            backgroundMusicPlayer.setCycleCount(MediaPlayer.INDEFINITE);

            // Đặt âm lượng
            backgroundMusicPlayer.setVolume(isMuted ? 0.0 : currentVolume);

            // Bắt đầu phát
            backgroundMusicPlayer.play();

            System.out.println("Đang phát nhạc nền: " + musicFile);

        } catch (Exception e) {
            System.err.println("Lỗi khi phát nhạc nền: " + e.getMessage());
            e.printStackTrace();
        }
    }

    // Dừng nhạc nền
    public void stopBackgroundMusic() {
        if (backgroundMusicPlayer != null) {
            backgroundMusicPlayer.stop();
            System.out.println("Đã dừng nhạc nền");
        }
    }

    // Toggle mute/unmute
    public void toggleMute() {
        isMuted = !isMuted;
        if (backgroundMusicPlayer != null) {
            backgroundMusicPlayer.setVolume(isMuted ? 0.0 : currentVolume);
        }
        System.out.println(isMuted ? "Đã tắt âm" : "Đã bật âm");
    }

    // Kiểm tra trạng thái mute
    public boolean isMuted() {
        return isMuted;
    }

    // Đặt âm lượng
    public void setVolume(double volume) {
        currentVolume = Math.max(0.0, Math.min(1.0, volume));
        if (backgroundMusicPlayer != null && !isMuted) {
            backgroundMusicPlayer.setVolume(currentVolume);
        }
    }

    // Dọn dẹp resources
    public void dispose() {
        if (backgroundMusicPlayer != null) {
            backgroundMusicPlayer.dispose();
        }
    }
}
