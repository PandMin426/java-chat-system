package com.chatapp.server.service;

import com.chatapp.common.protocol.ErrorCode;
import com.chatapp.common.protocol.dto.ChatDto;
import com.chatapp.common.protocol.dto.GroupDto.*;
import com.chatapp.server.net.ClientSession;
import com.chatapp.server.net.SessionRegistry;
import com.chatapp.server.repository.BlockRepository;
import com.chatapp.server.repository.GroupKeyRepository;
import com.chatapp.server.repository.GroupRepository;
import com.chatapp.server.repository.UserRepository;
import com.chatapp.server.service.ChatService.Rejected;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.Set;
import java.util.TreeSet;

@Service
@Transactional
public class GroupService {
    private final GroupRepository groups;
    private final GroupKeyRepository keys;
    private final UserRepository users;
    private final BlockRepository blocks;
    private final FriendService friends;
    private final SessionRegistry sessions;
    private final ChatService chat;

    public GroupService(GroupRepository groups, GroupKeyRepository keys, UserRepository users, BlockRepository blocks,
                        FriendService friends, SessionRegistry sessions, ChatService chat) {
        this.groups = groups;
        this.keys = keys;
        this.users = users;
        this.blocks = blocks;
        this.friends = friends;
        this.sessions = sessions;
        this.chat = chat;
    }

    public GroupResult create(ClientSession session, long actor, String name, Set<Long> invited) {
        if (invited.size() < 2) {
            throw Rejected.validation("memberUserIds", "Cần chọn ít nhất hai người khác.");
        }
        lockUsers(session, actor, invited);
        checkInvites(actor, invited);
        OffsetDateTime time = keys.cutover();
        long group = groups.create(actor, name, time);
        groups.add(group, actor, "ADMIN", time);
        addMembers(group, invited, time);
        return new GroupResult(summary(session, actor, group));
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public Roster roster(ClientSession session, long actor, long group) {
        requireMember(group, actor, false);
        return new Roster(summary(session, actor, group), groups.members(group, sessions.onlineUserIds()));
    }

    public GroupResult rename(ClientSession session, long actor, long group, String name) {
        lockUsers(session, actor, Set.of());
        lockGroup(group, actor, true);
        groups.rename(group, name);
        return new GroupResult(summary(session, actor, group));
    }

    public GroupResult add(ClientSession session, long actor, long group, Set<Long> invited) {
        lockUsers(session, actor, invited);
        lockGroup(group, actor, false);
        checkInvites(actor, invited);
        for (long user : invited) {
            if (groups.role(group, user) != null) {
                throw new Rejected(ErrorCode.CONFLICT, "Người dùng đã ở trong nhóm.", "memberUserIds");
            }
        }
        addMembers(group, invited, keys.cutover());
        return new GroupResult(summary(session, actor, group));
    }

    public MemberResult setRole(ClientSession session, long actor, long group, long target, String role) {
        lockUsers(session, actor, Set.of(target));
        lockGroup(group, actor, true);
        String current = requireMember(group, target, false);
        if ("ADMIN".equals(role) && !users.isActiveUser(target)) {
            throw notFound();
        }
        if ("ADMIN".equals(current) && "MEMBER".equals(role) && !groups.hasOtherAdmin(group, target)) {
            throw new Rejected(ErrorCode.CONFLICT, "Nhóm cần ít nhất một quản trị viên.", "groupRole");
        }
        groups.setRole(group, target, role);
        return new MemberResult(groups.members(group, sessions.onlineUserIds()).stream()
                .filter(m -> m.userId() == target).findFirst().orElseThrow(GroupService::notFound));
    }

    public long remove(ClientSession session, long actor, long group, long target) {
        lockUsers(session, actor, Set.of(target));
        lockGroup(group, actor, true);
        if (actor == target) {
            throw Rejected.validation("userId", "Không thể tự xóa mình khỏi nhóm.");
        }
        requireMember(group, target, false);
        OffsetDateTime time = keys.cutover();
        groups.remove(group, target, time);
        keys.startPending(group, time);
        return group;
    }

    private void lockUsers(ClientSession session, long actor, Set<Long> targets) {
        Set<Long> ids = new TreeSet<>(targets);
        ids.add(actor);
        ids.forEach(users::lockById);
        friends.requireCaller(session);
    }

    private void checkInvites(long actor, Set<Long> invited) {
        if (invited.isEmpty() || invited.contains(actor)) {
            throw Rejected.validation("memberUserIds", "Chọn thành viên khác ngoài bạn.");
        }
        for (long target : invited) {
            if (!users.isActiveUser(target)) {
                throw notFound();
            }
            if (blocks.existsBetween(actor, target)) {
                throw new Rejected(ErrorCode.BLOCKED, "Không thể thêm người dùng do chặn liên hệ.", "memberUserIds");
            }
        }
    }

    private void addMembers(long group, Set<Long> invited, OffsetDateTime time) {
        for (long user : invited) {
            groups.add(group, user, "MEMBER", time);
        }
        keys.startPending(group, time);
    }

    private void lockGroup(long group, long actor, boolean admin) {
        if (!groups.lockOpen(group)) {
            throw notFound();
        }
        requireMember(group, actor, admin);
    }

    private String requireMember(long group, long user, boolean admin) {
        String role = groups.role(group, user);
        if (role == null) {
            throw notFound();
        }
        if (admin && !"ADMIN".equals(role)) {
            throw new Rejected(ErrorCode.FORBIDDEN, "Chỉ quản trị viên nhóm có quyền thực hiện.", null);
        }
        return role;
    }

    private ChatDto.Conversation summary(ClientSession session, long actor, long group) {
        return chat.list(session, actor, group, ChatDto.ConversationType.GROUP, 1, 1).items().getFirst();
    }

    private static Rejected notFound() {
        return new Rejected(ErrorCode.NOT_FOUND, "Không tìm thấy nhóm hoặc thành viên hợp lệ.", null);
    }
}
