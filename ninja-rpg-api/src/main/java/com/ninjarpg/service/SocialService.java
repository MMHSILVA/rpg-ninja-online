package com.ninjarpg.service;

import com.ninjarpg.domain.model.Friendship;
import com.ninjarpg.domain.model.Message;
import com.ninjarpg.exception.ApiException;
import com.ninjarpg.repository.FriendshipRepository;
import com.ninjarpg.repository.MessageRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** Amizades e mensagens (DIRECT e CLAN, máx. 300 caracteres). */
@Service
public class SocialService {
    private final FriendshipRepository friendships;
    private final MessageRepository messages;

    public SocialService(FriendshipRepository friendships, MessageRepository messages) {
        this.friendships = friendships; this.messages = messages;
    }

    @Transactional
    public void requestFriend(Long userId, Long otherId) {
        if (userId.equals(otherId)) throw new ApiException("AMIZADE_INVALIDA", "Você não pode adicionar a si mesmo");
        long a = Math.min(userId, otherId), b = Math.max(userId, otherId);
        if (friendships.findById(new Friendship.FriendshipId(a, b)).isPresent())
            throw new ApiException("PEDIDO_EXISTENTE", "Pedido de amizade já existe");
        friendships.save(Friendship.builder().userA(a).userB(b).status("PENDING").build());
    }

    @Transactional
    public void acceptFriend(Long userId, Long otherId) {
        long a = Math.min(userId, otherId), b = Math.max(userId, otherId);
        Friendship f = friendships.findById(new Friendship.FriendshipId(a, b))
                .orElseThrow(() -> new ApiException("PEDIDO_NAO_ENCONTRADO", "Pedido de amizade não encontrado"));
        f.setStatus("ACCEPTED");
        friendships.save(f);
    }

    @Transactional
    public void removeFriend(Long userId, Long otherId) {
        long a = Math.min(userId, otherId), b = Math.max(userId, otherId);
        friendships.deleteById(new Friendship.FriendshipId(a, b));
    }

    public List<Friendship> listFriends(Long userId) { return friendships.findByUserAOrUserB(userId, userId); }

    @Transactional
    public Message sendMessage(Long senderId, String type, Long recipientId, Long clanId, String body) {
        if (body == null || body.isBlank() || body.length() > 300)
            throw new ApiException("MENSAGEM_INVALIDA", "Mensagem precisa ter de 1 a 300 caracteres");
        return messages.save(Message.builder().type(type).senderId(senderId).recipientId(recipientId).clanId(clanId).body(body).build());
    }

    public List<Message> clanMessages(Long clanId) { return messages.findByClanIdOrderByCreatedAtAsc(clanId); }

    public List<Message> directMessages(Long userId, Long otherId) {
        return messages.findBySenderIdAndRecipientIdOrSenderIdAndRecipientIdOrderByCreatedAtAsc(userId, otherId, otherId, userId);
    }
}
