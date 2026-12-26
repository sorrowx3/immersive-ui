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
import java.util.function.UnaryOperator;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.runelite.api.ChatMessageType;
import net.runelite.api.events.ChatMessage;
import net.runelite.client.util.Text;

final class ChatFeed
{
    private enum Source { GAME, PUBLIC, CLAN, PRIVATE, REQUEST }

    private static final Pattern TAG = Pattern.compile("<[^<>]*>");
    private static final Pattern COLOUR = Pattern.compile("<col=([0-9a-fA-F]{1,6})>");

    private static final class Message
    {
        final StringBuilder text = new StringBuilder();
        // Each run of one colour, by the position where it ends.
        final List<Integer> ends = new ArrayList<>();
        final List<Color> colours = new ArrayList<>();
        final long received;
        List<String> lines;
        int width;
        FontMetrics metrics;

        Message(long received)
        {
            this.received = received;
        }

        void append(String part, Color colour)
        {
            if (part.isEmpty()) return;
            text.append(part);
            int last = colours.size() - 1;
            if (last >= 0 && colours.get(last).equals(colour))
            {
                ends.set(last, text.length());
                return;
            }
            ends.add(text.length());
            colours.add(colour);
        }

        // Game colours last until the closing tag. Drop other markup.
        void appendMarkup(String raw, Color base, boolean keepColours)
        {
            Color colour = base;
            int start = 0;
            Matcher tag = TAG.matcher(raw);
            while (tag.find())
            {
                append(raw.substring(start, tag.start()), colour);
                start = tag.end();
                Matcher col = COLOUR.matcher(tag.group());
                if (col.matches())
                {
                    if (keepColours) colour = new Color(Integer.parseInt(col.group(1), 16));
                }
                else if (tag.group().equals("</col>")) colour = base;
                else append(Text.unescapeJagex(tag.group()), colour);
            }
            append(raw.substring(start), colour);
        }

        List<String> lines(FontMetrics font, int available)
        {
            if (metrics != font || available != width)
            {
                width = available;
                metrics = font;
                lines = wrap(font, text.toString(), width);
            }
            return lines;
        }
    }

    private final Deque<Message> queue = new ArrayDeque<>();
    private final ImmersiveUIConfig config;
    private final UnaryOperator<String> macros;

    ChatFeed(ImmersiveUIConfig config)
    {
        this(config, UnaryOperator.identity());
    }

    // The client turns its older @name@ colour codes into colour tags.
    ChatFeed(ImmersiveUIConfig config, UnaryOperator<String> macros)
    {
        this.config = config;
        this.macros = macros;
    }

    void clear()
    {
        queue.clear();
    }

    void add(ChatMessage event, long now)
    {
        Source source = source(event.getType());
        if (!config.fadeChat() || source == null || !accept(source)) return;
        String raw = event.getMessage() == null ? "" : event.getMessage();
        // Players can type @ signs. Only the game writes colour codes.
        if (raw.indexOf('@') >= 0 && !playerWrote(event.getType()))
        {
            String expanded = macros.apply(raw);
            if (expanded != null) raw = expanded;
        }
        String body = plain(raw);
        if (body.isEmpty()) return;
        String name = plain(event.getName());
        String prefix = event.getType() == ChatMessageType.PRIVATECHATOUT ? "To " :
            event.getType() == ChatMessageType.PRIVATECHAT || event.getType() == ChatMessageType.MODPRIVATECHAT ? "From " : "";
        Message message = new Message(now);
        // Requests already name the player, as in "Zezima wishes to trade with you."
        if (!name.isEmpty() && !(source == Source.REQUEST && body.startsWith(name)))
            message.append(prefix + name + ": ", config.nameColor());
        message.appendMarkup(raw.replace('\u00a0', ' ').trim(), colour(event.getType()), config.gameColours());
        queue.addFirst(message);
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

    private static boolean playerWrote(ChatMessageType type)
    {
        switch (type)
        {
            case PUBLICCHAT: case MODCHAT: case AUTOTYPER: case MODAUTOTYPER:
            case PRIVATECHAT: case MODPRIVATECHAT: case PRIVATECHATOUT:
            case FRIENDSCHAT: case CLAN_CHAT: case CLAN_GUEST_CHAT: case CLAN_GIM_CHAT:
                return true;
            default:
                return false;
        }
    }

    // The default palette and grouping follow the Chat Fade plugin.
    Color colour(ChatMessageType type)
    {
        switch (type)
        {
            case LOGINLOGOUTNOTIFICATION: case FRIENDNOTIFICATION: case IGNORENOTIFICATION:
                return config.notificationColor();
            case FRIENDSCHAT: case FRIENDSCHATNOTIFICATION:
                return config.friendsColor();
            case CLAN_GUEST_CHAT: case CLAN_GUEST_MESSAGE:
                return config.guestColor();
            case CLAN_GIM_CHAT: case CLAN_GIM_MESSAGE:
                return config.groupColor();
            case BROADCAST:
                return config.broadcastColor();
            case ITEM_EXAMINE: case NPC_EXAMINE: case OBJECT_EXAMINE:
                return config.examineColor();
            default:
                break;
        }
        Source source = source(type);
        if (source == Source.CLAN) return config.clanColor();
        if (source == Source.PRIVATE) return config.privateColor();
        if (source == Source.REQUEST) return config.requestColor();
        return source == Source.PUBLIC ? config.feedColor() : config.gameColor();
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
        render(g, now, cw, ch, visible, draft, ChatMessageType.PUBLICCHAT);
    }

    void render(Graphics2D g, long now, int cw, int ch, boolean visible, String draft, ChatMessageType channel)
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
            g.setColor(colour(channel));
            g.drawString(text, x + prefix + 5, baseline);
            y -= h;
        }
        int remaining = config.lines();
        Iterator<Message> messages = queue.iterator();
        while (messages.hasNext() && remaining > 0 && y >= h)
        {
            Message m = messages.next();
            List<String> lines = m.lines(font, width);
            int end = m.text.length();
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
                // Wrapping only drops the spaces between lines, so search back from the last one.
                int start = m.text.lastIndexOf(line, end - line.length());
                end = start;
                drawRuns(g, font, m, line, start, x + 5, baseline);
            }
        }
    }

    private static void drawRuns(Graphics2D g, FontMetrics font, Message m, String line, int start, int x, int baseline)
    {
        int drawn = 0;
        for (int run = 0; run < m.ends.size() && drawn < line.length(); run++)
        {
            int stop = Math.min(line.length(), m.ends.get(run) - start);
            if (stop <= drawn) continue;
            String part = line.substring(drawn, stop);
            g.setColor(m.colours.get(run));
            g.drawString(part, x, baseline);
            x += font.stringWidth(part);
            drawn = stop;
        }
    }
}
