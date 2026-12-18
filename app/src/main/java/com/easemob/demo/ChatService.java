package com.easemob.demo;

import com.hyphenate.EMCallBack;
import com.hyphenate.chat.EMClient;
import com.hyphenate.chat.EMMessage;

public class ChatService {

    public static void loginWithToken(String userId, String token, EMCallBack callback) {
        EMClient.getInstance().loginWithToken(userId, token, callback);
    }

    public static void logout() {
        EMClient.getInstance().logout(false);
    }

    public static void sendSingleChatMsg(String toUserId, String content, EMCallBack callback) {
        EMMessage message = EMMessage.createTextSendMessage(content, toUserId);
        message.setChatType(EMMessage.ChatType.Chat);
        EMClient.getInstance().chatManager().sendMessage(message);
    }

    public static void sendGroupChatMsg(String groupId, String content, EMCallBack callback) {
        EMMessage message = EMMessage.createTextSendMessage(content, groupId);
        message.setChatType(EMMessage.ChatType.GroupChat);
        EMClient.getInstance().chatManager().sendMessage(message);
    }

    public static void sendChatRoomMsg(String roomId, String content, EMCallBack callback) {
        EMMessage message = EMMessage.createTextSendMessage(content, roomId);
        message.setChatType(EMMessage.ChatType.ChatRoom);
        EMClient.getInstance().chatManager().sendMessage(message);
    }
}
