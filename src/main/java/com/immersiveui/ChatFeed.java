package com.immersiveui;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.Iterator;
import java.util.List;
import net.runelite.api.ChatMessageType;
import net.runelite.api.events.ChatMessage;
import net.runelite.client.util.Text;

final class ChatFeed
{
    private enum Source { GAME, PUBLIC, CLAN, PRIVATE, REQUEST }

    private static final class Message
    {
        final Source source;
        final String text;
        final long received;
        List<String> lines;
        int width;
        FontMetrics metrics;

        Message(Source source, String text, long received)
        {
            this.source = source;
            this.text = text;
            this.received = received;
        }

        List<String> lines(FontMetrics font, int available)
        {
            if (metrics != font || available != width)
            {
                width = available;
                metrics = font;
                lines = wrap(font, text, width);
            }
            return lines;
        }
    }

    private final Deque<Message> queue = new ArrayDeque<>();
    private final ImmersiveUIConfig config;

    ChatFeed(ImmersiveUIConfig config)
    {
        this.config = config;
    }

    void clear()
    {
        queue.clear();
    }

    void add(ChatMessage event, long now)
    {
        Source source = source(event.getType());
        if (!config.fadeChat() || source == null || !accept(source)) return;
        String body = plain(event.getMessage());
        if (body.isEmpty()) return;
        String name = plain(event.getName());
        String prefix = event.getType() == ChatMessageType.PRIVATECHATOUT ? "To " :
            event.getType() == ChatMessageType.PRIVATECHAT || event.getType() == ChatMessageType.MODPRIVATECHAT ? "From " : "";
        // Requests already name the player, as in "Zezima wishes to trade with you."
        boolean named = name.isEmpty() || source == Source.REQUEST && body.startsWith(name);
        queue.addFirst(new Message(source, named ? body : prefix + name + ": " + body, now));
        while (queue.size() > config.lines() && !queue.isEmpty()) queue.removeLast();
    }

    private static String plain(String text)
    {
        return text == null ? "" : Text.unescapeJagex(text).replace('\u00a0', ' ').trim();
    }

    // Null leaves out dialogue and overhead text, which the game shows elsewhere.
    private static Source source(ChatMessageType type)
    {
        switch (type)
        {
            case GAMEMESSAGE: case SPAM: case ENGINE: case BROADCAST: case CONSOLE: case WELCOME:
            case ITEM_EXAMINE: case NPC_EXAMINE: case OBJECT_EXAMINE: case LEVELUPMESSAGE:
            case PLAYERRELATED: case TENSECTIMEOUT: case DIDYOUKNOW: case SNAPSHOTFEEDBACK:
                return Source.GAME;
            case PUBLICCHAT: case MODCHAT: case AUTOTYPER: case MODAUTOTYPER:
                return Source.PUBLIC;
            case FRIENDSCHAT: case CLAN_CHAT: case CLAN_GUEST_CHAT: case CLAN_GIM_CHAT:
            case CLAN_MESSAGE: case CLAN_GUEST_MESSAGE: case CLAN_GIM_MESSAGE:
            case FRIENDSCHATNOTIFICATION:
                return Source.CLAN;
            case PRIVATECHAT: case MODPRIVATECHAT: case PRIVATECHATOUT:
            case LOGINLOGOUTNOTIFICATION: case FRIENDNOTIFICATION: case IGNORENOTIFICATION:
                return Source.PRIVATE;
            case TRADEREQ: case TRADE: case TRADE_SENT:
            case CHALREQ_TRADE: case CHALREQ_FRIENDSCHAT: case CHALREQ_CLANCHAT:
            case CLAN_CREATION_INVITATION: case CLAN_GIM_FORM_GROUP: case CLAN_GIM_GROUP_WITH:
                return Source.REQUEST;
            default:
                return null;
        }
    }

    private boolean accept(Source source)
    {
        switch (source)
        {
            case GAME: return config.game();
            case CLAN: return config.friends();
            case PRIVATE: return config.privateChat();
            case REQUEST: return config.requests();
            default: return config.publicChat();
        }
    }

