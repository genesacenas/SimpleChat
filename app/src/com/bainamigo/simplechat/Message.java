package com.bainamigo.simplechat;

import java.net.URLDecoder;
import java.net.URLEncoder;

// BLOCK 1: MESSAGE MODEL
// Input : sender, time, text
// Output: one safe line of text ("toLine") and back again ("fromLine")
public class Message {
    public final String sender;
    public final long time;
    public final String text;

    public Message(String sender, long time, String text) {
        this.sender = sender;
        this.time = time;
        this.text = text;
    }

    // Fields are URL-encoded so spaces and newlines in the text can't break the line format.
    public String toLine() {
        return enc(sender) + " " + time + " " + enc(text);
    }

    public static Message fromLine(String line) {
        String[] p = line.split(" ", 3);
        return new Message(dec(p[0]), Long.parseLong(p[1]), dec(p[2]));
    }

    private static String enc(String s) {
        try { return URLEncoder.encode(s, "UTF-8"); }
        catch (Exception e) { throw new RuntimeException(e); }
    }

    private static String dec(String s) {
        try { return URLDecoder.decode(s, "UTF-8"); }
        catch (Exception e) { throw new RuntimeException(e); }
    }
}
