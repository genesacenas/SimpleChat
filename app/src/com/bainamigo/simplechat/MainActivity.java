package com.bainamigo.simplechat;

import android.app.Activity;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.*;

import java.util.ArrayList;

// BLOCK 4: CHAT UI (built in code, so there are no XML layout files)
// Input : taps and typed text
// Output: a list of chat lines on screen, calls to NetClient
public class MainActivity extends Activity {
    private EditText serverBox, meBox, contactBox, passBox, input;
    private Button startBtn;
    private final ArrayList<String> lines = new ArrayList<>();
    private ArrayAdapter<String> adapter;
    private volatile boolean polling = false;
    private NetClient net;
    private String myId, contactId;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(8), dp(8), dp(8), dp(8));

        serverBox = box("Relay  host:port", "192.168.1.10:5000");
        meBox = box("My ID (my queue)", "");
        contactBox = box("Contact ID (their queue)", "");
        passBox = box("Passphrase (empty = plain v1)", "");
        passBox.setInputType(129); // password, hidden while typing
        SharedPreferences prefs = getSharedPreferences("simplechat", MODE_PRIVATE);
        serverBox.setText(prefs.getString("relay", "192.168.1.10:5000"));
        meBox.setText(prefs.getString("me", ""));
        contactBox.setText(prefs.getString("contact", ""));
        passBox.setText(prefs.getString("pass", ""));
        Button idBtn = new Button(this);
        idBtn.setText("Generate my ID");
        idBtn.setOnClickListener(v -> {
            byte[] r = new byte[8];
            new java.security.SecureRandom().nextBytes(r);
            StringBuilder sb = new StringBuilder();
            for (byte x : r) sb.append(String.format("%02x", x));
            meBox.setText(sb.toString());
            addLine("* new ID generated - share it with your contact");
        });
        startBtn = new Button(this);
        startBtn.setText("Start");
        startBtn.setOnClickListener(v -> start());

        ListView list = new ListView(this);
        adapter = new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, lines);
        list.setAdapter(adapter);
        list.setTranscriptMode(ListView.TRANSCRIPT_MODE_ALWAYS_SCROLL);

        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        input = new EditText(this);
        input.setHint("Message");
        Button send = new Button(this);
        send.setText("Send");
        send.setOnClickListener(v -> send());
        row.addView(input, new LinearLayout.LayoutParams(0, -2, 1f));
        row.addView(send);

        root.addView(serverBox);
        root.addView(meBox);
        root.addView(contactBox);
        root.addView(passBox);
        root.addView(idBtn);
        root.addView(startBtn);
        root.addView(list, new LinearLayout.LayoutParams(-1, 0, 1f));
        root.addView(row);
        setContentView(root);
    }

    // Read the three boxes, create the NetClient, begin polling my queue.
    private void start() {
        try {
            String[] hp = serverBox.getText().toString().trim().split(":");
            net = new NetClient(hp[0], Integer.parseInt(hp[1]));
        } catch (Exception e) {
            addLine("! server must look like 192.168.1.10:5000");
            return;
        }
        myId = meBox.getText().toString().trim();
        contactId = contactBox.getText().toString().trim();
        if (myId.isEmpty() || contactId.isEmpty()) { addLine("! fill both IDs"); return; }

        getSharedPreferences("simplechat", MODE_PRIVATE).edit()
                .putString("relay", serverBox.getText().toString().trim())
                .putString("me", myId).putString("contact", contactId)
                .putString("pass", passphrase()).apply();
        startBtn.setEnabled(false);
        polling = true;
        addLine("* connected as " + myId + (passphrase().isEmpty() ? " (plain)" : " (encrypted)"));
        final NetClient client = net;
        final String mine = myId;
        new Thread(() -> {
            while (polling) {
                try {
                    for (Message m : client.fetch(mine)) addLine(m.sender + ": " + open(m.text));
                } catch (Exception e) { /* relay unreachable: try again next round */ }
                try { Thread.sleep(2000); } catch (InterruptedException e) { return; }
            }
        }).start();
    }

    private void send() {
        final String text = input.getText().toString().trim();
        if (text.isEmpty() || net == null) return;
        input.setText("");
        final String wire;
        try { wire = passphrase().isEmpty() ? text : Crypto.encrypt(text, passphrase()); }
        catch (Exception e) { addLine("! encrypt failed: " + e.getMessage()); return; }
        final Message m = new Message(myId, System.currentTimeMillis(), wire);
        final NetClient client = net;
        final String to = contactId;
        new Thread(() -> {
            try {
                if (client.send(to, m)) addLine("me: " + text);
                else addLine("! relay refused the message");
            } catch (Exception e) {
                addLine("! send failed: " + e.getMessage());
            }
        }).start();
    }

    private String passphrase() { return passBox.getText().toString(); }

    // Decrypt incoming wire text; plain v1 text passes through marked.
    private String open(String wire) {
        if (!Crypto.isEncrypted(wire)) return wire + "  [plain]";
        if (passphrase().isEmpty()) return "! encrypted, set the passphrase";
        try { return Crypto.decrypt(wire, passphrase()); }
        catch (Exception e) { return "! cannot decrypt (wrong passphrase?)"; }
    }

    // Only the UI thread may touch the list.
    private void addLine(final String s) {
        runOnUiThread(() -> { lines.add(s); adapter.notifyDataSetChanged(); });
    }

    private EditText box(String hint, String value) {
        EditText e = new EditText(this);
        e.setHint(hint);
        e.setText(value);
        e.setSingleLine(true);
        return e;
    }

    private int dp(int v) { return (int) (v * getResources().getDisplayMetrics().density); }

    @Override
    protected void onDestroy() { polling = false; super.onDestroy(); }
}