    private Color colour(Source source)
    {
        switch (source)
        {
            case GAME: return config.gameColor();
            case CLAN: return config.clanColor();
            case PRIVATE: return config.privateColor();
            case REQUEST: return config.requestColor();
            default: return config.feedColor();
        }
    }

    static float opacity(long elapsedNanos, int hold, int fade)
    {
        double remaining = hold + fade - elapsedNanos / 1e9;
        return (float) Math.max(0, Math.min(1, remaining / Math.max(1, fade)));
    }

    static List<String> wrap(FontMetrics font, String text, int width)
    {
        List<String> lines = new ArrayList<>();
        for (String paragraph : text.split("\\R"))
        {
            String rest = paragraph.trim();
            while (!rest.isEmpty())
            {
                int end = 0, space = -1, pixels = 0;
                while (end < rest.length())
                {
                    int cp = rest.codePointAt(end);
                    pixels += font.charWidth(cp);
                    if (pixels > width && end > 0) break;
                    if (cp == ' ') space = end;
                    end += Character.charCount(cp);
                }
                if (end < rest.length() && space > 0 && rest.charAt(end) != ' ') end = space;
                lines.add(rest.substring(0, end).trim());
                rest = rest.substring(end).trim();
            }
        }
        return lines;
    }

    static String tail(FontMetrics font, String input, int available)
    {
        if (font.stringWidth(input) <= available) return input;
        int start = input.length();
        int pixels = font.stringWidth("...");
        while (start > 0)
        {
            int cp = input.codePointBefore(start);
            pixels += font.charWidth(cp);
            if (pixels > available) break;
            start -= Character.charCount(cp);
        }
        return "..." + input.substring(start);
    }

    void render(Graphics2D g, long now, int cw, int ch, boolean visible, String draft)
    {
        int hold = config.duration(), fade = config.fadeTime();
        while (!queue.isEmpty() && opacity(now - queue.peekLast().received, hold, fade) == 0)
        {
            queue.removeLast();
        }
        if (!visible || (queue.isEmpty() && draft == null)) return;
        FontMetrics font = g.getFontMetrics();
        int width = Math.max(1, Math.min(config.feedWidth(), cw - 12));
        int x = HudMath.fit(config.feedX(), width + 10, cw);
        int h = font.getHeight() + 3;
        int y = Math.min(ch, Math.max(h, ch - config.feedY()));
        if (draft != null)
        {
            // Drafts are read directly from chat input. Never queue or fade them.
            int prefix = font.stringWidth("> ");
            String text = tail(font, draft, width - prefix);
            int baseline = y - h + font.getAscent() + 1;
            g.setComposite(AlphaComposite.SrcOver);
            g.setColor(config.backColor());
            g.fillRect(x, y - h, prefix + font.stringWidth(text) + 10, h - 1);
            if (Math.floorMod(now, 1_000_000_000L) < 500_000_000L)
            {
                g.setColor(Color.BLACK);
                g.drawString(">", x + 6, baseline + 1);
                g.setColor(Color.WHITE);
                g.drawString(">", x + 5, baseline);
            }
            g.setColor(Color.BLACK);
            g.drawString(text, x + prefix + 6, baseline + 1);
            g.setColor(config.feedColor());
            g.drawString(text, x + prefix + 5, baseline);
            y -= h;
        }
        int remaining = config.lines();
        Iterator<Message> messages = queue.iterator();
        while (messages.hasNext() && remaining > 0 && y >= h)
        {
            Message m = messages.next();
            List<String> lines = m.lines(font, width);
            Color colour = colour(m.source);
            g.setComposite(AlphaComposite.SrcOver.derive(opacity(now - m.received, hold, fade)));
            for (int i = lines.size() - 1; i >= 0 && remaining > 0 && y >= h; i--, remaining--)
            {
                String line = lines.get(i);
                y -= h;
                g.setColor(config.backColor());
                g.fillRect(x, y, font.stringWidth(line) + 10, h - 1);
                int baseline = y + font.getAscent() + 1;
                g.setColor(Color.BLACK);
                g.drawString(line, x + 6, baseline + 1);
                g.setColor(colour);
                g.drawString(line, x + 5, baseline);
            }
        }
    }
}
