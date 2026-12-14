// BLOCK 2: RELAY SERVER (plain Java, runs on a PC / Termux / VPS)
// Input : one text line per connection  ->  "SEND <queue> <message>"  or  "FETCH <queue>"
// Output: "OK"  or  the waiting messages followed by "END"
// The relay keeps messages only until they are fetched, then forgets them.
import java.io.*;
import java.net.*;
import java.util.*;
import java.util.concurrent.*;

public class RelayServer {
    // queue ID -> messages waiting to be picked up
    static final Map<String, Queue<String>> queues = new ConcurrentHashMap<>();

    public static void main(String[] args) throws Exception {
        int port = args.length > 0 ? Integer.parseInt(args[0]) : 5000;
        ServerSocket server = new ServerSocket(port);
        System.out.println("Relay listening on port " + port);
        while (true) {
            final Socket s = server.accept();
            new Thread(() -> handle(s)).start();   // one thread per connection
        }
    }

    static void handle(Socket s) {
        try (Socket sock = s;
             BufferedReader in = new BufferedReader(new InputStreamReader(sock.getInputStream(), "UTF-8"));
             PrintWriter out = new PrintWriter(new OutputStreamWriter(sock.getOutputStream(), "UTF-8"), true)) {
            sock.setSoTimeout(5000);
            String req = in.readLine();
            if (req == null) return;
            String[] p = req.split(" ", 3);

            if (p[0].equals("SEND") && p.length == 3) {
                queues.computeIfAbsent(p[1], k -> new ConcurrentLinkedQueue<>()).add(p[2]);
                out.println("OK");
                System.out.println("stored message for queue " + p[1]);
            } else if (p[0].equals("FETCH") && p.length >= 2) {
                Queue<String> q = queues.get(p[1]);
                String line;
                while (q != null && (line = q.poll()) != null) out.println(line);  // poll = read AND delete
                out.println("END");
            } else {
                out.println("ERR");
            }
        } catch (IOException e) {
            // client went away: ignore
        }
    }
}
