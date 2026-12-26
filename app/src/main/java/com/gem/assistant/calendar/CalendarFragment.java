package com.gem.assistant.calendar;

import android.Manifest;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.CalendarView;
import android.widget.EditText;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.gem.assistant.R;
import com.gem.assistant.api.AgentApiClient;
import com.gem.assistant.db.AppDbHelper;
import com.gem.assistant.db.CalendarEvent;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class CalendarFragment extends Fragment {
    private AppDbHelper dbHelper;
    private AgentApiClient apiClient;
    private EventAdapter adapter;
    private AudioRecorderHelper recorderHelper;

    private TextView tvHeader;
    private TextView tvStatus;
    private EditText etInput;
    private Button btnMic;
    private Button btnSend;

    private String selectedDateIso;

    private final ActivityResultLauncher<String> audioPermLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
                if (granted) {
                    toggleRecording();
                } else {
                    showStatus("MIC PERMISSION DENIED");
                }
            });

    private final ActivityResultLauncher<Void> cameraLauncher =
            registerForActivityResult(new ActivityResultContracts.TakePicturePreview(), bitmap -> {
                if (bitmap != null) {
                    File cacheFile = saveBitmapToCache(bitmap);
                    if (cacheFile != null) {
                        submitToAgent(etInput.getText().toString(), cacheFile, "image/jpeg");
                    }
                }
            });

    private final ActivityResultLauncher<String> cameraPermLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
                if (granted) {
                    cameraLauncher.launch(null);
                } else {
                    showStatus("CAMERA PERMISSION DENIED");
                }
            });

    private final ActivityResultLauncher<String> mediaPickerLauncher =
            registerForActivityResult(new ActivityResultContracts.GetContent(), uri -> {
                if (uri != null) {
                    File cacheFile = copyUriToCacheFile(uri);
                    if (cacheFile != null) {
                        String mime = requireContext().getContentResolver().getType(uri);
                        submitToAgent(etInput.getText().toString(), cacheFile, mime);
                    }
                }
            });

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_calendar, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        dbHelper = new AppDbHelper(requireContext());
        apiClient = new AgentApiClient(requireContext());
        recorderHelper = new AudioRecorderHelper();

        selectedDateIso = new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date());

        CalendarView calendarView = view.findViewById(R.id.calendar_view);
        tvHeader = view.findViewById(R.id.tv_events_header);
        tvStatus = view.findViewById(R.id.tv_calendar_status);
        etInput = view.findViewById(R.id.et_calendar_input);
        btnMic = view.findViewById(R.id.btn_mic);
        btnSend = view.findViewById(R.id.btn_calendar_send);
        Button btnClip = view.findViewById(R.id.btn_clip);
        Button btnCam = view.findViewById(R.id.btn_cam);

        btnCam.setOnClickListener(v -> {
            if (ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.CAMERA)
                    == PackageManager.PERMISSION_GRANTED) {
                cameraLauncher.launch(null);
            } else {
                cameraPermLauncher.launch(Manifest.permission.CAMERA);
            }
        });

        RecyclerView rvEvents = view.findViewById(R.id.rv_events);
        rvEvents.setLayoutManager(new LinearLayoutManager(requireContext()));
        adapter = new EventAdapter(event -> {
            dbHelper.deleteEvent(event.id);
            loadEventsForDate(selectedDateIso);
        });
        rvEvents.setAdapter(adapter);

        calendarView.setOnDateChangeListener((cv, year, month, dayOfMonth) -> {
            selectedDateIso = String.format(Locale.US, "%04d-%02d-%02d", year, month + 1, dayOfMonth);
            loadEventsForDate(selectedDateIso);
        });

        btnSend.setOnClickListener(v -> {
            String text = etInput.getText().toString().trim();
            if (!text.isEmpty()) {
                submitToAgent(text, null, null);
            }
        });

        btnMic.setOnClickListener(v -> {
            if (ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.RECORD_AUDIO)
                    == PackageManager.PERMISSION_GRANTED) {
                toggleRecording();
            } else {
                audioPermLauncher.launch(Manifest.permission.RECORD_AUDIO);
            }
        });

        btnClip.setOnClickListener(v -> mediaPickerLauncher.launch("*/*"));

        loadEventsForDate(selectedDateIso);
    }

    private void toggleRecording() {
        if (recorderHelper.isRecording()) {
            File file = recorderHelper.stopRecording();
            btnMic.setBackgroundResource(R.drawable.bg_eink_box);
            btnMic.setTextColor(ContextCompat.getColor(requireContext(), R.color.ink_primary));
            if (file != null && file.exists()) {
                submitToAgent(etInput.getText().toString(), file, "audio/mp4");
            }
        } else {
            try {
                recorderHelper.startRecording(requireContext());
                btnMic.setBackgroundResource(R.drawable.bg_eink_box_active);
                btnMic.setTextColor(ContextCompat.getColor(requireContext(), R.color.bg_primary));
                showStatus("RECORDING... TAP MIC TO STOP");
            } catch (Exception e) {
                showStatus("REC ERROR: " + e.getMessage());
            }
        }
    }

    private void submitToAgent(String text, @Nullable File mediaFile, @Nullable String mimeType) {
        btnSend.setEnabled(false);
        showStatus("PROCESSING...");
        apiClient.parseCalendarInput(text, mediaFile, mimeType, selectedDateIso, new AgentApiClient.ApiCallback() {
            @Override
            public void onSuccess(String responseText) {
                btnSend.setEnabled(true);
                etInput.setText("");
                cleanupTempMedia(mediaFile);
                handleAgentJsonResponse(responseText);
            }

            @Override
            public void onError(String errorMessage) {
                btnSend.setEnabled(true);
                cleanupTempMedia(mediaFile);
                showStatus("ERROR: " + errorMessage);
            }
        });
    }

    private void handleAgentJsonResponse(String jsonStr) {
        try {
            String cleaned = jsonStr.trim();
            if (cleaned.startsWith("```")) {
                cleaned = cleaned.replaceAll("^```[a-zA-Z]*\\s*", "").replaceAll("\\s*```$", "").trim();
            }
            if (cleaned.startsWith("[")) {
                JSONArray arr = new JSONArray(cleaned);
                StringBuilder replies = new StringBuilder();
                for (int i = 0; i < arr.length(); i++) {
                    JSONObject obj = arr.optJSONObject(i);
                    if (obj != null) {
                        String r = applyEventJson(obj);
                        if (!r.isEmpty()) {
                            if (replies.length() > 0) replies.append(" | ");
                            replies.append(r);
                        }
                    }
                }
                showStatus(replies.length() > 0 ? replies.toString() : "Done.");
            } else {
                JSONObject obj = new JSONObject(cleaned);
                String reply = applyEventJson(obj);
                showStatus(reply.isEmpty() ? "Done." : reply);
            }
        } catch (Exception e) {
            showStatus("INVALID JSON: " + e.getMessage());
        }
    }

    private String applyEventJson(JSONObject obj) {
        String action = obj.optString("action", "none");
        String title = obj.optString("title", "");
        String date = obj.optString("date", selectedDateIso);
        String start = obj.optString("start_time", "");
        String end = obj.optString("end_time", "");
        String notes = obj.optString("notes", "");
        String reply = obj.optString("reply", "Done.");

        if ("add".equals(action) && !title.isEmpty()) {
            dbHelper.insertEvent(new CalendarEvent(title, date, start, end, notes));
            selectedDateIso = date;
            loadEventsForDate(selectedDateIso);
        } else if ("update".equals(action) && !title.isEmpty()) {
            dbHelper.updateEventByTitleAndDate(new CalendarEvent(title, date, start, end, notes));
            selectedDateIso = date;
            loadEventsForDate(selectedDateIso);
        } else if ("delete".equals(action) && !title.isEmpty()) {
            dbHelper.deleteEventByTitleAndDate(title, date);
            loadEventsForDate(selectedDateIso);
        }
        return reply;
    }

    private void loadEventsForDate(String dateIso) {
        tvHeader.setText("EVENTS — " + dateIso);
        adapter.setEvents(dbHelper.getEventsByDate(dateIso));
    }

    private void showStatus(String msg) {
        tvStatus.setText(msg);
        tvStatus.setVisibility(View.VISIBLE);
    }

    @Nullable
    private File copyUriToCacheFile(Uri uri) {
        try (InputStream in = requireContext().getContentResolver().openInputStream(uri)) {
            if (in == null) return null;
            File outFile = new File(requireContext().getCacheDir(), "media_upload.tmp");
            try (FileOutputStream out = new FileOutputStream(outFile)) {
                byte[] buf = new byte[8192];
                int len;
                while ((len = in.read(buf)) != -1) {
                    out.write(buf, 0, len);
                }
            }
            return outFile;
        } catch (Exception e) {
            showStatus("FILE READ ERROR: " + e.getMessage());
            return null;
        }
    }

    private void cleanupTempMedia(@Nullable File file) {
        if (file != null && file.exists()) {
            file.delete();
        }
    }

    @Nullable
    private File saveBitmapToCache(Bitmap bitmap) {
        File outFile = new File(requireContext().getCacheDir(), "camera_capture.jpg");
        try (FileOutputStream out = new FileOutputStream(outFile)) {
            bitmap.compress(Bitmap.CompressFormat.JPEG, 85, out);
            return outFile;
        } catch (Exception e) {
            showStatus("CAMERA SAVE ERROR: " + e.getMessage());
            return null;
        }
    }
}
