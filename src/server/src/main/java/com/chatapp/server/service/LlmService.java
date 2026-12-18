package com.chatapp.server.service;

import com.chatapp.common.protocol.dto.ChatDto;
import com.chatapp.common.protocol.dto.ChatDto.RewriteStyle;
import org.springframework.stereotype.Service;

import java.util.Arrays;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/** LLM_REWRITE and LLM_SUGGEST share one client and differ only in the prompt. */
@Service
public class LlmService {
    static final int CONTEXT_MESSAGES = 10;
    static final int SUGGESTIONS = 3;

    private static final String REWRITE = """
            Bạn là trợ lý soạn tin nhắn trong một ứng dụng chat. Người dùng gửi cho bạn một bản nháp tin nhắn.
            %s
            Giữ nguyên ý, ngôn ngữ và cách xưng hô của bản nháp.
            Chỉ trả về đúng một tin nhắn đã viết lại, không giải thích, không thêm dấu ngoặc kép.""";
    private static final String SUGGEST = """
            Bạn là trợ lý gợi ý câu trả lời trong một ứng dụng chat. Người dùng gửi cho bạn đoạn hội thoại gần nhất,
            mỗi dòng có dạng "Người gửi: nội dung", trong đó "Tôi" là người đang cần gợi ý.
            Hãy đề xuất đúng %d câu trả lời ngắn, khác nhau, mà "Tôi" có thể gửi tiếp, dùng ngôn ngữ của hội thoại.
            Mỗi gợi ý nằm trên một dòng riêng, không đánh số, không giải thích.""".formatted(SUGGESTIONS);
    private static final String NO_CONTEXT = "(Chưa có tin nhắn nào. Hãy gợi ý câu mở đầu cuộc trò chuyện.)";
    private static final Pattern LIST_MARKER = Pattern.compile("^(?:[-*•]|\\d+[.)])\\s*");
    private static final Pattern LINE_BREAKS = Pattern.compile("\\s*\\R\\s*");

    private final ChatService chat;
    private final LlmClient llm;

    public LlmService(ChatService chat, LlmClient llm) {
        this.chat = chat;
        this.llm = llm;
    }

    public ChatDto.Rewrite rewrite(long actor, long conversation, String draft, RewriteStyle style) {
        chat.requirePrivate(actor, conversation);
        String goal = switch (style) {
            case SPELLING -> "Chỉ sửa lỗi chính tả, dấu câu và ngữ pháp, không đổi cách diễn đạt.";
            case POLITE -> "Viết lại cho lịch sự, nhã nhặn hơn.";
            case SHORTER -> "Viết lại ngắn gọn hơn.";
        };
        String text = unquote(llm.complete(REWRITE.formatted(goal), draft));
        if (text.isEmpty()) {
            throw new LlmClient.Unavailable("LLM returned an empty rewrite", null);
        }
        return new ChatDto.Rewrite(text);
    }

    public ChatDto.Suggestions suggest(long actor, long conversation) {
        List<ChatDto.Message> recent = chat.recent(actor, conversation, CONTEXT_MESSAGES);
        String transcript = recent.isEmpty() ? NO_CONTEXT : recent.stream()
                .map(message -> (message.sender().userId() == actor ? "Tôi" : message.sender().fullName())
                        + ": " + LINE_BREAKS.matcher(message.text()).replaceAll(" "))
                .collect(Collectors.joining("\n"));
        List<String> suggestions = Arrays.stream(llm.complete(SUGGEST, transcript).split("\\R"))
                .map(line -> unquote(LIST_MARKER.matcher(line.strip()).replaceFirst("")))
                .filter(line -> !line.isEmpty())
                .distinct()
                .limit(SUGGESTIONS)
                .toList();
        if (suggestions.isEmpty()) {
            throw new LlmClient.Unavailable("LLM returned no suggestions", null);
        }
        return new ChatDto.Suggestions(suggestions);
    }

    private static String unquote(String text) {
        String value = text.strip();
        while (value.length() >= 2 && "\"“'".indexOf(value.charAt(0)) >= 0
                && "\"”'".indexOf(value.charAt(value.length() - 1)) >= 0) {
            value = value.substring(1, value.length() - 1).strip();
        }
        return value;
    }
}
