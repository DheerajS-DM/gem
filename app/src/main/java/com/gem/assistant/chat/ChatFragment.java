package com.gem.assistant.chat;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.gem.assistant.R;
import com.gem.assistant.api.AgentApiClient;
import com.gem.assistant.db.AppDbHelper;
import com.gem.assistant.db.ChatMessage;

public class ChatFragment extends Fragment {
    private AppDbHelper dbHelper;
    private AgentApiClient apiClient;
    private ChatAdapter adapter;
    private RecyclerView rvChat;
    private EditText etInput;
    private Button btnSend;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_chat, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        dbHelper = new AppDbHelper(requireContext());
        apiClient = new AgentApiClient(requireContext());

        rvChat = view.findViewById(R.id.rv_chat);
        LinearLayoutManager lm = new LinearLayoutManager(requireContext());
        lm.setStackFromEnd(true);
        rvChat.setLayoutManager(lm);

        adapter = new ChatAdapter();
        adapter.setMessages(dbHelper.getRecentMessages(50));
        rvChat.setAdapter(adapter);

        etInput = view.findViewById(R.id.et_chat_input);
        btnSend = view.findViewById(R.id.btn_chat_send);
        Button btnClear = view.findViewById(R.id.btn_chat_clear);

        btnSend.setOnClickListener(v -> onSendClicked());
        btnClear.setOnClickListener(v -> {
            dbHelper.clearChatHistory();
            adapter.clear();
        });
    }

    private void onSendClicked() {
        String text = etInput.getText().toString().trim();
        if (text.isEmpty()) return;

        ChatMessage userMsg = new ChatMessage("user", text);
        dbHelper.insertChatMessage(userMsg);
        adapter.addMessage(userMsg);
        rvChat.scrollToPosition(adapter.getItemCount() - 1);
        etInput.setText("");
        btnSend.setEnabled(false);

        apiClient.sendChatPrompt(adapter.getMessages(), new AgentApiClient.ApiCallback() {
            @Override
            public void onSuccess(String responseText) {
                appendBotMessage(responseText);
                btnSend.setEnabled(true);
            }

            @Override
            public void onError(String errorMessage) {
                appendBotMessage("[ERROR] " + errorMessage);
                btnSend.setEnabled(true);
            }
        });
    }

    private void appendBotMessage(String text) {
        ChatMessage botMsg = new ChatMessage("model", text);
        dbHelper.insertChatMessage(botMsg);
        adapter.addMessage(botMsg);
        rvChat.scrollToPosition(adapter.getItemCount() - 1);
    }
}
