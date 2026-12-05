package pl.neene.haft.chat.service;

import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.stereotype.Service;
import pl.neene.haft.auth.repositories.NeeNeUserRepository;
import pl.neene.haft.chat.enums.ChatParticipantRole;
import pl.neene.haft.chat.enums.ChatRoomType;
import pl.neene.haft.chat.model.*;
import pl.neene.haft.chat.records.*;
import pl.neene.haft.chat.repository.ChatMessageRepository;
import pl.neene.haft.chat.repository.ChatParticipantRepository;
import pl.neene.haft.chat.repository.ChatRoomRepository;
import pl.neene.haft.common.exceptions.UnauthorizedException;
import pl.neene.haft.media.enums.MediaPurpose;
import pl.neene.haft.media.service.MediaService;
import pl.neene.haft.users.service.FriendshipService;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ChatService {
    private final FriendshipService friendshipService;
    private final ChatRoomRepository chatRoomRepository;
    private final NeeNeUserRepository userRepository;
    private final ChatParticipantRepository participantRepository;
    private final MediaService mediaService;
    private final ChatMessageRepository chatMessageRepository;
    private final ApplicationEventPublisher applicationEventPublisher;

    @Transactional
    public DirectChatResponse createDirect(UUID currentUserId, UUID otherUserId){
        if (currentUserId.equals(otherUserId)) throw new IllegalArgumentException();
        if (!friendshipService.areUsersFriends(currentUserId, otherUserId))
            throw new UnauthorizedException("Users can chat only with their friends!");

        String dmKey = buildDmKey(currentUserId, otherUserId);

        Optional<ChatRoom> existing = chatRoomRepository.findByDmKey(dmKey);
        if (existing.isPresent()) {
            return directChatResponseFromChatRoom(existing.get());
        }

        ChatRoom chat = chatRoomRepository.save(new ChatRoom()
                .setType(ChatRoomType.DM)
                .setDmKey(dmKey));

        Instant creationTime = Instant.now();

        participantRepository.saveAll(List.of(
                createMemberChatParticipant(currentUserId, chat, creationTime),
                createMemberChatParticipant(otherUserId, chat, creationTime)
        ));

        return directChatResponseFromChatRoom(chat);
    }

    @Transactional
    public ChatMessageResponse sendMessage(UUID userId, UUID chatId, MessageRequest request){
        //todo custom exceptions
        String message = request.message();
        boolean isMessageNotReal = message == null || message.isBlank();
        message = isMessageNotReal ? null : message.trim();
        List<UUID> mediaIds = request.mediaIds() == null ? List.of() : request.mediaIds();

        if (isMessageNotReal && mediaIds.isEmpty()) throw new IllegalArgumentException();
        ChatParticipant participant = participantRepository.findByUser_IdAndChatRoom_Id(userId, chatId).orElseThrow();

        ChatRoom chatRoom = chatRoomRepository.getReferenceById(chatId);
        ChatMessage chatMessage = chatMessageRepository.saveAndFlush(
                new ChatMessage()
                    .setChatRoom(chatRoom)
                    .setContent(message)
                    .setSender(participant.getUser())
                    .setAttachments(mediaService.replaceAll(userId, List.of(), mediaIds, MediaPurpose.CHAT_ATTACHMENT))
        );

        chatRoomRepository.updateLastMessageAt(chatId, chatMessage.getCreatedAt());
        participantRepository.updateLastReadAt(userId, chatId, chatMessage.getCreatedAt());

        ChatMessageResponse result = toChatMessageResponse(chatMessage, chatId);
        applicationEventPublisher.publishEvent(new ChatMessageSentEvent(chatId, result));

        return result;
    }

    public ChatHistoryResponse getHistory(UUID userId, UUID chatId, Instant beforeTime, UUID beforeId, int size) {
        //todo custom exceptions
        validateUserChat(userId, chatId);

        if ((beforeTime == null) != (beforeId == null))
            throw new RuntimeException("beforeTime and beforeId must be provided together");

        Pageable pageable = PageRequest.of(0, Math.clamp(size, 1, 50));
        Slice<ChatMessage> sliceMessages = beforeTime == null ?
                chatMessageRepository.findLatest(chatId, pageable) :
                chatMessageRepository.findBefore(chatId, beforeTime, beforeId, pageable);

        List<ChatMessageResponse> messages = sliceMessages.getContent()
                .stream()
                .map((msg) -> toChatMessageResponse(msg, chatId))
                .toList();

        return new ChatHistoryResponse(messages, sliceMessages.hasNext());
    }

    @Transactional
    public void markAsRead(UUID userId, UUID chatId) {
        validateUserChat(userId, chatId);
        participantRepository.updateLastReadAt(userId, chatId, Instant.now());
    }

    public ChatRoomListResponse getMyChats(UUID userId, Pageable pageable){
        Slice<MyRoomView> slice = chatRoomRepository.findMyRooms(userId, pageable);
        return new ChatRoomListResponse(
                slice.getContent()
                        .stream()
                        .map(this::roomViewToRoomSummaryResponse)
                        .toList(),
                slice.hasNext()
        );
    }

    // Helpers
    private void validateUserChat(UUID userId, UUID chatId){
        if (!participantRepository.existsByUser_IdAndChatRoom_Id(userId, chatId))
            throw new RuntimeException();
    }

    private ChatMessageResponse toChatMessageResponse(ChatMessage chatMessage, UUID chatId){
        return new ChatMessageResponse(
                chatMessage.getUuid(),
                chatId,
                chatMessage.getSender().getId(),
                chatMessage.getContent(),
                chatMessage.getAttachments().stream().map(mediaService::toInfo).toList(),
                chatMessage.getCreatedAt()
        );
    }

    private ChatRoomSummaryResponse roomViewToRoomSummaryResponse(MyRoomView view){
        return new ChatRoomSummaryResponse(
                view.getRoomId(),
                view.getType(),
                view.getName(),
                view.getLastMessageAt(),
                view.getLastReadAt()
        );
    }

    private DirectChatResponse directChatResponseFromChatRoom(ChatRoom chat){
        return new DirectChatResponse(chat.getId(), chat.getType());
    }

    private ChatParticipant createMemberChatParticipant(UUID userId, ChatRoom chat, Instant time){
        return new ChatParticipant()
                .setId(new ChatParticipantId(chat.getId(), userId))
                .setChatRoom(chat)
                .setUser(userRepository.getReferenceById(userId))
                .setJoinedAt(time)
                .setLastReadAt(time)
                .setRole(ChatParticipantRole.MEMBER);
    }

    private String buildDmKey(UUID a, UUID b){
        String x = a.toString();
        String y = b.toString();
        return x.compareTo(y) < 0 ? x + ":" + y : y + ":" + x;
    }
}
