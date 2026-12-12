package com.ras.service;

import com.ras.config.CacheConfig;
import com.ras.dto.GroupAttributeRequest;
import com.ras.dto.GroupAttributeResponse;
import com.ras.dto.GroupResponse;
import com.ras.dto.UserGroupResponse;
import com.ras.entity.RadGroupCheck;
import com.ras.entity.RadGroupReply;
import com.ras.entity.RadiusOperator;
import com.ras.exception.ResourceNotFoundException;
import com.ras.repository.RadGroupCheckRepository;
import com.ras.repository.RadGroupReplyRepository;
import com.ras.repository.RadUserGroupRepository;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.annotation.Caching;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Group profiles: radgroupcheck + radgroupreply, plus membership views.
 *
 * <p>Groups are how policy scales: put VLAN, bandwidth and session limits on
 * a group once, then attach thousands of users via radusergroup instead of
 * duplicating radreply rows per user.</p>
 */
@Service
@Transactional(readOnly = true)
public class GroupService {

    private final RadGroupCheckRepository checkRepository;
    private final RadGroupReplyRepository replyRepository;
    private final RadUserGroupRepository userGroupRepository;
    private final AttributePolicy policy;

    public GroupService(RadGroupCheckRepository checkRepository, RadGroupReplyRepository replyRepository,
                        RadUserGroupRepository userGroupRepository, AttributePolicy policy) {
        this.checkRepository = checkRepository;
        this.replyRepository = replyRepository;
        this.userGroupRepository = userGroupRepository;
        this.policy = policy;
    }

    public Page<String> searchGroupNames(String query, Pageable pageable) {
        return userGroupRepository.findDistinctGroupnames(query == null ? "" : query.trim(), pageable);
    }

    @Cacheable(CacheConfig.GROUP_NAMES)
    public List<String> allGroupNames() {
        return List.copyOf(userGroupRepository.findAllGroupnames());
    }

    @Cacheable(cacheNames = CacheConfig.GROUPS, key = "#groupname")
    public GroupResponse get(String groupname) {
        List<GroupAttributeResponse> checks = checkRepository.findByGroupnameOrderByIdAsc(groupname).stream()
                .map(AttributeMapper::toResponse).toList();
        List<GroupAttributeResponse> replies = replyRepository.findByGroupnameOrderByIdAsc(groupname).stream()
                .map(AttributeMapper::toResponse).toList();
        List<UserGroupResponse> members = userGroupRepository.findByGroupnameOrderByUsernameAsc(groupname).stream()
                .map(UserGroupResponse::from).toList();
        if (checks.isEmpty() && replies.isEmpty() && members.isEmpty()) {
            throw new ResourceNotFoundException("Group", groupname);
        }
        return new GroupResponse(groupname, checks, replies, members);
    }

    public long countGroups() {
        return userGroupRepository.findDistinctGroupnames("", Pageable.ofSize(1)).getTotalElements();
    }

    /** Deletes every check, reply and membership row of the group. */
    @Transactional
    @Caching(evict = {
            @CacheEvict(cacheNames = CacheConfig.GROUPS, key = "#groupname"),
            @CacheEvict(cacheNames = CacheConfig.GROUP_NAMES, allEntries = true)})
    public void deleteGroup(String groupname) {
        int removed = checkRepository.deleteAllByGroupname(groupname)
                + replyRepository.deleteAllByGroupname(groupname)
                + userGroupRepository.deleteAllByGroupname(groupname);
        if (removed == 0) {
            throw new ResourceNotFoundException("Group", groupname);
        }
    }

    // ---- radgroupcheck --------------------------------------------------

    public Page<GroupAttributeResponse> searchChecks(String groupname, Pageable pageable) {
        return checkRepository.findByGroupnameContainingIgnoreCase(nullToEmpty(groupname), pageable)
                .map(AttributeMapper::toResponse);
    }

    public GroupAttributeResponse getCheck(Long id) {
        return AttributeMapper.toResponse(findCheck(id));
    }

