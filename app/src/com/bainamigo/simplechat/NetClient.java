package com.bainamigo.simplechat;

import java.io.*;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.ArrayList;
import java.util.List;

// BLOCK 3: NETWORK CLIENT
// send : (queue ID, Message)  -> true when the relay answers "OK"
// fetch: (queue ID)           -> list of Messages that were waiting
// Must be called from a background thread, never the UI thread.
public class NetClient {
    private final String host;
    private final int port;

    public NetClient(String host, int port) {
        this.host = host;
        this.port = port;
    }

    private Socket open() throws IOException {
        Socket s = new Socket();
        s.connect(new InetSocketAddress(host, port), 5000);
        s.setSoTimeout(5000);
        return s;
    }

    public boolean send(String queue, Message m) throws IOException {
        try (Socket s = open()) {
            PrintWriter out = new PrintWriter(new OutputStreamWriter(s.getOutputStream(), "UTF-8"), true);
            BufferedReader in = new BufferedReader(new InputStreamReader(s.getInputStream(), "UTF-8"));
            out.println("SEND " + queue + " " + m.toLine());
            return "OK".equals(in.readLine());
        }
    }

    public List<Message> fetch(String queue) throws IOException {
        List<Message> result = new ArrayList<>();
        try (Socket s = open()) {
            PrintWriter out = new PrintWriter(new OutputStreamWriter(s.getOutputStream(), "UTF-8"), true);
            BufferedReader in = new BufferedReader(new InputStreamReader(s.getInputStream(), "UTF-8"));
            out.println("FETCH " + queue);
            String line;
            while ((line = in.readLine()) != null && !line.equals("END")) {
                result.add(Message.fromLine(line));
            }
        }
        return result;
    }
}
