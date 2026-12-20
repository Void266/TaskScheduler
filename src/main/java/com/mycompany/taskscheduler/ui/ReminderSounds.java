package com.mycompany.taskscheduler.ui;

import java.io.ByteArrayInputStream;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;

final class ReminderSounds {
    private ReminderSounds() {}
    static AudioInputStream tone(ReminderPlanner.Kind kind) {
        double[] notes = switch (kind) {
            case UPCOMING -> new double[]{523.25, 659.25};
            case START -> new double[]{659.25, 783.99, 987.77};
            case END -> new double[]{659.25, 523.25};
        };
        int rate = 22050, length = (int)(rate * 0.16), gap = (int)(rate * 0.035);
        byte[] data = new byte[(length + gap) * notes.length * 2];
        int pos = 0;
        for (double note : notes) {
            for (int i = 0; i < length; i++) {
                double envelope = Math.min(1, Math.min(i / (rate * 0.012), (length - i) / (rate * 0.04)));
                short sample = (short)(6500 * envelope * Math.sin(2 * Math.PI * note * i / rate));
                data[pos++] = (byte)sample;
                data[pos++] = (byte)(sample >> 8);
            }
            pos += gap * 2;
        }
        return new AudioInputStream(new ByteArrayInputStream(data),
                new AudioFormat(rate, 16, 1, true, false), data.length / 2);
    }
}
