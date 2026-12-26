package com.gem.assistant.modes;

public class ModeProfile {
    public final String id;
    public final String name;
    public final int dndFilter;
    public final int ringerMode;
    public final int mediaVolumePercent;
    public final int ringVolumePercent;
    public final int brightnessPercent;
    public final boolean autoBrightness;
    public final String summary;

    public ModeProfile(String id, String name, int dndFilter, int ringerMode,
                       int mediaVolumePercent, int ringVolumePercent,
                       int brightnessPercent, boolean autoBrightness, String summary) {
        this.id = id;
        this.name = name;
        this.dndFilter = dndFilter;
        this.ringerMode = ringerMode;
        this.mediaVolumePercent = mediaVolumePercent;
        this.ringVolumePercent = ringVolumePercent;
        this.brightnessPercent = brightnessPercent;
        this.autoBrightness = autoBrightness;
        this.summary = summary;
    }
}
