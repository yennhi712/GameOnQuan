package org.example.demo1;

import javafx.scene.media.AudioClip;
import javax.sound.sampled.*;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class SoundManager {
    private static SoundManager instance;
    private AudioClip pieceDropSound;
    private AudioClip piecePickupSound;
    private AudioClip winSound;
    private boolean soundEnabled = true;

    // ✅ THÊM: Thread pool để phát âm thanh song song
    private ExecutorService soundExecutor;

    private SoundManager() {
        soundExecutor = Executors.newCachedThreadPool();
        initializeSounds();
    }

    public static SoundManager getInstance() {
        if (instance == null) {
            instance = new SoundManager();
        }
        return instance;
    }

    private void initializeSounds() {
        try {
            // Tạo âm thanh "tạch" cho việc thả quân - NGẮN HỚN
            createPieceDropSound();

            // Tạo âm thanh nhẹ hơn cho việc nhặt quân
            createPiecePickupSound();

            // Tạo âm thanh thắng
            createWinSound();

            System.out.println("✅ Đã khởi tạo tất cả âm thanh thành công!");

        } catch (Exception e) {
            System.err.println("❌ Lỗi khởi tạo âm thanh: " + e.getMessage());
            soundEnabled = false;
        }
    }

    private void createPieceDropSound() throws Exception {
        // ✅ SỬA: Âm thanh CỰC NGẮN để không bị chồng lấn
        byte[] soundData = generateClickSound(0.05, 1000, 0.4); // 0.05 giây, 1000Hz, âm lượng 40%
        saveAndLoadSound(soundData, "piece_drop.wav");

        Path soundPath = Paths.get("sounds/piece_drop.wav");
        if (Files.exists(soundPath)) {
            pieceDropSound = new AudioClip(soundPath.toUri().toString());
            pieceDropSound.setVolume(0.5); // Âm lượng 50%
        }
    }

    private void createPiecePickupSound() throws Exception {
        // Tạo âm thanh nhẹ hơn cho việc nhặt quân
        byte[] soundData = generateClickSound(0.08, 600, 0.3); // 0.08 giây, 600Hz, âm lượng 30%
        saveAndLoadSound(soundData, "piece_pickup.wav");

        Path soundPath = Paths.get("sounds/piece_pickup.wav");
        if (Files.exists(soundPath)) {
            piecePickupSound = new AudioClip(soundPath.toUri().toString());
            piecePickupSound.setVolume(0.4); // Âm lượng 40%
        }
    }

    private void createWinSound() throws Exception {
        // Tạo âm thanh thắng (cao hơn và dài hơn)
        byte[] soundData = generateWinSound();
        saveAndLoadSound(soundData, "win_sound.wav");

        Path soundPath = Paths.get("sounds/win_sound.wav");
        if (Files.exists(soundPath)) {
            winSound = new AudioClip(soundPath.toUri().toString());
            winSound.setVolume(0.6); // Âm lượng 60%
        }
    }

    private byte[] generateClickSound(double duration, double frequency, double amplitude) {
        int sampleRate = 44100;
        int numSamples = (int) (duration * sampleRate);
        byte[] soundData = new byte[numSamples * 2]; // 16-bit audio

        for (int i = 0; i < numSamples; i++) {
            // ✅ SỬA: Tạo âm "tạch" sắc nét hơn
            double time = (double) i / sampleRate;
            double envelope = Math.exp(-time * 15); // Giảm CỰC NHANH để tạo âm "tạch" ngắn

            // Tạo âm thanh phức hợp giống tiếng đá
            double sample = 0;
            sample += amplitude * envelope * Math.sin(2 * Math.PI * frequency * time);
            sample += amplitude * 0.3 * envelope * Math.sin(2 * Math.PI * frequency * 2 * time); // Harmonics
            sample += amplitude * 0.1 * envelope * Math.sin(2 * Math.PI * frequency * 3 * time); // Harmonics

            // Thêm một chút white noise để giống tiếng đá thật
            sample += amplitude * 0.15 * envelope * (Math.random() - 0.5);

            // Convert to 16-bit
            short sampleValue = (short) (sample * Short.MAX_VALUE);
            soundData[i * 2] = (byte) (sampleValue & 0xFF);
            soundData[i * 2 + 1] = (byte) ((sampleValue >> 8) & 0xFF);
        }

        return soundData;
    }

    private byte[] generateWinSound() {
        int sampleRate = 44100;
        double duration = 0.8; // 0.8 giây
        int numSamples = (int) (duration * sampleRate);
        byte[] soundData = new byte[numSamples * 2];

        for (int i = 0; i < numSamples; i++) {
            double time = (double) i / sampleRate;

            // Tạo giai điệu thắng với nhiều tần số
            double sample = 0;
            sample += 0.3 * Math.sin(2 * Math.PI * 523 * time); // C5
            sample += 0.2 * Math.sin(2 * Math.PI * 659 * time); // E5
            sample += 0.2 * Math.sin(2 * Math.PI * 784 * time); // G5

            // Envelope
            double envelope = Math.exp(-time * 2);
            sample *= envelope;

            short sampleValue = (short) (sample * Short.MAX_VALUE);
            soundData[i * 2] = (byte) (sampleValue & 0xFF);
            soundData[i * 2 + 1] = (byte) ((sampleValue >> 8) & 0xFF);
        }

        return soundData;
    }

    private void saveAndLoadSound(byte[] soundData, String filename) throws Exception {
        // Tạo thư mục sounds nếu chưa có
        Path soundsDir = Paths.get("sounds");
        if (!Files.exists(soundsDir)) {
            Files.createDirectories(soundsDir);
        }

        // Tạo AudioFormat
        AudioFormat format = new AudioFormat(44100, 16, 1, true, false);

        // Tạo AudioInputStream
        ByteArrayInputStream bais = new ByteArrayInputStream(soundData);
        AudioInputStream audioInputStream = new AudioInputStream(bais, format, soundData.length / 2);

        // Lưu file WAV
        File outputFile = new File(soundsDir.toFile(), filename);
        AudioSystem.write(audioInputStream, AudioFileFormat.Type.WAVE, outputFile);

        audioInputStream.close();
        bais.close();

        System.out.println("✅ Đã tạo file âm thanh: " + outputFile.getAbsolutePath());
    }

    // ✅ SỬA: Phương thức phát âm thanh với thread riêng để không bị block
    public void playPieceDropSound() {
        if (soundEnabled && pieceDropSound != null) {
            soundExecutor.submit(() -> {
                try {
                    // Tạo instance mới để có thể phát song song
                    AudioClip sound = new AudioClip(pieceDropSound.getSource());
                    sound.setVolume(pieceDropSound.getVolume());
                    sound.play();
                    System.out.println("🔊 TẠCH! (Thả quân)");
                } catch (Exception e) {
                    System.err.println("Lỗi phát âm thanh thả quân: " + e.getMessage());
                }
            });
        }
    }

    public void playPiecePickupSound() {
        if (soundEnabled && piecePickupSound != null) {
            soundExecutor.submit(() -> {
                try {
                    AudioClip sound = new AudioClip(piecePickupSound.getSource());
                    sound.setVolume(piecePickupSound.getVolume());
                    sound.play();
                    System.out.println("🔊 Nhặt quân");
                } catch (Exception e) {
                    System.err.println("Lỗi phát âm thanh nhặt quân: " + e.getMessage());
                }
            });
        }
    }

    public void playWinSound() {
        if (soundEnabled && winSound != null) {
            soundExecutor.submit(() -> {
                try {
                    AudioClip sound = new AudioClip(winSound.getSource());
                    sound.setVolume(winSound.getVolume());
                    sound.play();
                    System.out.println("🔊 Âm thanh thắng!");
                } catch (Exception e) {
                    System.err.println("Lỗi phát âm thanh thắng: " + e.getMessage());
                }
            });
        }
    }

    // Bật/tắt âm thanh
    public void setSoundEnabled(boolean enabled) {
        this.soundEnabled = enabled;
        System.out.println(enabled ? "🔊 Đã bật âm thanh" : "🔇 Đã tắt âm thanh");
    }

    public boolean isSoundEnabled() {
        return soundEnabled;
    }

    // Điều chỉnh âm lượng
    public void setVolume(double volume) {
        volume = Math.max(0.0, Math.min(1.0, volume)); // Giới hạn 0-1

        if (pieceDropSound != null) {
            pieceDropSound.setVolume(volume * 0.5);
        }
        if (piecePickupSound != null) {
            piecePickupSound.setVolume(volume * 0.4);
        }
        if (winSound != null) {
            winSound.setVolume(volume * 0.6);
        }

        System.out.println("🔊 Đã điều chỉnh âm lượng: " + (int)(volume * 100) + "%");
    }

    // ✅ THÊM: Cleanup method
    public void shutdown() {
        if (soundExecutor != null) {
            soundExecutor.shutdown();
        }
    }
}
