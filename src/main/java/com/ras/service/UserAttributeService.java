package com.ras.service;

import com.ras.dto.UserAttributeRequest;
import com.ras.dto.UserAttributeResponse;
import com.ras.entity.RadCheck;
import com.ras.entity.RadReply;
import com.ras.entity.RadiusOperator;
import com.ras.exception.ResourceNotFoundException;
import com.ras.repository.RadCheckRepository;
import com.ras.repository.RadReplyRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Row-level CRUD on radcheck and radreply.
 *
 * <p>Typical radcheck rows: {@code Simultaneous-Use := 1},
 * {@code Expiration := "31 Dec 2027 23:59"}, {@code Calling-Station-Id == aa-bb-cc-dd-ee-ff}.
 * Typical radreply rows: {@code Framed-IP-Address = 10.0.0.5},
 * {@code Session-Timeout := 3600}.</p>
 */
@Service
@Transactional(readOnly = true)
public class UserAttributeService {

    private final RadCheckRepository checkRepository;
    private final RadReplyRepository replyRepository;
    private final AttributePolicy policy;

    public UserAttributeService(RadCheckRepository checkRepository, RadReplyRepository replyRepository,
                                AttributePolicy policy) {
        this.checkRepository = checkRepository;
        this.replyRepository = replyRepository;
        this.policy = policy;
    }

    // ---- radcheck -------------------------------------------------------

    public Page<UserAttributeResponse> searchChecks(String username, Pageable pageable) {
        return checkRepository.findByUsernameContainingIgnoreCase(nullToEmpty(username), pageable)
                .map(AttributeMapper::toResponse);
    }

    public UserAttributeResponse getCheck(Long id) {
        return AttributeMapper.toResponse(findCheck(id));
    }

    @Transactional
    public UserAttributeResponse createCheck(UserAttributeRequest r) {
        RadiusOperator op = policy.operator(r.op());
        policy.validateCheck(r.attribute(), op);
        return AttributeMapper.toResponse(
                checkRepository.save(new RadCheck(r.username(), r.attribute(), op, nullToEmpty(r.value()))));
    }

    @Transactional
    public UserAttributeResponse updateCheck(Long id, UserAttributeRequest r) {
        RadiusOperator op = policy.operator(r.op());
        policy.validateCheck(r.attribute(), op);
        RadCheck row = findCheck(id);
        row.setUsername(r.username());
        row.setAttribute(r.attribute());
        row.setOp(op);
        row.setValue(nullToEmpty(r.value()));
        return AttributeMapper.toResponse(row);
    }

    @Transactional
    public void deleteCheck(Long id) {
        checkRepository.delete(findCheck(id));
    }

    // ---- radreply -------------------------------------------------------

    public Page<UserAttributeResponse> searchReplies(String username, Pageable pageable) {
        return replyRepository.findByUsernameContainingIgnoreCase(nullToEmpty(username), pageable)
                .map(AttributeMapper::toResponse);
    }

    public UserAttributeResponse getReply(Long id) {
        return AttributeMapper.toResponse(findReply(id));
    }

    @Transactional
    public UserAttributeResponse createReply(UserAttributeRequest r) {
        RadiusOperator op = policy.operator(r.op());
        policy.validateReply(r.attribute());
        return AttributeMapper.toResponse(
                replyRepository.save(new RadReply(r.username(), r.attribute(), op, nullToEmpty(r.value()))));
    }

    @Transactional
    public UserAttributeResponse updateReply(Long id, UserAttributeRequest r) {
        RadiusOperator op = policy.operator(r.op());
        policy.validateReply(r.attribute());
        RadReply row = findReply(id);
        row.setUsername(r.username());
        row.setAttribute(r.attribute());
        row.setOp(op);
        row.setValue(nullToEmpty(r.value()));
        return AttributeMapper.toResponse(row);
    }

    @Transactional
    public void deleteReply(Long id) {
        replyRepository.delete(findReply(id));
    }

    private RadCheck findCheck(Long id) {
        return checkRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("radcheck", id));
    }

    private RadReply findReply(Long id) {
        return replyRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("radreply", id));
    }

    private static String nullToEmpty(String s) {
        return s == null ? "" : s;
    }
}
