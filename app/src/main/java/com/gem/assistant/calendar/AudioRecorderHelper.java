package com.gem.assistant.calendar;

import android.content.Context;
import android.media.MediaRecorder;
import android.os.Build;

import java.io.File;
import java.io.IOException;

public class AudioRecorderHelper {
    private MediaRecorder recorder;
    private File outputFile;

    public File startRecording(Context ctx) throws IOException {
        outputFile = new File(ctx.getCacheDir(), "voice_input.m4a");
        if (outputFile.exists()) {
            outputFile.delete();
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            recorder = new MediaRecorder(ctx);
        } else {
            recorder = new MediaRecorder();
        }
        recorder.setAudioSource(MediaRecorder.AudioSource.MIC);
        recorder.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4);
        recorder.setAudioEncoder(MediaRecorder.AudioEncoder.AAC);
        recorder.setAudioSamplingRate(16000);
        recorder.setAudioChannels(1);
        recorder.setAudioEncodingBitRate(32000);
        recorder.setOutputFile(outputFile.getAbsolutePath());
        recorder.prepare();
        recorder.start();
        return outputFile;
    }

    public File stopRecording() {
        if (recorder != null) {
            try {
                recorder.stop();
            } catch (RuntimeException ignored) {
            }
            recorder.release();
            recorder = null;
        }
        return outputFile;
    }

    public boolean isRecording() {
        return recorder != null;
    }
}
