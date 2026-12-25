package com.immersiveui;

import net.runelite.api.ChatMessageType;
import net.runelite.api.Client;
import net.runelite.api.gameval.VarClientID;
import net.runelite.api.gameval.VarbitID;

/** Work out which channel a draft will be sent to, so it can use that channel's colour. */
final class TypingChannel
{
    private static final ChatMessageType PUBLIC = ChatMessageType.PUBLICCHAT, FRIENDS = ChatMessageType.FRIENDSCHAT,
        CLAN = ChatMessageType.CLAN_CHAT, GUEST = ChatMessageType.CLAN_GUEST_CHAT, GROUP = ChatMessageType.CLAN_GIM_CHAT;

    private TypingChannel() {}

    static ChatMessageType resolve(Client client, String draft)
    {
        int account = client.getVarbitValue(VarbitID.IRONMAN);
        return resolve(draft, client.getFriendsChatManager() != null, account >= 4 && account <= 6,
            client.getVarcIntValue(VarClientID.CHAT_VIEW), client.getVarcIntValue(VarClientID.CHATBOX_MODE));
    }

    // A typed prefix wins, then the open chat tab, then the channel chosen for all messages.
    static ChatMessageType resolve(String draft, boolean friends, boolean group, int tab, int mode)
    {
        ChatMessageType channel = prefix(draft, friends, group);
        if (channel == null)
        {
            if (tab == 4 && friends) channel = FRIENDS;
            else if (tab == 5) channel = CLAN;
            else if (tab == 6 && group) channel = GROUP;
            else if (mode == 1) channel = FRIENDS;
            else if (mode == 2) channel = CLAN;
            else if (mode == 3) channel = GUEST;
            else if (mode == 4 && group) channel = GROUP;
        }
        // The game falls back to public chat outside a friends chat channel.
        return channel == null || channel == FRIENDS && !friends ? PUBLIC : channel;
    }

    private static ChatMessageType prefix(String draft, boolean friends, boolean group)
    {
        if (!draft.startsWith("/")) return null;
        if (draft.startsWith("/@p") || draft.startsWith("/p ")) return PUBLIC;
        if (draft.startsWith("/@gc") || draft.startsWith("/gc ")) return GUEST;
        if (draft.startsWith("/@c") || draft.startsWith("/c ")) return CLAN;
        // Without a group, the game reads these as ordinary slash prefixes.
        if (draft.startsWith("/@g")) return group ? GROUP : CLAN;
        if (draft.startsWith("/g ")) return group ? GROUP : FRIENDS;
        if (draft.startsWith("////")) return group ? GROUP : GUEST;
        if (draft.startsWith("///")) return GUEST;
        if (draft.startsWith("//")) return CLAN;
        return FRIENDS;
    }
}