    @Transactional
    @Caching(evict = {
            @CacheEvict(cacheNames = CacheConfig.GROUPS, allEntries = true),
            @CacheEvict(cacheNames = CacheConfig.GROUP_NAMES, allEntries = true)})
    public GroupAttributeResponse createCheck(GroupAttributeRequest r) {
        RadiusOperator op = policy.operator(r.op());
        policy.validateGroupCheck(r.attribute(), op);
        return AttributeMapper.toResponse(
                checkRepository.save(new RadGroupCheck(r.groupname(), r.attribute(), op, nullToEmpty(r.value()))));
    }

    @Transactional
    @Caching(evict = {
            @CacheEvict(cacheNames = CacheConfig.GROUPS, allEntries = true),
            @CacheEvict(cacheNames = CacheConfig.GROUP_NAMES, allEntries = true)})
    public GroupAttributeResponse updateCheck(Long id, GroupAttributeRequest r) {
        RadiusOperator op = policy.operator(r.op());
        policy.validateGroupCheck(r.attribute(), op);
        RadGroupCheck row = findCheck(id);
        row.setGroupname(r.groupname());
        row.setAttribute(r.attribute());
        row.setOp(op);
        row.setValue(nullToEmpty(r.value()));
        return AttributeMapper.toResponse(row);
    }

    @Transactional
    @Caching(evict = {
            @CacheEvict(cacheNames = CacheConfig.GROUPS, allEntries = true),
            @CacheEvict(cacheNames = CacheConfig.GROUP_NAMES, allEntries = true)})
    public void deleteCheck(Long id) {
        checkRepository.delete(findCheck(id));
    }

    // ---- radgroupreply --------------------------------------------------

    public Page<GroupAttributeResponse> searchReplies(String groupname, Pageable pageable) {
        return replyRepository.findByGroupnameContainingIgnoreCase(nullToEmpty(groupname), pageable)
                .map(AttributeMapper::toResponse);
    }

    public GroupAttributeResponse getReply(Long id) {
        return AttributeMapper.toResponse(findReply(id));
    }

    @Transactional
    @Caching(evict = {
            @CacheEvict(cacheNames = CacheConfig.GROUPS, allEntries = true),
            @CacheEvict(cacheNames = CacheConfig.GROUP_NAMES, allEntries = true)})
    public GroupAttributeResponse createReply(GroupAttributeRequest r) {
        RadiusOperator op = policy.operator(r.op());
        policy.validateReply(r.attribute());
        return AttributeMapper.toResponse(
                replyRepository.save(new RadGroupReply(r.groupname(), r.attribute(), op, nullToEmpty(r.value()))));
    }

    @Transactional
    @Caching(evict = {
            @CacheEvict(cacheNames = CacheConfig.GROUPS, allEntries = true),
            @CacheEvict(cacheNames = CacheConfig.GROUP_NAMES, allEntries = true)})
    public GroupAttributeResponse updateReply(Long id, GroupAttributeRequest r) {
        RadiusOperator op = policy.operator(r.op());
        policy.validateReply(r.attribute());
        RadGroupReply row = findReply(id);
        row.setGroupname(r.groupname());
        row.setAttribute(r.attribute());
        row.setOp(op);
        row.setValue(nullToEmpty(r.value()));
        return AttributeMapper.toResponse(row);
    }

    @Transactional
    @Caching(evict = {
            @CacheEvict(cacheNames = CacheConfig.GROUPS, allEntries = true),
            @CacheEvict(cacheNames = CacheConfig.GROUP_NAMES, allEntries = true)})
    public void deleteReply(Long id) {
        replyRepository.delete(findReply(id));
    }

    private RadGroupCheck findCheck(Long id) {
        return checkRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("radgroupcheck", id));
    }

    private RadGroupReply findReply(Long id) {
        return replyRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("radgroupreply", id));
    }

    private static String nullToEmpty(String s) {
        return s == null ? "" : s;
    }
}
